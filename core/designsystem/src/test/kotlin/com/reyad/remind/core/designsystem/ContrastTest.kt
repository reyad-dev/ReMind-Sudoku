package com.reyad.remind.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(name: String, foreground: Color, background: Color, minimum: Float) {
        val actual = ratio(foreground, background)
        assertTrue("$name contrast is $actual, needs $minimum", actual >= minimum)
    }

    @Test
    fun `text meets 4_5 to 1 in both themes`() {
        mapOf("light" to LightColors, "dark" to DarkColors).forEach { (theme, c) ->
            check("$theme onBackground", c.onBackground, c.background, 4.5f)
            check("$theme onSurface", c.onSurface, c.surface, 4.5f)
            check("$theme secondary text on surface", c.onSurfaceVariant, c.surface, 4.5f)
            check("$theme secondary text on background", c.onSurfaceVariant, c.background, 4.5f)
            check("$theme onPrimary", c.onPrimary, c.primary, 4.5f)
            check("$theme onSecondaryContainer", c.onSecondaryContainer, c.secondaryContainer, 4.5f)
            check("$theme error", c.error, c.surface, 4.5f)
            check("$theme error on background", c.error, c.background, 4.5f)
            check("$theme outline", c.outline, c.surface, 3f)
        }
    }

    @Test
    fun `board digits meet 4_5 to 1 on every cell fill`() {
        mapOf("light" to LightBoardColors, "dark" to DarkBoardColors).forEach { (theme, b) ->
            listOf(b.cell, b.peer, b.same, b.selected, b.errorFill).forEachIndexed { i, fill ->
                check("$theme given on fill $i", b.given, fill, 4.5f)
                check("$theme entered on fill $i", b.entered, fill, 4.5f)
            }
            check("$theme major line", b.majorLine, b.cell, 3f)
        }
    }

    @Test
    fun `brand panel and category inks stay readable`() {
        listOf(
            Triple("light", LightBrandColors, LightColors),
            Triple("dark", DarkBrandColors, DarkColors),
        ).forEach { (theme, b, c) ->
            check("$theme onPanel", b.onPanel, b.panel, 4.5f)
            check("$theme onPanel on cell", b.onPanel, b.panelCell, 4.5f)
            check("$theme onHighlight", b.onHighlight, b.highlight, 4.5f)
            check("$theme highlight on panel", b.highlight, b.panel, 3f)
            listOf(b.logic, b.memory, b.attention).forEachIndexed { i, ink ->
                check("$theme category $i", ink, c.surface, 3f)
            }
            check("$theme onErrorContainer", c.onErrorContainer, c.errorContainer, 4.5f)
            check("$theme onPrimaryContainer", c.onPrimaryContainer, c.primaryContainer, 4.5f)
            check("$theme onTertiaryContainer", c.onTertiaryContainer, c.tertiaryContainer, 4.5f)
        }
    }
}
