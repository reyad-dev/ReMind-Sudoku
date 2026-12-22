package com.reyad.remind.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GameIdTest {
    @Test
    fun `accepts stable lowercase ids`() {
        assertEquals("code_breaker2", GameId("code_breaker2").value)
    }

    @Test
    fun `rejects malformed ids`() {
        listOf("", "Sudoku", "2048", "a b", "a".repeat(33)).forEach { id ->
            assertThrows(IllegalArgumentException::class.java) { GameId(id) }
        }
    }
}
