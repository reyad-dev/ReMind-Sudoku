package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.SeededRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExactSolverTest {
    /** Frozen clock: outcomes in these tests never depend on machine speed. */
    private val solver = ExactSolver(nanoTime = { 0L })
    private val spec = BoardSpec.CLASSIC_9
    private val puzzle = Grid.ofGivens(spec, Fixtures.puzzle).grid()
    private val solution = Grid.ofGivens(spec, Fixtures.solution).grid()

    @Test
    fun `known puzzle has exactly the documented solution`() {
        assertEquals(SolveResult.Unique(solution), solver.countSolutions(puzzle))
    }

    @Test
    fun `solved board is its own unique solution`() {
        assertEquals(SolveResult.Unique(solution), solver.countSolutions(solution))
    }

    @Test
    fun `seventeen clue puzzle is unique`() {
        val clues = "000000010400000000020000000000050407008000300001090000300400200050100000000806000"
        val values = clues.map { it.digitToInt() }
        assertEquals(17, values.count { it != 0 })
        val result = solver.countSolutions(Grid.ofGivens(spec, values).grid()) as SolveResult.Unique
        assertEquals(ReferenceSolver(3, 3).solve(values, 2), listOf(result.solution.values))
    }

    @Test
    fun `empty board has multiple solutions and stops at the cap`() {
        val result = solver.countSolutions(Grid.empty(spec)) as SolveResult.Multiple
        assertEquals(2, result.solutions.distinct().size)
        assertTrue(result.solutions.all { it.isSolved() })
    }

    @Test
    fun `conflicting and unsatisfiable boards have none`() {
        assertEquals(SolveResult.None, solver.countSolutions(puzzle.with(1, 5)))
        val unsatisfiable = puzzle.with(2, 1)
        assertTrue(unsatisfiable.conflicts().isEmpty())
        assertEquals(SolveResult.None, solver.countSolutions(unsatisfiable))
    }

    @Test
    fun `counts all 288 boards of size 4 in any order`() {
        val empty = Grid.empty(BoardSpec.classic(2, 2))
        listOf(null, 1L, 2L).forEach { seed ->
            val result = solver.countSolutions(empty, limit = 1_000, seed = seed) as SolveResult.Multiple
            assertEquals(288, result.solutions.toSet().size)
            assertEquals(288, result.solutions.size)
        }
    }

    @Test
    fun `zero budget is indeterminate, never unique`() {
        val expected = SolveResult.Indeterminate(StopReason.TIMEOUT)
        assertEquals(expected, solver.countSolutions(puzzle, budgetMillis = 0))
        assertEquals(expected, solver.countSolutions(solution, budgetMillis = 0))
    }

    @Test
    fun `stopping at any node never yields a wrong claim`() {
        val sparse = puzzle.with(0, 0).with(4, 0)
        val complete = solver.countSolutions(sparse)
        var polls = 0
        solver.countSolutions(sparse, isCancelled = { polls++; false })
        assertTrue("search too small to test: $polls", polls > 50)
        (0 until polls).forEach { allowed ->
            var used = 0
            val result = solver.countSolutions(sparse, isCancelled = { used++ >= allowed })
            assertTrue(
                "stopped after $allowed: $result",
                result == SolveResult.Indeterminate(StopReason.CANCELLED) ||
                    result is SolveResult.Multiple && result == complete,
            )
        }
    }

    @Test
    fun `running out of time mid search is indeterminate`() {
        var now = 0L
        val ticking = ExactSolver(nanoTime = { now.also { now += 1_000_000 } })
        assertEquals(
            SolveResult.Indeterminate(StopReason.TIMEOUT),
            ticking.countSolutions(puzzle, budgetMillis = 10),
        )
        assertTrue("stopped at $now ns", now in 10_000_000L..13_000_000L)
    }

    @Test
    fun `seed changes the order repeatably but not the count`() {
        fun first(seed: Long?) =
            (solver.countSolutions(Grid.empty(spec), seed = seed) as SolveResult.Multiple).solutions
        assertEquals(first(42), first(42))
        assertNotEquals(first(42), first(43))
        assertEquals(first(null), first(null))
        (0L until 20L).forEach { seed ->
            assertEquals(SolveResult.Unique(solution), solver.countSolutions(puzzle, seed = seed))
        }
    }

    @Test
    fun `rejects limits that cannot show uniqueness`() {
        assertThrows(IllegalArgumentException::class.java) { solver.countSolutions(puzzle, limit = 1) }
        assertThrows(IllegalArgumentException::class.java) { solver.countSolutions(puzzle, budgetMillis = -1) }
    }

    @Test
    fun `agrees with an independent solver on sampled boards`() {
        val tally = sortedMapOf("none" to 0, "unique" to 0, "multiple" to 0)
        listOf(Triple(2, 2, 60), Triple(2, 3, 60), Triple(3, 2, 60), Triple(3, 3, 60))
            .forEach { (boxRows, boxCols, samples) ->
                val board = BoardSpec.classic(boxRows, boxCols)
                val reference = ReferenceSolver(boxRows, boxCols)
                repeat(samples) { sample ->
                    val label = "${boxRows}x$boxCols sample $sample"
                    val random = SeededRandom(1_000L * board.size + sample)
                    val given = sampleBoard(board, random, breakIt = sample % 3 == 0)
                    val expected = reference.solve(given.values, limit = 2)
                    when (val actual = solver.countSolutions(given)) {
                        SolveResult.None -> {
                            assertEquals(label, 0, expected.size)
                            tally.merge("none", 1, Int::plus)
                        }
                        is SolveResult.Unique -> {
                            assertEquals(label, expected, listOf(actual.solution.values))
                            tally.merge("unique", 1, Int::plus)
                        }
                        is SolveResult.Multiple -> {
                            assertEquals(label, 2, expected.size)
                            assertEquals(label, 2, actual.solutions.toSet().size)
                            actual.solutions.forEach { solved ->
                                assertTrue(label, solved.isSolved())
                                given.values.forEachIndexed { cell, v ->
                                    if (v != 0) assertEquals(label, v, solved[cell])
                                }
                            }
                            tally.merge("multiple", 1, Int::plus)
                        }
                        is SolveResult.Indeterminate -> throw AssertionError("$label: $actual")
                    }
                }
            }
        println("Reference comparison: $tally")
        assertTrue("every outcome must be sampled: $tally", tally.values.all { it >= 20 })
    }

    /** A solved board with random cells removed; [breakIt] also adds a legal-looking wrong value. */
    private fun sampleBoard(board: BoardSpec, random: SeededRandom, breakIt: Boolean): Grid {
        val filled = solver.countSolutions(Grid.empty(board), seed = random.nextLong()) as SolveResult.Multiple
        val solved = filled.solutions.first()
        val order = IntArray(board.cellCount) { it }.also(random::shuffle)
        val removed = board.cellCount * (45 + random.nextInt(20)) / 100
        val given = order.take(removed).fold(solved) { grid, cell -> grid.with(cell, Grid.EMPTY) }
        if (!breakIt) return given
        return order.take(removed).firstNotNullOfOrNull { cell ->
            (given.candidates(cell) - solved[cell]).values().firstOrNull()?.let { given.with(cell, it) }
        } ?: given
    }
}
