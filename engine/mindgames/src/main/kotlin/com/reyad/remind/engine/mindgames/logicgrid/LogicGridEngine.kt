package com.reyad.remind.engine.mindgames.logicgrid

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

public enum class GridMark { UNKNOWN, YES, NO }

/**
 * Sound logical clue over 1:1 matching between primary entity (index 0..n-1)
 * and attribute value (catIdx 1..k-1, valIdx 0..n-1).
 */
public sealed interface LogicClue {
    public val templateKey: String
    public fun isSatisfied(assignment: List<IntArray>): Boolean
    public fun format(labels: LogicGridLabels, isArabic: Boolean): String

    public data class DirectPositive(val item: Int, val value: Int) : LogicClue {
        override val templateKey: String = "lg_direct_pos"
        override fun isSatisfied(assignment: List<IntArray>): Boolean = assignment[0][item] == value
        override fun format(labels: LogicGridLabels, isArabic: Boolean): String =
            if (isArabic) "لون ${labels.item(item, true)} هو ${labels.value(value, true)}."
            else "${labels.item(item)} is paired with ${labels.value(value)}."
    }

    public data class DirectNegative(val item: Int, val value: Int) : LogicClue {
        override val templateKey: String = "lg_direct_neg"
        override fun isSatisfied(assignment: List<IntArray>): Boolean = assignment[0][item] != value
        override fun format(labels: LogicGridLabels, isArabic: Boolean): String =
            if (isArabic) "لون ${labels.item(item, true)} ليس ${labels.value(value, true)}."
            else "${labels.item(item)} is not paired with ${labels.value(value)}."
    }

    public data class DifferentValues(val itemA: Int, val itemB: Int) : LogicClue {
        override val templateKey: String = "lg_diff"
        override fun isSatisfied(assignment: List<IntArray>): Boolean = assignment[0][itemA] != assignment[0][itemB]
        override fun format(labels: LogicGridLabels, isArabic: Boolean): String =
            if (isArabic) "لون ${labels.item(itemA, true)} يختلف عن لون ${labels.item(itemB, true)}."
            else "${labels.item(itemA)} and ${labels.item(itemB)} have different values."
    }
}

public data class LogicGridLabels(
    val itemsEn: List<String>,
    val itemsAr: List<String>,
    val valuesEn: List<String>,
    val valuesAr: List<String>,
    val isArabicDefault: Boolean = false,
) {
    public fun item(idx: Int, ar: Boolean = isArabicDefault): String =
        if (ar) itemsAr[idx] else itemsEn[idx]

    public fun value(idx: Int, ar: Boolean = isArabicDefault): String =
        if (ar) valuesAr[idx] else valuesEn[idx]

    public companion object {
        public fun defaultLabels(size: Int): LogicGridLabels = LogicGridLabels(
            itemsEn = listOf("Noor", "Tariq", "Laila", "Omar", "Salma").take(size),
            itemsAr = listOf("نور", "طارق", "ليلى", "عمر", "سلمى").take(size),
            valuesEn = listOf("Blue", "Green", "Amber", "Plum", "Teal").take(size),
            valuesAr = listOf("أزرق", "أخضر", "كهرماني", "بنفسجي", "فيروزي").take(size),
        )
    }
}

public data class LogicGridPuzzle(
    val size: Int,
    val clues: List<LogicClue>,
    val solution: List<Int>,
    val labels: LogicGridLabels,
    val seed: Long,
    val difficultyId: String,
) {
    init {
        require(size in 3..5) { "size must be in 3..5" }
        require(solution.size == size && solution.toSet() == (0 until size).toSet()) {
            "solution must be a permutation of 0..${size - 1}"
        }
        val wrapped = listOf(solution.toIntArray())
        require(clues.all { it.isSatisfied(wrapped) }) { "All clues must be satisfied by the solution" }
    }
}

