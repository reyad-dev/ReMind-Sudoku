package com.reyad.remind.engine.mindgames.nonogram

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

public enum class NonogramCell { UNKNOWN, FILLED, MARKED_EMPTY }

public data class NonogramPuzzle(
    val rows: Int,
    val cols: Int,
    val rowClues: List<List<Int>>,
    val colClues: List<List<Int>>,
    val solution: List<Boolean>,
    val seed: Long,
    val difficultyId: String,
) {
    init {
        require(rows in 3..15 && cols in 3..15) { "Nonogram size out of range" }
        require(solution.size == rows * cols) { "solution size mismatch" }
        require(rowClues.size == rows) { "rowClues size mismatch" }
        require(colClues.size == cols) { "colClues size mismatch" }
    }
}

public object NonogramOracle {
    public fun computeRunClues(line: List<Boolean>): List<Int> {
        val clues = mutableListOf<Int>()
        var run = 0
        for (filled in line) {
            if (filled) {
                run++
            } else if (run > 0) {
                clues.add(run)
                run = 0
            }
        }
        if (run > 0) clues.add(run)
        return if (clues.isEmpty()) listOf(0) else clues
    }

    public fun cluesMatch(line: List<Boolean>, expected: List<Int>): Boolean =
        computeRunClues(line) == expected

    public fun isSolved(puzzle: NonogramPuzzle, cells: List<NonogramCell>): Boolean {
        val bools = cells.map { it == NonogramCell.FILLED }
        for (r in 0 until puzzle.rows) {
            val row = bools.subList(r * puzzle.cols, (r + 1) * puzzle.cols)
            if (!cluesMatch(row, puzzle.rowClues[r])) return false
        }
        for (c in 0 until puzzle.cols) {
            val col = (0 until puzzle.rows).map { r -> bools[r * puzzle.cols + c] }
            if (!cluesMatch(col, puzzle.colClues[c])) return false
        }
        return true
    }

    /** Exact line-generating backtracking solver counting solutions up to [limit]. */
    public fun countSolutions(
        rows: Int,
        cols: Int,
        rowClues: List<List<Int>>,
        colClues: List<List<Int>>,
        limit: Int = 2,
    ): Int {
        val grid = IntArray(rows * cols) // -1 empty, 0 unknown, 1 filled
        val rowOptions = rowClues.map { generateLinePatterns(cols, it) }
        var found = 0

        fun colPartialOk(col: Int, upToRowExclusive: Int): Boolean {
            val clues = colClues[col]
            val targetRuns = if (clues == listOf(0)) emptyList() else clues
            val runs = mutableListOf<Int>()
            var cur = 0
            for (r in 0 until upToRowExclusive) {
                if (grid[r * cols + col] == 1) {
                    cur++
                } else if (cur > 0) {
                    runs.add(cur)
                    cur = 0
                }
            }
            if (targetRuns.isEmpty()) return cur == 0 && runs.isEmpty()
            val completedCount = runs.size
            if (completedCount > targetRuns.size) return false
            for (i in 0 until completedCount) {
                if (runs[i] != targetRuns[i]) return false
            }
            if (cur > 0) {
                if (completedCount >= targetRuns.size) return false
                if (cur > targetRuns[completedCount]) return false
            }
            val remainingRows = rows - upToRowExclusive
            val minNeeded = if (cur > 0) {
                (targetRuns[completedCount] - cur) +
                    targetRuns.drop(completedCount + 1).let { rem ->
                        if (rem.isEmpty()) 0 else 1 + rem.sum() + (rem.size - 1)
                    }
            } else {
                targetRuns.drop(completedCount).let { rem ->
                    if (rem.isEmpty()) 0 else rem.sum() + (rem.size - 1)
                }
            }
            return remainingRows >= minNeeded
        }

        fun backtrack(r: Int) {
            if (found >= limit) return
            if (r == rows) {
                found++
                return
            }
            for (pattern in rowOptions[r]) {
                var ok = true
                for (c in 0 until cols) {
                    grid[r * cols + c] = if (pattern[c]) 1 else -1
                    if (!colPartialOk(c, r + 1)) {
                        ok = false
                        break
                    }
                }
                if (ok) backtrack(r + 1)
                if (found >= limit) return
            }
        }

        backtrack(0)
        return found
    }

    private fun generateLinePatterns(length: Int, clues: List<Int>): List<BooleanArray> {
        val runs = if (clues == listOf(0)) emptyList() else clues
        if (runs.isEmpty()) return listOf(BooleanArray(length))
        val results = mutableListOf<BooleanArray>()
        val buf = BooleanArray(length)

        fun place(runIdx: Int, startPos: Int) {
            if (runIdx == runs.size) {
                results.add(buf.copyOf())
                return
            }
            val runLen = runs[runIdx]
            val remainingMin = runs.drop(runIdx + 1).let { rem ->
                if (rem.isEmpty()) 0 else 1 + rem.sum() + (rem.size - 1)
            }
            val maxStart = length - runLen - remainingMin
            for (pos in startPos..maxStart) {
                for (i in pos until pos + runLen) buf[i] = true
                place(runIdx + 1, pos + runLen + 1)
                for (i in pos until pos + runLen) buf[i] = false
            }
        }

        place(0, 0)
        return results
    }
}

