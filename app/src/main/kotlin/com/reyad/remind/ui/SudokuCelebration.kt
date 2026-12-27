package com.reyad.remind.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.reyad.remind.core.designsystem.LocalBrandColors
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.engine.sudoku.UnitKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal const val COMPLETION_DURATION_MS = 560

internal fun completionPulse(progress: Float, delay: Float = 0f): Float {
    val time = ((progress - delay) / (1f - delay)).coerceIn(0f, 1f)
    return sin(time * PI).toFloat().coerceAtLeast(0f)
}

internal fun DrawScope.drawSudokuCompletion(
    completion: SudokuCompletion,
    progress: Float,
    primary: Color,
    digitAccent: Color,
) {
    if (progress <= 0f || progress >= 1f) return
    val step = size.width / 9f
    val originRow = completion.origin / 9
    val originCol = completion.origin % 9
    fun wave(cell: Int, color: Color, delay: Float, inset: Float) {
        val alpha = completionPulse(progress, delay)
        if (alpha == 0f) return
        val corner = Offset((cell % 9) * step + inset, (cell / 9) * step + inset)
        val bounds = Size(step - 2 * inset, step - 2 * inset)
        val radius = CornerRadius(step * 0.16f)
        drawRoundRect(color, corner, bounds, radius, alpha = alpha * 0.19f)
        drawRoundRect(color, corner, bounds, radius, alpha = alpha * 0.82f, style = Stroke(1.5.dp.toPx()))
    }

    for (unit in completion.units) {
        if (unit.kind == UnitKind.REGION) {
            val first = unit.cells.first()
            val inset = 3.dp.toPx()
            val topLeft = Offset((first % 9) * step + inset, (first / 9) * step + inset)
            drawRoundRect(
                primary, topLeft, Size(3 * step - 2 * inset, 3 * step - 2 * inset),
                CornerRadius(7.dp.toPx()),
                alpha = completionPulse(progress, delay = 0.18f),
                style = Stroke(2.dp.toPx()),
            )
        }
        for (cell in unit.cells) {
            val across = abs(cell % 9 - originCol)
            val down = abs(cell / 9 - originRow)
            if (unit.kind == UnitKind.ROW) {
                val alpha = completionPulse(progress, across * 0.045f)
                val left = (cell % 9) * step
                val top = (cell / 9) * step
                val baseline = top + step * 0.88f
                drawRect(primary, Offset(left, top), Size(step, step), alpha = alpha * 0.11f)
                drawLine(
                    primary, Offset(left + step * 0.18f, baseline), Offset(left + step * 0.82f, baseline),
                    2.dp.toPx(), StrokeCap.Round, alpha = alpha,
                )
            } else {
                wave(cell, primary, (across + down) * 0.09f, step * 0.11f)
            }
        }
    }
    for (positions in completion.digits.values) {
        for (cell in positions) {
            val distance = abs(cell % 9 - originCol) + abs(cell / 9 - originRow)
            wave(cell, digitAccent, distance * 0.023f, step * 0.17f)
        }
    }
}

internal enum class VictoryStyle(val durationMs: Int, val sparks: Int, val radius: Float) {
    RING(620, 0, 47f),
    ORBIT(750, 4, 52f),
    MOSAIC(880, 8, 57f),
    SUNBURST(1040, 12, 60f),
    CROWN(1240, 20, 64f),
}

internal fun Difficulty.victoryStyle(): VictoryStyle = when (this) {
    Difficulty.FAST -> VictoryStyle.RING
    Difficulty.EASY -> VictoryStyle.ORBIT
    Difficulty.MEDIUM -> VictoryStyle.MOSAIC
    Difficulty.HARD -> VictoryStyle.SUNBURST
    Difficulty.EXPERT, Difficulty.EXTREME, Difficulty.MASTER, Difficulty.GRANDMASTER -> VictoryStyle.CROWN
}

