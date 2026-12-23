package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeHistoryTest {
    private val game = GameId("kakuro")

    private fun round(day: Long, correct: Int = 1, completed: Boolean = true, attempts: Int = 1) =
        PracticeRecord(game, day, completed, attempts, correct)

    private fun nextReview(vararg rounds: PracticeRecord) =
        PracticeHistory.summarize(rounds.toList(), today = 1_000L).getValue(game).nextReviewDay

    @Test
    fun `reviews on time stretch from 1 to 3 to 7 to 14 days`() {
        assertEquals(101L, nextReview(round(100)))
        assertEquals(104L, nextReview(round(100), round(101)))
        assertEquals(111L, nextReview(round(100), round(101), round(104)))
        assertEquals(125L, nextReview(round(100), round(101), round(104), round(111)))
        assertEquals(139L, nextReview(round(100), round(101), round(104), round(111), round(125)))
    }

    @Test
    fun `a miss repeats the next day and restarts the sequence`() {
        val miss = round(104, correct = 0)
        assertEquals(105L, nextReview(round(100), round(101), miss))
        assertEquals(108L, nextReview(round(100), round(101), miss, round(105)))
    }

    @Test
    fun `playing early does not lengthen the interval`() {
        assertEquals(104L, nextReview(round(100), round(101), round(102), round(103)))
    }

    @Test
    fun `the last round of a day decides it`() {
        assertEquals(101L, nextReview(round(100, correct = 0), round(100)))
        assertEquals(104L, nextReview(round(100), round(101, correct = 0), round(101)))
    }

    @Test
    fun `rounds from today are left out so the plan stays put`() {
        val summary = PracticeHistory.summarize(listOf(round(99), round(100)), today = 100L)
        assertEquals(1, summary.getValue(game).practiceCount)
        assertTrue(PracticeHistory.summarize(listOf(round(100)), today = 100L).isEmpty())
    }

    @Test
    fun `passing needs completion and four in five correct`() {
        assertTrue(round(1, correct = 8, attempts = 10).passed)
        assertFalse(round(1, correct = 7, attempts = 10).passed)
        assertFalse(round(1, correct = 10, attempts = 10, completed = false).passed)
        assertTrue(round(1, correct = 0, attempts = 0).passed)
    }
}
