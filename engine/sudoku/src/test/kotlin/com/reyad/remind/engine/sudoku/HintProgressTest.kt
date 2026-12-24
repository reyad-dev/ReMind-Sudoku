package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HintProgressTest {
    /** A hint that only removes candidates used to come back unchanged, so the board never advanced. */
    @Test
    fun `following hints alone solves medium, hard and expert puzzles`() {
        listOf(Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT).forEach { tier ->
            (1L..5L).forEach { seed ->
                val puzzle = checkNotNull(BundledPuzzleBank().draw(BoardSpec.CLASSIC_9, tier, seed)).puzzle
                var state = SudokuReducer.initial(puzzle, RULES)
                var eliminations = 0
                val seen = mutableSetOf<Step>()
                while (state.outcome == Outcome.ACTIVE) {
                    state = reduce(state, SudokuAction.RequestHint)
                    val hint = state.activeHint!!
                    val step = (hint.content as HintContent.LogicalStep).step
                    assertTrue("$tier $seed repeats ${step.technique}", seen.add(step))
                    if (step.placements.isEmpty()) eliminations++
                    repeat(2) { state = reduce(state, SudokuAction.AdvanceHint(hint.sequenceId, hint.stateHash)) }
                    state = reduce(state, SudokuAction.ApplyHint(hint.sequenceId, hint.stateHash))
                }
                assertEquals(Outcome.COMPLETED, state.outcome)
                assertTrue("$tier $seed had no elimination", eliminations > 0)
            }
        }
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
