package com.reyad.remind.di

import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.reyad.remind.core.data.DataStoreAppearanceRepository
import com.reyad.remind.core.data.RoomSessionRepository
import com.reyad.remind.core.data.SessionRepository
import com.reyad.remind.core.data.db.MindGameResultDao
import com.reyad.remind.core.data.db.ReMindDatabase
import com.reyad.remind.core.gameapi.Clock
import com.reyad.remind.core.model.AppearanceRepository
import com.reyad.remind.engine.sudoku.BundledPuzzleBank
import com.reyad.remind.engine.sudoku.HintProvider
import com.reyad.remind.engine.sudoku.PuzzleCache
import com.reyad.remind.engine.sudoku.TieredPuzzleGenerator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    // A corrupt settings file resets preferences to defaults instead of blocking launch.
    @Provides
    @Singleton
    fun settingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("settings") }

    @Provides
    @Singleton
    fun appearanceRepository(dataStore: DataStore<Preferences>): AppearanceRepository =
        DataStoreAppearanceRepository(dataStore)

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ReMindDatabase =
        Room.databaseBuilder(context, ReMindDatabase::class.java, "remind.db")
            .addMigrations(ReMindDatabase.MIGRATION_1_2, ReMindDatabase.MIGRATION_2_3)
            .build()

    @Provides
    @Singleton
    fun sessionRepository(database: ReMindDatabase): SessionRepository =
        RoomSessionRepository(database)

    @Provides
    fun mindGameResultDao(database: ReMindDatabase): MindGameResultDao = database.mindGameResultDao()

    @Provides
    @Singleton
    fun clock(): Clock = object : Clock {
        override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()
        override fun utcNowMillis(): Long = System.currentTimeMillis()
    }

    @Provides
    @Singleton
    fun tieredPuzzleGenerator(): TieredPuzzleGenerator =
        TieredPuzzleGenerator(cache = PuzzleCache(), bundledBank = BundledPuzzleBank())

    @Provides
    @Singleton
    fun hintProvider(): HintProvider = HintProvider()
}
