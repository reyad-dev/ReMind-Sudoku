package com.reyad.remind.core.gameapi

/**
 * SplitMix64 generator with a fixed algorithm, so a seed gives the same puzzle on every platform and
 * Kotlin version. Changing its output requires a new generator version. Not for security use, and not
 * thread-safe.
 */
public class SeededRandom(seed: Long) {
    private var state = seed

    public fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** Uniform value in 0 until [bound]. */
    public fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        while (true) {
            val bits = nextLong() ushr 1
            val value = bits % bound
            // Overflow means bits fell in the last, incomplete range; retry to avoid bias.
            if (bits - value + (bound - 1) >= 0) return value.toInt()
        }
    }

    /** Fisher-Yates shuffle in place. */
    public fun shuffle(items: IntArray) {
        for (i in items.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val swap = items[i]
            items[i] = items[j]
            items[j] = swap
        }
    }
}
