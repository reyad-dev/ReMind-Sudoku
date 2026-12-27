package com.reyad.remind.ui

import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.engine.sudoku.BoardUnit
import com.reyad.remind.engine.sudoku.Grid
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.UnitKind

/** A single accepted move's visual feedback. Identity distinguishes repeats after Undo. */
class SudokuCompletion internal constructor(
    val origin: Int,
    val digits: Map<Int, List<Int>>,
    val units: List<BoardUnit>,
)

internal fun sudokuCompletion(before: SudokuSessionState, after: SudokuSessionState): SudokuCompletion? {
    if (before.outcome != Outcome.ACTIVE ||
        after.outcome !in listOf(Outcome.ACTIVE, Outcome.COMPLETED) ||
        before.board == after.board
    ) return null

    val cells = 0 until after.spec.cellCount
    val origin = cells.first { before.board[it] != after.board[it] }
    val units = after.spec.units.filter { unit ->
        unit.kind != UnitKind.COLUMN &&
            unit.cells.all { after.board[it] == after.solution[it] } &&
            unit.cells.any { before.board[it] != after.solution[it] }
    }

    val digits = buildMap {
        for (digit in 1..after.spec.size) {
            val positions = cells.filter { after.solution[it] == digit }
            fun isComplete(board: Grid) = cells.all { (board[it] == digit) == (after.solution[it] == digit) }
            if (isComplete(after.board) && !isComplete(before.board)) put(digit, positions)
        }
    }
    return if (digits.isEmpty() && units.isEmpty()) null else SudokuCompletion(origin, digits, units)
}
