package com.reyad.remind.ui.mindgames

import com.reyad.remind.engine.mindgames.extended.KakuroSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedKakuroTest {
    @Test
    fun everyBuiltInPuzzleHasOneSolutionAndMatchesItsClues() {
        for (puzzle in curatedKakuroPuzzles) {
            assertEquals(1, KakuroSolver.countSolutions(puzzle))
            val board = IntArray(puzzle.rows * puzzle.cols)
            puzzle.solution.forEach { (cell, value) -> board[cell] = value }
            assertTrue(puzzle.runs.all { it.isSatisfied(board) })
        }
    }
}
