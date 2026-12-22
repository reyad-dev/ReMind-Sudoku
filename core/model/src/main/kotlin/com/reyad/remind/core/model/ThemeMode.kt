package com.reyad.remind.core.model

/** Appearance choice. [storageKey] is persisted and must stay stable. */
public enum class ThemeMode(public val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system"),
    ;

    public fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        SYSTEM -> systemInDarkTheme
    }

    public companion object {
        /** Light on first run, whatever the device theme is (ADR-002). */
        public val DEFAULT: ThemeMode = LIGHT

        /** Missing or unknown keys resolve to [DEFAULT]. */
        public fun fromStorageKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
