package com.reyad.remind.core.model

import kotlinx.coroutines.flow.Flow

public interface AppearanceRepository {
    public val themeMode: Flow<ThemeMode>
    public val digitStyle: Flow<DigitStyle>

    /** Persists [mode]. Throws [java.io.IOException] if it could not be saved. */
    public suspend fun setThemeMode(mode: ThemeMode)

    /** Persists [style]. Throws [java.io.IOException] if it could not be saved. */
    public suspend fun setDigitStyle(style: DigitStyle)
}
