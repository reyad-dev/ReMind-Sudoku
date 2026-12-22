package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GridTest {
    private val spec = BoardSpec.CLASSIC_9
    private fun List<Int>.edit(cell: Int, value: Int) = toMutableList().also { it[cell] = value }

    @Test
    fun `accepts the known puzzle, its solution and an empty board`() {
        val puzzle = Grid.ofGivens(spec, Fixtures.puzzle).grid()
        assertEquals(Fixtures.puzzle, puzzle.values)
        assertFalse(puzzle.isSolved())
        assertTrue(Grid.ofGivens(spec, Fixtures.solution).grid().isSolved())
        assertEquals(Grid.empty(spec), Grid.ofGivens(spec, List(81) { 0 }).grid())
    }

    @Test
    fun `rejects wrong size`() {
        listOf(0, 80, 82).forEach { count ->
            assertEquals(
                listOf(GridProblem.WrongCellCount(81, count)),
                Grid.ofGivens(spec, List(count) { 0 }).problems(),
            )
        }
    }

    @Test
    fun `rejects and reports every out of range value`() {
        val values = Fixtures.puzzle.edit(2, 10).edit(80, -1)
        assertEquals(
            listOf(GridProblem.ValueOutOfRange(2, 10), GridProblem.ValueOutOfRange(80, -1)),
            Grid.ofGivens(spec, values).problems(),
        )
    }

    @Test
    fun `rejects the documented duplicate given in both its row and region`() {
        assertEquals(
            listOf(
                GridProblem.Duplicate(UnitKind.ROW, 0, 5, listOf(0, 1)),
                GridProblem.Duplicate(UnitKind.REGION, 0, 5, listOf(0, 1)),
            ),
            Grid.ofGivens(spec, Fixtures.puzzle.edit(1, 5)).problems(),
        )
    }

    @Test
    fun `rejects duplicates that only one unit kind can see`() {
        val empty = List(81) { 0 }
        mapOf(UnitKind.ROW to 8, UnitKind.COLUMN to 72, UnitKind.REGION to 10).forEach { (kind, cell) ->
            assertEquals(
                listOf(GridProblem.Duplicate(kind, 0, 4, listOf(0, cell))),
                Grid.ofGivens(spec, empty.edit(0, 4).edit(cell, 4)).problems(),
            )
        }
    }

    @Test
    fun `unsatisfiable givens without a duplicate pass, since solving is the solver's job`() {
        assertTrue(Grid.ofGivens(spec, Fixtures.puzzle.edit(2, 1)) is GridResult.Valid)
    }

    @Test
    fun `candidates exclude peers and are empty for filled cells`() {
        val puzzle = Grid.ofGivens(spec, Fixtures.puzzle).grid()
        assertEquals(CandidateMask.of(5), puzzle.candidates(40))
        assertEquals(CandidateMask.of(1, 2, 4), puzzle.candidates(2))
        assertEquals(CandidateMask.EMPTY, puzzle.candidates(0))
    }

    @Test
    fun `edits return a new grid and allow conflicts`() {
        val puzzle = Grid.ofGivens(spec, Fixtures.puzzle).grid()
        val edited = puzzle.with(2, 5)
        assertEquals(0, puzzle[2])
        assertEquals(5, edited[2])
        assertTrue(edited.conflicts().isNotEmpty())
        assertNotEquals(puzzle, edited)
        assertEquals(puzzle, edited.with(2, Grid.EMPTY))
        assertEquals(puzzle.hashCode(), edited.with(2, Grid.EMPTY).hashCode())
    }

    @Test
    fun `rejects out of range access and edits`() {
        val grid = Grid.empty(spec)
        listOf<() -> Unit>(
            { grid[-1] }, { grid[81] }, { grid.with(81, 1) }, { grid.with(0, 10) }, { grid.with(0, -1) },
            { grid.candidates(81) },
        ).forEach { call -> assertThrows(IllegalArgumentException::class.java) { call() } }
    }

    @Test
    fun `is isolated from caller changes`() {
        val source = Fixtures.puzzle.toMutableList()
        val grid = Grid.of(spec, source).grid()
        source[0] = 9
        assertEquals(5, grid[0])
    }

    /** Pairwise check on raw coordinates, sharing no unit or peer code with production. */
    @Test
    fun `conflicts and candidates agree with an independent check`() {
        val random = Random(20261222)
        listOf(2 to 2, 2 to 3, 3 to 3, 3 to 4, 4 to 4).forEach { (boxRows, boxCols) ->
            val n = boxRows * boxCols
            fun related(a: Int, b: Int) = a != b && (
                a / n == b / n || a % n == b % n ||
                    (a / n / boxRows == b / n / boxRows && a % n / boxCols == b % n / boxCols)
                )
            repeat(40) {
                val values = List(n * n) { if (random.nextInt(4) == 0) random.nextInt(1, n + 1) else 0 }
                val grid = Grid.of(BoardSpec.classic(boxRows, boxCols), values).grid()
                val conflicting = values.indices.filter { a ->
                    values[a] != 0 && values.indices.any { b -> related(a, b) && values[a] == values[b] }
                }
                assertEquals(conflicting, grid.conflicts().flatMap { it.cells }.distinct().sorted())
                values.indices.filter { values[it] == 0 }.forEach { cell ->
                    val used = values.indices.filter { related(cell, it) }.map { values[it] }.toSet()
                    assertEquals((1..n).filter { it !in used }, grid.candidates(cell).values())
                }
            }
        }
    }
}
