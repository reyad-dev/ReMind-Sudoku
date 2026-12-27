package com.reyad.remind.core.model

import kotlinx.coroutines.flow.Flow

public interface AppearanceRepository {
    public val themeMode: Flow<ThemeMode>
    public val digitStyle: Flow<DigitStyle>
    public val soundEffectsEnabled: Flow<Boolean>

    /** Persists [mode]. Throws [java.io.IOException] if it could not be saved. */
    public suspend fun setThemeMode(mode: ThemeMode)

    /** Persists [style]. Throws [java.io.IOException] if it could not be saved. */
    public suspend fun setDigitStyle(style: DigitStyle)

    /** Persists the sound effects preference. Throws [java.io.IOException] if saving fails. */
    public suspend fun setSoundEffectsEnabled(enabled: Boolean)
}
