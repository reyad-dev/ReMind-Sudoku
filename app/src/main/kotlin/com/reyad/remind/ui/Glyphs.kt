package com.reyad.remind.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.reyad.remind.core.designsystem.LocalBrandColors
import com.reyad.remind.ui.mindgames.MiniGameCategory
import com.reyad.remind.ui.mindgames.MiniGameId

/** Filled cells of a 3x3 box laid out like the pips of a die, so the level reads as a count. */
private val PipCells = listOf(
    setOf(4),
    setOf(2, 6),
    setOf(2, 4, 6),
    setOf(0, 2, 6, 8),
    setOf(0, 2, 4, 6, 8),
    setOf(0, 2, 3, 5, 6, 8),
    setOf(0, 2, 3, 4, 5, 6, 8),
    setOf(0, 1, 2, 3, 5, 6, 7, 8),
)

/** [level] is 1-based. Decorative: always pair it with the level name. */
@Composable
fun LevelGlyph(level: Int, filled: Color, empty: Color, modifier: Modifier = Modifier) {
    val pips = PipCells[(level - 1).coerceIn(PipCells.indices)]
    Canvas(modifier) {
        val gap = size.minDimension * 0.08f
        val cell = (size.minDimension - gap * 2) / 3
        repeat(9) { i ->
            drawRoundRect(
                color = if (i in pips) filled else empty,
                topLeft = Offset((i % 3) * (cell + gap), (i / 3) * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.24f),
            )
        }
    }
}

/** The app mark: eight cells set, the ninth being placed. Matches the launcher icon. */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val brand = LocalBrandColors.current
    val ink = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val u = size.minDimension / 48f
        val cell = Size(13f * u, 13f * u)
        val radius = CornerRadius(3f * u)
        repeat(9) { i ->
            if (i != 2) {
                drawRoundRect(ink, Offset((i % 3) * 15.5f * u, (3f + (i / 3) * 15.5f) * u - u), cell, radius)
            }
        }
        rotate(14f, Offset(39.5f * u, 7.5f * u)) {
            drawRoundRect(brand.highlight, Offset(33f * u, u), cell, radius)
        }
    }
}

@Composable
fun MiniGameCategory.ink(): Color = with(LocalBrandColors.current) {
    when (this@ink) {
        MiniGameCategory.LOGIC -> logic
        MiniGameCategory.MEMORY -> memory
        MiniGameCategory.ATTENTION -> attention
    }
}

@Composable
private fun MiniGameCategory.soft(): Color = with(LocalBrandColors.current) {
    when (this@soft) {
        MiniGameCategory.LOGIC -> logicSoft
        MiniGameCategory.MEMORY -> memorySoft
        MiniGameCategory.ATTENTION -> attentionSoft
    }
}

/** Each drawing shows how its game works; the category ink marks the piece the player acts on. */
@Composable
fun GameGlyph(game: MiniGameId, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = game.category.ink()
    val soft = game.category.soft()
    Canvas(modifier) { Pen(this, ink, accent, soft).draw(game) }
}

/** Draws on a 24-unit grid, whatever the final size. */
private class Pen(private val scope: DrawScope, val ink: Color, val accent: Color, val soft: Color) {
    private val u = scope.size.minDimension / 24f
    private fun at(x: Float, y: Float) = Offset(x * u, y * u)
    private fun stroke(w: Float) = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun box(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 1f) =
        scope.drawRoundRect(c, at(x, y), Size(w * u, h * u), CornerRadius(r * u))

    fun frame(x: Float, y: Float, w: Float, h: Float, c: Color = ink, r: Float = 1.5f, s: Float = LINE) =
        scope.drawRoundRect(c, at(x, y), Size(w * u, h * u), CornerRadius(r * u), stroke(s))

    fun dot(x: Float, y: Float, r: Float, c: Color) = scope.drawCircle(c, r * u, at(x, y))

