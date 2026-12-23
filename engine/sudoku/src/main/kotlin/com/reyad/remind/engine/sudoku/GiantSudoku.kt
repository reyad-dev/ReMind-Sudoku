package com.reyad.remind.engine.sudoku

/**
 * Display symbol mapping for classic boards up to 16×16.
 * 1..9 map to '1'..'9'; 10..16 map to 'A'..'G'.
 * Canonical storage stays integer 0..size.
 */
public object SudokuSymbols {
    public fun label(value: Int, size: Int = 16): String {
        require(value in 1..size) { "Value $value out of range 1..$size" }
        return if (value <= 9) value.toString() else ('A'.code + (value - 10)).toChar().toString()
    }

    public fun parse(symbol: String, size: Int = 16): Int? {
        if (symbol.length != 1) return null
        val ch = symbol[0].uppercaseChar()
        val value = when (ch) {
            in '1'..'9' -> ch - '0'
            in 'A'..'G' -> 10 + (ch - 'A')
            else -> return null
        }
        return value.takeIf { it in 1..size }
    }
}

/**
 * Size-specific difficulty tiers enabled for classic 16×16 (4×4 regions).
 * Early Giant tiers are intentionally restricted to verified fast logical bands (docs/04).
 */
public val Difficulty.Companion.ENABLED_CLASSIC_16: List<Difficulty>
    get() = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)

/** Classic 16×16 board specification with 4×4 regions. */
public fun BoardSpec.Companion.classic16(): BoardSpec = classic(boxRows = 4, boxCols = 4)
