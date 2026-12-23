package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.mindgames.extended.ColorWordInterferenceEngine
import com.reyad.remind.engine.mindgames.extended.GridPoint
import com.reyad.remind.engine.mindgames.extended.MentalRotationEngine
import com.reyad.remind.engine.mindgames.extended.NumberHuntEngine
import com.reyad.remind.engine.mindgames.extended.NumberHuntState
import com.reyad.remind.engine.mindgames.extended.SelectiveAttentionEngine
import com.reyad.remind.engine.mindgames.extended.StroopColor

private fun StroopColor.toComposeColor(): Color = when (this) {
    StroopColor.RED -> Color(0xFFD32F2F)
    StroopColor.BLUE -> Color(0xFF1976D2)
    StroopColor.GREEN -> Color(0xFF388E3C)
    StroopColor.YELLOW -> Color(0xFFF9A825)
}

@Composable
fun StroopMiniScreen() {
    var seed by rememberRoundSeed()
    var shapeMode by remember { mutableStateOf(false) }
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    val trials = remember(seed, shapeMode) {
        ColorWordInterferenceEngine.generateTrials(count = 8, seed = seed, accessibleShapeMode = shapeMode)
    }
    val answers = remember(seed, shapeMode) { mutableStateListOf<StroopColor>() }
    val done = answers.size >= trials.size

    val score = if (done) ColorWordInterferenceEngine.score(trials, answers.toList()) else null
    ReportRound(
        round = trials,
        outcome = score?.let { RoundOutcome(completed = true, attempts = it.totalTrials, correct = it.totalCorrect) },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.stroop_shape_mode))
            Switch(checked = shapeMode, onCheckedChange = { shapeMode = it })
        }
        if (score == null) {
            val t = trials[answers.size]
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (isAr) t.wordAr else t.wordEn,
                        style = MaterialTheme.typography.displayMedium,
                        color = t.inkColor.toComposeColor(),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StroopColor.entries.forEach { color ->
                    Button(
                        shape = MaterialTheme.shapes.medium,
                        onClick = { answers.add(color) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isAr) color.labelAr else color.labelEn)
                    }
                }
            }
        } else {
            Text(
                stringResource(
                    R.string.stroop_summary_format,
                    score.congruentCorrect,
                    score.congruentTotal,
                    score.incongruentCorrect,
                    score.incongruentTotal,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { seed += 19L }) { Text(stringResource(R.string.games_new_round)) }
    }
}

@Composable
fun NumberHuntMiniScreen() {
    var seed by rememberRoundSeed()
    val puzzle = remember(seed) { NumberHuntEngine.generate(size = 3, seed = seed) }
    var state by remember(seed) { mutableStateOf(NumberHuntState(puzzle)) }

    ReportRound(
        round = puzzle,
        outcome = if (state.completed) {
            RoundOutcome(completed = true, attempts = puzzle.grid.size + state.mistakes, correct = puzzle.grid.size)
        } else {
            null
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.hunt_next_format, state.nextExpected.coerceAtMost(puzzle.grid.size), state.mistakes))
        for (r in 0 until puzzle.size) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                for (c in 0 until puzzle.size) {
                    val idx = r * puzzle.size + c
                    val value = puzzle.grid[idx]
                    val cleared = value < state.nextExpected
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        onClick = { state = state.tapCell(idx) },
                        enabled = !cleared && !state.completed,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (cleared) "✓" else value.toString(), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
        if (state.completed) {
            Text(stringResource(R.string.hunt_done), color = MaterialTheme.colorScheme.primary)
        }
        OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { seed += 23L }) { Text(stringResource(R.string.games_new_round)) }
    }
}

@Composable
fun SelectiveAttentionMiniScreen() {
    var seed by rememberRoundSeed()
    val stream = remember(seed) { SelectiveAttentionEngine.generateStream(count = 10, targetRate = 0.4, similarity = 2, seed = seed) }
    val responses = remember(seed) { mutableStateListOf<Boolean>() }
    val done = responses.size >= stream.size

    val result = if (done) SelectiveAttentionEngine.score(stream, responses.toList()) else null
    ReportRound(
        round = stream,
        outcome = result?.let {
            RoundOutcome(completed = true, attempts = stream.size, correct = it.hits + it.correctRejections)
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (result == null) {
            val stim = stream[responses.size]
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (stim.isTarget) stringResource(R.string.sa_target_label) else "● #${stim.symbolId}",
                        style = MaterialTheme.typography.displaySmall,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Button(shape = MaterialTheme.shapes.medium, onClick = { responses.add(true) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.sa_hit_btn))
                }
                OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { responses.add(false) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.sa_skip_label))
                }
            }
        } else {
            Text(
                stringResource(
                    R.string.sa_summary_format,
                    result.hits,
                    result.misses,
                    result.falseAlarms,
                    result.correctRejections,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { seed += 29L }) { Text(stringResource(R.string.games_new_round)) }
    }
}

@Composable
fun MentalRotationMiniScreen() {
    var seed by rememberRoundSeed()
    val base = remember(seed) { MentalRotationEngine.generateAsymmetricShape(seed) }
    val options = remember(seed) {
        val rotated = MentalRotationEngine.rotate90(base)
        val mirror = MentalRotationEngine.mirrorX(base)
        if ((seed % 2L) == 0L) listOf(rotated, mirror) else listOf(mirror, rotated)
    }
    var pickedIndex by remember(seed) { mutableIntStateOf(-1) }

    val tally = rememberQuizTally()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
        tally.Score()
        Text(stringResource(R.string.mr_prompt), style = MaterialTheme.typography.bodyLarge)
        Card {
            ShapePreview(points = base, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(Spacing.md))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            options.forEachIndexed { idx, opt ->
                Card(onClick = {
                    if (pickedIndex < 0) {
                        pickedIndex = idx
                        tally.answer(MentalRotationEngine.isRotationEquivalent(base, opt))
                    }
                }) {
                    ShapePreview(
                        points = opt,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(Spacing.md),
                    )
                }
            }
        }
        if (pickedIndex >= 0) {
            val ok = MentalRotationEngine.isRotationEquivalent(base, options[pickedIndex])
            Text(
                if (ok) stringResource(R.string.games_correct) else stringResource(R.string.games_incorrect),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            enabled = pickedIndex >= 0,
            onClick = {
                tally.nextQuestion()
                seed += 31L
            },
        ) { Text(stringResource(R.string.games_next)) }
    }
}

@Composable
private fun ShapePreview(points: Set<GridPoint>, color: Color, modifier: Modifier = Modifier) {
    val norm = MentalRotationEngine.normalize(points)
    Canvas(modifier = modifier.size(88.dp)) {
        val cell = 24.dp.toPx()
        norm.forEach { p ->
            drawRect(
                color = color,
                topLeft = Offset(p.x * cell, p.y * cell),
                size = Size(cell - 4f, cell - 4f),
            )
        }
    }
}
