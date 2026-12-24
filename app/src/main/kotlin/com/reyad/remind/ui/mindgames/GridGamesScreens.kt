package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.PuzzleRequest
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCage
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesAction
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesEngine
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesState
import com.reyad.remind.engine.mindgames.arithmeticcages.CageOp
import com.reyad.remind.engine.mindgames.extended.BinaryPuzzleSolver
import com.reyad.remind.engine.mindgames.extended.FutoshikiPuzzle
import com.reyad.remind.engine.mindgames.extended.InequalityConstraint
import com.reyad.remind.engine.mindgames.extended.KakuroPuzzle
import com.reyad.remind.engine.mindgames.extended.KakuroRun
import com.reyad.remind.engine.mindgames.logicgrid.GridMark
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridAction
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridEngine
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridState
import com.reyad.remind.engine.mindgames.nonogram.NonogramAction
import com.reyad.remind.engine.mindgames.nonogram.NonogramCell
import com.reyad.remind.engine.mindgames.nonogram.NonogramEngine
import com.reyad.remind.engine.mindgames.nonogram.NonogramState
import com.reyad.remind.ui.MoveRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun defaultGridRules(): SessionRules = SessionRules(
    modeId = "classic",
    checkPolicy = CheckPolicy.SOLUTION,
    mistakeLimit = null,
    autoCleanNotes = false,
    hintsAllowed = false,
)

private fun cageLabel(cage: ArithmeticCage): String = when (cage.op) {
    CageOp.SINGLE -> "${cage.target}"
    CageOp.ADD -> "${cage.target}+"
    CageOp.SUB -> "${cage.target}−"
    CageOp.MUL -> "${cage.target}×"
    CageOp.DIV -> "${cage.target}÷"
}

// ── G02 Arithmetic Cages ─────────────────────────────────────────────────────

