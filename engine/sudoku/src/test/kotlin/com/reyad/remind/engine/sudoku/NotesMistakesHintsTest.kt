package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.core.gameapi.SeededRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesMistakesHintsTest {
    private val spec4 = BoardSpec.classic(2, 2)
    private val sol4 = (Grid.of(
        spec4,
        listOf(
            1, 2, 3, 4,
            3, 4, 1, 2,
            2, 1, 4, 3,
            4, 3, 2, 1,
        ),
    ) as GridResult.Valid).grid
    private val givens4 = sol4.with(0, 0).with(1, 0).with(4, 0)
    private val puzzle4 = SudokuPuzzle(givens4, sol4, seed = 1L, generatorVersion = 1)

    private fun rules(
        policy: CheckPolicy = CheckPolicy.SOLUTION,
        mistakeLimit: Int? = 3,
        autoClean: Boolean = true,
        hintsAllowed: Boolean = true,
    ) = SessionRules("classic", policy, mistakeLimit, autoClean, hintsAllowed)

    // --- M1-10: Notes, auto-clean, undo/redo ---

    @Test
    fun `toggle notes rejects invalid cell, value, given, and filled cell`() {
        val state = SudokuReducer.initial(puzzle4, rules())
        assertTrue(SudokuReducer.reduce(state, SudokuAction.ToggleNote(-1, 1)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.ToggleNote(0, 5)) is ActionResult.Rejected)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.ToggleNote(2, 1)) is ActionResult.Rejected)
        val filled = (SudokuReducer.reduce(state, SudokuAction.Place(0, 1)) as ActionResult.Accepted).state
        assertTrue(SudokuReducer.reduce(filled, SudokuAction.ToggleNote(0, 2)) is ActionResult.Rejected)
    }

    @Test
    fun `auto clean removes peer notes on place and undo restores full board and notes`() {
        var state = SudokuReducer.initial(puzzle4, rules(autoClean = true))
        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(0, 1)) as ActionResult.Accepted).state
        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(1, 1)) as ActionResult.Accepted).state
        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(1, 2)) as ActionResult.Accepted).state
        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(4, 1)) as ActionResult.Accepted).state
        val snapshotBeforePlace = state

        val placed = (SudokuReducer.reduce(state, SudokuAction.Place(0, 1)) as ActionResult.Accepted).state
        assertEquals(CandidateMask.EMPTY, placed.notesOf(0))
        assertEquals(CandidateMask.of(2), placed.notesOf(1)) // peer 1 cleaned of 1
        assertEquals(CandidateMask.EMPTY, placed.notesOf(4)) // peer 4 cleaned of 1

        val undone = (SudokuReducer.reduce(placed, SudokuAction.Undo) as ActionResult.Accepted).state
        assertEquals(snapshotBeforePlace.board, undone.board)
        assertEquals(snapshotBeforePlace.notes, undone.notes)
        assertTrue(undone.canRedo)

        val redone = (SudokuReducer.reduce(undone, SudokuAction.Redo) as ActionResult.Accepted).state
        assertEquals(placed.board, redone.board)
        assertEquals(placed.notes, redone.notes)
        assertFalse(redone.canRedo)
    }

    @Test
    fun `new action after undo clears redo branch`() {
        var state = SudokuReducer.initial(puzzle4, rules())
        state = (SudokuReducer.reduce(state, SudokuAction.Place(0, 1)) as ActionResult.Accepted).state
        state = (SudokuReducer.reduce(state, SudokuAction.Undo) as ActionResult.Accepted).state
        assertTrue(state.canRedo)

        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(0, 3)) as ActionResult.Accepted).state
        assertFalse(state.canRedo)
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Redo))
    }

    @Test
    fun `erase clears notes from an empty cell and undo brings them back`() {
        val state = SudokuReducer.initial(puzzle4, rules())
        val withNote = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(0, 3)) as ActionResult.Accepted).state
        val erased = (SudokuReducer.reduce(withNote, SudokuAction.Erase(0)) as ActionResult.Accepted).state
        assertEquals(CandidateMask.EMPTY, erased.notesOf(0))
        assertEquals(withNote.board, erased.board)
        val undone = (SudokuReducer.reduce(erased, SudokuAction.Undo) as ActionResult.Accepted).state
        assertEquals(withNote.notes, undone.notes)
    }

    @Test
    fun `property test undo all and redo all restores exact board and notes`() {
        val rng = SeededRandom(99L)
        var state = SudokuReducer.initial(puzzle4, rules(autoClean = true, mistakeLimit = null))
        val snapshots = mutableListOf(state)
        val editableCells = listOf(0, 1, 4)

        repeat(40) {
            val cell = editableCells[rng.nextInt(editableCells.size)]
            val value = 1 + rng.nextInt(4)
            val action = when (rng.nextInt(3)) {
                0 -> SudokuAction.ToggleNote(cell, value)
                1 -> SudokuAction.Place(cell, value)
                else -> SudokuAction.Erase(cell)
            }
            val result = SudokuReducer.reduce(state, action)
            if (result is ActionResult.Accepted && result.state.outcome == Outcome.ACTIVE) {
                state = result.state
                snapshots += state
            }
        }

        // Undo back to initial
        for (i in snapshots.size - 2 downTo 0) {
            state = (SudokuReducer.reduce(state, SudokuAction.Undo) as ActionResult.Accepted).state
            assertEquals(snapshots[i].board, state.board)
            assertEquals(snapshots[i].notes, state.notes)
        }
        assertFalse(state.canUndo)
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Undo))

        // Redo back to tip
        for (i in 1 until snapshots.size) {
            state = (SudokuReducer.reduce(state, SudokuAction.Redo) as ActionResult.Accepted).state
            assertEquals(snapshots[i].board, state.board)
            assertEquals(snapshots[i].notes, state.notes)
        }
        assertFalse(state.canRedo)
    }

    // --- M1-11: Mistake policies, cap, Zen, continue practice ---

    @Test
    fun `solution policy counts mistakes monotonically, ignores no-op, and fails at cap`() {
        var state = SudokuReducer.initial(puzzle4, rules(CheckPolicy.SOLUTION, mistakeLimit = 2))
        // Wrong value (solution[0] == 1, placing 2 is wrong even without conflict check).
        state = (SudokuReducer.reduce(state, SudokuAction.Place(0, 2)) as ActionResult.Accepted).state
        assertEquals(1, state.mistakes)
        assertEquals(1, state.attempts)
        assertEquals(0, state.correctAttempts)
        assertTrue(state.isErrorCell(0))

        // Repeating the same wrong value is NoOp and must NOT recount.
        assertEquals(ActionResult.NoOp, SudokuReducer.reduce(state, SudokuAction.Place(0, 2)))
        assertEquals(1, state.mistakes)
        assertEquals(1, state.attempts)

        // Undo must NOT roll back monotonic counters.
        state = (SudokuReducer.reduce(state, SudokuAction.Undo) as ActionResult.Accepted).state
        assertEquals(1, state.mistakes)
        assertEquals(1, state.attempts)

        // Second mistake triggers FAILED.
        state = (SudokuReducer.reduce(state, SudokuAction.Place(0, 4)) as ActionResult.Accepted).state
        assertEquals(Outcome.FAILED, state.outcome)
        assertEquals(2, state.mistakes)
        assertTrue(SudokuReducer.reduce(state, SudokuAction.Place(1, 2)) is ActionResult.Rejected)

        // ContinuePractice resumes and allows finishing without failing again.
        state = (SudokuReducer.reduce(state, SudokuAction.ContinuePractice) as ActionResult.Accepted).state
        assertEquals(Outcome.ACTIVE, state.outcome)
        assertTrue(state.continuedAfterFail)
        state = (SudokuReducer.reduce(state, SudokuAction.Place(0, 3)) as ActionResult.Accepted).state
        assertEquals(Outcome.ACTIVE, state.outcome)
        assertEquals(3, state.mistakes)
    }

    @Test
    fun `rules policy flags peer conflicts only and off policy never counts mistakes`() {
        // RULES: cell 0 solution is 1; placing 3 conflicts with cell 2 (value 3).
        var rulesState = SudokuReducer.initial(puzzle4, rules(CheckPolicy.RULES, mistakeLimit = 3))
        rulesState = (SudokuReducer.reduce(rulesState, SudokuAction.Place(0, 3)) as ActionResult.Accepted).state
        assertEquals(1, rulesState.mistakes)
        assertTrue(rulesState.isErrorCell(0))

        // OFF: never increments mistakes and never flags errors.
        var offState = SudokuReducer.initial(puzzle4, rules(CheckPolicy.OFF, mistakeLimit = null))
        offState = (SudokuReducer.reduce(offState, SudokuAction.Place(0, 3)) as ActionResult.Accepted).state
        assertEquals(0, offState.mistakes)
        assertEquals(1, offState.attempts)
        assertFalse(offState.isErrorCell(0))
    }

    @Test
    fun `zen mode with null mistake limit never fails`() {
        var state = SudokuReducer.initial(puzzle4, rules(CheckPolicy.SOLUTION, mistakeLimit = null))
        repeat(5) { i ->
            val wrong = if (i % 2 == 0) 2 else 4
            state = (SudokuReducer.reduce(state, SudokuAction.Place(0, wrong)) as ActionResult.Accepted).state
            assertEquals(Outcome.ACTIVE, state.outcome)
        }
        assertEquals(5, state.mistakes)
    }

    // --- M1-12: 4-stage logical hint provider, invalidation, reveal ---

    @Test
    fun `hint progresses through stages, counts request once, and rejects stale hints`() {
        var state = SudokuReducer.initial(puzzle4, rules(CheckPolicy.SOLUTION, mistakeLimit = 3))
        // Add misleading player note to verify hint ignores user notes.
        state = (SudokuReducer.reduce(state, SudokuAction.ToggleNote(0, 4)) as ActionResult.Accepted).state

        val beforeHint = state
        state = (SudokuReducer.reduce(state, SudokuAction.RequestHint) as ActionResult.Accepted).state
        val h1 = state.activeHint
        assertNotNull(h1)
        assertEquals(HintStage.FOCUS_UNIT, h1!!.stage)
        assertEquals(1, state.hintRequests)
        assertTrue(state.assisted)
        assertTrue(h1.content is HintContent.LogicalStep)
        val apply = SudokuAction.ApplyHint(h1.sequenceId, h1.stateHash)
        assertTrue(SudokuReducer.reduce(state, apply) is ActionResult.Rejected)

        // Advance stages 1 -> 2 -> 3 without incrementing hintRequests again.
        state = (SudokuReducer.reduce(state, SudokuAction.AdvanceHint(h1.sequenceId, h1.stateHash)) as ActionResult.Accepted).state
        assertEquals(HintStage.IDENTIFY_RULE, state.activeHint!!.stage)
        assertEquals(1, state.hintRequests)
        assertTrue(SudokuReducer.reduce(state, apply) is ActionResult.Rejected)

        state = (SudokuReducer.reduce(state, SudokuAction.AdvanceHint(h1.sequenceId, h1.stateHash)) as ActionResult.Accepted).state
        assertEquals(HintStage.EXPLAIN, state.activeHint!!.stage)
        assertEquals(1, state.hintRequests)
        assertEquals(beforeHint.board, state.board)
        assertEquals(beforeHint.notes, state.notes)
        val dismissed = (SudokuReducer.reduce(state, SudokuAction.DismissHint) as ActionResult.Accepted).state
        assertNull(dismissed.activeHint)
        assertEquals(state.board, dismissed.board)
        assertEquals(state.notes, dismissed.notes)

        // Apply hint executes the valid step and clears activeHint.
        val applied = (SudokuReducer.reduce(state, apply) as ActionResult.Accepted).state
        assertNull(applied.activeHint)
        assertEquals(1, applied.hintRequests)
        assertTrue(applied.assisted)

        // Re-applying stale hint is denied.
        assertTrue(SudokuReducer.reduce(applied, SudokuAction.ApplyHint(h1.sequenceId, h1.stateHash)) is ActionResult.Rejected)
    }

    @Test
    fun `hint detects wrong entry before logical deduction and invalidates on edit`() {
        var state = SudokuReducer.initial(puzzle4, rules(CheckPolicy.SOLUTION, mistakeLimit = 3))
        state = (SudokuReducer.reduce(state, SudokuAction.Place(0, 2)) as ActionResult.Accepted).state
        state = (SudokuReducer.reduce(state, SudokuAction.RequestHint) as ActionResult.Accepted).state
        val hint = state.activeHint!!
        assertTrue(hint.content is HintContent.WrongEntry)
        assertEquals(0, (hint.content as HintContent.WrongEntry).cell)

        // Any board mutation invalidates activeHint.
        val mutated = (SudokuReducer.reduce(state, SudokuAction.Erase(0)) as ActionResult.Accepted).state
        assertNull(mutated.activeHint)
        assertTrue(SudokuReducer.reduce(mutated, SudokuAction.AdvanceHint(hint.sequenceId, hint.stateHash)) is ActionResult.Rejected)
    }

    @Test
    fun `hint reports honest unavailable on stalled board and reveal fills solution cell`() {
        val emptyBoard = Grid.empty(BoardSpec.CLASSIC_9)
        val dummySolution = Grid.of(BoardSpec.CLASSIC_9, Fixtures.solution).grid()
        val state = SudokuReducer.initial(
            SudokuPuzzle(emptyBoard, dummySolution, seed = 1L, generatorVersion = 1),
            rules(CheckPolicy.OFF, mistakeLimit = null),
        )
        val hinted = (SudokuReducer.reduce(state, SudokuAction.RequestHint) as ActionResult.Accepted).state
        assertTrue(hinted.activeHint!!.content is HintContent.Unavailable)

        val revealed = (SudokuReducer.reduce(hinted, SudokuAction.RevealCell(0)) as ActionResult.Accepted).state
        assertEquals(dummySolution[0], revealed.board[0])
        assertTrue(revealed.assisted)
        assertEquals(2, revealed.hintRequests)
        assertNull(revealed.activeHint)
    }
}