public object LogicGridSolver {
    public fun countSolutions(size: Int, clues: List<LogicClue>, limit: Int = 2): Int {
        val used = BooleanArray(size)
        val perm = IntArray(size)
        var found = 0

        fun backtrack(pos: Int) {
            if (found >= limit) return
            if (pos == size) {
                val assignment = listOf(perm)
                if (clues.all { it.isSatisfied(assignment) }) {
                    found++
                }
                return
            }
            for (v in 0 until size) {
                if (used[v]) continue
                used[v] = true
                perm[pos] = v
                backtrack(pos + 1)
                used[v] = false
                if (found >= limit) return
            }
        }

        backtrack(0)
        return found
    }
}

public data class LogicGridState(
    val puzzle: LogicGridPuzzle,
    val rules: SessionRules,
    /** Row = item, col = value (size * size). */
    val grid: List<GridMark>,
    val history: List<List<GridMark>> = emptyList(),
    val outcome: Outcome = Outcome.ACTIVE,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val mistakes: Int = 0,
    val activeMs: Long = 0L,
)

public sealed interface LogicGridAction {
    public data class SetMark(val item: Int, val value: Int, val mark: GridMark) : LogicGridAction
    public data object Undo : LogicGridAction
    public data object Pause : LogicGridAction
    public data object Resume : LogicGridAction
}

