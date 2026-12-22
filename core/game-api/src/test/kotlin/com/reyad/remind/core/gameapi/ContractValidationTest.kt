package com.reyad.remind.core.gameapi

import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ContractValidationTest {
    private val rules = SessionRules("classic", CheckPolicy.SOLUTION, 3, autoCleanNotes = true, hintsAllowed = true)
    private val request = PuzzleRequest("classic", 9, "easy", seed = 1L, generatorVersion = 1)

    @Test
    fun `null mistake limit means unlimited and is valid without checking`() {
        assertNull(rules.copy(checkPolicy = CheckPolicy.OFF, mistakeLimit = null).mistakeLimit)
    }

    @Test
    fun `rejects impossible session rules`() {
        assertThrows(IllegalArgumentException::class.java) { rules.copy(mistakeLimit = 0) }
        assertThrows(IllegalArgumentException::class.java) { rules.copy(checkPolicy = CheckPolicy.OFF) }
        assertThrows(IllegalArgumentException::class.java) { rules.copy(modeId = " ") }
    }

    @Test
    fun `rejects malformed puzzle requests`() {
        assertThrows(IllegalArgumentException::class.java) { request.copy(size = 0) }
        assertThrows(IllegalArgumentException::class.java) { request.copy(rulesetId = "") }
        assertThrows(IllegalArgumentException::class.java) { request.copy(difficultyId = "") }
        assertThrows(IllegalArgumentException::class.java) { request.copy(generatorVersion = 0) }
    }
}
