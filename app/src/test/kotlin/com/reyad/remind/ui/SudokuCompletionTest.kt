package com.reyad.remind.ui

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.sudoku.BoardSpec
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.engine.sudoku.Grid
import com.reyad.remind.engine.sudoku.GridResult
import com.reyad.remind.engine.sudoku.SudokuAction
import com.reyad.remind.engine.sudoku.SudokuReducer
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.UnitKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuCompletionTest {
    private val spec = BoardSpec.CLASSIC_9
    private val solution = (Grid.of(spec, List(spec.cellCount) { cell ->
        val row = cell / 9
        (row * 3 + row / 3 + cell % 9) % 9 + 1
    }) as GridResult.Valid).grid
    private val rules = SessionRules("classic", CheckPolicy.SOLUTION, 3, true, true)

    @Test
    fun detectsEveryMilestoneOnOneMoveAndIgnoresExistingOnes() {
        val before = sessionWithBlanks(0, 40)
        val after = move(before, SudokuAction.Place(0, solution[0]))
        val completion = checkNotNull(sudokuCompletion(before, after))

        assertEquals(0, completion.origin)
        assertEquals(setOf(solution[0]), completion.digits.keys)
        assertEquals(9, completion.digits.getValue(solution[0]).size)
        assertEquals(listOf(UnitKind.ROW to 0, UnitKind.REGION to 0), completion.units.map { it.kind to it.index })
        assertNull(sudokuCompletion(after, move(after, SudokuAction.Select(1))))
        assertEquals(Outcome.COMPLETED, move(after, SudokuAction.Place(40, solution[40])).outcome)
    }

    @Test
    fun rejectsWrongEntriesAndNotesAndAllowsRedoToCelebrateAgain() {
        val before = sessionWithBlanks(0, 40)
        val wrong = move(before, SudokuAction.Place(0, solution[1]))
        assertNull(sudokuCompletion(before, wrong))
        assertNull(sudokuCompletion(before, move(before, SudokuAction.ToggleNote(0, solution[0]))))

        val correct = move(wrong, SudokuAction.Place(0, solution[0]))
        val first = checkNotNull(sudokuCompletion(wrong, correct))
        val undone = move(correct, SudokuAction.Undo)
        assertNull(sudokuCompletion(correct, undone))
        val repeated = checkNotNull(sudokuCompletion(undone, move(undone, SudokuAction.Redo)))
        assertEquals(first.digits, repeated.digits)
        assertEquals(first.units, repeated.units)
        assertNotSame(first, repeated)
    }

    @Test
    fun everyShippedDifficultyHasItsOwnVictoryStyle() {
        val styles = Difficulty.ENABLED_CLASSIC_9.map { it.victoryStyle() }
        assertEquals(Difficulty.ENABLED_CLASSIC_9.size, styles.distinct().size)
        assertTrue(styles.zipWithNext().all { (first, second) -> first.durationMs < second.durationMs })
    }

    private fun sessionWithBlanks(vararg blanks: Int): SudokuSessionState {
        val givens = blanks.fold(solution) { grid, cell -> grid.with(cell, 0) }
        return SudokuSessionState(givens, solution, givens, rules, selectedCell = blanks.first())
    }

    private fun move(session: SudokuSessionState, action: SudokuAction) =
        (SudokuReducer.reduce(session, action) as ActionResult.Accepted).state
}
