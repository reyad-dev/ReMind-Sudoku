package com.reyad.remind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyad.remind.core.model.AppearanceRepository
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

data class AppearanceUiState(
    val themeMode: ThemeMode,
    val digitStyle: DigitStyle = DigitStyle.DEFAULT,
    val saveFailed: Boolean = false,
    val soundEffectsEnabled: Boolean = false,
)

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val repository: AppearanceRepository,
) : ViewModel() {
    private val saveFailed = MutableStateFlow(false)

    /** Null until the stored choice is read, so content is never drawn in the wrong theme. */
    val uiState: StateFlow<AppearanceUiState?> =
        combine(repository.themeMode, repository.digitStyle, saveFailed, repository.soundEffectsEnabled, ::AppearanceUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun selectTheme(mode: ThemeMode) = savePreference { repository.setThemeMode(mode) }

    fun selectDigitStyle(style: DigitStyle) = savePreference { repository.setDigitStyle(style) }

    fun setSoundEffectsEnabled(enabled: Boolean) = savePreference { repository.setSoundEffectsEnabled(enabled) }

    private fun savePreference(write: suspend () -> Unit) {
        viewModelScope.launch {
            saveFailed.value = try {
                write()
                false
            } catch (_: IOException) {
                true
            }
        }
    }
}
