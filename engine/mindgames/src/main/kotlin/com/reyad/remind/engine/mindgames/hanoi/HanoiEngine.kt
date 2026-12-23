package com.reyad.remind.engine.mindgames.hanoi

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
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.core.model.GameId

public object HanoiOracle {
    /** Minimum moves for 3-rod Tower of Hanoi: 2^n - 1. */
    public fun minimumMoves(diskCount: Int): Long {
        require(diskCount in 1..20) { "diskCount out of range: $diskCount" }
        return (1L shl diskCount) - 1L
    }

    public fun isLegalMove(rods: List<List<Int>>, from: Int, to: Int): Boolean {
        if (from !in 0..2 || to !in 0..2 || from == to) return false
        val src = rods[from]
        if (src.isEmpty()) return false
        val disk = src.last()
        val dst = rods[to]
        return dst.isEmpty() || disk < dst.last()
    }
}

public data class HanoiPuzzle(
    val diskCount: Int,
    val difficultyId: String,
    val seed: Long,
) {
    init {
        require(diskCount in 3..8) { "diskCount must be in 3..8" }
    }

    public val optimalMoves: Long get() = HanoiOracle.minimumMoves(diskCount)
}

public data class HanoiState(
    val puzzle: HanoiPuzzle,
    val rules: SessionRules,
    /** 3 rods; index 0 is bottom, last() is top; smaller int = smaller disk. */
    val rods: List<List<Int>>,
    val moveHistory: List<Pair<Int, Int>> = emptyList(),
    val moveCount: Int = 0,
    val illegalAttempts: Int = 0,
    val outcome: Outcome = Outcome.ACTIVE,
    val activeMs: Long = 0L,
) {
    public val isOptimal: Boolean
        get() = outcome == Outcome.COMPLETED && moveCount.toLong() == puzzle.optimalMoves
}

public sealed interface HanoiAction {
    public data class Move(val fromRod: Int, val toRod: Int) : HanoiAction
    public data object Undo : HanoiAction
    public data object Pause : HanoiAction
    public data object Resume : HanoiAction
}

public class HanoiEngine : GameEngine<HanoiPuzzle, HanoiState, HanoiAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<HanoiPuzzle> {
        val disks = when {
            request.size in 3..8 -> request.size
            request.difficultyId.equals("EASY", ignoreCase = true) -> 3
            request.difficultyId.equals("MEDIUM", ignoreCase = true) -> 4
            request.difficultyId.equals("HARD", ignoreCase = true) -> 5
            request.difficultyId.equals("EXPERT", ignoreCase = true) -> 6
            else -> return GenerationResult.Unavailable("Unsupported Hanoi difficulty: ${request.difficultyId}")
        }
        return GenerationResult.Success(HanoiPuzzle(disks, request.difficultyId.uppercase(), request.seed))
    }

    override fun initial(puzzle: HanoiPuzzle, rules: SessionRules): HanoiState = HanoiState(
        puzzle = puzzle,
        rules = rules,
        rods = listOf(
            (puzzle.diskCount downTo 1).toList(),
            emptyList(),
            emptyList(),
        ),
    )

    override fun reduce(state: HanoiState, action: HanoiAction): ActionResult<HanoiState> =
        when (action) {
            is HanoiAction.Pause -> {
                if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
                else ActionResult.NoOp
            }
            is HanoiAction.Resume -> {
                if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
                else ActionResult.NoOp
            }
            is HanoiAction.Undo -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                val last = state.moveHistory.lastOrNull() ?: return ActionResult.NoOp
                val nextRods = state.rods.map { it.toMutableList() }
                val disk = nextRods[last.second].removeLast()
                nextRods[last.first].add(disk)
                ActionResult.Accepted(
                    state.copy(
                        rods = nextRods,
                        moveHistory = state.moveHistory.dropLast(1),
                    ),
                )
            }
            is HanoiAction.Move -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (!HanoiOracle.isLegalMove(state.rods, action.fromRod, action.toRod)) {
                    return ActionResult.Rejected("Illegal move from rod ${action.fromRod} to ${action.toRod}")
                }
                val nextRods = state.rods.map { it.toMutableList() }
                val disk = nextRods[action.fromRod].removeLast()
                nextRods[action.toRod].add(disk)
                val solved = nextRods[2].size == state.puzzle.diskCount
                ActionResult.Accepted(
                    state.copy(
                        rods = nextRods,
                        moveHistory = state.moveHistory + (action.fromRod to action.toRod),
                        moveCount = state.moveCount + 1,
                        outcome = if (solved) Outcome.COMPLETED else Outcome.ACTIVE,
                    ),
                )
            }
        }

    override fun outcome(state: HanoiState): Outcome = state.outcome

    override fun encode(state: HanoiState): String {
        val rodsEnc = state.rods.joinToString(";") { it.joinToString(",") }
        val histEnc = state.moveHistory.joinToString(";") { "${it.first}-${it.second}" }
        return listOf(
            state.puzzle.diskCount,
            state.puzzle.difficultyId,
            state.puzzle.seed,
            rodsEnc,
            histEnc,
            state.moveCount,
            state.illegalAttempts,
            state.outcome.name,
            state.activeMs,
            state.rules.modeId,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<HanoiState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 10) return DecodeResult.Invalid("Expected 10 fields")
        return runCatching {
            val puzzle = HanoiPuzzle(parts[0].toInt(), parts[1], parts[2].toLong())
            val rods = parts[3].split(';').map { r -> if (r.isEmpty()) emptyList() else r.split(',').map(String::toInt) }
            require(rods.size == 3)
            val hist = if (parts[4].isEmpty()) {
                emptyList()
            } else {
                parts[4].split(';').map {
                    val p = it.split('-')
                    p[0].toInt() to p[1].toInt()
                }
            }
            HanoiState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = parts[9],
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                rods = rods,
                moveHistory = hist,
                moveCount = parts[5].toInt(),
                illegalAttempts = parts[6].toInt(),
                outcome = Outcome.valueOf(parts[7]),
                activeMs = parts[8].toLong(),
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid Hanoi payload") },
        )
    }

    public companion object {
        public val GAME_ID: GameId = GameId("tower_of_hanoi")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<HanoiPuzzle, HanoiState, HanoiAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G05",
                    category = GameCategory.PLANNING,
                    supportedSizes = listOf(3, 4, 5, 6, 7, 8),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD", "EXPERT"),
                    codecVersion = CODEC_VERSION,
                ),
                engine = HanoiEngine(),
                resultExtractor = { s ->
                    CommonGameResult(
                        gameId = GAME_ID,
                        rulesetId = s.rules.modeId,
                        codecVersion = CODEC_VERSION,
                        difficultyId = s.puzzle.difficultyId,
                        activeMs = s.activeMs,
                        attempts = s.moveCount,
                        correct = if (s.outcome == Outcome.COMPLETED) s.moveCount else 0,
                        mistakes = s.illegalAttempts,
                        hints = 0,
                        assisted = false,
                        outcome = s.outcome,
                    )
                },
            )
    }
}
