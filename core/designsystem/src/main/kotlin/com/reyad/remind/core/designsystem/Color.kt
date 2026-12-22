package com.reyad.remind.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF172033),
    secondary = Color(0xFF087F72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE5FF),
    onSecondaryContainer = Color(0xFF172033),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFEEF1F8),
    onSurfaceVariant = Color(0xFF536078),
    surfaceContainer = Color(0xFFFFFFFF),
    outline = Color(0xFF8792A6),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF36456A),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF10141E),
    secondaryContainer = Color(0xFF36456A),
    onSecondaryContainer = Color(0xFFF1F5F9),
    background = Color(0xFF10141E),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF191F2D),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF232B3B),
    onSurfaceVariant = Color(0xFFB6C1D5),
    surfaceContainer = Color(0xFF191F2D),
    outline = Color(0xFF78869E),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF10141E),
)

/** Puzzle board colors, which have no Material role. */
@Immutable
public data class BoardColors(
    val given: Color,
    val entered: Color,
    val cell: Color,
    val peer: Color,
    val same: Color,
    val selected: Color,
    val majorLine: Color,
    val minorLine: Color,
    val errorFill: Color,
)

internal val LightBoardColors = BoardColors(
    given = Color(0xFF172033),
    entered = Color(0xFF3730A3),
    cell = Color(0xFFFFFFFF),
    peer = Color(0xFFEEF2FF),
    same = Color(0xFFDCE5FF),
    selected = Color(0xFFC7D2FE),
    majorLine = Color(0xFF526078),
    minorLine = Color(0xFFB6BED0),
    errorFill = Color(0xFFFEE2E2),
)

internal val DarkBoardColors = BoardColors(
    given = Color(0xFFF1F5F9),
    entered = Color(0xFFC7D2FE),
    cell = Color(0xFF191F2D),
    peer = Color(0xFF26324A),
    same = Color(0xFF36456A),
    selected = Color(0xFF414D80),
    majorLine = Color(0xFFAAB5CB),
    minorLine = Color(0xFF58657B),
    errorFill = Color(0xFF512A34),
)
