package com.reyad.remind.engine.sudoku

/** Set of values 1..16 packed in an Int: value v is bit v-1. */
@JvmInline
public value class CandidateMask(public val bits: Int) {
    public val count: Int get() = Integer.bitCount(bits)
    public val isEmpty: Boolean get() = bits == 0

    public operator fun contains(value: Int): Boolean =
        value in 1..BoardSpec.MAX_SIZE && bits and (1 shl (value - 1)) != 0

    public operator fun plus(value: Int): CandidateMask = CandidateMask(bits or bit(value))
    public operator fun minus(value: Int): CandidateMask = CandidateMask(bits and bit(value).inv())

    /** Values in ascending order. */
    public fun values(): List<Int> = (1..BoardSpec.MAX_SIZE).filter { it in this }

    public companion object {
        public val EMPTY: CandidateMask = CandidateMask(0)

        public fun all(size: Int): CandidateMask {
            require(size in 1..BoardSpec.MAX_SIZE) { "Unsupported size: $size" }
            return CandidateMask((1 shl size) - 1)
        }

        public fun of(vararg values: Int): CandidateMask = values.fold(EMPTY, CandidateMask::plus)

        private fun bit(value: Int): Int {
            require(value in 1..BoardSpec.MAX_SIZE) { "Value out of range: $value" }
            return 1 shl (value - 1)
        }
    }
}