public data class NonogramState(
    val puzzle: NonogramPuzzle,
    val rules: SessionRules,
    val cells: List<NonogramCell>,
    val history: List<List<NonogramCell>> = emptyList(),
    val outcome: Outcome = Outcome.ACTIVE,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val mistakes: Int = 0,
    val activeMs: Long = 0L,
)

public sealed interface NonogramAction {
    public data class SetCell(val cell: Int, val value: NonogramCell) : NonogramAction
    public data object Undo : NonogramAction
    public data object Pause : NonogramAction
    public data object Resume : NonogramAction
}

public class NonogramEngine : GameEngine<NonogramPuzzle, NonogramState, NonogramAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<NonogramPuzzle> {
        val size = request.size.coerceIn(5, 7)
        val rng = SeededRandom(request.seed)
        repeat(80) {
            val sol = List(size * size) { rng.nextInt(100) < 60 }
            val rowClues = (0 until size).map { r ->
                NonogramOracle.computeRunClues(sol.subList(r * size, (r + 1) * size))
            }
            val colClues = (0 until size).map { c ->
                NonogramOracle.computeRunClues((0 until size).map { r -> sol[r * size + c] })
            }
            if (NonogramOracle.countSolutions(size, size, rowClues, colClues, limit = 2) == 1) {
                return GenerationResult.Success(
                    NonogramPuzzle(size, size, rowClues, colClues, sol, request.seed, request.difficultyId.uppercase()),
                )
            }
        }
        return GenerationResult.Unavailable("Could not generate unique Nonogram for size $size")
    }

    override fun initial(puzzle: NonogramPuzzle, rules: SessionRules): NonogramState =
        NonogramState(
            puzzle = puzzle,
            rules = rules,
            cells = List(puzzle.rows * puzzle.cols) { NonogramCell.UNKNOWN },
        )

    override fun reduce(state: NonogramState, action: NonogramAction): ActionResult<NonogramState> =
        when (action) {
            is NonogramAction.Pause -> {
                if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
                else ActionResult.NoOp
            }
            is NonogramAction.Resume -> {
                if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
                else ActionResult.NoOp
            }
            is NonogramAction.Undo -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (state.history.isEmpty()) return ActionResult.NoOp
                ActionResult.Accepted(state.copy(cells = state.history.last(), history = state.history.dropLast(1)))
            }
            is NonogramAction.SetCell -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (action.cell !in state.cells.indices) return ActionResult.Rejected("Cell out of bounds")
                if (state.cells[action.cell] == action.value) return ActionResult.NoOp
                val next = state.cells.toMutableList().apply { this[action.cell] = action.value }
                val isFillAction = action.value == NonogramCell.FILLED
                val isCorrectFill = isFillAction && state.puzzle.solution[action.cell]
                val isWrongFill = isFillAction && !state.puzzle.solution[action.cell]
                val solved = NonogramOracle.isSolved(state.puzzle, next)
                ActionResult.Accepted(
                    state.copy(
                        cells = next,
                        history = state.history + listOf(state.cells),
                        outcome = if (solved) Outcome.COMPLETED else Outcome.ACTIVE,
                        attempts = state.attempts + if (isFillAction) 1 else 0,
                        correctAttempts = state.correctAttempts + if (isCorrectFill) 1 else 0,
                        mistakes = state.mistakes + if (isWrongFill) 1 else 0,
                    ),
                )
            }
        }

    override fun outcome(state: NonogramState): Outcome = state.outcome

    override fun encode(state: NonogramState): String {
        val p = state.puzzle
        val rc = p.rowClues.joinToString(";") { it.joinToString(",") }
        val cc = p.colClues.joinToString(";") { it.joinToString(",") }
        val sol = p.solution.joinToString("") { if (it) "1" else "0" }
        val cells = state.cells.joinToString("") { it.ordinal.toString() }
        return listOf(
            p.rows, p.cols, rc, cc, sol, p.seed, p.difficultyId,
            cells, state.outcome.name, state.attempts, state.correctAttempts, state.mistakes, state.activeMs, state.rules.modeId,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<NonogramState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 14) return DecodeResult.Invalid("Expected 14 fields")
        return runCatching {
            val rows = parts[0].toInt()
            val cols = parts[1].toInt()
            val rc = parts[2].split(';').map { it.split(',').map(String::toInt) }
            val cc = parts[3].split(';').map { it.split(',').map(String::toInt) }
            val sol = parts[4].map { it == '1' }
            val puzzle = NonogramPuzzle(rows, cols, rc, cc, sol, parts[5].toLong(), parts[6])
            val cells = parts[7].map { NonogramCell.entries[it.digitToInt()] }
            NonogramState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = parts[13],
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                cells = cells,
                outcome = Outcome.valueOf(parts[8]),
                attempts = parts[9].toInt(),
                correctAttempts = parts[10].toInt(),
                mistakes = parts[11].toInt(),
                activeMs = parts[12].toLong(),
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid Nonogram payload") },
        )
    }

    public companion object {
        public val GAME_ID: GameId = GameId("nonogram")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<NonogramPuzzle, NonogramState, NonogramAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G03",
                    category = GameCategory.SPATIAL,
                    supportedSizes = listOf(5, 6, 7),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD"),
                    codecVersion = CODEC_VERSION,
                ),
                engine = NonogramEngine(),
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
