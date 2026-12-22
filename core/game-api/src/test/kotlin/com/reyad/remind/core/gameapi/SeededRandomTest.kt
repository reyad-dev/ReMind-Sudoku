package com.reyad.remind.core.gameapi

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SeededRandomTest {
    @Test
    fun `matches published SplitMix64 vectors`() {
        val zero = SeededRandom(0)
        assertEquals(
            listOf("e220a8397b1dcdaf", "6e789e6aa1b965f4", "06c45d188009454f"),
            List(3) { "%016x".format(zero.nextLong()) },
        )
        val other = SeededRandom(1234567)
        assertEquals(
            listOf("6457827717110365317", "3203168211198807973"),
            List(2) { other.nextLong().toULong().toString() },
        )
    }

    @Test
    fun `bounded values cover the range evenly`() {
        val random = SeededRandom(7)
        val counts = IntArray(9)
        repeat(90_000) { counts[random.nextInt(9)]++ }
        assertTrue(counts.toList().toString(), counts.all { it in 9_500..10_500 })
        assertThrows(IllegalArgumentException::class.java) { random.nextInt(0) }
    }

    @Test
    fun `shuffle is a repeatable permutation`() {
        fun shuffled(seed: Long) = IntArray(81) { it }.also { SeededRandom(seed).shuffle(it) }
        assertArrayEquals(shuffled(3), shuffled(3))
        assertEquals((0 until 81).toList(), shuffled(3).sorted())
        assertTrue(!shuffled(3).contentEquals(shuffled(4)))
    }
}
