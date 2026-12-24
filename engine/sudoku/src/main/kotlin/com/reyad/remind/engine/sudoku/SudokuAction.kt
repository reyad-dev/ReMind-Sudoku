package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.model.GameId

public val SUDOKU_GAME_ID: GameId = GameId("sudoku")

/** Player intents. Cells are zero-based and row-major; the reducer validates bounds. */
public sealed interface SudokuAction {
    public data class Select(val cell: Int?) : SudokuAction
    public data class Place(val cell: Int, val value: Int) : SudokuAction
    public data class ToggleNote(val cell: Int, val value: Int) : SudokuAction
    public data class Erase(val cell: Int) : SudokuAction
    public data object Undo : SudokuAction
    public data object Redo : SudokuAction
    public data object Pause : SudokuAction
    public data object Resume : SudokuAction
    public data object ContinuePractice : SudokuAction
    public data object Abandon : SudokuAction
    public data object RequestHint : SudokuAction
    public data object DismissHint : SudokuAction
    public data class AdvanceHint(val expectedSequenceId: Long, val expectedStateHash: Long) : SudokuAction
    public data class ApplyHint(val expectedSequenceId: Long, val expectedStateHash: Long) : SudokuAction
    public data class RevealCell(val cell: Int) : SudokuAction
}
