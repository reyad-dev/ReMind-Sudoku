package com.reyad.remind.engine.mindgames.arithmeticcages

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
import kotlin.math.abs

/** Exact reduced rational number for zero-precision-loss arithmetic cage checks. */
public data class Rational(
    public val num: Long,
    public val den: Long = 1L,
) {
    init {
        require(den != 0L) { "Division by zero in Rational" }
    }

    public fun normalized(): Rational {
        if (num == 0L) return ZERO
        val g = gcd(abs(num), abs(den))
        val sign = if (den < 0L) -1L else 1L
        return Rational((num / g) * sign, (den / g) * sign)
    }

    public fun equalsExact(other: Rational): Boolean {
        val a = normalized()
        val b = other.normalized()
        return a.num == b.num && a.den == b.den
    }

    public companion object {
        public val ZERO: Rational = Rational(0L, 1L)
        public fun of(value: Int): Rational = Rational(value.toLong(), 1L)

        public fun divOrNull(a: Int, b: Int): Rational? =
            if (b == 0) null else Rational(a.toLong(), b.toLong()).normalized()

        private fun gcd(a: Long, b: Long): Long {
            var x = a
            var y = b
            while (y != 0L) {
                val t = x % y
                x = y
                y = t
            }
            return if (x == 0L) 1L else x
        }
    }
}

public enum class CageOp { SINGLE, ADD, SUB, MUL, DIV }

public data class ArithmeticCage(
    val cells: List<Int>,
    val op: CageOp,
    val target: Int,
) {
    init {
        require(cells.isNotEmpty()) { "Cage must have at least one cell" }
        require(cells.toSet().size == cells.size) { "Duplicate cells in cage" }
        when (op) {
            CageOp.SINGLE -> require(cells.size == 1) { "SINGLE cage must have 1 cell" }
            CageOp.SUB, CageOp.DIV -> require(cells.size == 2) { "$op cage must have 2 cells" }
            CageOp.ADD, CageOp.MUL -> require(cells.size >= 2) { "$op cage must have >= 2 cells" }
        }
    }

    public fun isSatisfied(values: List<Int>): Boolean {
        require(values.size == cells.size)
        return when (op) {
            CageOp.SINGLE -> values[0] == target
            CageOp.ADD -> values.sum() == target
            CageOp.MUL -> values.fold(1L) { acc, v -> acc * v.toLong() } == target.toLong()
            CageOp.SUB -> abs(values[0] - values[1]) == target
            CageOp.DIV -> {
                val targetRat = Rational.of(target)
                val r1 = Rational.divOrNull(values[0], values[1])
                val r2 = Rational.divOrNull(values[1], values[0])
                (r1 != null && r1.equalsExact(targetRat)) || (r2 != null && r2.equalsExact(targetRat))
            }
        }
    }
}

public data class ArithmeticCagesPuzzle(
    val size: Int,
    val cages: List<ArithmeticCage>,
    val solution: List<Int>,
    val seed: Long,
    val difficultyId: String,
) {
    init {
        require(size in 3..6) { "size must be in 3..6" }
        val total = size * size
        require(solution.size == total) { "solution size mismatch" }
        val covered = cages.flatMap { it.cells }
        require(covered.size == total && covered.toSet() == (0 until total).toSet()) {
            "Cages must partition all $total cells"
        }
    }
}

public object ArithmeticCagesSolver {
    public fun countSolutions(size: Int, cages: List<ArithmeticCage>, limit: Int = 2): Pair<Int, List<Int>?> {
        val total = size * size
        val board = IntArray(total)
        val cellToCage = IntArray(total) { -1 }
        cages.forEachIndexed { idx, cage ->
            cage.cells.forEach { cellToCage[it] = idx }
        }
        var count = 0
        var firstSolution: List<Int>? = null

        fun rowHas(r: Int, v: Int): Boolean {
            val base = r * size
            for (c in 0 until size) if (board[base + c] == v) return true
            return false
        }

        fun colHas(c: Int, v: Int): Boolean {
            for (r in 0 until size) if (board[r * size + c] == v) return true
            return false
        }

        fun cageFeasible(cageIdx: Int): Boolean {
            val cage = cages[cageIdx]
            val vals = cage.cells.map { board[it] }
            if (vals.all { it != 0 }) return cage.isSatisfied(vals)
            // Partial pruning for ADD/MUL/SINGLE.
            return when (cage.op) {
                CageOp.SINGLE -> vals[0] == 0 || vals[0] == cage.target
                CageOp.ADD -> {
                    val assigned = vals.filter { it != 0 }
                    val empty = vals.size - assigned.size
                    val sum = assigned.sum()
                    sum + empty <= cage.target && sum + empty * size >= cage.target
                }
                CageOp.MUL -> {
                    val assigned = vals.filter { it != 0 }
                    val prod = assigned.fold(1L) { acc, v -> acc * v.toLong() }
                    prod > 0L && cage.target.toLong() % prod == 0L
                }
                CageOp.SUB, CageOp.DIV -> true
            }
        }

        fun backtrack(pos: Int) {
            if (count >= limit) return
            if (pos == total) {
                count++
                if (firstSolution == null) firstSolution = board.toList()
                return
            }
            val r = pos / size
            val c = pos % size
            val cageIdx = cellToCage[pos]
            for (v in 1..size) {
                if (rowHas(r, v) || colHas(c, v)) continue
                board[pos] = v
                if (cageFeasible(cageIdx)) {
                    backtrack(pos + 1)
                }
                board[pos] = 0
                if (count >= limit) return
            }
        }

        backtrack(0)
        return count to firstSolution
    }
}

