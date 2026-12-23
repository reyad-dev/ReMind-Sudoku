package com.reyad.remind.engine.mindgames.memorymatrix

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.CommonGameResult
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.gameapi.GameDefinition
import com.reyad.remind.core.gameapi.GameEngine
import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.PuzzleRequest
import com.reyad.remind.core.gameapi.RegisteredGame
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.core.model.GameId

public enum class MatrixPhase { EXPOSURE, RECALL, FEEDBACK }

public data class MemoryMatrixEvaluation(
    val correct: Int,
    val missed: Int,
    val falseAlarms: Int,
    val isExactMatch: Boolean,
)

public object MemoryMatrixOracle {
    public fun evaluate(targets: Set<Int>, selected: Set<Int>): MemoryMatrixEvaluation {
        val correct = selected.count { it in targets }
        val missed = targets.count { it !in selected }
        val falseAlarms = selected.count { it !in targets }
        return MemoryMatrixEvaluation(
            correct = correct,
            missed = missed,
            falseAlarms = falseAlarms,
            isExactMatch = missed == 0 && falseAlarms == 0,
        )
    }
}

public data class MemoryMatrixPuzzle(
    val size: Int,
    val targets: Set<Int>,
    val exposureMs: Long,
    val seed: Long,
    val difficultyId: String,
) {
    init {
        require(size in 3..6) { "size must be in 3..6" }
        val total = size * size
        require(targets.isNotEmpty() && targets.size < total) { "invalid target count" }
        require(targets.all { it in 0 until total }) { "target index out of bounds" }
        require(exposureMs > 0L) { "exposureMs must be positive" }
    }
}

public data class MemoryMatrixState(
    val puzzle: MemoryMatrixPuzzle,
    val rules: SessionRules,
    val phase: MatrixPhase = MatrixPhase.EXPOSURE,
    val remainingExposureMs: Long = puzzle.exposureMs,
    val selectedCells: Set<Int> = emptySet(),
    val evaluation: MemoryMatrixEvaluation? = null,
    val outcome: Outcome = Outcome.ACTIVE,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val mistakes: Int = 0,
    val activeMs: Long = 0L,
) {
    /** Targets are never exposed while paused or during recall (no timing exploit). */
    public val targetsVisible: Boolean
        get() = outcome == Outcome.ACTIVE && phase == MatrixPhase.EXPOSURE
}

public sealed interface MemoryMatrixAction {
    public data class TickExposure(val elapsedMs: Long) : MemoryMatrixAction
    public data object StartRecall : MemoryMatrixAction
    public data class ToggleCell(val cell: Int) : MemoryMatrixAction
    public data object Submit : MemoryMatrixAction
    public data object Pause : MemoryMatrixAction
    public data object Resume : MemoryMatrixAction
}

