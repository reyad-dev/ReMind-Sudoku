package com.reyad.remind

import android.content.Context
import com.reyad.remind.core.model.AppLanguage

/** Uses SharedPreferences, not DataStore: the activity needs the value synchronously while it is being created. */
class LanguageStore(context: Context) {
    private val preferences = context.getSharedPreferences("language", Context.MODE_PRIVATE)

    val current: AppLanguage
        get() = AppLanguage.fromStorageKey(preferences.getString(KEY, null))

    /** Returns false if the choice could not be written. */
    fun save(language: AppLanguage): Boolean =
        preferences.edit().putString(KEY, language.storageKey).commit()

    private companion object {
        const val KEY = "app_language"
    }
}
