package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId

// ── G07 Kakuro ───────────────────────────────────────────────────────────────

public data class KakuroRun(
    val cells: List<Int>,
    val targetSum: Int,
) {
    init {
        require(cells.size >= 2) { "Kakuro run must have at least 2 cells" }
        require(cells.toSet().size == cells.size) { "Duplicate cell in Kakuro run" }
        require(targetSum > 0) { "targetSum must be positive" }
    }

    public fun isSatisfied(values: IntArray): Boolean {
        val vals = cells.map { values[it] }
        if (vals.any { it !in 1..9 }) return false
        return vals.toSet().size == vals.size && vals.sum() == targetSum
    }
}

public data class KakuroPuzzle(
    val rows: Int,
    val cols: Int,
    val playableCells: Set<Int>,
    val runs: List<KakuroRun>,
    val solution: Map<Int, Int>,
) {
    init {
        require(rows in 3..12 && cols in 3..12) { "Kakuro size out of range" }
        require(solution.keys == playableCells) { "Solution must match playable cells" }
    }
}

public object KakuroSolver {
    public val GAME_ID: GameId = GameId("kakuro")
    public const val CODEC_VERSION: Int = 1

    public fun countSolutions(puzzle: KakuroPuzzle, limit: Int = 2): Int {
        val order = puzzle.playableCells.sorted()
        val board = IntArray(puzzle.rows * puzzle.cols)
        val cellToRuns = order.associateWith { c -> puzzle.runs.filter { c in it.cells } }
        var found = 0

        fun partialOk(cell: Int): Boolean {
            for (run in cellToRuns[cell].orEmpty()) {
                val seen = HashSet<Int>()
                var sum = 0
                var empty = 0
                for (c in run.cells) {
                    val v = board[c]
                    if (v == 0) {
                        empty++
                    } else {
                        if (!seen.add(v)) return false
                        sum += v
                    }
                }
                if (empty == 0) {
                    if (sum != run.targetSum) return false
                } else {
                    if (sum + empty > run.targetSum || sum + empty * 9 < run.targetSum) return false
                }
            }
            return true
        }

        fun backtrack(idx: Int) {
            if (found >= limit) return
            if (idx == order.size) {
                found++
                return
            }
            val cell = order[idx]
            for (v in 1..9) {
                board[cell] = v
                if (partialOk(cell)) backtrack(idx + 1)
                board[cell] = 0
                if (found >= limit) return
            }
        }

        backtrack(0)
        return found
    }

    public fun encodeSolution(puzzle: KakuroPuzzle): String =
        "$CODEC_VERSION|${puzzle.rows}x${puzzle.cols}|" +
            puzzle.solution.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}

// ── G08 Binary Puzzle ────────────────────────────────────────────────────────

public data class BinaryPuzzle(
    val size: Int,
    val givens: List<Int>, // -1 empty, 0 zero, 1 one
    val solution: List<Int>,
) {
    init {
        require(size in 4..12 && size % 2 == 0) { "Binary puzzle size must be even 4..12" }
        require(givens.size == size * size && solution.size == size * size) { "Grid size mismatch" }
    }
}

public object BinaryPuzzleSolver {
    public val GAME_ID: GameId = GameId("binary_puzzle")
    public const val CODEC_VERSION: Int = 1

    public fun isValidComplete(size: Int, board: IntArray): Boolean {
        val half = size / 2
        val rowStrings = HashSet<String>()
        val colStrings = HashSet<String>()
        for (r in 0 until size) {
            var zeros = 0
            var ones = 0
            val sb = StringBuilder(size)
            for (c in 0 until size) {
                val v = board[r * size + c]
                if (v == 0) zeros++ else if (v == 1) ones++ else return false
                sb.append(v)
                if (c >= 2 && v == board[r * size + c - 1] && v == board[r * size + c - 2]) return false
            }
            if (zeros != half || ones != half) return false
            if (!rowStrings.add(sb.toString())) return false
        }
        for (c in 0 until size) {
            var zeros = 0
            var ones = 0
            val sb = StringBuilder(size)
            for (r in 0 until size) {
                val v = board[r * size + c]
                if (v == 0) zeros++ else ones++
                sb.append(v)
                if (r >= 2 && v == board[(r - 1) * size + c] && v == board[(r - 2) * size + c]) return false
            }
            if (zeros != half || ones != half) return false
            if (!colStrings.add(sb.toString())) return false
        }
        return true
    }

    public fun countSolutions(size: Int, givens: List<Int>, limit: Int = 2): Int {
        val board = givens.toIntArray()
        val half = size / 2
        var found = 0

        fun partialOk(r: Int, c: Int): Boolean {
            val v = board[r * size + c]
            // No three adjacent horizontally.
            if (c >= 2 && board[r * size + c - 1] == v && board[r * size + c - 2] == v) return false
            if (c >= 1 && c + 1 < size && board[r * size + c - 1] == v && board[r * size + c + 1] == v) return false
            if (c + 2 < size && board[r * size + c + 1] == v && board[r * size + c + 2] == v) return false
            // No three adjacent vertically.
            if (r >= 2 && board[(r - 1) * size + c] == v && board[(r - 2) * size + c] == v) return false
            if (r >= 1 && r + 1 < size && board[(r - 1) * size + c] == v && board[(r + 1) * size + c] == v) return false
            if (r + 2 < size && board[(r + 1) * size + c] == v && board[(r + 2) * size + c] == v) return false
            // Count check.
            var rCount = 0
            for (cc in 0 until size) if (board[r * size + cc] == v) rCount++
            if (rCount > half) return false
            var cCount = 0
            for (rr in 0 until size) if (board[rr * size + c] == v) cCount++
            if (cCount > half) return false
            return true
        }

        fun backtrack(pos: Int) {
            if (found >= limit) return
            if (pos == size * size) {
                if (isValidComplete(size, board)) found++
                return
            }
            if (givens[pos] != -1) {
                backtrack(pos + 1)
                return
            }
            val r = pos / size
            val c = pos % size
            for (v in 0..1) {
                board[pos] = v
                if (partialOk(r, c)) backtrack(pos + 1)
                board[pos] = -1
                if (found >= limit) return
            }
        }

        backtrack(0)
        return found
    }
}