@Composable
internal fun SudokuVictoryEmblem(difficulty: Difficulty, progress: () -> Float, modifier: Modifier = Modifier) {
    val style = difficulty.victoryStyle()
    val colors = MaterialTheme.colorScheme
    val gold = LocalBrandColors.current.highlight
    Canvas(modifier.fillMaxWidth().height(156.dp)) {
        val time = progress()
        val reveal = FastOutSlowInEasing.transform((time / 0.55f).coerceIn(0f, 1f))
        val unit = (size.minDimension / 156f).coerceAtMost(1.dp.toPx())
        val radius = style.radius * unit
        val halo = colors.primary.copy(alpha = 0.42f)
        val center = this.center

        when (style) {
            VictoryStyle.RING, VictoryStyle.ORBIT ->
                drawCircle(halo, radius * (0.76f + reveal * 0.24f), center, style = Stroke(unit))
            VictoryStyle.MOSAIC ->
                rotate(45f * reveal, center) {
                    val half = radius * 0.62f
                    drawRoundRect(
                        halo, center - Offset(half, half), Size(half * 2, half * 2),
                        CornerRadius(10f * unit), style = Stroke(unit),
                    )
                }
            VictoryStyle.SUNBURST, VictoryStyle.CROWN -> {
                drawCircle(halo, radius * 0.76f, center, style = Stroke(unit))
                if (style == VictoryStyle.CROWN) {
                    drawCircle(gold.copy(alpha = 0.8f), radius * (0.82f + reveal * 0.16f), center, style = Stroke(unit))
                }
            }
        }

        repeat(style.sparks) { index ->
            val angle = (2 * PI * index / style.sparks - PI / 2).toFloat()
            val lag = (index % 4) * 0.10f
            val travel = FastOutSlowInEasing.transform(((time - lag) / (0.75f - lag)).coerceIn(0f, 1f))
            val direction = Offset(cos(angle), sin(angle))
            val reach = if (style == VictoryStyle.CROWN && index % 2 != 0) 0.84f else 1f
            val point = center + direction * (radius * reach * (0.58f + travel * 0.42f))
            val ink = if (index % 2 == 0) gold else colors.primary
            when (style) {
                VictoryStyle.ORBIT -> drawCircle(ink, 3.4f * unit, point, alpha = travel)
                VictoryStyle.MOSAIC -> rotate(45f, point) {
                    val side = 6f * unit
                    drawRoundRect(ink, point - Offset(side / 2, side / 2), Size(side, side), CornerRadius(unit), alpha = travel)
                }
                else -> drawLine(
                    ink, point - direction * (if (index % 2 == 0) 8f else 3f) * unit,
                    point, 2.5f * unit, StrokeCap.Round, alpha = travel,
                )
            }
        }

        val half = 33f * unit * (0.84f + 0.16f * reveal)
        val badgeSize = Size(half * 2, half * 2)
        val badgeTop = center - Offset(half, half)
        val badgeCorner = CornerRadius(half * 0.62f)
        drawRoundRect(colors.primaryContainer, badgeTop, badgeSize, badgeCorner)
        drawRoundRect(colors.primary, badgeTop, badgeSize, badgeCorner, style = Stroke(1.3f * unit))
        val start = center + Offset(-0.40f, 0f) * half
        val corner = center + Offset(-0.10f, 0.29f) * half
        val end = center + Offset(0.44f, -0.30f) * half
        val inkProgress = FastOutSlowInEasing.transform(((time - 0.08f) / 0.52f).coerceIn(0f, 1f))
        val firstStroke = start + (corner - start) * (inkProgress / 0.36f).coerceAtMost(1f)
        val secondStroke = corner + (end - corner) * ((inkProgress - 0.36f) / 0.64f).coerceAtLeast(0f)
        val check = Path().apply {
            moveTo(start.x, start.y)
            lineTo(firstStroke.x, firstStroke.y)
            if (inkProgress > 0.36f) lineTo(secondStroke.x, secondStroke.y)
        }
        drawPath(check, colors.onPrimaryContainer, style = Stroke(3.8f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
