package com.reyad.remind.ui

import com.reyad.remind.ui.mindgames.MiniGameCategory
import com.reyad.remind.ui.mindgames.MiniGameId
import org.junit.Assert.assertEquals
import org.junit.Test

class GamesForDayTest {
    @Test
    fun `every day offers one game from each category`() {
        for (day in -40L..40L) {
            assertEquals(MiniGameCategory.entries, gamesForDay(day).map { it.category })
        }
    }

    @Test
    fun `every game comes up over time`() {
        assertEquals(MiniGameId.entries.toSet(), (0L until 30L).flatMap(::gamesForDay).toSet())
    }
}
