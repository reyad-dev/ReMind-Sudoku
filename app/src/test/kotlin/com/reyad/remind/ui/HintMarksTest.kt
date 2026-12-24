package com.reyad.remind.ui

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.sudoku.BoardSpec
import com.reyad.remind.engine.sudoku.BundledPuzzleBank
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.engine.sudoku.HintContent
import com.reyad.remind.engine.sudoku.SudokuAction
import com.reyad.remind.engine.sudoku.SudokuReducer
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.Technique
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HintMarksTest {
    @Test
    fun `signs are true at every hint and the answer waits for the last stage`() {
        val techniques = mutableSetOf<Technique>()
        (1L..6L).forEach { seed ->
            val puzzle = checkNotNull(BundledPuzzleBank().draw(BoardSpec.CLASSIC_9, Difficulty.HARD, seed)).puzzle
            var state = SudokuReducer.initial(puzzle, RULES)
            while (state.outcome == Outcome.ACTIVE) {
                state = reduce(state, SudokuAction.RequestHint)
                val hint = state.activeHint!!
                val step = (hint.content as HintContent.LogicalStep).step
                techniques += step.technique
                val advance = SudokuAction.AdvanceHint(hint.sequenceId, hint.stateHash)

                val where = state.hintMarks()
                assertEquals(HintMarks(focus = where.focus), where)
                state = reduce(state, advance)
                val rule = state.hintMarks()
                assertTrue(rule.answer.isEmpty() && rule.struck.isEmpty() && rule.result.isEmpty())
                state = reduce(state, advance)
                val marks = state.hintMarks()

                marks.answer.forEach { (cell, value) -> assertEquals(puzzle.solution[cell], value) }
                marks.struck.forEach { (cell, values) -> assertFalse(puzzle.solution[cell] in values) }
                assertEquals(step.placements.isEmpty(), marks.struck.isNotEmpty())
                if (step.technique == Technique.HIDDEN_SINGLE) {
                    val target = step.placements.single()
                    assertEquals(step.premises.map { it.cell }.toSet() - target.cell, marks.crossed)
                    marks.crossed.forEach { assertFalse(puzzle.solution[it] == target.value) }
                    marks.links.forEach { (from, to) ->
                        assertEquals(target.value, state.board[from])
                        assertTrue(to in state.spec.peers(from) && to in marks.crossed)
                    }
                    assertEquals(marks.links.size, marks.links.map { it.to }.toSet().size)
                }
                state = reduce(state, SudokuAction.ApplyHint(hint.sequenceId, hint.stateHash))
            }
        }
        assertTrue(techniques.containsAll(listOf(Technique.HIDDEN_SINGLE, Technique.LOCKED_CANDIDATES)))
    }

    private fun reduce(state: SudokuSessionState, action: SudokuAction): SudokuSessionState =
        (SudokuReducer.reduce(state, action) as ActionResult.Accepted).state

    private companion object {
        val RULES = SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = 3,
            autoCleanNotes = true,
            hintsAllowed = true,
        )
    }
}
