package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateMaskTest {
    @Test
    fun `value v uses bit v minus 1`() {
        assertEquals(0b1, CandidateMask.of(1).bits)
        assertEquals(1 shl 15, CandidateMask.of(16).bits)
        assertEquals(0x1FF, CandidateMask.all(9).bits)
        assertEquals(0xFFFF, CandidateMask.all(16).bits)
    }

    @Test
    fun `set operations`() {
        val mask = CandidateMask.of(7, 2) + 9 - 2
        assertEquals(listOf(7, 9), mask.values())
        assertEquals(2, mask.count)
        assertEquals(mask, mask + 7)
        assertEquals(mask, mask - 1)
        assertTrue(7 in mask)
        assertFalse(2 in mask)
        assertTrue(CandidateMask.EMPTY.isEmpty)
    }

    @Test
    fun `values outside 1 to 16 are never members and cannot be added`() {
        listOf(-31, 0, 17, 33).forEach { value ->
            assertFalse(value in CandidateMask.all(16))
            assertThrows(IllegalArgumentException::class.java) { CandidateMask.of(value) }
        }
    }
}
