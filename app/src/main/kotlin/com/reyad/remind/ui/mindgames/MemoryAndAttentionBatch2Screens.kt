package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.engine.mindgames.extended.FindDifferenceEngine
import com.reyad.remind.engine.mindgames.extended.NBackEngine
import com.reyad.remind.engine.mindgames.extended.PatternCell
import com.reyad.remind.engine.mindgames.extended.SequenceMemoryState
import com.reyad.remind.engine.mindgames.extended.VisualSearchEngine
import kotlinx.coroutines.delay

// ── G15 N-Back ───────────────────────────────────────────────────────────────

private val nBackSymbols = listOf("A", "B", "C", "D")

@Composable
fun NBackMiniScreen() {
    var seed by rememberRoundSeed()
    var nValue by remember { mutableIntStateOf(1) }
    val totalTrials = 8
    val sequence = remember(seed, nValue) {
        NBackEngine.generateSequence(n = nValue, totalTrials = totalTrials, symbolCount = nBackSymbols.size, seed = seed)
    }
    var index by remember(seed, nValue) { mutableIntStateOf(0) }
    var responses by remember(seed, nValue) { mutableStateOf(emptyList<Boolean>()) }
    val finished = index >= sequence.size

    val result = remember(sequence, responses) {
        if (finished) NBackEngine.score(nValue, sequence, responses) else null
    }
    ReportRound(
        round = sequence,
        outcome = result?.let {
            val correct = it.hits + it.correctRejections
            RoundOutcome(
                completed = true,
                attempts = correct + it.misses + it.falseAlarms,
                correct = correct,
                difficultyId = "N$nValue",
            )
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            listOf(1, 2).forEach { n ->
                FilterChip(
                    selected = nValue == n,
                    onClick = { nValue = n },
                    label = { Text("N = $n") },
                )
            }
        }

        if (result == null) {
            Text(stringResource(R.string.nback_step_format, index + 1, sequence.size, nValue))
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        nBackSymbols[sequence[index]],
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (index < nValue) {
                Text(
                    stringResource(R.string.nback_warmup),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        responses = responses + false
                        index++
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.games_next)) }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        onClick = {
                            responses = responses + false
                            index++
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.nback_no_match)) }
                    Button(
                        shape = MaterialTheme.shapes.medium,
                        onClick = {
                            responses = responses + true
                            index++
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.nback_match)) }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Text(
                    stringResource(
                        R.string.nback_summary_format,
                        result.hits,
                        result.misses,
                        result.falseAlarms,
                        result.correctRejections,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(Spacing.md),
                )
            }
        }

        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            onClick = { seed += 13L },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_new_round)) }
    }
}

// ── G16 Sequence Memory ──────────────────────────────────────────────────────

private val seqGlyphs = listOf("●", "■", "▲", "◆")