@Composable
fun ArithmeticCagesMiniScreen() {
    val engine = remember { ArithmeticCagesEngine() }
    var seed by rememberRoundSeed()
    var state by remember { mutableStateOf<ArithmeticCagesState?>(null) }

    LaunchedEffect(seed) {
        state = null
        val result = withContext(Dispatchers.Default) {
            engine.generate(PuzzleRequest(rulesetId = "classic", size = 3, difficultyId = "EASY", seed = seed, generatorVersion = 1))
        }
        if (result is GenerationResult.Success) {
            // Start with a cell selected, otherwise the number pad opens disabled and looks broken.
            val initial = engine.initial(result.puzzle, defaultGridRules())
            val selected = engine.reduce(initial, ArithmeticCagesAction.Select(0))
            state = (selected as? ActionResult.Accepted)?.state ?: initial
        } else {
            seed += 11L
        }
    }

    val current = state
    if (current == null) {
        LoadingPuzzleBox()
        return
    }

    val size = current.puzzle.size
    val cellToCage = remember(current.puzzle) {
        IntArray(size * size) { -1 }.also { arr ->
            current.puzzle.cages.forEachIndexed { idx, cage ->
                cage.cells.forEach { arr[it] = idx }
            }
        }
    }

    ReportRound(
        round = current.puzzle,
        outcome = if (current.outcome == Outcome.COMPLETED) RoundOutcome.solved(current.mistakes) else null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.games_mistakes_format, current.mistakes))

        current.selectedCell?.let { sel ->
            val cageIdx = cellToCage[sel]
            if (cageIdx >= 0) {
                Text(
                    stringResource(R.string.ac_selected_cage_format, cageLabel(current.puzzle.cages[cageIdx])),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until size) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val cage = current.puzzle.cages[cellToCage[idx]]
                            val showCageLabel = cage.cells.first() == idx
                            val isSelected = current.selectedCell == idx
                            val value = current.values[idx]
                            val bg = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val description = cellDescription(
                                r,
                                c,
                                stringResource(
                                    R.string.cage_cd,
                                    cageLabel(cage),
                                    if (value == 0) stringResource(R.string.cell_empty) else value.toString(),
                                ),
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .heightIn(min = 56.dp)
                                    .semantics {
                                        contentDescription = description
                                    }
                                    .clickable {
                                        val res = engine.reduce(current, ArithmeticCagesAction.Select(idx))
                                        if (res is ActionResult.Accepted) state = res.state
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Box(modifier = Modifier.padding(4.dp)) {
                                    if (showCageLabel) {
                                        Text(
                                            cageLabel(cage),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.align(Alignment.TopStart),
                                        )
                                    }
                                    Text(
                                        if (value == 0) "" else value.toString(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (current.outcome == Outcome.COMPLETED) {
            Text(
                stringResource(R.string.ac_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        MoveRow {
            (1..size).forEach { v ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    enabled = current.selectedCell != null && current.outcome == Outcome.ACTIVE,
                    onClick = {
                        val sel = current.selectedCell ?: return@OutlinedButton
                        val res = engine.reduce(current, ArithmeticCagesAction.Place(sel, v))
                        if (res is ActionResult.Accepted) state = res.state
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(v.toString())
                }
            }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = current.selectedCell != null && current.outcome == Outcome.ACTIVE,
                onClick = {
                    val sel = current.selectedCell ?: return@OutlinedButton
                    val res = engine.reduce(current, ArithmeticCagesAction.Erase(sel))
                    if (res is ActionResult.Accepted) state = res.state
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.games_clear))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = current.history.isNotEmpty() && current.outcome == Outcome.ACTIVE,
                onClick = {
                    val res = engine.reduce(current, ArithmeticCagesAction.Undo)
                    if (res is ActionResult.Accepted) state = res.state
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.game_undo)) }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 11L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G03 Nonogram ─────────────────────────────────────────────────────────────

@Composable
fun NonogramMiniScreen() {
    val engine = remember { NonogramEngine() }
    var seed by rememberRoundSeed()
    var state by remember { mutableStateOf<NonogramState?>(null) }
    var markEmptyMode by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        state = null
        val result = withContext(Dispatchers.Default) {
            engine.generate(PuzzleRequest(rulesetId = "classic", size = 5, difficultyId = "EASY", seed = seed, generatorVersion = 1))
        }
        if (result is GenerationResult.Success) {
            state = engine.initial(result.puzzle, defaultGridRules())
        } else {
            seed += 13L
        }
    }

    val current = state
    if (current == null) {
        LoadingPuzzleBox()
        return
    }

    val rows = current.puzzle.rows
    val cols = current.puzzle.cols

    ReportRound(
        round = current.puzzle,
        outcome = if (current.outcome == Outcome.COMPLETED) RoundOutcome.solved() else null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FilterChip(
                selected = !markEmptyMode,
                onClick = { markEmptyMode = false },
                label = { Text(stringResource(R.string.nono_mode_fill)) },
            )
            FilterChip(
                selected = markEmptyMode,
                onClick = { markEmptyMode = true },
                label = { Text(stringResource(R.string.nono_mode_mark)) },
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                // Column clues header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Spacer(modifier = Modifier.width(44.dp))
                    for (c in 0 until cols) {
                        Text(
                            current.puzzle.colClues[c].joinToString("\n"),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(bottom = 2.dp),
                        )
                    }
                }
                // Grid rows
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            current.puzzle.rowClues[r].joinToString(" "),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp).padding(end = 4.dp),
                        )
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            val cell = current.cells[idx]
                            val targetValue = if (markEmptyMode) {
                                if (cell == NonogramCell.MARKED_EMPTY) NonogramCell.UNKNOWN else NonogramCell.MARKED_EMPTY
                            } else {
                                if (cell == NonogramCell.FILLED) NonogramCell.UNKNOWN else NonogramCell.FILLED
                            }
                            val bg = when (cell) {
                                NonogramCell.FILLED -> MaterialTheme.colorScheme.primary
                                NonogramCell.MARKED_EMPTY -> MaterialTheme.colorScheme.surfaceContainerHigh
                                NonogramCell.UNKNOWN -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val description = cellDescription(
                                r,
                                c,
                                stringResource(
                                    when (cell) {
                                        NonogramCell.FILLED -> R.string.cell_filled
                                        NonogramCell.MARKED_EMPTY -> R.string.cell_crossed
                                        NonogramCell.UNKNOWN -> R.string.cell_empty
                                    },
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(bg, RoundedCornerShape(4.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                                    .semantics { contentDescription = description }
                                    .clickable(enabled = current.outcome == Outcome.ACTIVE) {
                                        val res = engine.reduce(current, NonogramAction.SetCell(idx, targetValue))
                                        if (res is ActionResult.Accepted) state = res.state
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (cell == NonogramCell.MARKED_EMPTY) {
                                    Text(
                                        "×",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (current.outcome == Outcome.COMPLETED) {
            Text(
                stringResource(R.string.nono_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = current.history.isNotEmpty() && current.outcome == Outcome.ACTIVE,
                onClick = {
                    val res = engine.reduce(current, NonogramAction.Undo)
                    if (res is ActionResult.Accepted) state = res.state
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.game_undo)) }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 13L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G06 Logic Grid ───────────────────────────────────────────────────────────

@Composable
fun LogicGridMiniScreen() {
    val engine = remember { LogicGridEngine() }
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    var seed by rememberRoundSeed()
    var state by remember { mutableStateOf<LogicGridState?>(null) }

    LaunchedEffect(seed) {
        state = null
        val result = withContext(Dispatchers.Default) {
            engine.generate(PuzzleRequest(rulesetId = "classic", size = 3, difficultyId = "EASY", seed = seed, generatorVersion = 1))
        }
        if (result is GenerationResult.Success) {
            state = engine.initial(result.puzzle, defaultGridRules())
        } else {
            seed += 17L
        }
    }

    val current = state
    if (current == null) {
        LoadingPuzzleBox()
        return
    }

    val n = current.puzzle.size
    val labels = current.puzzle.labels

    ReportRound(
        round = current.puzzle,
        outcome = if (current.outcome == Outcome.COMPLETED) RoundOutcome.solved() else null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.lg_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                current.puzzle.clues.forEachIndexed { idx, clue ->
                    Text(
                        "${idx + 1}. ${clue.format(labels, isAr)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(modifier = Modifier.width(68.dp))
                for (v in 0 until n) {
                    Text(
                        labels.value(v, isAr),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            for (item in 0 until n) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        labels.item(item, isAr),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(68.dp),
                    )
                    for (v in 0 until n) {
                        val mark = current.grid[item * n + v]
                        val nextMark = when (mark) {
                            GridMark.UNKNOWN -> GridMark.YES
                            GridMark.YES -> GridMark.NO
                            GridMark.NO -> GridMark.UNKNOWN
                        }
                        val (symbol, bg) = when (mark) {
                            GridMark.UNKNOWN -> "?" to MaterialTheme.colorScheme.surfaceContainerLow
                            GridMark.YES -> "✓" to MaterialTheme.colorScheme.primaryContainer
                            GridMark.NO -> "×" to MaterialTheme.colorScheme.errorContainer
                        }
                        val markLabel = stringResource(
                            when (mark) {
                                GridMark.UNKNOWN -> R.string.mark_unknown
                                GridMark.YES -> R.string.mark_yes
                                GridMark.NO -> R.string.mark_no
                            },
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .semantics {
                                    contentDescription = "${labels.item(item, isAr)} ${labels.value(v, isAr)} $markLabel"
                                }
                                .clickable(enabled = current.outcome == Outcome.ACTIVE) {
                                    val res = engine.reduce(current, LogicGridAction.SetMark(item, v, nextMark))
                                    if (res is ActionResult.Accepted) state = res.state
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = bg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(symbol, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
        }

        if (current.outcome == Outcome.COMPLETED) {
            Text(
                stringResource(R.string.lg_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = current.history.isNotEmpty() && current.outcome == Outcome.ACTIVE,
                onClick = {
                    val res = engine.reduce(current, LogicGridAction.Undo)
                    if (res is ActionResult.Accepted) state = res.state
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.game_undo)) }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 17L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G07 Kakuro ───────────────────────────────────────────────────────────────

internal val curatedKakuroPuzzles = listOf(
    KakuroPuzzle(
        rows = 3,
        cols = 3,
        playableCells = setOf(4, 5, 7, 8),
        runs = listOf(
            KakuroRun(listOf(4, 5), 4),   // 1 + 3
            KakuroRun(listOf(7, 8), 6),   // 2 + 4
            KakuroRun(listOf(4, 7), 3),   // 1 + 2
            KakuroRun(listOf(5, 8), 7),   // 3 + 4
        ),
        solution = mapOf(4 to 1, 5 to 3, 7 to 2, 8 to 4),
    ),
    KakuroPuzzle(
        rows = 3,
        cols = 3,
        playableCells = setOf(4, 5, 7, 8),
        runs = listOf(
            KakuroRun(listOf(4, 5), 11),  // 4 + 7
            KakuroRun(listOf(7, 8), 14),  // 6 + 8
            KakuroRun(listOf(4, 7), 9),   // 4 + 5
            KakuroRun(listOf(5, 8), 16),  // 7 + 9
        ),
        solution = mapOf(4 to 4, 5 to 7, 7 to 5, 8 to 9),
    ),
    KakuroPuzzle(
        rows = 3,
        cols = 3,
        playableCells = setOf(4, 5, 7, 8),
        runs = listOf(
            KakuroRun(listOf(4, 5), 11),  // 2 + 9
            KakuroRun(listOf(7, 8), 12),  // 5 + 7
            KakuroRun(listOf(4, 7), 6),   // 2 + 4
            KakuroRun(listOf(5, 8), 17),  // 9 + 8
        ),
        solution = mapOf(4 to 2, 5 to 9, 7 to 4, 8 to 8),
    ),
)

@Composable
fun KakuroMiniScreen() {
    val host = LocalRoundHost.current
    var puzzleIndex by remember { mutableIntStateOf(host.newSeed().toInt()) }
    var resets by remember { mutableIntStateOf(0) }
    val puzzle = curatedKakuroPuzzles[puzzleIndex % curatedKakuroPuzzles.size]
    var values by remember(puzzleIndex) { mutableStateOf(IntArray(puzzle.rows * puzzle.cols)) }
    var selectedCell by remember(puzzleIndex) { mutableStateOf<Int?>(puzzle.playableCells.minOrNull()) }

    val solved = puzzle.runs.all { it.isSatisfied(values) }
    val rowSumAt = mapOf(1 to puzzle.runs[0].targetSum, 2 to puzzle.runs[1].targetSum)
    val colSumAt = mapOf(1 to puzzle.runs[2].targetSum, 2 to puzzle.runs[3].targetSum)

    ReportRound(round = puzzleIndex to resets, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until puzzle.rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (c in 0 until puzzle.cols) {
                            val idx = r * puzzle.cols + c
                            val isPlayable = idx in puzzle.playableCells
                            val isSelected = selectedCell == idx
                            if (!isPlayable) {
                                val label = when {
                                    r == 0 && c > 0 -> "↓${colSumAt[c]}"
                                    c == 0 && r > 0 -> "→${rowSumAt[r]}"
                                    else -> ""
                                }
                                Surface(
                                    modifier = Modifier.weight(1f).aspectRatio(1f),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            } else {
                                val v = values[idx]
                                val description = cellDescription(r, c, v.takeIf { it != 0 })
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .semantics { contentDescription = description }
                                        .clickable { selectedCell = idx },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (v == 0) "" else v.toString(),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(
                stringResource(R.string.kakuro_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // 1–9 digit pad split into two clean rows
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            MoveRow {
                (1..5).forEach { d ->
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        enabled = selectedCell != null && !solved,
                        onClick = {
                            val sel = selectedCell ?: return@OutlinedButton
                            values = values.copyOf().also { it[sel] = d }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text(d.toString()) }
                }
            }
            MoveRow {
                (6..9).forEach { d ->
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        enabled = selectedCell != null && !solved,
                        onClick = {
                            val sel = selectedCell ?: return@OutlinedButton
                            values = values.copyOf().also { it[sel] = d }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text(d.toString()) }
                }
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    enabled = selectedCell != null && !solved,
                    onClick = {
                        val sel = selectedCell ?: return@OutlinedButton
                        values = values.copyOf().also { it[sel] = 0 }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("×") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    values = IntArray(puzzle.rows * puzzle.cols)
                    resets++
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_reset)) }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { puzzleIndex++ },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G08 Binary Puzzle ────────────────────────────────────────────────────────

private data class BinaryFixture(val size: Int, val givens: List<Int>)

private val curatedBinaryPuzzles = listOf(
    BinaryFixture(
        size = 4,
        givens = listOf(
            0, -1, 1, -1,
            -1, 0, -1, 1,
            -1, -1, 0, -1,
            1, -1, -1, 0,
        ),
    ),
    BinaryFixture(
        size = 4,
        givens = listOf(
            -1, 1, 0, -1,
            0, -1, -1, 1,
            1, -1, -1, 0,
            -1, 0, 1, -1,
        ),
    ),
)

@Composable
fun BinaryPuzzleMiniScreen() {
    val host = LocalRoundHost.current
    var puzzleIndex by remember { mutableIntStateOf(host.newSeed().toInt()) }
    var resets by remember { mutableIntStateOf(0) }
    val fixture = curatedBinaryPuzzles[puzzleIndex % curatedBinaryPuzzles.size]
    val size = fixture.size
    var board by remember(puzzleIndex) { mutableStateOf(fixture.givens.toIntArray()) }
    val solved = BinaryPuzzleSolver.isValidComplete(size, board)

    ReportRound(round = puzzleIndex to resets, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.bin_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until size) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val isGiven = fixture.givens[idx] != -1
                            val value = board[idx]
                            val nextValue = when (value) {
                                -1 -> 0
                                0 -> 1
                                else -> -1
                            }
                            val description = cellDescription(r, c, value.takeIf { it != -1 })
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .semantics {
                                        contentDescription = description
                                    }
                                    .clickable(enabled = !isGiven && !solved) {
                                        board = board.copyOf().also { it[idx] = nextValue }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isGiven) MaterialTheme.colorScheme.surfaceContainerHighest
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        when (value) {
                                            0 -> "0"
                                            1 -> "1"
                                            else -> "·"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isGiven) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(
                stringResource(R.string.bin_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    board = fixture.givens.toIntArray()
                    resets++
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_reset)) }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { puzzleIndex++ },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G09 Futoshiki ────────────────────────────────────────────────────────────

private val curatedFutoshikiPuzzles = listOf(
    FutoshikiPuzzle(
        size = 4,
        givens = listOf(
            0, 0, 0, 0,
            0, 0, 0, 3,
            0, 0, 0, 0,
            0, 0, 0, 0,
        ),
        inequalities = listOf(
            InequalityConstraint(lessCell = 0, greaterCell = 1),
            InequalityConstraint(lessCell = 1, greaterCell = 2),
            InequalityConstraint(lessCell = 4, greaterCell = 5),
            InequalityConstraint(lessCell = 8, greaterCell = 4),
            InequalityConstraint(lessCell = 13, greaterCell = 14),
            InequalityConstraint(lessCell = 14, greaterCell = 15),
        ),
        solution = listOf(
            1, 2, 3, 4,
            2, 4, 1, 3,
            3, 1, 4, 2,
            4, 3, 2, 1,
        ),
    ),
)

@Composable
fun FutoshikiMiniScreen() {
    val puzzle = curatedFutoshikiPuzzles[0]
    val size = puzzle.size
    var board by remember { mutableStateOf(puzzle.givens.toIntArray()) }
    var selectedCell by remember { mutableStateOf<Int?>(0) }

    val allFilled = board.all { it in 1..size }
    val latinOk = allFilled && (0 until size).all { i ->
        (0 until size).map { c -> board[i * size + c] }.toSet().size == size &&
            (0 until size).map { r -> board[r * size + i] }.toSet().size == size
    }
    val inequalitiesOk = puzzle.inequalities.all { it.isSatisfied(board) }
    val solved = latinOk && inequalitiesOk

    var resets by remember { mutableIntStateOf(0) }
    ReportRound(round = resets, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until size) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val isGiven = puzzle.givens[idx] != 0
                            val isSelected = selectedCell == idx
                            val v = board[idx]
                            val description = cellDescription(r, c, v.takeIf { it != 0 })
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .semantics {
                                        contentDescription = description
                                    }
                                    .clickable(enabled = !isGiven && !solved) { selectedCell = idx },
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    isGiven -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (v == 0) "" else v.toString(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                            if (c < size - 1) {
                                InequalitySign(puzzle, idx, idx + 1, vertical = false, Modifier.width(SignSlot))
                            }
                        }
                    }
                    if (r < size - 1) {
                        Row(Modifier.fillMaxWidth().heightIn(min = SignSlot), verticalAlignment = Alignment.CenterVertically) {
                            for (c in 0 until size) {
                                val idx = r * size + c
                                InequalitySign(puzzle, idx, idx + size, vertical = true, Modifier.weight(1f))
                                if (c < size - 1) Spacer(Modifier.width(SignSlot))
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(
                stringResource(R.string.futo_solved),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        MoveRow {
            (1..size).forEach { d ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    enabled = selectedCell != null && !solved,
                    onClick = {
                        val sel = selectedCell ?: return@OutlinedButton
                        if (puzzle.givens[sel] == 0) {
                            board = board.copyOf().also { it[sel] = d }
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(d.toString()) }
            }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = selectedCell != null && !solved,
                onClick = {
                    val sel = selectedCell ?: return@OutlinedButton
                    if (puzzle.givens[sel] == 0) {
                        board = board.copyOf().also { it[sel] = 0 }
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_clear)) }
        }

        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            onClick = {
                board = puzzle.givens.toIntArray()
                resets++
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_reset)) }
    }
}

private val SignSlot = 24.dp

/** The sign between two neighbouring cells, pointing at the smaller one; empty when they are not compared. */
@Composable
private fun InequalitySign(puzzle: FutoshikiPuzzle, first: Int, second: Int, vertical: Boolean, modifier: Modifier) {
    val firstIsLess = puzzle.inequalities.any { it.lessCell == first && it.greaterCell == second }
    val firstIsGreater = puzzle.inequalities.any { it.lessCell == second && it.greaterCell == first }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (firstIsLess || firstIsGreater) {
            val description = stringResource(
                when {
                    vertical && firstIsLess -> R.string.futo_above_less
                    vertical -> R.string.futo_above_greater
                    firstIsLess -> R.string.futo_left_less
                    else -> R.string.futo_left_greater
                },
            )
            Text(
                // One glyph turned for the vertical case, so all signs look alike.
                if (firstIsLess) "<" else ">",
                modifier = Modifier
                    .rotate(if (vertical) 90f else 0f)
                    .semantics { contentDescription = description },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
internal fun LoadingPuzzleBox() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(Spacing.sm))
        Text(stringResource(R.string.games_loading))
    }
}
