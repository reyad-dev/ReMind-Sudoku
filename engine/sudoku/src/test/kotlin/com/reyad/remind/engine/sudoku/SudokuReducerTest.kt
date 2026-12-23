package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuReducerTest {
    private val spec = BoardSpec.classic(2, 2)
    private val solution = (Grid.of(
        spec,
        listOf(
            1, 2, 3, 4,
            3, 4, 1, 2,
            2, 1, 4, 3,
            4, 3, 2, 1,
        ),
    ) as GridResult.Valid).grid
    private val givens = solution.with(0, 0).with(1, 0)
    private val puzzle = SudokuPuzzle(givens, solution, seed = 1L, generatorVersion = 1)
    private val rules = SessionRules(
        modeId = "classic",
        checkPolicy = CheckPolicy.RULES,
        mistakeLimit = 3,
        autoCleanNotes = true,
        hintsAllowed = true,
    )

    private fun initial() = SudokuReducer.initial(puzzle, rules)

    @Test
    fun `initial state preserves givens and frozen rules snapshot`() {
        val state = initial()
        assertEquals(givens, state.board)
        assertEquals(givens, state.givens)
        assertEquals(solution, state.solution)
        assertEquals(rules, state.rules)
        assertEquals(Outcome.ACTIVE, state.outcome)
        assertEquals(null, state.selectedCell)
        assertEquals(0, state.moveCount)
    }

    @Test
    fun `bounds and invalid values are rejected`() {
        val state = initial()
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Select(-1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Select(16)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(-1, 1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(16, 1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(0, 0)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(0, 5)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Erase(-1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Erase(16)) is ActionResult.Rejected)
    }

    @Test
    fun `givens cannot be overwritten or erased`() {
        val state = initial()
        assertTrue(state.isGiven(2))
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(2, 1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Erase(2)) is ActionResult.Rejected)
    }

    @Test
    fun `place, erase, and select no-op on identical state`() {
        val state = initial()
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Select(null)))
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Erase(0)))

        val placed = (SudokuReducer.reduce(state, SudokuAction.Place(0, 1)) as ActionResult.Accepted).state
        assertEquals(1, placed.board[0])
        assertEquals(0, placed.selectedCell)
        assertEquals(1, placed.moveCount)
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(placed, SudokuAction.Place(0, 1)))
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(placed, SudokuAction.Select(0)))

        val erased = (SudokuReducer.reduce(placed, SudokuAction.Erase(0)) as ActionResult.Accepted).state
        assertEquals(0, erased.board[0])
        assertEquals(2, erased.moveCount)
    }

    @Test
    fun `pause and resume follow lifecycle and block mutations while paused`() {
        val state = initial()
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Resume))

        val paused = (SudokuReducer.reduce(state, SudokuAction.Pause) as ActionResult.Accepted).state
        assertEquals(Outcome.PAUSED, paused.outcome)
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(paused, SudokuAction.Pause))
        assertTrue(SudokuReducer.reduce(paused, SudokuAction.Place(0, 1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(paused, SudokuAction.Erase(0)) is ActionResult.Rejected)

        val resumed = (SudokuReducer.reduce(paused, SudokuAction.Resume) as ActionResult.Accepted).state
        assertEquals(Outcome.ACTIVE, resumed.outcome)
    }

    @Test
    fun `completing the board with the valid solution marks outcome COMPLETED and locks mutations`() {
        val state = initial()
        val s1 = (SudokuReducer.reduce(state, SudokuAction.Place(0, 1)) as ActionResult.Accepted).state
        assertEquals(Outcome.ACTIVE, s1.outcome)

        // Wrong value in the last cell must not complete.
        val wrong = (SudokuReducer.reduce(s1, SudokuAction.Place(1, 3)) as ActionResult.Accepted).state
        assertEquals(Outcome.ACTIVE, wrong.outcome)

        val done = (SudokuReducer.reduce(wrong, SudokuAction.Place(1, 2)) as ActionResult.Accepted).state
        assertEquals(Outcome.COMPLETED, done.outcome)
        assertEquals(solution, done.board)
        assertEquals(3, done.moveCount)

        // Terminal state is immutable.
        assertTrue(SudokuReducer.reduce(done, SudokuAction.Erase(0)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(done, SudokuAction.Place(0, 4)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(done, SudokuAction.Pause) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(done, SudokuAction.Resume) is ActionResult.Rejected)
    }
}