@Composable
fun SequenceMemoryMiniScreen() {
    var seed by rememberRoundSeed()
    val initialSeq = remember(seed) {
        val rng = SeededRandom(seed)
        List(4) { rng.nextInt(seqGlyphs.size) }
    }
    var state by remember(seed) { mutableStateOf(SequenceMemoryState(sequence = initialSeq)) }
    var showingExposure by remember(seed) { mutableStateOf(true) }

    var correctTaps by remember(seed) { mutableIntStateOf(0) }

    LaunchedEffect(seed, state.isPaused, showingExposure) {
        if (!showingExposure || state.isPaused) return@LaunchedEffect
        for (i in state.sequence.indices) {
            state = state.copy(exposureIndex = i)
            delay(750L)
            if (state.isPaused) return@LaunchedEffect
        }
        showingExposure = false
    }

    ReportRound(
        round = initialSeq to seed,
        outcome = if (state.completed || state.failed) {
            RoundOutcome(
                completed = true,
                attempts = state.sequence.size,
                correct = if (state.completed) state.sequence.size else correctTaps,
            )
        } else {
            null
        },
        paused = state.isPaused,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.seq_progress_format, state.userPrefix.size, state.sequence.size))

        if (state.isPaused) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.games_paused_hidden), style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (showingExposure) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    val clue = state.exposedClue
                    Text(
                        clue?.let { seqGlyphs[it] } ?: "—",
                        style = MaterialTheme.typography.displayLarge,
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                seqGlyphs.forEachIndexed { idx, glyph ->
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        enabled = !state.failed && !state.completed,
                        onClick = {
                            state = state.tap(idx)
                            if (!state.failed) correctTaps++
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Text(glyph, style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }

        if (state.failed) {
            Text(stringResource(R.string.seq_failed), color = MaterialTheme.colorScheme.error)
        } else if (state.completed) {
            Text(stringResource(R.string.seq_done), color = MaterialTheme.colorScheme.primary)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (showingExposure) {
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { state = state.copy(isPaused = !state.isPaused) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(if (state.isPaused) R.string.games_resume else R.string.games_pause)) }
            }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 17L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G18 Visual Search ────────────────────────────────────────────────────────

private val vsSymbols = listOf("★", "☆", "✦", "✧")

@Composable
fun VisualSearchMiniScreen() {
    var seed by rememberRoundSeed()
    val puzzle = remember(seed) {
        VisualSearchEngine.generate(rows = 4, cols = 4, targetCount = 3, similarityLevel = 2, seed = seed)
    }
    var selected by remember(seed) { mutableStateOf(emptySet<Int>()) }
    var submitted by remember(seed) { mutableStateOf(false) }

    val evaluation = if (submitted) VisualSearchEngine.evaluate(puzzle, selected) else null
    ReportRound(
        round = puzzle,
        outcome = evaluation?.let {
            RoundOutcome(completed = true, attempts = it.hits + it.misses + it.falseAlarms, correct = it.hits)
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.vs_prompt_format, puzzle.targetCount))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until puzzle.rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until puzzle.cols) {
                            val idx = r * puzzle.cols + c
                            val item = puzzle.items[idx]
                            val isSel = idx in selected
                            val description = cellDescription(r, c, vsSymbols.getOrElse(item.symbolId) { "?" })
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .semantics { contentDescription = description }
                                    .clickable(enabled = !submitted) {
                                        selected = if (isSel) selected - idx else selected + idx
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        vsSymbols.getOrElse(item.symbolId) { "?" },
                                        style = MaterialTheme.typography.headlineMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        evaluation?.let { res ->
            Text(
                stringResource(R.string.vs_summary_format, res.hits, res.misses, res.falseAlarms),
                style = MaterialTheme.typography.titleMedium,
                color = if (res.exactMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(
                shape = MaterialTheme.shapes.medium,
                enabled = !submitted,
                onClick = { submitted = true },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 19L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G20 Find Difference ──────────────────────────────────────────────────────

private val fdShapes = listOf("●", "■", "▲", "◆", "★")

private fun PatternCell.compactLabel(): String =
    "${fdShapes.getOrElse(shapeIndex) { "?" }}${colorIndex + 1}·${rotationSteps * 90}°"

@Composable
fun FindDifferenceMiniScreen() {
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    var seed by rememberRoundSeed()
    val puzzle = remember(seed) {
        FindDifferenceEngine.generate(rows = 3, cols = 3, differenceCount = 2, seed = seed)
    }
    var selected by remember(seed) { mutableStateOf(emptySet<Int>()) }
    var submitted by remember(seed) { mutableStateOf(false) }
    var textMode by remember { mutableStateOf(false) }

    val hits = selected.count { it in puzzle.mutatedIndices }
    val misses = puzzle.mutatedIndices.size - hits
    val falseAlarms = selected.size - hits
    ReportRound(
        round = puzzle,
        outcome = if (submitted) {
            RoundOutcome(completed = true, attempts = hits + misses + falseAlarms, correct = hits)
        } else {
            null
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(R.string.fd_text_mode), modifier = Modifier.weight(1f))
            Switch(checked = textMode, onCheckedChange = { textMode = it })
        }

        Text(stringResource(R.string.fd_original), style = MaterialTheme.typography.labelLarge)
        PatternGrid(rows = puzzle.rows, cols = puzzle.cols, cells = puzzle.original, selected = emptySet(), onTap = null)

        Text(stringResource(R.string.fd_modified), style = MaterialTheme.typography.labelLarge)
        PatternGrid(
            rows = puzzle.rows,
            cols = puzzle.cols,
            cells = puzzle.mutated,
            selected = selected,
            onTap = if (submitted) null else { idx ->
                selected = if (idx in selected) selected - idx else selected + idx
            },
        )

        if (textMode && submitted) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val lines = if (isAr) puzzle.textDiffDescriptionsAr() else puzzle.textDiffDescriptionsEn()
                    lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        if (submitted) {
            Text(
                stringResource(R.string.vs_summary_format, hits, misses, falseAlarms),
                style = MaterialTheme.typography.titleMedium,
                color = if (misses == 0 && falseAlarms == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(
                shape = MaterialTheme.shapes.medium,
                enabled = !submitted,
                onClick = { submitted = true },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 23L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

@Composable
private fun PatternGrid(
    rows: Int,
    cols: Int,
    cells: List<PatternCell>,
    selected: Set<Int>,
    onTap: ((Int) -> Unit)?,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val isSel = idx in selected
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(enabled = onTap != null) { onTap?.invoke(idx) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                Text(cells[idx].compactLabel(), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
