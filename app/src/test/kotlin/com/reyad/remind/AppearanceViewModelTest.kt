package com.reyad.remind

import com.reyad.remind.core.model.AppearanceRepository
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceViewModelTest {
    private class FakeRepository : AppearanceRepository {
        override val themeMode = MutableStateFlow(ThemeMode.DEFAULT)
        override val digitStyle = MutableStateFlow(DigitStyle.DEFAULT)
        override val soundEffectsEnabled = MutableStateFlow(false)
        var failing = false

        override suspend fun setThemeMode(mode: ThemeMode) {
            if (failing) throw IOException("disk full")
            themeMode.value = mode
        }

        override suspend fun setDigitStyle(style: DigitStyle) {
            if (failing) throw IOException("disk full")
            digitStyle.value = style
        }

        override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
            if (failing) throw IOException("disk full")
            soundEffectsEnabled.value = enabled
        }
    }

    private val repository = FakeRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed save keeps the stored theme, reports it, and clears after a retry`() {
        val viewModel = AppearanceViewModel(repository)
        assertEquals(
            AppearanceUiState(ThemeMode.LIGHT, DigitStyle.WESTERN, saveFailed = false),
            viewModel.uiState.value,
        )

        repository.failing = true
        viewModel.selectTheme(ThemeMode.DARK)
        assertEquals(
            AppearanceUiState(ThemeMode.LIGHT, DigitStyle.WESTERN, saveFailed = true),
            viewModel.uiState.value,
        )

        repository.failing = false
        viewModel.selectTheme(ThemeMode.DARK)
        assertEquals(
            AppearanceUiState(ThemeMode.DARK, DigitStyle.WESTERN, saveFailed = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `digit style change persists and recovers from failed save`() {
        val viewModel = AppearanceViewModel(repository)
        assertEquals(DigitStyle.WESTERN, viewModel.uiState.value?.digitStyle)

        repository.failing = true
        viewModel.selectDigitStyle(DigitStyle.EASTERN_ARABIC)
        assertEquals(
            AppearanceUiState(ThemeMode.LIGHT, DigitStyle.WESTERN, saveFailed = true),
            viewModel.uiState.value,
        )

        repository.failing = false
        viewModel.selectDigitStyle(DigitStyle.EASTERN_ARABIC)
        assertEquals(
            AppearanceUiState(ThemeMode.LIGHT, DigitStyle.EASTERN_ARABIC, saveFailed = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `sound starts off and failed writes keep the previous choice`() {
        val viewModel = AppearanceViewModel(repository)
        assertEquals(false, viewModel.uiState.value?.soundEffectsEnabled)
        viewModel.setSoundEffectsEnabled(true)
        assertEquals(true, viewModel.uiState.value?.soundEffectsEnabled)

        repository.failing = true
        viewModel.setSoundEffectsEnabled(false)
        assertEquals(true, viewModel.uiState.value?.soundEffectsEnabled)
        assertEquals(true, viewModel.uiState.value?.saveFailed)

        repository.failing = false
        viewModel.setSoundEffectsEnabled(false)
        assertEquals(false, viewModel.uiState.value?.soundEffectsEnabled)
        assertEquals(false, viewModel.uiState.value?.saveFailed)
    }
}
