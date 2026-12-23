package com.reyad.remind.core.model

/**
 * Persisted user preferences for gameplay and accessibility (M2-08, docs/08).
 * Haptics and audio default to OFF per specification.
 * Note: changes apply to NEW sessions only; active session rule snapshots stay immutable.
 */
public data class GameplaySettings(
    val autoCleanNotes: Boolean = true,
    val defaultMistakeLimit: Int? = DEFAULT_MISTAKE_LIMIT,
    val hapticsEnabled: Boolean = false,
    val audioEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val highlightSameDigits: Boolean = true,
) {
    init {
        if (defaultMistakeLimit != null) {
            require(defaultMistakeLimit in 1..10) {
                "defaultMistakeLimit must be null (Zen) or 1..10, got $defaultMistakeLimit"
            }
        }
    }

    public companion object {
        public const val DEFAULT_MISTAKE_LIMIT: Int = 3
        public val DEFAULT: GameplaySettings = GameplaySettings()
    }
}