// ── G09 Futoshiki ────────────────────────────────────────────────────────────

/** Inequality constraint: value(lessCell) < value(greaterCell). */
public data class InequalityConstraint(
    val lessCell: Int,
    val greaterCell: Int,
) {
    public fun isSatisfied(board: IntArray): Boolean {
        val a = board[lessCell]
        val b = board[greaterCell]
        return a == 0 || b == 0 || a < b
    }
}

public data class FutoshikiPuzzle(
    val size: Int,
    val givens: List<Int>,
    val inequalities: List<InequalityConstraint>,
    val solution: List<Int>,
) {
    init {
        require(size in 4..8) { "Futoshiki size must be in 4..8" }
        require(givens.size == size * size && solution.size == size * size)
    }
}

public object FutoshikiSolver {
    public val GAME_ID: GameId = GameId("futoshiki")
    public const val CODEC_VERSION: Int = 1

    public fun countSolutions(
        size: Int,
        givens: List<Int>,
        inequalities: List<InequalityConstraint>,
        limit: Int = 2,
    ): Int {
        val board = givens.toIntArray()
        var found = 0

        fun rowColOk(r: Int, c: Int, v: Int): Boolean {
            for (i in 0 until size) {
                if (i != c && board[r * size + i] == v) return false
                if (i != r && board[i * size + c] == v) return false
            }
            return true
        }

        fun backtrack(pos: Int) {
            if (found >= limit) return
            if (pos == size * size) {
                if (inequalities.all { it.isSatisfied(board) }) found++
                return
            }
            if (givens[pos] != 0) {
                backtrack(pos + 1)
                return
            }
            val r = pos / size
            val c = pos % size
            for (v in 1..size) {
                if (!rowColOk(r, c, v)) continue
                board[pos] = v
                if (inequalities.all { it.isSatisfied(board) }) {
                    backtrack(pos + 1)
                }
                board[pos] = 0
                if (found >= limit) return
            }
        }

        backtrack(0)
        return found
    }
}

// ── G10 Number Sequences ─────────────────────────────────────────────────────

public enum class SequenceRuleFamily {
    ARITHMETIC_ADD,
    GEOMETRIC_MUL,
    ALTERNATING_DIFF,
}

public data class NumberSequencePuzzle(
    val terms: List<Long>,
    val expectedNext: Long,
    val family: SequenceRuleFamily,
    val ruleExplanationEn: String,
    val ruleExplanationAr: String,
) {
    init {
        require(terms.size >= 4) { "Sequence must have at least 4 shown terms" }
    }
}

public object NumberSequenceGenerator {
    public val GAME_ID: GameId = GameId("number_sequences")
    public const val CODEC_VERSION: Int = 1

    public fun generate(family: SequenceRuleFamily, seed: Long): NumberSequencePuzzle {
        val rng = SeededRandom(seed)
        return when (family) {
            SequenceRuleFamily.ARITHMETIC_ADD -> {
                val start = (1 + rng.nextInt(19)).toLong()
                val step = (2 + rng.nextInt(10)).toLong()
                val terms = List(5) { i -> start + i * step }
                NumberSequencePuzzle(
                    terms = terms,
                    expectedNext = start + 5 * step,
                    family = family,
                    ruleExplanationEn = "Add $step each step.",
                    ruleExplanationAr = "أضف $step في كل خطوة.",
                )
            }
            SequenceRuleFamily.GEOMETRIC_MUL -> {
                val start = (1 + rng.nextInt(5)).toLong()
                val ratio = (2 + rng.nextInt(2)).toLong()
                val terms = mutableListOf(start)
                repeat(4) { terms.add(terms.last() * ratio) }
                NumberSequencePuzzle(
                    terms = terms,
                    expectedNext = terms.last() * ratio,
                    family = family,
                    ruleExplanationEn = "Multiply by $ratio each step.",
                    ruleExplanationAr = "اضرب في $ratio في كل خطوة.",
                )
            }
            SequenceRuleFamily.ALTERNATING_DIFF -> {
                val start = (1 + rng.nextInt(14)).toLong()
                val d1 = (2 + rng.nextInt(6)).toLong()
                val d2 = (1 + rng.nextInt(4)).toLong()
                val terms = mutableListOf(start)
                for (i in 0 until 4) {
                    val delta = if (i % 2 == 0) d1 else -d2
                    terms.add(terms.last() + delta)
                }
                val nextDelta = d1 // i == 4 is even
                NumberSequencePuzzle(
                    terms = terms,
                    expectedNext = terms.last() + nextDelta,
                    family = family,
                    ruleExplanationEn = "Alternate +$d1 and -$d2.",
                    ruleExplanationAr = "بالتناوب +$d1 ثم -$d2.",
                )
            }
        }
    }
}
