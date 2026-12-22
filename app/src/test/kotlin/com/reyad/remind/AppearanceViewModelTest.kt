package com.reyad.remind

import com.reyad.remind.core.model.AppearanceRepository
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
        var failing = false

        override suspend fun setThemeMode(mode: ThemeMode) {
            if (failing) throw IOException("disk full")
            themeMode.value = mode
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
        assertEquals(AppearanceUiState(ThemeMode.LIGHT, saveFailed = false), viewModel.uiState.value)

        repository.failing = true
        viewModel.selectTheme(ThemeMode.DARK)
        assertEquals(AppearanceUiState(ThemeMode.LIGHT, saveFailed = true), viewModel.uiState.value)

        repository.failing = false
        viewModel.selectTheme(ThemeMode.DARK)
        assertEquals(AppearanceUiState(ThemeMode.DARK, saveFailed = false), viewModel.uiState.value)
    }
}
