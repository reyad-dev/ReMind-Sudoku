package com.reyad.remind.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

// Runs on Android: on a Windows JVM the Android DataStore artifact cannot replace an existing file.
@RunWith(AndroidJUnit4::class)
class DataStoreAppearanceRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)

    /** Opens a fresh DataStore on [file] and closes it afterwards, like a process restart. */
    private suspend fun <T> withRepository(file: File, block: suspend (DataStoreAppearanceRepository) -> T): T {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }
        return try {
            block(DataStoreAppearanceRepository(store))
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun cleanInstallIsLight() = runBlocking<Unit> {
        val file = File(folder.root, "clean.preferences_pb")
        assertEquals(ThemeMode.LIGHT, withRepository(file) { it.themeMode.first() })
    }

    @Test
    fun choiceSurvivesReopeningTheStore() = runBlocking<Unit> {
        val file = File(folder.root, "saved.preferences_pb")
        ThemeMode.entries.reversed().forEach { mode ->
            withRepository(file) { it.setThemeMode(mode) }
            assertEquals(mode, withRepository(file) { it.themeMode.first() })
        }
    }

    @Test
    fun cleanInstallUsesWesternDigits() = runBlocking<Unit> {
        val file = File(folder.root, "clean_digits.preferences_pb")
        assertEquals(DigitStyle.WESTERN, withRepository(file) { it.digitStyle.first() })
    }

    @Test
    fun digitStyleSurvivesReopeningTheStore() = runBlocking<Unit> {
        val file = File(folder.root, "saved_digits.preferences_pb")
        DigitStyle.entries.reversed().forEach { style ->
            withRepository(file) { it.setDigitStyle(style) }
            assertEquals(style, withRepository(file) { it.digitStyle.first() })
        }
    }

    @Test
    fun soundEffectsStartOffAndPersistAcrossReopening() = runBlocking<Unit> {
        val file = File(folder.root, "sound.preferences_pb")
        assertEquals(false, withRepository(file) { it.soundEffectsEnabled.first() })
        for (enabled in listOf(true, false)) {
            withRepository(file) { it.setSoundEffectsEnabled(enabled) }
            assertEquals(enabled, withRepository(file) { it.soundEffectsEnabled.first() })
        }
    }
}
