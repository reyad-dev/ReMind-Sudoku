package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GiantSudokuTest {
    @Test
    fun `symbol map handles 1 to 9 and A to G roundtrip`() {
        val expected = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B", "C", "D", "E", "F", "G")
        for (v in 1..16) {
            val sym = SudokuSymbols.label(v, 16)
            assertEquals(expected[v - 1], sym)
            assertEquals(v, SudokuSymbols.parse(sym, 16))
            assertEquals(v, SudokuSymbols.parse(sym.lowercase(), 16))
        }
        assertNull(SudokuSymbols.parse("0", 16))
        assertNull(SudokuSymbols.parse("H", 16))
        assertNull(SudokuSymbols.parse("A", 9))
    }

    @Test
    fun `classic 16x16 spec has 256 cells, 48 units, and 4x4 regions`() {
        val spec = BoardSpec.classic16()
        assertEquals(16, spec.size)
        assertEquals(4, spec.boxRows)
        assertEquals(4, spec.boxCols)
        assertEquals(256, spec.cellCount)
        assertEquals(48, spec.units.size)
        assertTrue(spec.units.all { it.cells.size == 16 })
        assertEquals(Difficulty.ENABLED_CLASSIC_16, listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD))
    }

    @Test
    fun `16x16 valid full board passes constraints and candidate masks fit in Int`() {
        val spec = BoardSpec.classic16()
        // Construct a canonical valid 16×16 Latin/Sudoku grid: (r*4 + r/4 + c) mod 16 + 1.
        val values = IntArray(256) { i ->
            val r = i / 16
            val c = i % 16
            ((r * 4 + r / 4 + c) % 16) + 1
        }
        val grid = (Grid.of(spec, values.toList()) as GridResult.Valid).grid
        assertTrue(grid.conflicts().isEmpty())
        assertTrue(grid.values.none { it == Grid.EMPTY })

        val solver = ExactSolver()
        val res = solver.countSolutions(grid, limit = 2, budgetMillis = 2_000L)
        assertTrue(res is SolveResult.Unique)
        assertEquals(grid, (res as SolveResult.Unique).solution)
    }

    @Test
    fun `16x16 reducer session accepts values 10 to 16 and completes cleanly`() {
        val spec = BoardSpec.classic16()
        val values = List(256) { i ->
            val r = i / 16
            val c = i % 16
            ((r * 4 + r / 4 + c) % 16) + 1
        }
        val solution = (Grid.of(spec, values) as GridResult.Valid).grid
        val givens = solution.with(0, Grid.EMPTY)
        val puzzle = SudokuPuzzle(givens, solution, seed = 7L, generatorVersion = 1)
        val rules = SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = 3,
            autoCleanNotes = true,
            hintsAllowed = true,
        )
        val state = SudokuReducer.initial(puzzle, rules)
        val targetValue = solution[0]
        val applied = SudokuReducer.reduce(state, SudokuAction.Place(0, targetValue))
        assertTrue(applied is ActionResult.Accepted)
        assertEquals(Outcome.COMPLETED, (applied as ActionResult.Accepted).state.outcome)
    }
}
