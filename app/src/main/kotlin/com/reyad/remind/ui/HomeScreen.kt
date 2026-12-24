package com.reyad.remind.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.LocalBrandColors
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.ui.mindgames.MiniGameCategory
import com.reyad.remind.ui.mindgames.MiniGameId
import java.time.LocalDate

@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.FAST -> R.string.difficulty_fast
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.EXPERT -> R.string.difficulty_expert
    Difficulty.EXTREME -> R.string.difficulty_extreme
    Difficulty.MASTER -> R.string.difficulty_master
    Difficulty.GRANDMASTER -> R.string.difficulty_grandmaster
}

/** One game per category; the same date always gives the same three. */
internal fun gamesForDay(epochDay: Long): List<MiniGameId> = MiniGameCategory.entries.map { category ->
    val games = MiniGameId.entries.filter { it.category == category }
    games[Math.floorMod(epochDay, games.size.toLong()).toInt()]
}

@Composable
fun HomeScreen(
    uiState: SudokuUiState,
    onContinue: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onConfirmReplace: () -> Unit,
    onDismissReplace: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissError: () -> Unit,
    onOpenGame: (MiniGameId) -> Unit,
) {
    val todaysGames = remember { gamesForDay(LocalDate.now().toEpochDay()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(Modifier.size(48.dp))
            Column {
                Text(
                    stringResource(R.string.app_name),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        uiState.activeSessionSummary?.let { summary ->
            ContinuePanel(summary, enabled = !uiState.isGenerating, onContinue = onContinue)
        }

        // Recoverable error state
        if (uiState.generationError != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        stringResource(R.string.home_game_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { onSelectDifficulty(uiState.currentDifficulty) }) {
                            Text(stringResource(R.string.home_retry))
                        }
                        TextButton(onClick = onDismissError) {
                            Text(stringResource(R.string.home_cancel))
                        }
                    }
                }
            }
        }

        NewPuzzlePanel(
            initialLevel = uiState.currentDifficulty,
            isGenerating = uiState.isGenerating,
            isLead = uiState.activeSessionSummary == null,
            onStart = onSelectDifficulty,
            onCancel = onCancelGeneration,
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                stringResource(R.string.home_today_games),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            GameCells(todaysGames, onSelect = onOpenGame)
        }
    }

    if (uiState.pendingReplaceDifficulty != null) {
        AlertDialog(
            onDismissRequest = onDismissReplace,
            title = { Text(stringResource(R.string.home_replace_title)) },
            text = { Text(stringResource(R.string.home_replace_body)) },
            confirmButton = {
                Button(shape = MaterialTheme.shapes.medium, onClick = onConfirmReplace) {
                    Text(stringResource(R.string.home_replace_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReplace) {
                    Text(stringResource(R.string.home_cancel))
                }
            },
        )
    }
}

@Composable
private fun ContinuePanel(summary: ActiveSessionSummary, enabled: Boolean, onContinue: () -> Unit) {
    val brand = LocalBrandColors.current
    val digitStyle = LocalDigitStyle.current
    val mistakeText = if (summary.mistakeLimit != null) {
        stringResource(R.string.mistakes_format, summary.mistakes, summary.mistakeLimit)
    } else {
        stringResource(R.string.mistakes_zen_format, summary.mistakes)
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = brand.panel, contentColor = brand.onPanel) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(stringResource(R.string.home_continue_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(summary.difficulty.labelRes()),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        digitStyle.format(stringResource(R.string.home_time_format, formatElapsed(summary.activeMs))),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(digitStyle.format(mistakeText), style = MaterialTheme.typography.bodyMedium)
                }
                if (summary.board.isNotEmpty()) BoardPreview(summary, Modifier.size(124.dp))
            }
            PanelButton(stringResource(R.string.home_continue_action), enabled, onContinue)
        }
    }
}

/** The saved board as it stands: printed cells white, the player's cells highlighted. */
@Composable
private fun BoardPreview(summary: ActiveSessionSummary, modifier: Modifier = Modifier) {
    val brand = LocalBrandColors.current
    Canvas(modifier) {
        val thin = 1.5.dp.toPx()
        val thick = 4.dp.toPx()
        val cell = (size.minDimension - thin * 6 - thick * 2) / 9
        fun at(i: Int) = i * (cell + thin) + (i / 3) * (thick - thin)
        summary.board.forEachIndexed { index, digit ->
            drawRoundRect(
                color = when {
                    index in summary.givenCells -> brand.onPanel
                    digit != 0 -> brand.highlight
                    else -> brand.panelCell
                },
                topLeft = Offset(at(index % 9), at(index / 9)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun PanelButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val brand = LocalBrandColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = brand.highlight,
            contentColor = brand.onHighlight,
            disabledContainerColor = brand.panelCell,
            disabledContentColor = brand.onPanel,
        ),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

/** Only enabled Classic 9x9 levels are offered; unsupported ones stay hidden. */
@Composable
private fun NewPuzzlePanel(
    initialLevel: Difficulty,
    isGenerating: Boolean,
    isLead: Boolean,
    onStart: (Difficulty) -> Unit,
    onCancel: () -> Unit,
) {
    val levels = Difficulty.ENABLED_CLASSIC_9
    var level by rememberSaveable {
        mutableStateOf(initialLevel.takeIf { it in levels } ?: levels.first())
    }
    val brand = LocalBrandColors.current
    val scheme = MaterialTheme.colorScheme
    val content = if (isLead) brand.onPanel else scheme.onSurface

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (isLead) brand.panel else scheme.surface,
        contentColor = content,
        border = if (isLead) null else BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(
                stringResource(R.string.home_classic_sudoku),
                modifier = Modifier.semantics { heading() },
                style = if (isLead) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // The picked level is named again on the start button, so large text can drop these labels.
                val showLabels = LocalDensity.current.fontScale <= 1.3f
                levels.forEachIndexed { index, tier ->
                    val name = stringResource(tier.labelRes())
                    val selected = tier == level
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .selectable(
                                selected = selected,
                                enabled = !isGenerating,
                                role = Role.RadioButton,
                                onClick = { level = tier },
                            )
                            .semantics(mergeDescendants = true) { contentDescription = name },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                selected -> brand.highlight
                                isLead -> brand.panelCell
                                else -> scheme.surfaceVariant
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val pip = if (selected) brand.onHighlight else content
                                LevelGlyph(index + 1, pip, pip.copy(alpha = 0.2f), Modifier.size(26.dp))
                            }
                        }
                        if (showLabels) {
                            Text(
                                name,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                            )
                        }
                    }
                }
            }
            if (isGenerating) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = content, strokeWidth = 3.dp)
                    Text(
                        stringResource(R.string.home_generating),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = onCancel, colors = ButtonDefaults.textButtonColors(contentColor = content)) {
                        Text(stringResource(R.string.home_cancel))
                    }
                }
            } else {
                val label = stringResource(R.string.home_start_level, stringResource(level.labelRes()))
                if (isLead) {
                    PanelButton(label, enabled = true) { onStart(level) }
                } else {
                    Button(
                        onClick = { onStart(level) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text(label, style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}