    fun ring(x: Float, y: Float, r: Float, c: Color, s: Float = LINE) = scope.drawCircle(c, r * u, at(x, y), style = stroke(s))

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = ink, s: Float = LINE) =
        scope.drawLine(c, at(x1, y1), at(x2, y2), s * u, StrokeCap.Round)

    fun arc(x: Float, y: Float, w: Float, h: Float, from: Float, sweep: Float, c: Color, s: Float = LINE) =
        scope.drawArc(c, from, sweep, false, at(x, y), Size(w * u, h * u), style = stroke(s))

    fun pie(x: Float, y: Float, d: Float, from: Float, c: Color) =
        scope.drawArc(c, from, 90f, true, at(x, y), Size(d * u, d * u))

    private fun path(p: FloatArray, close: Boolean) = Path().apply {
        moveTo(p[0] * u, p[1] * u)
        for (i in 2 until p.size step 2) lineTo(p[i] * u, p[i + 1] * u)
        if (close) close()
    }

    fun fill(c: Color, vararg p: Float) = scope.drawPath(path(p, true), c)

    fun trace(c: Color, vararg p: Float, close: Boolean = false, s: Float = LINE) =
        scope.drawPath(path(p, close), c, style = stroke(s))

    fun dashed(c: Color, vararg p: Float) = scope.drawPath(
        path(p, true),
        c,
        style = Stroke(LINE * u, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * u, 1.4f * u))),
    )

    fun curve(build: Path.(Float) -> Unit, c: Color, filled: Boolean) {
        val p = Path().apply { build(u) }
        if (filled) scope.drawPath(p, c) else scope.drawPath(p, c, style = stroke(LINE))
    }

    fun draw(game: MiniGameId) {
        when (game) {
            MiniGameId.CODE_BREAKER -> {
                frame(1.5f, 4.5f, 21f, 9f, r = 4.5f)
                dot(6f, 9f, 1.7f, ink); dot(10f, 9f, 1.7f, ink); dot(14f, 9f, 1.7f, ink); dot(18f, 9f, 1.7f, accent)
                dot(8f, 18f, 1.4f, accent); dot(12f, 18f, 1.4f, accent); ring(16f, 18f, 1f, ink, 0.9f)
            }
            MiniGameId.ARITHMETIC_CAGES -> {
                box(3f, 3f, 18f, 18f, soft, 1.5f)
                box(12.5f, 12.5f, 8.5f, 8.5f, accent, 1.5f)
                dashed(ink, 3f, 3f, 21f, 3f, 21f, 11.5f, 11.5f, 11.5f, 11.5f, 21f, 3f, 21f)
                line(5.8f, 7.5f, 9.2f, 7.5f); line(7.5f, 5.8f, 7.5f, 9.2f)
            }
            MiniGameId.NONOGRAM -> NONOGRAM_ART.forEachIndexed { r, row ->
                row.forEachIndexed { c, ch ->
                    box(2.25f + c * 4f, 2.25f + r * 4f, 3.5f, 3.5f, if (ch == '#') ink else if (ch == '*') accent else soft, 0.7f)
                }
            }
            MiniGameId.HANOI -> {
                line(2.5f, 20f, 21.5f, 20f)
                line(7f, 6f, 7f, 19f); line(17f, 6f, 17f, 19f)
                box(2.5f, 15.6f, 9f, 3.2f, ink); box(3.8f, 11.6f, 6.4f, 3.2f, ink)
                box(14.6f, 15.6f, 4.8f, 3.2f, accent)
            }
            MiniGameId.LOGIC_GRID -> {
                frame(3f, 3f, 18f, 18f)
                line(12f, 3f, 12f, 21f); line(3f, 12f, 21f, 12f)
                trace(accent, 5.3f, 7.6f, 7f, 9.3f, 9.8f, 5.8f, s = 1.8f)
                trace(accent, 14.3f, 16.6f, 16f, 18.3f, 18.8f, 14.8f, s = 1.8f)
                line(15f, 6f, 18f, 9f, s = 1.2f); line(18f, 6f, 15f, 9f, s = 1.2f)
                line(6f, 15f, 9f, 18f, s = 1.2f); line(9f, 15f, 6f, 18f, s = 1.2f)
            }
            MiniGameId.KAKURO -> {
                box(2.5f, 2.5f, 9f, 9f, ink, 1.2f)
                line(4f, 4f, 10f, 10f, soft, 1.2f)
                frame(13.3f, 3.3f, 7.4f, 7.4f, s = 1.5f); frame(3.3f, 13.3f, 7.4f, 7.4f, s = 1.5f)
                box(12.5f, 12.5f, 9f, 9f, accent, 1.2f)
            }
            MiniGameId.BINARY_PUZZLE -> {
                ring(7f, 7f, 3.4f, ink, 2f); line(17f, 3.8f, 17f, 10.2f, accent, 2.4f)
                line(7f, 13.8f, 7f, 20.2f, ink, 2.4f); ring(17f, 17f, 3.4f, ink, 2f)
            }
            MiniGameId.FUTOSHIKI -> {
                frame(1.8f, 8.3f, 6.6f, 7.4f); box(15f, 7.5f, 8f, 9f, soft, 1.5f); frame(15.6f, 8.3f, 6.6f, 7.4f)
                trace(accent, 10.6f, 8.8f, 13.6f, 12f, 10.6f, 15.2f, s = 2f)
            }
            MiniGameId.NUMBER_SEQUENCES -> {
                box(2.5f, 16f, 4f, 5f, ink); box(7.5f, 12.5f, 4f, 8.5f, ink); box(12.5f, 8f, 4f, 13f, ink)
                box(17.5f, 2.5f, 4f, 18.5f, accent)
            }
            MiniGameId.MENTAL_MATH -> {
                line(3.5f, 7f, 10.5f, 7f, s = 2f); line(7f, 3.5f, 7f, 10.5f, s = 2f)
                line(13.5f, 7f, 20.5f, 7f, s = 2f)
                line(4.5f, 14.5f, 9.5f, 19.5f, s = 2f); line(9.5f, 14.5f, 4.5f, 19.5f, s = 2f)
                line(13.5f, 17f, 20.5f, 17f, accent, 2f); dot(17f, 13.8f, 1.2f, accent); dot(17f, 20.2f, 1.2f, accent)
            }
            MiniGameId.TARGET_NUMBER -> {
                ring(12f, 12f, 9.2f, ink); ring(12f, 12f, 5.6f, ink); dot(12f, 12f, 2.6f, accent)
            }
            MiniGameId.SHAPE_REASONING -> {
                trace(ink, 6.5f, 3f, 11f, 10.5f, 2f, 10.5f, close = true)
                frame(14f, 3.2f, 7.4f, 7.4f, r = 0.8f)
                fill(accent, 12f, 12.5f, 17f, 16.1f, 15.1f, 22f, 8.9f, 22f, 7f, 16.1f)
            }
            MiniGameId.MIXED_LOGIC -> {
                dot(7f, 7f, 4f, ink); box(13.5f, 3.2f, 7.4f, 7.4f, ink, 1.2f)
                fill(ink, 7f, 13.2f, 11.4f, 20.8f, 2.6f, 20.8f)
                fill(accent, 17.2f, 12.4f, 21.9f, 17.1f, 17.2f, 21.8f, 12.5f, 17.1f)
            }
            MiniGameId.MEMORY_MATRIX -> repeat(9) { i ->
                val c = when (i) { 1, 3, 8 -> ink; 5 -> accent; else -> soft }
                box(2.5f + (i % 3) * 6.6f, 2.5f + (i / 3) * 6.6f, 5.8f, 5.8f, c, 1.2f)
            }
            MiniGameId.NUMBER_RECALL -> {
                frame(1.8f, 6.5f, 20.4f, 11f, r = 2.5f)
                dot(6.2f, 12f, 1.5f, ink); dot(10.4f, 12f, 1.5f, ink); dot(14.6f, 12f, 1.5f, ink)
                line(18.4f, 9.6f, 18.4f, 14.4f, accent, 1.8f)
            }
            MiniGameId.PATTERN_RECALL -> {
                dot(4.8f, 16f, 3f, ink); box(9.2f, 13.2f, 5.6f, 5.6f, ink, 0.8f)
                fill(accent, 19.2f, 12.6f, 22.6f, 18.8f, 15.8f, 18.8f)
                arc(4.8f, 4f, 14.4f, 11f, 200f, 140f, ink); trace(ink, 19.4f, 4.4f, 19f, 7.9f, 15.7f, 7.1f)
            }
            MiniGameId.N_BACK -> {
                box(1.8f, 13f, 6f, 6f, accent, 1.2f); frame(9.7f, 13.7f, 4.6f, 4.6f, r = 1f, s = 1.4f); box(16.2f, 13f, 6f, 6f, accent, 1.2f)
                arc(4.8f, 4.5f, 14.4f, 11f, 180f, 180f, ink); trace(ink, 2.7f, 8f, 4.8f, 10.3f, 7.1f, 8.2f)
            }
            MiniGameId.SEQUENCE_MEMORY -> {
                pie(1.8f, 1.8f, 19f, 180f, ink); pie(3.2f, 1.8f, 19f, 270f, accent)
                pie(1.8f, 3.2f, 19f, 90f, ink); pie(3.2f, 3.2f, 19f, 0f, ink)
            }
            MiniGameId.STROOP -> {
                curve({ k ->
                    moveTo(12 * k, 2.5f * k); cubicTo(16 * k, 7.5f * k, 19 * k, 11 * k, 19 * k, 14.8f * k)
                    cubicTo(19 * k, 18.8f * k, 16 * k, 21.5f * k, 12 * k, 21.5f * k); close()
                }, accent, true)
                curve({ k ->
                    moveTo(12 * k, 2.5f * k); cubicTo(8 * k, 7.5f * k, 5 * k, 11 * k, 5 * k, 14.8f * k)
                    cubicTo(5 * k, 18.8f * k, 8 * k, 21.5f * k, 12 * k, 21.5f * k); close()
                }, ink, true)
            }
            MiniGameId.VISUAL_SEARCH -> {
                ring(10.3f, 10.3f, 7.4f, ink, 1.9f); line(16f, 16f, 21f, 21f, s = 2.6f)
                dot(7.4f, 8.6f, 1.2f, soft); dot(8.6f, 13.2f, 1.2f, soft); dot(12.4f, 9.8f, 2.1f, accent)
            }
            MiniGameId.NUMBER_HUNT -> {
                dot(4.5f, 4.5f, 1.5f, ink); dot(12f, 4.5f, 1.5f, ink); dot(19.5f, 4.5f, 1.5f, ink)
                dot(4.5f, 12f, 1.5f, ink); dot(4.5f, 19.5f, 1.5f, ink); dot(14.5f, 14.5f, 2.2f, accent)
                trace(ink, 9f, 12f, 9f, 9f, 12f, 9f); trace(ink, 17f, 9f, 20f, 9f, 20f, 12f)
                trace(ink, 20f, 17f, 20f, 20f, 17f, 20f); trace(ink, 12f, 20f, 9f, 20f, 9f, 17f)
            }
            MiniGameId.FIND_DIFFERENCE -> {
                frame(1.8f, 4f, 9f, 16f); frame(13.2f, 4f, 9f, 16f)
                dot(6.3f, 8.5f, 1.6f, ink); dot(17.7f, 8.5f, 1.6f, ink)
                box(4.7f, 13.4f, 3.2f, 3.2f, ink, 0.6f); fill(accent, 17.7f, 12.6f, 20f, 16.8f, 15.4f, 16.8f)
            }
            MiniGameId.SELECTIVE_ATTENTION -> {
                curve({ k ->
                    moveTo(1.8f * k, 12 * k); quadraticTo(12 * k, 0.5f * k, 22.2f * k, 12 * k)
                    quadraticTo(12 * k, 23.5f * k, 1.8f * k, 12 * k); close()
                }, ink, false)
                dot(12f, 12f, 3.7f, accent)
            }
            MiniGameId.CHESS_TACTICS -> {
                fill(ink, 6f, 3f, 9f, 3f, 9f, 5.2f, 10.5f, 5.2f, 10.5f, 3f, 13.5f, 3f, 13.5f, 5.2f, 15f, 5.2f, 15f, 3f, 18f, 3f, 18f, 8f, 16f, 9.8f, 16.6f, 16f, 7.4f, 16f, 8f, 9.8f, 6f, 8f)
                box(4.5f, 17.6f, 15f, 3.8f, accent)
            }
            MiniGameId.SLIDING_CARS -> {
                trace(ink, 21f, 8f, 21f, 3f, 3f, 3f, 3f, 21f, 21f, 21f, 21f, 15.5f)
                box(5.5f, 9.6f, 9f, 4.4f, accent, 1.4f); box(16f, 5f, 3f, 9f, ink, 1.2f); box(5.5f, 16f, 8f, 2.9f, ink, 1.2f)
                box(5.5f, 5f, 8f, 2.9f, soft, 1.2f)
            }
            MiniGameId.SOKOBAN -> {
                frame(2.3f, 7f, 10.4f, 10.4f, r = 1f); line(4.6f, 9.3f, 10.4f, 15.1f, s = 1.3f); line(10.4f, 9.3f, 4.6f, 15.1f, s = 1.3f)
                ring(18.9f, 12.2f, 3f, accent); dot(18.9f, 12.2f, 1.1f, accent)
            }
            MiniGameId.ROUTE_PLANNING -> {
                line(5f, 18.5f, 5f, 6f, soft, 1.8f); line(5f, 6f, 18.5f, 5.5f, soft, 1.8f)
                trace(ink, 5f, 18.5f, 12.5f, 13f, 18.5f, 5.5f, s = 1.9f)
                dot(5f, 18.5f, 2.6f, ink); dot(5f, 6f, 2f, ink); dot(12.5f, 13f, 2f, ink); dot(18.8f, 5.2f, 3f, accent)
            }
            MiniGameId.MENTAL_ROTATION -> {
                fill(ink, 2f, 3f, 6f, 3f, 6f, 11f, 10f, 11f, 10f, 15f, 2f, 15f)
                fill(accent, 22f, 21f, 10f + 0f, 21f, 10f, 17f, 18f, 17f, 18f, 13f, 22f, 13f)
                arc(10f, 3f, 9.5f, 9.5f, 260f, 110f, ink, 1.4f); trace(ink, 17.2f, 8.2f, 19.4f, 10f, 21.4f, 8f, s = 1.4f)
            }
            MiniGameId.TANGRAM -> {
                fill(ink, 2.6f, 2f, 21.4f, 2f, 12f, 11.4f); fill(accent, 2f, 2.6f, 11.4f, 12f, 2f, 21.4f)
                fill(ink, 22f, 2.6f, 22f, 11.4f, 17.4f, 7f + 0f, 17.4f, 7f)
                fill(soft, 16.8f, 7.8f, 21.4f, 12.2f, 16.8f, 16.6f, 12.4f, 12.2f)
                fill(ink, 2.6f, 22f, 12f, 12.8f, 21.4f, 22f); fill(accent, 22f, 13f, 22f, 21.4f, 17.6f, 17.2f)
            }
            MiniGameId.CONNECT_PATHS -> {
                trace(ink, 4.5f, 4.5f, 19.5f, 4.5f, 19.5f, 12f, s = 2.4f)
                trace(accent, 4.5f, 12f, 12f, 12f, 12f, 19.5f, 19.5f, 19.5f, s = 2.4f)
                dot(4.5f, 4.5f, 2.6f, ink); dot(19.5f, 12f, 2.6f, ink); dot(4.5f, 12f, 2.6f, accent); dot(19.5f, 19.5f, 2.6f, accent)
            }
        }
    }

    private companion object {
        const val LINE = 1.6f
        val NONOGRAM_ART = listOf(" # # ", "####*", "#####", " ### ", "  #  ")
    }
}
