package com.reyad.remind.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

public val LocalBoardColors = staticCompositionLocalOf { LightBoardColors }
public val LocalBrandColors = staticCompositionLocalOf { LightBrandColors }

public object Spacing {
    public val xs = 4.dp
    public val sm = 8.dp
    public val md = 12.dp
    public val lg = 16.dp
    public val xl = 24.dp
    public val xxl = 32.dp
}

@OptIn(ExperimentalTextApi::class)
private fun alexandria(weight: FontWeight) = Font(
    resId = R.font.alexandria,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** One variable font drawn for Arabic and Latin together, so both languages share the same voice. */
private val Alexandria = FontFamily(
    alexandria(FontWeight.Normal),
    alexandria(FontWeight.Medium),
    alexandria(FontWeight.SemiBold),
    alexandria(FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Alexandria, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val AppTypography = Typography(
    displayLarge = style(48, 60, FontWeight.Bold),
    displayMedium = style(40, 52, FontWeight.Bold),
    displaySmall = style(28, 38, FontWeight.Bold),
    headlineLarge = style(28, 38, FontWeight.Bold),
    headlineMedium = style(24, 34, FontWeight.SemiBold),
    headlineSmall = style(22, 32, FontWeight.SemiBold),
    titleLarge = style(19, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.Medium),
    titleSmall = style(14, 20, FontWeight.Medium),
    bodyLarge = style(15, 25),
    bodyMedium = style(14, 22),
    bodySmall = style(12, 18),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 17, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** Dynamic color is deliberately unused so board contrast stays predictable. */
@Composable
public fun ReMindTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBoardColors provides if (darkTheme) DarkBoardColors else LightBoardColors,
        LocalBrandColors provides if (darkTheme) DarkBrandColors else LightBrandColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
