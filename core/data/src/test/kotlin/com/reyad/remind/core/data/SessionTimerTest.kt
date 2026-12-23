package com.reyad.remind.core.data

import com.reyad.remind.core.gameapi.Clock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeClock(
    var elapsed: Long = 1000L,
    var utcNow: Long = 1_700_000_000_000L,
) : Clock {
    override fun elapsedMillis(): Long = elapsed
    override fun utcNowMillis(): Long = utcNow
}

class SessionTimerTest {
    @Test
    fun `inactive and paused time is never counted`() {
        val clock = FakeClock(elapsed = 1_000L)
        val timer = SessionTimer(clock)

        clock.elapsed = 10_000L
        assertEquals(0L, timer.currentActiveMs())

        timer.onResume()
        clock.elapsed = 14_000L
        assertEquals(4_000L, timer.currentActiveMs())
        assertEquals(4_000L, timer.onPause())

        // Time passes while paused.
        clock.elapsed = 60_000L
        assertEquals(4_000L, timer.currentActiveMs())

        timer.onResume()
        clock.elapsed = 63_000L
        assertEquals(7_000L, timer.onPause())
    }

    @Test
    fun `wall clock shifts do not affect elapsed time`() {
        val clock = FakeClock(elapsed = 5_000L, utcNow = 1_700_000_000_000L)
        val timer = SessionTimer(clock)
        timer.onResume()

        // Jump wall clock forward by a day and backward by a year.
        clock.utcNow += 86_400_000L
        clock.elapsed += 2_500L
        assertEquals(2_500L, timer.currentActiveMs())

        clock.utcNow -= 365L * 86_400_000L
        clock.elapsed += 1_500L
        assertEquals(4_000L, timer.onPause())
    }

    @Test
    fun `five second checkpoint triggers and resets anchor`() {
        val clock = FakeClock(elapsed = 0L)
        val timer = SessionTimer(clock)
        timer.onResume()

        clock.elapsed = 4_999L
        assertFalse(timer.shouldCheckpoint())

        clock.elapsed = 5_000L
        assertTrue(timer.shouldCheckpoint())
        assertEquals(5_000L, timer.checkpoint())
        assertFalse(timer.shouldCheckpoint())

        clock.elapsed = 10_200L
        assertTrue(timer.shouldCheckpoint())
        assertEquals(10_200L, timer.checkpoint())
    }

    @Test
    fun `reboot or negative elapsed delta never subtracts time`() {
        val clock = FakeClock(elapsed = 50_000L)
        val timer = SessionTimer(clock, initialAccumulatedMs = 12_000L)
        timer.onResume()

        // Simulated reboot resetting monotonic clock to 100ms.
        clock.elapsed = 100L
        assertEquals(12_000L, timer.currentActiveMs())
        assertEquals(12_000L, timer.onPause())
    }

    @Test
    fun `restore after force-stop recovers only committed accumulated time`() {
        val clock = FakeClock(elapsed = 200_000L)
        val timer = SessionTimer(clock)
        timer.restore(savedActiveMs = 18_000L)
        assertFalse(timer.isRunning)
        assertEquals(18_000L, timer.currentActiveMs())

        timer.onResume()
        clock.elapsed = 202_000L
        assertEquals(20_000L, timer.onPause())
    }
}