public class LogicGridEngine : GameEngine<LogicGridPuzzle, LogicGridState, LogicGridAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<LogicGridPuzzle> {
        val size = request.size.coerceIn(3, 5)
        val rng = SeededRandom(request.seed)
        val sol = (0 until size).toMutableList()
        for (i in sol.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = sol[i]
            sol[i] = sol[j]
            sol[j] = tmp
        }
        val candidates = buildList {
            for (i in 0 until size) {
                add(LogicClue.DirectPositive(i, sol[i]))
                for (v in 0 until size) {
                    if (v != sol[i]) add(LogicClue.DirectNegative(i, v))
                }
            }
        }.toMutableList()
        for (i in candidates.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = candidates[i]
            candidates[i] = candidates[j]
            candidates[j] = tmp
        }
        // Build a minimal sufficient unique clue set (soundness guaranteed by construction).
        val chosen = mutableListOf<LogicClue>()
        for (clue in candidates) {
            chosen.add(clue)
            if (LogicGridSolver.countSolutions(size, chosen, limit = 2) == 1) break
        }
        if (LogicGridSolver.countSolutions(size, chosen, limit = 2) != 1) {
            return GenerationResult.Unavailable("Could not derive unique Logic Grid clue set")
        }
        // Prune redundant clues while preserving uniqueness.
        val pruned = chosen.toMutableList()
        var idx = pruned.lastIndex
        while (idx >= 0) {
            val removed = pruned.removeAt(idx)
            if (LogicGridSolver.countSolutions(size, pruned, limit = 2) != 1) {
                pruned.add(idx, removed)
            }
            idx--
        }
        return GenerationResult.Success(
            LogicGridPuzzle(
                size = size,
                clues = pruned,
                solution = sol,
                labels = LogicGridLabels.defaultLabels(size),
                seed = request.seed,
                difficultyId = request.difficultyId.uppercase(),
            ),
        )
    }

    override fun initial(puzzle: LogicGridPuzzle, rules: SessionRules): LogicGridState =
        LogicGridState(
            puzzle = puzzle,
            rules = rules,
            grid = List(puzzle.size * puzzle.size) { GridMark.UNKNOWN },
        )

    override fun reduce(state: LogicGridState, action: LogicGridAction): ActionResult<LogicGridState> =
        when (action) {
            is LogicGridAction.Pause -> {
                if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
                else ActionResult.NoOp
            }
            is LogicGridAction.Resume -> {
                if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
                else ActionResult.NoOp
            }
            is LogicGridAction.Undo -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (state.history.isEmpty()) return ActionResult.NoOp
                ActionResult.Accepted(state.copy(grid = state.history.last(), history = state.history.dropLast(1)))
            }
            is LogicGridAction.SetMark -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                val n = state.puzzle.size
                if (action.item !in 0 until n || action.value !in 0 until n) {
                    return ActionResult.Rejected("Grid index out of bounds")
                }
                val idx = action.item * n + action.value
                if (state.grid[idx] == action.mark) return ActionResult.NoOp
                val next = state.grid.toMutableList().apply { this[idx] = action.mark }
                val isYes = action.mark == GridMark.YES
                val isCorrectYes = isYes && state.puzzle.solution[action.item] == action.value
                val isWrongYes = isYes && state.puzzle.solution[action.item] != action.value
                val solved = isSolved(state.puzzle, next)
                ActionResult.Accepted(
                    state.copy(
                        grid = next,
                        history = state.history + listOf(state.grid),
                        outcome = if (solved) Outcome.COMPLETED else Outcome.ACTIVE,
                        attempts = state.attempts + if (isYes) 1 else 0,
                        correctAttempts = state.correctAttempts + if (isCorrectYes) 1 else 0,
                        mistakes = state.mistakes + if (isWrongYes) 1 else 0,
                    ),
                )
            }
        }

    override fun outcome(state: LogicGridState): Outcome = state.outcome

    private fun isSolved(puzzle: LogicGridPuzzle, grid: List<GridMark>): Boolean {
        val n = puzzle.size
        for (i in 0 until n) {
            val yesCols = (0 until n).filter { v -> grid[i * n + v] == GridMark.YES }
            if (yesCols.size != 1 || yesCols[0] != puzzle.solution[i]) return false
        }
        return true
    }

    override fun encode(state: LogicGridState): String {
        val p = state.puzzle
        val cluesEnc = p.clues.joinToString(";") { c ->
            when (c) {
                is LogicClue.DirectPositive -> "P:${c.item}:${c.value}"
                is LogicClue.DirectNegative -> "N:${c.item}:${c.value}"
                is LogicClue.DifferentValues -> "D:${c.itemA}:${c.itemB}"
            }
        }
        return listOf(
            p.size,
            cluesEnc,
            p.solution.joinToString(","),
            p.seed,
            p.difficultyId,
            state.grid.joinToString("") { it.ordinal.toString() },
            state.outcome.name,
            state.attempts,
            state.correctAttempts,
            state.mistakes,
            state.activeMs,
            state.rules.modeId,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<LogicGridState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 12) return DecodeResult.Invalid("Expected 12 fields")
        return runCatching {
            val size = parts[0].toInt()
            val clues = parts[1].split(';').map { entry ->
                val s = entry.split(':')
                when (s[0]) {
                    "P" -> LogicClue.DirectPositive(s[1].toInt(), s[2].toInt())
                    "N" -> LogicClue.DirectNegative(s[1].toInt(), s[2].toInt())
                    "D" -> LogicClue.DifferentValues(s[1].toInt(), s[2].toInt())
                    else -> error("Unknown clue code ${s[0]}")
                }
            }
            val sol = parts[2].split(',').map(String::toInt)
            val puzzle = LogicGridPuzzle(
                size = size,
                clues = clues,
                solution = sol,
                labels = LogicGridLabels.defaultLabels(size),
                seed = parts[3].toLong(),
                difficultyId = parts[4],
            )
            LogicGridState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = parts[11],
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                grid = parts[5].map { GridMark.entries[it.digitToInt()] },
                outcome = Outcome.valueOf(parts[6]),
                attempts = parts[7].toInt(),
                correctAttempts = parts[8].toInt(),
                mistakes = parts[9].toInt(),
                activeMs = parts[10].toLong(),
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid LogicGrid payload") },
        )
    }

    public companion object {
        public val GAME_ID: GameId = GameId("logic_grid")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<LogicGridPuzzle, LogicGridState, LogicGridAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G06",
                    category = GameCategory.LOGIC,
                    supportedSizes = listOf(3, 4, 5),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD"),
                    codecVersion = CODEC_VERSION,
                ),
                engine = LogicGridEngine(),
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