public data class ArithmeticCagesState(
    val puzzle: ArithmeticCagesPuzzle,
    val rules: SessionRules,
    val values: List<Int>,
    val selectedCell: Int? = null,
    val history: List<List<Int>> = emptyList(),
    val outcome: Outcome = Outcome.ACTIVE,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val mistakes: Int = 0,
    val activeMs: Long = 0L,
)

public sealed interface ArithmeticCagesAction {
    public data class Select(val cell: Int?) : ArithmeticCagesAction
    public data class Place(val cell: Int, val value: Int) : ArithmeticCagesAction
    public data class Erase(val cell: Int) : ArithmeticCagesAction
    public data object Undo : ArithmeticCagesAction
    public data object Pause : ArithmeticCagesAction
    public data object Resume : ArithmeticCagesAction
}

public class ArithmeticCagesEngine :
    GameEngine<ArithmeticCagesPuzzle, ArithmeticCagesState, ArithmeticCagesAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<ArithmeticCagesPuzzle> {
        val size = request.size.coerceIn(3, 5)
        val rng = SeededRandom(request.seed)
        repeat(60) {
            val sol = randomLatinSquare(size, rng)
            val cages = partitionIntoCages(size, sol, rng)
            val (count, _) = ArithmeticCagesSolver.countSolutions(size, cages, limit = 2)
            if (count == 1) {
                return GenerationResult.Success(
                    ArithmeticCagesPuzzle(size, cages, sol, request.seed, request.difficultyId.uppercase()),
                )
            }
        }
        return GenerationResult.Unavailable("Could not generate unique Arithmetic Cages puzzle for size $size")
    }

    override fun initial(puzzle: ArithmeticCagesPuzzle, rules: SessionRules): ArithmeticCagesState =
        ArithmeticCagesState(
            puzzle = puzzle,
            rules = rules,
            values = List(puzzle.size * puzzle.size) { 0 },
        )

    override fun reduce(
        state: ArithmeticCagesState,
        action: ArithmeticCagesAction,
    ): ActionResult<ArithmeticCagesState> = when (action) {
        is ArithmeticCagesAction.Pause -> {
            if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
            else ActionResult.NoOp
        }
        is ArithmeticCagesAction.Resume -> {
            if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
            else ActionResult.NoOp
        }
        is ArithmeticCagesAction.Select -> {
            val max = state.puzzle.size * state.puzzle.size
            if (action.cell != null && action.cell !in 0 until max) {
                ActionResult.Rejected("Cell out of bounds")
            } else {
                ActionResult.Accepted(state.copy(selectedCell = action.cell))
            }
        }
        is ArithmeticCagesAction.Undo -> {
            if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
            if (state.history.isEmpty()) return ActionResult.NoOp
            ActionResult.Accepted(
                state.copy(values = state.history.last(), history = state.history.dropLast(1)),
            )
        }
        is ArithmeticCagesAction.Erase -> {
            if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
            if (action.cell !in state.values.indices) return ActionResult.Rejected("Cell out of bounds")
            if (state.values[action.cell] == 0) return ActionResult.NoOp
            val next = state.values.toMutableList().apply { this[action.cell] = 0 }
            ActionResult.Accepted(state.copy(values = next, history = state.history + listOf(state.values)))
        }
        is ArithmeticCagesAction.Place -> {
            if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
            if (action.cell !in state.values.indices) return ActionResult.Rejected("Cell out of bounds")
            if (action.value !in 1..state.puzzle.size) return ActionResult.Rejected("Value out of range")
            if (state.values[action.cell] == action.value) return ActionResult.NoOp
            val next = state.values.toMutableList().apply { this[action.cell] = action.value }
            val isCorrect = state.puzzle.solution[action.cell] == action.value
            val solved = isSolved(state.puzzle.size, state.puzzle.cages, next)
            ActionResult.Accepted(
                state.copy(
                    values = next,
                    history = state.history + listOf(state.values),
                    outcome = if (solved) Outcome.COMPLETED else Outcome.ACTIVE,
                    attempts = state.attempts + 1,
                    correctAttempts = state.correctAttempts + if (isCorrect) 1 else 0,
                    mistakes = state.mistakes + if (!isCorrect) 1 else 0,
                ),
            )
        }
    }

    override fun outcome(state: ArithmeticCagesState): Outcome = state.outcome

    override fun encode(state: ArithmeticCagesState): String {
        val p = state.puzzle
        val cagesEnc = p.cages.joinToString(";") { c ->
            "${c.op.name}:${c.target}:${c.cells.joinToString(",")}"
        }
        return listOf(
            p.size,
            cagesEnc,
            p.solution.joinToString(","),
            p.seed,
            p.difficultyId,
            state.values.joinToString(","),
            state.outcome.name,
            state.attempts,
            state.correctAttempts,
            state.mistakes,
            state.activeMs,
            state.rules.modeId,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<ArithmeticCagesState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 12) return DecodeResult.Invalid("Expected 12 fields")
        return runCatching {
            val size = parts[0].toInt()
            val cages = parts[1].split(';').map { entry ->
                val s = entry.split(':')
                ArithmeticCage(
                    op = CageOp.valueOf(s[0]),
                    target = s[1].toInt(),
                    cells = s[2].split(',').map { it.toInt() },
                )
            }
            val solution = parts[2].split(',').map { it.toInt() }
            val puzzle = ArithmeticCagesPuzzle(size, cages, solution, parts[3].toLong(), parts[4])
            ArithmeticCagesState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = parts[11],
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                values = parts[5].split(',').map { it.toInt() },
                outcome = Outcome.valueOf(parts[6]),
                attempts = parts[7].toInt(),
                correctAttempts = parts[8].toInt(),
                mistakes = parts[9].toInt(),
                activeMs = parts[10].toLong(),
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid ArithmeticCages payload") },
        )
    }

    private fun isSolved(size: Int, cages: List<ArithmeticCage>, values: List<Int>): Boolean {
        if (values.any { it == 0 }) return false
        for (r in 0 until size) {
            val row = (0 until size).map { c -> values[r * size + c] }
            if (row.toSet().size != size) return false
        }
        for (c in 0 until size) {
            val col = (0 until size).map { r -> values[r * size + c] }
            if (col.toSet().size != size) return false
        }
        return cages.all { cage -> cage.isSatisfied(cage.cells.map { values[it] }) }
    }

    private fun randomLatinSquare(size: Int, rng: SeededRandom): List<Int> {
        val base = Array(size) { r -> IntArray(size) { c -> ((r + c) % size) + 1 } }
        val rowOrder = (0 until size).shuffledWith(rng)
        val colOrder = (0 until size).shuffledWith(rng)
        val symOrder = (1..size).shuffledWith(rng)
        return List(size * size) { idx ->
            val r = rowOrder[idx / size]
            val c = colOrder[idx % size]
            symOrder[base[r][c] - 1]
        }
    }

    private fun partitionIntoCages(size: Int, sol: List<Int>, rng: SeededRandom): List<ArithmeticCage> {
        val total = size * size
        val visited = BooleanArray(total)
        val cages = mutableListOf<ArithmeticCage>()
        for (start in 0 until total) {
            if (visited[start]) continue
            val group = mutableListOf(start)
            visited[start] = true
            val desired = if (rng.nextInt(3) == 0) 1 else 2
            if (desired == 2) {
                val r = start / size
                val c = start % size
                val neighbors = buildList {
                    if (c + 1 < size) add(start + 1)
                    if (r + 1 < size) add(start + size)
                    if (c - 1 >= 0) add(start - 1)
                    if (r - 1 >= 0) add(start - size)
                }.filter { !visited[it] }
                if (neighbors.isNotEmpty()) {
                    val pick = neighbors[rng.nextInt(neighbors.size)]
                    visited[pick] = true
                    group.add(pick)
                }
            }
            val vals = group.map { sol[it] }
            if (group.size == 1) {
                cages.add(ArithmeticCage(group, CageOp.SINGLE, vals[0]))
            } else {
                val a = vals[0]
                val b = vals[1]
                val maxV = maxOf(a, b)
                val minV = minOf(a, b)
                val exactDiv = minV > 0 && maxV % minV == 0
                val op = when {
                    exactDiv && rng.nextInt(4) == 0 -> CageOp.DIV
                    rng.nextInt(3) == 0 -> CageOp.SUB
                    rng.nextInt(2) == 0 -> CageOp.ADD
                    else -> CageOp.MUL
                }
                val target = when (op) {
                    CageOp.ADD -> a + b
                    CageOp.SUB -> maxV - minV
                    CageOp.MUL -> a * b
                    CageOp.DIV -> maxV / minV
                    CageOp.SINGLE -> a
                }
                cages.add(ArithmeticCage(group, op, target))
            }
        }
        return cages
    }

    private fun IntRange.shuffledWith(rng: SeededRandom): List<Int> {
        val list = this.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }

    public companion object {
        public val GAME_ID: GameId = GameId("arithmetic_cages")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<ArithmeticCagesPuzzle, ArithmeticCagesState, ArithmeticCagesAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G02",
                    category = GameCategory.CALCULATION,
                    supportedSizes = listOf(3, 4, 5, 6),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD"),
                    codecVersion = CODEC_VERSION,
                ),
                engine = ArithmeticCagesEngine(),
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
