package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.SeededRandom

public sealed interface SolveResult {
    /** The search was exhausted and [solution] is the only one. */
    public data class Unique(val solution: Grid) : SolveResult

    /** The search was exhausted without a solution. */
    public data object None : SolveResult

    /** At least [solutions] exist. There can be more when the limit was reached. */
    public data class Multiple(val solutions: List<Grid>) : SolveResult

    /** The search stopped early, so nothing is known about uniqueness. */
    public data class Indeterminate(val reason: StopReason) : SolveResult
}

public enum class StopReason { TIMEOUT, CANCELLED }

/**
 * Backtracking solver for row, column and region constraints. It always branches on the empty cell
 * with the fewest candidates (MRV). It proves solution counts and is never a source of hints.
 * CPU-bound: call it off the main thread.
 */
public class ExactSolver(private val nanoTime: () -> Long = System::nanoTime) {

    /**
     * Counts solutions up to [limit].
     *
     * [seed] randomizes MRV ties and value order. Without it, the lowest cell and value come first.
     * It changes which solutions are found first, never how many exist. [isCancelled] is polled at
     * every search node.
     */
    public fun countSolutions(
        grid: Grid,
        limit: Int = 2,
        budgetMillis: Long = DEFAULT_BUDGET_MILLIS,
        seed: Long? = null,
        isCancelled: () -> Boolean = { false },
    ): SolveResult {
        require(limit >= 2) { "Uniqueness needs a limit of at least 2: $limit" }
        require(budgetMillis >= 0) { "Negative budget: $budgetMillis" }
        if (grid.conflicts().isNotEmpty()) return SolveResult.None

        val start = nanoTime()
        val budgetNanos = budgetMillis * NANOS_PER_MILLI
        val search = Search(grid, limit, seed?.let(::SeededRandom)) {
            when {
                isCancelled() -> StopReason.CANCELLED
                nanoTime() - start >= budgetNanos -> StopReason.TIMEOUT
                else -> null
            }
        }
        search.run()

        val solutions = search.solutions
        val stopped = search.stopped
        return when {
            solutions.size >= 2 -> SolveResult.Multiple(solutions.toList())
            stopped != null -> SolveResult.Indeterminate(stopped)
            solutions.size == 1 -> SolveResult.Unique(solutions.single())
            else -> SolveResult.None
        }
    }

    private class Search(
        grid: Grid,
        private val limit: Int,
        private val random: SeededRandom?,
        private val stopCheck: () -> StopReason?,
    ) {
        private val spec = grid.spec
        private val size = spec.size
        private val all = CandidateMask.all(size).bits
        private val cells = grid.values.toIntArray()
        private val regionOf = spec.regions.toIntArray()
        private val usedInRow = IntArray(size)
        private val usedInCol = IntArray(size)
        private val usedInRegion = IntArray(size)
        private val scanOrder: IntArray

        val solutions = mutableListOf<Grid>()
        var stopped: StopReason? = null
            private set

        init {
            cells.forEachIndexed { cell, value -> if (value != Grid.EMPTY) toggle(cell, value) }
            scanOrder = cells.indices.filter { cells[it] == Grid.EMPTY }.toIntArray()
            random?.shuffle(scanOrder)
        }

        /** Returns false when the whole search must stop. */
        fun run(): Boolean {
            stopped = stopCheck()
            if (stopped != null) return false

            var best = -1
            var bestMask = 0
            var bestCount = Int.MAX_VALUE
            for (cell in scanOrder) {
                if (cells[cell] != Grid.EMPTY) continue
                val mask = candidates(cell)
                val count = Integer.bitCount(mask)
                if (count < bestCount) {
                    best = cell
                    bestMask = mask
                    bestCount = count
                    if (count <= 1) break
                }
            }
            if (best == -1) {
                solutions += solvedGrid()
                return solutions.size < limit
            }
            for (value in branchValues(bestMask)) {
                place(best, value)
                val goOn = run()
                clear(best, value)
                if (!goOn) return false
            }
            return true
        }

        private fun candidates(cell: Int): Int =
            all and (usedInRow[cell / size] or usedInCol[cell % size] or usedInRegion[regionOf[cell]]).inv()

        private fun branchValues(mask: Int): IntArray {
            val values = IntArray(Integer.bitCount(mask))
            var rest = mask
            for (i in values.indices) {
                values[i] = Integer.numberOfTrailingZeros(rest) + 1
                rest = rest and (rest - 1)
            }
            random?.shuffle(values)
            return values
        }

        private fun place(cell: Int, value: Int) {
            cells[cell] = value
            toggle(cell, value)
        }

        private fun clear(cell: Int, value: Int) {
            cells[cell] = Grid.EMPTY
            toggle(cell, value)
        }

        private fun toggle(cell: Int, value: Int) {
            val bit = 1 shl (value - 1)
            usedInRow[cell / size] = usedInRow[cell / size] xor bit
            usedInCol[cell % size] = usedInCol[cell % size] xor bit
            usedInRegion[regionOf[cell]] = usedInRegion[regionOf[cell]] xor bit
        }

        /** Re-validates the full grid through the board model instead of trusting the search masks. */
        private fun solvedGrid(): Grid {
            val result = Grid.of(spec, cells.toList())
            check(result is GridResult.Valid && result.grid.isSolved()) { "Search produced an invalid solution" }
            return result.grid
        }
    }

    public companion object {
        public const val DEFAULT_BUDGET_MILLIS: Long = 2_000
        private const val NANOS_PER_MILLI = 1_000_000L
    }
}
