package com.reyad.remind.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.reyad.remind.core.model.AppearanceRepository
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreAppearanceRepository(
    private val dataStore: DataStore<Preferences>,
) : AppearanceRepository {
    override val themeMode: Flow<ThemeMode> = dataStore.data
        .map { ThemeMode.fromStorageKey(it[THEME_MODE]) }
        .distinctUntilChanged()

    override val digitStyle: Flow<DigitStyle> = dataStore.data
        .map { DigitStyle.fromStorageKey(it[DIGIT_STYLE]) }
        .distinctUntilChanged()

    override val soundEffectsEnabled: Flow<Boolean> = dataStore.data
        .map { it[SOUND_EFFECTS] ?: false }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.storageKey }
    }

    override suspend fun setDigitStyle(style: DigitStyle) {
        dataStore.edit { it[DIGIT_STYLE] = style.storageKey }
    }

    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        dataStore.edit { it[SOUND_EFFECTS] = enabled }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DIGIT_STYLE = stringPreferencesKey("digit_style")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
    }
}
