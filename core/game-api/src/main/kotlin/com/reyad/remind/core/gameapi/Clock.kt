package com.reyad.remind.core.gameapi

/** Injected clock separating monotonic elapsed timing from UTC wall time. */
public interface Clock {
    /** Monotonic milliseconds (e.g. elapsedRealtime on Android). Safe for active-play duration. */
    public fun elapsedMillis(): Long

    /** Wall-clock UTC epoch milliseconds (e.g. System.currentTimeMillis). */
    public fun utcNowMillis(): Long
}
