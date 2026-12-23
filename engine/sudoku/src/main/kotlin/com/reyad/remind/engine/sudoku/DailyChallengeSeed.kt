package com.reyad.remind.engine.sudoku

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Deterministic Daily Challenge seed & UTC date helper (M2-06, docs/10).
 * Always derived from injected UTC epoch millis so tests and clock boundaries are exact.
 */
public object DailyChallengeSeed {
    public const val CHALLENGE_VERSION: Int = 1
    private val ISO_UTC_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /** Returns canonical ISO UTC date string (`YYYY-MM-DD`) for [wallClockMillis]. */
    public fun utcDate(wallClockMillis: Long): String =
        Instant.ofEpochMilli(wallClockMillis).atZone(ZoneOffset.UTC).toLocalDate().format(ISO_UTC_DATE)

    /**
     * Platform-independent 64-bit FNV-1a seed from canonical `utcDate` and `challengeVersion`.
     * Never uses JVM `String.hashCode()`.
     */
    public fun seedFor(utcDate: String, challengeVersion: Int = CHALLENGE_VERSION): Long {
        val canonical = "remind-daily-v$challengeVersion:$utcDate"
        var hash = -0x340d631b7bdddcdbL
        for (ch in canonical) {
            hash = (hash xor ch.code.toLong()) * 0x100000001b3L
        }
        return hash
    }

    /** Difficulty rotation by day of month, always within verified 9×9 tiers. */
    public fun difficultyFor(utcDate: String): Difficulty {
        val day = utcDate.substringAfterLast('-').toIntOrNull() ?: 1
        return when (day % 7) {
            0 -> Difficulty.EXPERT
            1 -> Difficulty.EASY
            2 -> Difficulty.MEDIUM
            3 -> Difficulty.MEDIUM
            4 -> Difficulty.HARD
            5 -> Difficulty.HARD
            else -> Difficulty.EXPERT
        }
    }
}