public class MemoryMatrixEngine :
    GameEngine<MemoryMatrixPuzzle, MemoryMatrixState, MemoryMatrixAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<MemoryMatrixPuzzle> {
        val (size, count, exposureMs) = when (request.difficultyId.uppercase()) {
            "EASY" -> Triple(3, 4, 2500L)
            "MEDIUM" -> Triple(4, 6, 2500L)
            "HARD" -> Triple(5, 8, 2200L)
            "EXPERT" -> Triple(6, 10, 2000L)
            else -> return GenerationResult.Unavailable("Unsupported Memory Matrix difficulty: ${request.difficultyId}")
        }
        val effectiveSize = if (request.size in 3..6) request.size else size
        val total = effectiveSize * effectiveSize
        val targetCount = count.coerceIn(2, total - 1)
        val rng = SeededRandom(request.seed)
        val pool = (0 until total).toMutableList()
        for (i in pool.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = pool[i]
            pool[i] = pool[j]
            pool[j] = tmp
        }
        return GenerationResult.Success(
            MemoryMatrixPuzzle(
                size = effectiveSize,
                targets = pool.take(targetCount).toSet(),
                exposureMs = exposureMs,
                seed = request.seed,
                difficultyId = request.difficultyId.uppercase(),
            ),
        )
    }

    override fun initial(puzzle: MemoryMatrixPuzzle, rules: SessionRules): MemoryMatrixState =
        MemoryMatrixState(puzzle = puzzle, rules = rules)

    override fun reduce(
        state: MemoryMatrixState,
        action: MemoryMatrixAction,
    ): ActionResult<MemoryMatrixState> = when (action) {
        is MemoryMatrixAction.Pause -> {
            if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
            else ActionResult.NoOp
        }
        is MemoryMatrixAction.Resume -> {
            if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
            else ActionResult.NoOp
        }
        is MemoryMatrixAction.TickExposure -> {
            // Do not advance exposure timer when paused or outside EXPOSURE phase.
            if (state.outcome != Outcome.ACTIVE || state.phase != MatrixPhase.EXPOSURE) {
                return ActionResult.NoOp
            }
            if (action.elapsedMs <= 0L) return ActionResult.NoOp
            val remaining = (state.remainingExposureMs - action.elapsedMs).coerceAtLeast(0L)
            val nextPhase = if (remaining == 0L) MatrixPhase.RECALL else MatrixPhase.EXPOSURE
            ActionResult.Accepted(
                state.copy(
                    remainingExposureMs = remaining,
                    phase = nextPhase,
                    activeMs = state.activeMs + action.elapsedMs,
                ),
            )
        }
        is MemoryMatrixAction.StartRecall -> {
            if (state.outcome != Outcome.ACTIVE || state.phase != MatrixPhase.EXPOSURE) return ActionResult.NoOp
            ActionResult.Accepted(state.copy(phase = MatrixPhase.RECALL, remainingExposureMs = 0L))
        }
        is MemoryMatrixAction.ToggleCell -> {
            if (state.outcome != Outcome.ACTIVE || state.phase != MatrixPhase.RECALL) {
                return ActionResult.Rejected("Can only select cells during active RECALL")
            }
            val total = state.puzzle.size * state.puzzle.size
            if (action.cell !in 0 until total) return ActionResult.Rejected("Cell out of bounds")
            val next = if (action.cell in state.selectedCells) {
                state.selectedCells - action.cell
            } else {
                state.selectedCells + action.cell
            }
            ActionResult.Accepted(state.copy(selectedCells = next))
        }
        is MemoryMatrixAction.Submit -> {
            if (state.outcome != Outcome.ACTIVE || state.phase != MatrixPhase.RECALL) {
                return ActionResult.Rejected("Cannot submit outside active RECALL")
            }
            val eval = MemoryMatrixOracle.evaluate(state.puzzle.targets, state.selectedCells)
            val nextOutcome = if (eval.isExactMatch) Outcome.COMPLETED else Outcome.FAILED
            ActionResult.Accepted(
                state.copy(
                    phase = MatrixPhase.FEEDBACK,
                    evaluation = eval,
                    outcome = nextOutcome,
                    attempts = state.attempts + state.puzzle.targets.size,
                    correctAttempts = state.correctAttempts + eval.correct,
                    mistakes = state.mistakes + eval.missed + eval.falseAlarms,
                ),
            )
        }
    }

    override fun outcome(state: MemoryMatrixState): Outcome = state.outcome

    override fun encode(state: MemoryMatrixState): String {
        val p = state.puzzle
        return listOf(
            p.size,
            p.targets.sorted().joinToString(","),
            p.exposureMs,
            p.seed,
            p.difficultyId,
            state.phase.name,
            state.remainingExposureMs,
            state.selectedCells.sorted().joinToString(","),
            state.outcome.name,
            state.attempts,
            state.correctAttempts,
            state.mistakes,
            state.activeMs,
            state.rules.modeId,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<MemoryMatrixState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 14) return DecodeResult.Invalid("Expected 14 fields")
        return runCatching {
            val targets = parts[1].split(',').map(String::toInt).toSet()
            val puzzle = MemoryMatrixPuzzle(
                size = parts[0].toInt(),
                targets = targets,
                exposureMs = parts[2].toLong(),
                seed = parts[3].toLong(),
                difficultyId = parts[4],
            )
            val selected = if (parts[7].isEmpty()) emptySet() else parts[7].split(',').map(String::toInt).toSet()
            val phase = MatrixPhase.valueOf(parts[5])
            val eval = if (phase == MatrixPhase.FEEDBACK) MemoryMatrixOracle.evaluate(targets, selected) else null
            MemoryMatrixState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = parts[13],
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                phase = phase,
                remainingExposureMs = parts[6].toLong(),
                selectedCells = selected,
                evaluation = eval,
                outcome = Outcome.valueOf(parts[8]),
                attempts = parts[9].toInt(),
                correctAttempts = parts[10].toInt(),
                mistakes = parts[11].toInt(),
                activeMs = parts[12].toLong(),
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid MemoryMatrix payload") },
        )
    }

    public companion object {
        public val GAME_ID: GameId = GameId("memory_matrix")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<MemoryMatrixPuzzle, MemoryMatrixState, MemoryMatrixAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G04",
                    category = GameCategory.MEMORY,
                    supportedSizes = listOf(3, 4, 5, 6),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD", "EXPERT"),
                    codecVersion = CODEC_VERSION,
                ),
                engine = MemoryMatrixEngine(),
                resultExtractor = { s ->
                    CommonGameResult(
                        gameId = GAME_ID,
                        rulesetId = s.rules.modeId,
                        codecVersion = CODEC_VERSION,
                        difficultyId = s.puzzle.difficultyId,
                        activeMs = s.activeMs,
                        attempts = s.attempts,
                        correct = s.correctAttempts,
                        mistakes = s.mistakes,
                        hints = 0,
                        assisted = false,
                        outcome = s.outcome,
                    )
                },
            )
    }
}
