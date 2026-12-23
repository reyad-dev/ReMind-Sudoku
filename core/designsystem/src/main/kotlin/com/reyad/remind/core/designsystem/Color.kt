package com.reyad.remind.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Every surface role is set: an unset role falls back to Material's default lavender.
internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF0B5D56),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE6E0),
    onPrimaryContainer = Color(0xFF06302C),
    secondary = Color(0xFF8A5A00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEBBD),
    onSecondaryContainer = Color(0xFF3A2700),
    tertiary = Color(0xFF75398A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0E0F5),
    onTertiaryContainer = Color(0xFF3A1147),
    background = Color(0xFFF1F6F4),
    onBackground = Color(0xFF10201F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF10201F),
    surfaceVariant = Color(0xFFE2EBE8),
    onSurfaceVariant = Color(0xFF475B58),
    surfaceTint = Color(0xFF0B5D56),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD9E3E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE2EBE8),
    outline = Color(0xFF738682),
    outlineVariant = Color(0xFFC6D4D0),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE0DC),
    onErrorContainer = Color(0xFF5C0F0A),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF86D3C6),
    onPrimary = Color(0xFF05302C),
    primaryContainer = Color(0xFF1D4F4A),
    onPrimaryContainer = Color(0xFFD5F2EC),
    secondary = Color(0xFFF5C35B),
    onSecondary = Color(0xFF2E1F00),
    secondaryContainer = Color(0xFF4A3A14),
    onSecondaryContainer = Color(0xFFFFEBBD),
    tertiary = Color(0xFFDDABEC),
    onTertiary = Color(0xFF3A1147),
    tertiaryContainer = Color(0xFF4A2A57),
    onTertiaryContainer = Color(0xFFF5E3FA),
    background = Color(0xFF0C1A19),
    onBackground = Color(0xFFEAF3F1),
    surface = Color(0xFF142726),
    onSurface = Color(0xFFEAF3F1),
    surfaceVariant = Color(0xFF1D3432),
    onSurfaceVariant = Color(0xFFB0C4C0),
    surfaceTint = Color(0xFF86D3C6),
    surfaceBright = Color(0xFF29423F),
    surfaceDim = Color(0xFF0C1A19),
    surfaceContainerLowest = Color(0xFF0A1514),
    surfaceContainerLow = Color(0xFF142726),
    surfaceContainer = Color(0xFF142726),
    surfaceContainerHigh = Color(0xFF1B312F),
    surfaceContainerHighest = Color(0xFF1D3432),
    outline = Color(0xFF7E9591),
    outlineVariant = Color(0xFF304A47),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF4F0B06),
    errorContainer = Color(0xFF5E211B),
    onErrorContainer = Color(0xFFFFDAD4),
)

/** Puzzle board colors, which have no Material role. */
@Immutable
public data class BoardColors(
    /** Printed digits: black ink. */
    val given: Color,
    /** The player's digits: ballpoint blue. */
    val entered: Color,
    val cell: Color,
    val peer: Color,
    val same: Color,
    /** Highlighter over the cell being solved. */
    val selected: Color,
    val majorLine: Color,
    val minorLine: Color,
    val errorFill: Color,
)

internal val LightBoardColors = BoardColors(
    given = Color(0xFF10201F),
    entered = Color(0xFF1746B0),
    cell = Color(0xFFFFFFFF),
    peer = Color(0xFFEBF2F0),
    same = Color(0xFFFFEDC2),
    selected = Color(0xFFFFD160),
    majorLine = Color(0xFF2C4441),
    minorLine = Color(0xFFBACAC6),
    errorFill = Color(0xFFFCE0DC),
)

internal val DarkBoardColors = BoardColors(
    given = Color(0xFFEAF3F1),
    entered = Color(0xFFA9CBFF),
    cell = Color(0xFF142726),
    peer = Color(0xFF1D3532),
    same = Color(0xFF433817),
    selected = Color(0xFF614B15),
    majorLine = Color(0xFF9DB5B0),
    minorLine = Color(0xFF3B5551),
    errorFill = Color(0xFF5E211B),
)

/** Brand roles outside Material: the lead panel, the active-cell highlight and one ink per game category. */
@Immutable
public data class BrandColors(
    val panel: Color,
    val onPanel: Color,
    val panelCell: Color,
    val highlight: Color,
    val onHighlight: Color,
    val logic: Color,
    val logicSoft: Color,
    val memory: Color,
    val memorySoft: Color,
    val attention: Color,
    val attentionSoft: Color,
)

internal val LightBrandColors = BrandColors(
    panel = Color(0xFF0B5D56),
    onPanel = Color(0xFFFFFFFF),
    panelCell = Color(0xFF1C6D65),
    highlight = Color(0xFFF5B83D),
    onHighlight = Color(0xFF2E1F00),
    logic = Color(0xFF0E7A70),
    logicSoft = Color(0xFFCDE6E0),
    memory = Color(0xFF75398A),
    memorySoft = Color(0xFFEBD8F1),
    attention = Color(0xFFC4452D),
    attentionSoft = Color(0xFFFADBD3),
)

internal val DarkBrandColors = BrandColors(
    panel = Color(0xFF134540),
    onPanel = Color(0xFFF1FAF8),
    panelCell = Color(0xFF20564F),
    highlight = Color(0xFFF5B83D),
    onHighlight = Color(0xFF2E1F00),
    logic = Color(0xFF6FCBBD),
    logicSoft = Color(0xFF285650),
    memory = Color(0xFFDDABEC),
    memorySoft = Color(0xFF573865),
    attention = Color(0xFFFF9C85),
    attentionSoft = Color(0xFF693529),
)
