package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.extended.MixedLogicChallengeEngine
import com.reyad.remind.engine.mindgames.extended.ReasoningShape
import com.reyad.remind.engine.mindgames.extended.ShapeReasoningEngine

// ── G29 Shape Reasoning ──────────────────────────────────────────────────────

private fun ReasoningShape.glyph(): String = when (sides) {
    3 -> "▲"
    4 -> "■"
    5 -> "⬟"
    else -> "⬢"
}

private fun ReasoningShape.fillSymbol(): String = when (fillLevel) {
    0 -> "○"
    1 -> "◐"
    else -> "●"
}

@Composable
fun ShapeReasoningMiniScreen() {
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    var seed by remember { mutableLongStateOf(1401L) }
    val trial = remember(seed) { ShapeReasoningEngine.generate(seed) }
    var chosenIndex by remember(seed) { mutableStateOf<Int?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.sr_prompt), style = MaterialTheme.typography.bodyLarge)

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trial.sequence.forEach { shape ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(shape.glyph(), style = MaterialTheme.typography.headlineLarge)
                        Text(shape.fillSymbol(), style = MaterialTheme.typography.titleMedium)
                        Text("${shape.rotationSteps * 90}°", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("?", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
        }

        trial.options.forEachIndexed { idx, opt ->
            val isChosen = chosenIndex == idx
            val isCorrect = idx == trial.correctOptionIndex
            val bg = when {
                chosenIndex == null -> MaterialTheme.colorScheme.surfaceContainerLow
                isChosen && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                isChosen && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            Surface(
                onClick = { if (chosenIndex == null) chosenIndex = idx },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(
                    if (isChosen) 2.dp else 1.dp,
                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${opt.glyph()}  ${opt.fillSymbol()}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.sr_sides_format, opt.sides, opt.fillLevel, opt.rotationSteps * 90),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        chosenIndex?.let { idx ->
            val ok = idx == trial.correctOptionIndex
            Text(
                stringResource(if (ok) R.string.games_correct else R.string.games_incorrect),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (isAr) trial.ruleDescriptionAr else trial.ruleDescriptionEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            shape = MaterialTheme.shapes.medium,
            onClick = { seed += 31L },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_new_round)) }
    }
}

// ── G30 Mixed Logic Challenge ────────────────────────────────────────────────

@Composable
fun MixedLogicChallengeMiniScreen() {
    var seed by remember { mutableLongStateOf(1501L) }
    var session by remember(seed) {
        mutableStateOf(
            MixedLogicChallengeEngine.createBalancedSession(
                sessionId = "mixed-$seed",
                gameIds = listOf(
                    GameId("code_breaker"),
                    GameId("mental_math"),
                    GameId("memory_matrix"),
                    GameId("visual_search"),
                    GameId("route_planning"),
                ),
                totalSeconds = 300,
            ),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(
                R.string.ml_progress_format,
                session.completedCount(),
                session.components.size,
                session.totalAllocatedSeconds,
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.ml_no_fake_iq),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        session.components.forEach { comp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (comp.completed) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            comp.gameId.value.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${comp.allocatedSeconds}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (comp.completed) {
                        Text(
                            stringResource(R.string.ml_completed),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        OutlinedButton(
                            shape = MaterialTheme.shapes.medium,
                            onClick = { session = session.completeComponent(comp.componentKey, accuracy = null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.ml_mark_done))
                        }
                    }
                }
            }
        }

        if (session.isFinished()) {
            Text(
                stringResource(R.string.ml_all_done),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Button(
            shape = MaterialTheme.shapes.medium,
            onClick = { seed += 1L },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_new_round)) }
    }
}
