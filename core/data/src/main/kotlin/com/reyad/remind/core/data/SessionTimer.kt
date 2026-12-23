package com.reyad.remind.core.data

import com.reyad.remind.core.gameapi.Clock

/**
 * Tracks active play time using a monotonic [Clock].
 * Wall-clock shifts, pauses, backgrounding, loading, and reboot discontinuities are never counted.
 */
class SessionTimer(
    private val clock: Clock,
    initialAccumulatedMs: Long = 0L,
) {
    var accumulatedMs: Long = initialAccumulatedMs.coerceAtLeast(0L)
        private set

    private var activeAnchorMs: Long? = null
    private var lastCheckpointElapsedMs: Long? = null

    val isRunning: Boolean
        get() = activeAnchorMs != null

    /** Starts counting active time using the monotonic clock. No-op if already running. */
    fun onResume() {
        if (activeAnchorMs != null) return
        val now = clock.elapsedMillis()
        activeAnchorMs = now
        lastCheckpointElapsedMs = now
    }

    /** Stops counting active time and returns the committed total in milliseconds. */
    fun onPause(): Long {
        val anchor = activeAnchorMs ?: return accumulatedMs
        val delta = (clock.elapsedMillis() - anchor).coerceAtLeast(0L)
        accumulatedMs += delta
        activeAnchorMs = null
        lastCheckpointElapsedMs = null
        return accumulatedMs
    }

    /** Returns the current live elapsed time without mutating committed [accumulatedMs]. */
    fun currentActiveMs(): Long {
        val anchor = activeAnchorMs ?: return accumulatedMs
        val delta = (clock.elapsedMillis() - anchor).coerceAtLeast(0L)
        return accumulatedMs + delta
    }

    /** True when the timer is running and at least [CHECKPOINT_INTERVAL_MS] passed since the last checkpoint. */
    fun shouldCheckpoint(): Boolean {
        val last = lastCheckpointElapsedMs ?: return false
        return (clock.elapsedMillis() - last) >= CHECKPOINT_INTERVAL_MS
    }

    /** Commits current elapsed time into [accumulatedMs] and resets the checkpoint anchor. */
    fun checkpoint(): Long {
        val anchor = activeAnchorMs ?: return accumulatedMs
        val now = clock.elapsedMillis()
        val delta = (now - anchor).coerceAtLeast(0L)
        accumulatedMs += delta
        activeAnchorMs = now
        lastCheckpointElapsedMs = now
        return accumulatedMs
    }

    /** Restores only the committed [savedActiveMs] after force-stop or rotation. */
    fun restore(savedActiveMs: Long) {
        accumulatedMs = savedActiveMs.coerceAtLeast(0L)
        activeAnchorMs = null
        lastCheckpointElapsedMs = null
    }

    companion object {
        const val CHECKPOINT_INTERVAL_MS: Long = 5_000L
    }
}
