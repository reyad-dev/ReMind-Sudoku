package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** A puzzle proven to have [solution] as its only solution. Its difficulty is not rated here. */
public data class SudokuPuzzle(
    val givens: Grid,
    val solution: Grid,
    val seed: Long,
    val generatorVersion: Int,
) {
    val clueCount: Int get() = givens.values.count { it != Grid.EMPTY }
}

/**
 * Builds a full board from a seed, then removes clues while the solution stays unique.
 *
 * The same arguments always give the same puzzle. The time budget can only turn a result into
 * [GenerationResult.Unavailable]; it never changes which puzzle a seed gives. Work runs on
 * [dispatcher], so callers may be on the main thread, and it stops when the coroutine is cancelled.
 */
public class PuzzleGenerator(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private val solver = ExactSolver(nanoTime)

    /**
     * Removal stops at [minClues], or earlier when no further clue can go, so a puzzle can keep more
     * clues than that. With [symmetric], clues go in pairs that mirror each other through the center.
     */
    public suspend fun generate(
        spec: BoardSpec,
        seed: Long,
        minClues: Int,
        symmetric: Boolean = false,
        budgetMillis: Long = DEFAULT_BUDGET_MILLIS,
    ): GenerationResult<SudokuPuzzle> {
        require(minClues in 0..spec.cellCount) { "minClues out of range: $minClues" }
        require(budgetMillis >= 0) { "Negative budget: $budgetMillis" }
        return withContext(dispatcher) {
            val start = nanoTime()
            val random = SeededRandom(seed)

            // Null means the budget ran out. Cancellation throws instead.
            fun solve(grid: Grid, order: Long?): SolveResult? {
                val remaining = budgetMillis - (nanoTime() - start) / NANOS_PER_MILLI
                val result = solver.countSolutions(
                    grid,
                    budgetMillis = remaining.coerceAtLeast(0),
                    seed = order,
                    isCancelled = { !isActive },
                )
                ensureActive()
                return result.takeUnless { it is SolveResult.Indeterminate }
            }

            val filled = solve(Grid.empty(spec), random.nextLong()) ?: return@withContext TIMED_OUT
            val solution = (filled as SolveResult.Multiple).solutions.first()

            var givens = solution
            var clues = spec.cellCount
            for (cell in IntArray(spec.cellCount) { it }.also(random::shuffle)) {
                val group = if (symmetric) setOf(cell, spec.cellCount - 1 - cell) else setOf(cell)
                if (givens[cell] == Grid.EMPTY || clues - group.size < minClues) continue
                val candidate = group.fold(givens) { grid, it -> grid.with(it, Grid.EMPTY) }
                val result = solve(candidate, order = null) ?: return@withContext TIMED_OUT
                if (result is SolveResult.Unique) {
                    givens = candidate
                    clues -= group.size
                }
            }
            GenerationResult.Success(SudokuPuzzle(givens, solution, seed, VERSION))
        }
    }

    public companion object {
        /** Raise when the puzzle produced by any seed changes. */
        public const val VERSION: Int = 1
        public const val DEFAULT_BUDGET_MILLIS: Long = 3_000
        private const val NANOS_PER_MILLI = 1_000_000L
        private val TIMED_OUT = GenerationResult.Unavailable("Generation time budget exceeded")
    }
}
