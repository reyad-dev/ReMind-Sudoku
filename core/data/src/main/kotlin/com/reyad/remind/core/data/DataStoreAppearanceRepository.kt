package com.reyad.remind.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.reyad.remind.core.model.AppearanceRepository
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

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.storageKey }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
