package com.reyad.remind.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.reyad.remind.core.designsystem.LocalBoardColors
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.SudokuSymbols

/**
 * Zoomable/pannable 16×16 board with 1–9 / A–G symbol pad and an accessible row/column selector
 * offering ≥ 48dp controls (M2-05).
 */
@Composable
fun GiantSudokuView(
    session: SudokuSessionState,
    noteMode: Boolean,
    onSelectCell: (Int) -> Unit,
    onEnterValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = session.spec
    val size = spec.size
    val boardColors = LocalBoardColors.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        // Zoom controls (explicit alternative to pinch gesture for accessibility).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale == 1f) offset = Offset.Zero },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("-") }
            OutlinedButton(
                onClick = { scale = 1f; offset = Offset.Zero },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("${(scale * 100).toInt()}%") }
            OutlinedButton(
                onClick = { scale = (scale + 0.5f).coerceAtMost(3f) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("+") }
        }

        // Fixed LTR board with pinch-to-zoom and pan.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clipToBounds()
                    .border(2.dp, boardColors.majorLine)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3f)
                            scale = newScale
                            offset = if (newScale > 1f) offset + pan else Offset.Zero
                        }
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                ) {
                    for (r in 0 until size) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0 until size) {
                                val cell = r * size + c
                                val value = session.board[cell]
                                val isSelected = session.selectedCell == cell
                                val isError = session.isErrorCell(cell)
                                val bg = when {
                                    isError -> boardColors.errorFill
                                    isSelected -> boardColors.selected
                                    else -> boardColors.cell
                                }
                                val symbol = if (value == 0) "" else SudokuSymbols.label(value, size)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(bg)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.5.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else boardColors.minorLine,
                                        )
                                        .clickable(role = Role.Button) { onSelectCell(cell) }
                                        .semantics {
                                            contentDescription = "R${r + 1}C${c + 1} ${symbol.ifEmpty { "empty" }}"
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (symbol.isNotEmpty()) {
                                        Text(
                                            text = symbol,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (session.isGiven(cell)) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isError) MaterialTheme.colorScheme.error else boardColors.given,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Symbol pad (1–9, A–G) in 2 rows of 8 for comfortable ≥ 48dp targets.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowStart in listOf(1, 9)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (v in rowStart until (rowStart + 8).coerceAtMost(size + 1)) {
                            val sym = SudokuSymbols.label(v, size)
                            FilledTonalButton(
                                onClick = { onEnterValue(v) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .height(48.dp),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    text = sym,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (noteMode) FontWeight.Normal else FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
