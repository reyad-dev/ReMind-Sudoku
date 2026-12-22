package com.reyad.remind.engine.sudoku

/** Known puzzle and solution from docs/17. */
internal object Fixtures {
    val puzzle: List<Int> = digits(
        "530070000600195000098000060800060003400803001700020006060000280000419005000080079",
    )
    val solution: List<Int> = digits(
        "534678912672195348198342567859761423426853791713924856961537284287419635345286179",
    )

    private fun digits(text: String) = text.map { it.digitToInt() }
}

internal fun GridResult.grid(): Grid = (this as GridResult.Valid).grid
internal fun GridResult.problems(): List<GridProblem> = (this as GridResult.Invalid).problems
