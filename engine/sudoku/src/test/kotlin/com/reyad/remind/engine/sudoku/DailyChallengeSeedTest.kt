package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailyChallengeSeedTest {
    @Test
    fun `utc date handles midnight boundary accurately`() {
        // 2026-12-23T23:59:59.999Z -> 2026-12-23
        assertEquals("2026-12-23", DailyChallengeSeed.utcDate(1798070399999L))
        // 2026-12-24T00:00:00.000Z -> 2026-12-24
        assertEquals("2026-12-24", DailyChallengeSeed.utcDate(1798070400000L))
    }

    @Test
    fun `golden seeds are deterministic and sensitive to date and version`() {
        val s1 = DailyChallengeSeed.seedFor("2026-12-23", challengeVersion = 1)
        val s2 = DailyChallengeSeed.seedFor("2026-12-23", challengeVersion = 1)
        val sNextDay = DailyChallengeSeed.seedFor("2026-12-24", challengeVersion = 1)
        val sNextVer = DailyChallengeSeed.seedFor("2026-12-23", challengeVersion = 2)

        assertEquals(s1, s2)
        assertNotEquals(s1, sNextDay)
        assertNotEquals(s1, sNextVer)
        assertEquals(Difficulty.MEDIUM, DailyChallengeSeed.difficultyFor("2026-12-23"))
    }
}
