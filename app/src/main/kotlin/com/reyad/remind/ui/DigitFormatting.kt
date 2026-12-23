package com.reyad.remind.ui

import androidx.compose.runtime.compositionLocalOf
import com.reyad.remind.core.model.DigitStyle

/** Display numeral preference for the UI and game board. Defaults to Western digits. */
val LocalDigitStyle = compositionLocalOf { DigitStyle.DEFAULT }
