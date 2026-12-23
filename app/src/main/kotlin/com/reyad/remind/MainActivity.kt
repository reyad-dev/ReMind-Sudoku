package com.reyad.remind

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reyad.remind.core.designsystem.ReMindTheme
import com.reyad.remind.ui.ReMindApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val appearance: AppearanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars(dark = false)
        setContent {
            val state by appearance.uiState.collectAsStateWithLifecycle()
            state?.let { current ->
                val dark = current.themeMode.isDark(isSystemInDarkTheme())
                LaunchedEffect(dark) { applySystemBars(dark) }
                ReMindTheme(darkTheme = dark) {
                    ReMindApp(
                        appearance = current,
                        onSelectTheme = appearance::selectTheme,
                        onSelectDigitStyle = appearance::selectDigitStyle,
                    )
                }
            }
        }
    }

    /** Bar icons follow the app theme, which can differ from the device theme. */
    private fun applySystemBars(dark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
