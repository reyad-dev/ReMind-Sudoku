package com.reyad.remind.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.sudoku.Difficulty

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

@Composable
fun HomeScreen(
    uiState: SudokuUiState,
    onContinue: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onConfirmReplace: () -> Unit,
    onDismissReplace: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissError: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                stringResource(R.string.app_name),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Continue active session card (M1-16)
        uiState.activeSessionSummary?.let { summary ->
            val digitStyle = LocalDigitStyle.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            stringResource(R.string.home_continue_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val mistakeText = if (summary.mistakeLimit != null) {
                            stringResource(R.string.mistakes_format, summary.mistakes, summary.mistakeLimit)
                        } else {
                            stringResource(R.string.mistakes_zen_format, summary.mistakes)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(summary.difficulty.labelRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                "·",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                digitStyle.format(formatElapsed(summary.activeMs)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                "·",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                digitStyle.format(mistakeText),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Button(onClick = onContinue, enabled = !uiState.isGenerating) {
                        Text(stringResource(R.string.home_continue_action))
                    }
                }
            }
        }

        // Loading / Cancel state while generating on background dispatcher
        if (uiState.isGenerating) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            stringResource(R.string.home_generating),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    TextButton(onClick = onCancelGeneration) {
                        Text(stringResource(R.string.home_cancel))
                    }
                }
            }
        }

        // Recoverable error state
        uiState.generationError?.let { error ->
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
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        OutlinedButton(onClick = { onSelectDifficulty(uiState.currentDifficulty) }) {
                            Text(stringResource(R.string.home_retry))
                        }
                        TextButton(onClick = onDismissError) {
                            Text(stringResource(R.string.home_cancel))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        Text(
            stringResource(R.string.home_classic_sudoku),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Only enabled Classic 9x9 tiers are shown; unsupported tiers are completely hidden.
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Difficulty.ENABLED_CLASSIC_9.forEach { tier ->
                OutlinedButton(
                    onClick = { onSelectDifficulty(tier) },
                    enabled = !uiState.isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(tier.labelRes()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.home_new_game),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    if (uiState.pendingReplaceDifficulty != null) {
        AlertDialog(
            onDismissRequest = onDismissReplace,
            title = { Text(stringResource(R.string.home_replace_title)) },
            text = { Text(stringResource(R.string.home_replace_body)) },
            confirmButton = {
                Button(onClick = onConfirmReplace) {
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
