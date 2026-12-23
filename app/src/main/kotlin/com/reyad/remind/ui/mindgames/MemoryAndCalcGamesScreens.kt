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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.reyad.remind.engine.mindgames.arithmeticcages.Rational
import com.reyad.remind.engine.mindgames.extended.NumberRecallGenerator
import com.reyad.remind.engine.mindgames.extended.PatternRecallGenerator
import com.reyad.remind.engine.mindgames.extended.RecallShape
import com.reyad.remind.engine.mindgames.extended.SafeExpressionEvaluator
import com.reyad.remind.engine.mindgames.memorymatrix.MatrixPhase
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixAction
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixEngine
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixState
import com.reyad.remind.ui.MoveRow
import kotlinx.coroutines.delay

// ── G04 Memory Matrix ────────────────────────────────────────────────────────

@Composable
fun MemoryMatrixMiniScreen() {
    val engine = remember { MemoryMatrixEngine() }
    val rules = remember {
        SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = null,
            autoCleanNotes = false,
            hintsAllowed = false,
        )
    }
    var seed by rememberRoundSeed()
    var state by remember { mutableStateOf<MemoryMatrixState?>(null) }

    LaunchedEffect(seed) {
        val res = engine.generate(PuzzleRequest(rulesetId = "classic", size = 3, difficultyId = "EASY", seed = seed, generatorVersion = 1))
        if (res is GenerationResult.Success) {
            state = engine.initial(res.puzzle, rules)
        }
    }

    val current = state
    if (current == null) {
        LoadingPuzzleBox()
        return
    }

    // Pause-safe exposure timer: only ticks when ACTIVE and in EXPOSURE phase.
    LaunchedEffect(seed, current.outcome, current.phase) {
        while (state?.outcome == Outcome.ACTIVE && state?.phase == MatrixPhase.EXPOSURE) {
            delay(100L)
            val s = state ?: break
            val next = engine.reduce(s, MemoryMatrixAction.TickExposure(100L))
            if (next is ActionResult.Accepted) state = next.state
        }
    }

    val size = current.puzzle.size
    val isPaused = current.outcome == Outcome.PAUSED

    ReportRound(
        round = current.puzzle,
        outcome = current.evaluation?.let {
            RoundOutcome(completed = true, attempts = it.correct + it.missed + it.falseAlarms, correct = it.correct)
        },
        paused = isPaused,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        val statusText = when {
            isPaused -> stringResource(R.string.games_paused_hidden)
            current.phase == MatrixPhase.EXPOSURE -> stringResource(R.string.mm_memorize)
            current.phase == MatrixPhase.RECALL -> stringResource(R.string.mm_recall_prompt)
            else -> ""
        }
        if (statusText.isNotEmpty()) {
            Text(statusText, style = MaterialTheme.typography.bodyLarge)
        }

        if (current.phase == MatrixPhase.RECALL && !isPaused) {
            Text(
                stringResource(R.string.mm_selected_format, current.selectedCells.size, current.puzzle.targets.size),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        if (isPaused) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.games_paused_hidden), style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (r in 0 until size) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (c in 0 until size) {
                                val idx = r * size + c
                                val showTarget = current.targetsVisible && idx in current.puzzle.targets
                                val isSelected = idx in current.selectedCells
                                val inFeedback = current.phase == MatrixPhase.FEEDBACK
                                val isCorrectHit = inFeedback && idx in current.puzzle.targets && isSelected
                                val isMissed = inFeedback && idx in current.puzzle.targets && !isSelected
                                val isFalseAlarm = inFeedback && idx !in current.puzzle.targets && isSelected

                                val bg = when {
                                    showTarget -> MaterialTheme.colorScheme.primary
                                    isCorrectHit -> MaterialTheme.colorScheme.primary
                                    isFalseAlarm -> MaterialTheme.colorScheme.error
                                    isMissed -> MaterialTheme.colorScheme.tertiaryContainer
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val description = cellDescription(
                                    r,
                                    c,
                                    stringResource(
                                        when {
                                            showTarget || isCorrectHit -> R.string.cell_target
                                            isMissed -> R.string.cell_missed
                                            isFalseAlarm -> R.string.cell_wrong
                                            isSelected -> R.string.cell_selected
                                            else -> R.string.cell_empty
                                        },
                                    ),
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .semantics { contentDescription = description }
                                        .clickable(enabled = current.phase == MatrixPhase.RECALL && !isPaused) {
                                            val res = engine.reduce(current, MemoryMatrixAction.ToggleCell(idx))
                                            if (res is ActionResult.Accepted) state = res.state
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when {
                                            isMissed -> Text("○", style = MaterialTheme.typography.titleLarge)
                                            isFalseAlarm -> Text("×", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onError)
                                            isCorrectHit -> Text("✓", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        current.evaluation?.let { eval ->
            Text(
                stringResource(R.string.mm_feedback_format, eval.correct, eval.missed, eval.falseAlarms),
                style = MaterialTheme.typography.titleMedium,
                color = if (eval.isExactMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (current.outcome == Outcome.ACTIVE || current.outcome == Outcome.PAUSED) {
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        val action = if (isPaused) MemoryMatrixAction.Resume else MemoryMatrixAction.Pause
                        val res = engine.reduce(current, action)
                        if (res is ActionResult.Accepted) state = res.state
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(if (isPaused) R.string.games_resume else R.string.games_pause))
                }
            }
            if (current.phase == MatrixPhase.RECALL && !isPaused) {
                Button(
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        val res = engine.reduce(current, MemoryMatrixAction.Submit)
                        if (res is ActionResult.Accepted) state = res.state
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.games_submit)) }
            }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 19L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G12 Target Number ────────────────────────────────────────────────────────

private data class TargetRound(val operands: List<Int>, val target: Int)

/** The puzzle is to combine the given numbers, so typing the target itself must not count. */
internal fun usesExactly(expression: String, operands: List<Int>): Boolean =
    Regex("\\d+").findAll(expression).map { it.value.toBigInteger() }.sorted().toList() ==
        operands.map { it.toBigInteger() }.sorted()

private val targetRounds = listOf(
    TargetRound(listOf(2, 3, 5), 25),
    TargetRound(listOf(4, 6, 2), 20),
    TargetRound(listOf(3, 7, 5), 26),
    TargetRound(listOf(8, 2, 3, 4), 24),
    TargetRound(listOf(5, 9, 2), 23),
)

@Composable
fun TargetNumberMiniScreen() {
    val host = LocalRoundHost.current
    var roundIdx by remember { mutableIntStateOf(host.newSeed().toInt()) }
    val round = targetRounds[roundIdx % targetRounds.size]
    var expression by remember(roundIdx) { mutableStateOf("") }
    var evaluatedText by remember(roundIdx) { mutableStateOf<String?>(null) }
    var isMatch by remember(roundIdx) { mutableStateOf<Boolean?>(null) }

    var usesGivenNumbers by remember(roundIdx) { mutableStateOf(true) }
    var wrongTries by remember(roundIdx) { mutableIntStateOf(0) }
    ReportRound(round = roundIdx, outcome = if (isMatch == true) RoundOutcome.solved(wrongTries) else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(R.string.tn_target_format, round.target),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(round.operands.joinToString("   "), style = MaterialTheme.typography.titleLarge)
            }
        }

        // Quick tap chips for operands & operators
        MoveRow {
            round.operands.forEach { n ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { expression += n.toString() },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(n.toString()) }
            }
        }
        MoveRow {
            listOf("+", "-", "*", "/", "(", ")").forEach { op ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { expression += op },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(mathSign(op)) }
            }
        }

        LeftToRight {
            OutlinedTextField(
                value = expression,
                onValueChange = { expression = it },
                label = { Text(stringResource(R.string.tn_expr_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(
                shape = MaterialTheme.shapes.medium,
                enabled = expression.isNotBlank() && isMatch != true,
                onClick = {
                    val result = SafeExpressionEvaluator.evaluate(expression)
                    usesGivenNumbers = usesExactly(expression, round.operands)
                    if (result == null) {
                        evaluatedText = null
                        isMatch = false
                    } else {
                        val display = if (result.den == 1L) result.num.toString() else "${result.num}/${result.den}"
                        evaluatedText = display
                        isMatch = usesGivenNumbers && result.equalsExact(Rational.of(round.target))
                    }
                    if (isMatch == false) wrongTries++
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { expression = ""; evaluatedText = null; isMatch = null },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_clear)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { roundIdx++ },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }

        isMatch?.let { ok ->
            val msg = when {
                evaluatedText == null -> stringResource(R.string.tn_invalid_expr)
                !usesGivenNumbers -> stringResource(R.string.tn_use_all)
                ok -> stringResource(R.string.games_correct)
                else -> stringResource(R.string.tn_result_format, evaluatedText!!)
            }
            Text(
                msg,
                style = MaterialTheme.typography.titleMedium,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
}

// ── G13 Number Recall ────────────────────────────────────────────────────────

@Composable
fun NumberRecallMiniScreen() {
    var seed by rememberRoundSeed()
    val trial = remember(seed) { NumberRecallGenerator.generate(length = 5, seed = seed, exposureMs = 2500L) }
    var isRecallPhase by remember(seed) { mutableStateOf(false) }
    var isPaused by remember(seed) { mutableStateOf(false) }
    var entered by remember(seed) { mutableStateOf("") }
    var submitted by remember(seed) { mutableStateOf<List<Int>?>(null) }

    LaunchedEffect(seed, isPaused, isRecallPhase) {
        if (!isPaused && !isRecallPhase) {
            delay(trial.exposureMs)
            isRecallPhase = true
        }
    }

    ReportRound(
        round = trial,
        outcome = submitted?.let {
            RoundOutcome(completed = true, attempts = trial.expected.size, correct = trial.correctPositions(it))
        },
        paused = isPaused,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (isPaused) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.games_paused_hidden), style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (!isRecallPhase) {
            Text(stringResource(R.string.nr_memorize), style = MaterialTheme.typography.bodyLarge)
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    LeftToRight {
                        Text(
                            trial.expected.joinToString("  "),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else {
            Text(stringResource(R.string.nr_enter_prompt), style = MaterialTheme.typography.bodyLarge)
            OutlinedTextField(
                value = entered,
                readOnly = submitted != null,
                onValueChange = { entered = it.filter(Char::isDigit).take(trial.expected.size) },
                label = { Text(stringResource(R.string.math_answer_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            submitted?.let { ans ->
                val exact = trial.evaluate(ans)
                val positions = trial.correctPositions(ans)
                Text(
                    if (exact) stringResource(R.string.games_correct)
                    else stringResource(R.string.nr_positions_format, positions, trial.expected.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (exact) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (!isRecallPhase) {
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { isPaused = !isPaused },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(if (isPaused) R.string.games_resume else R.string.games_pause)) }
            }
            if (isRecallPhase && !isPaused) {
                Button(
                    shape = MaterialTheme.shapes.medium,
                    enabled = entered.length == trial.expected.size && submitted == null,
                    onClick = { submitted = entered.map { it.digitToInt() } },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.games_submit)) }
            }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 23L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

// ── G14 Pattern Recall ───────────────────────────────────────────────────────

@Composable
private fun RecallShape.label(): String = when (this) {
    RecallShape.CIRCLE -> stringResource(R.string.shape_circle)
    RecallShape.SQUARE -> stringResource(R.string.shape_square)
    RecallShape.TRIANGLE -> stringResource(R.string.shape_triangle)
    RecallShape.DIAMOND -> stringResource(R.string.shape_diamond)
    RecallShape.STAR -> stringResource(R.string.shape_star)
    RecallShape.HEXAGON -> stringResource(R.string.shape_hexagon)
}

private fun RecallShape.glyph(): String = when (this) {
    RecallShape.CIRCLE -> "●"
    RecallShape.SQUARE -> "■"
    RecallShape.TRIANGLE -> "▲"
    RecallShape.DIAMOND -> "◆"
    RecallShape.STAR -> "★"
    RecallShape.HEXAGON -> "⬢"
}

@Composable
fun PatternRecallMiniScreen() {
    var seed by rememberRoundSeed()
    val variety = 4
    val trial = remember(seed) { PatternRecallGenerator.generate(length = 4, variety = variety, seed = seed, exposureMs = 2500L) }
    val palette = remember { RecallShape.entries.take(variety) }
    var isRecallPhase by remember(seed) { mutableStateOf(false) }
    var isPaused by remember(seed) { mutableStateOf(false) }
    var chosen by remember(seed) { mutableStateOf(emptyList<RecallShape>()) }
    var evaluated by remember(seed) { mutableStateOf(false) }

    LaunchedEffect(seed, isPaused, isRecallPhase) {
        if (!isPaused && !isRecallPhase) {
            delay(trial.exposureMs)
            isRecallPhase = true
        }
    }

    ReportRound(
        round = trial,
        outcome = if (evaluated) {
            RoundOutcome(completed = true, attempts = trial.expected.size, correct = trial.correctPositions(chosen))
        } else {
            null
        },
        paused = isPaused,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (isPaused) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.games_paused_hidden), style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (!isRecallPhase) {
            Text(stringResource(R.string.pr_memorize), style = MaterialTheme.typography.bodyLarge)
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    trial.expected.forEach { shape ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(shape.glyph(), style = MaterialTheme.typography.displaySmall)
                            Text(shape.label(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        } else {
            Text(stringResource(R.string.pr_enter_prompt), style = MaterialTheme.typography.bodyLarge)
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(trial.expected.size) { idx ->
                        val s = chosen.getOrNull(idx)
                        Text(s?.glyph() ?: "—", style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                palette.forEach { shape ->
                    OutlinedButton(
                        shape = MaterialTheme.shapes.medium,
                        enabled = chosen.size < trial.expected.size && !evaluated,
                        onClick = { chosen = chosen + shape },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(shape.glyph(), style = MaterialTheme.typography.titleMedium)
                            Text(shape.label(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (evaluated) {
                val exact = trial.evaluate(chosen)
                val positions = trial.correctPositions(chosen)
                Text(
                    if (exact) stringResource(R.string.games_correct)
                    else stringResource(R.string.nr_positions_format, positions, trial.expected.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (exact) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (!isRecallPhase) {
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { isPaused = !isPaused },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(if (isPaused) R.string.games_resume else R.string.games_pause)) }
            }
            if (isRecallPhase && !isPaused) {
                Button(
                    shape = MaterialTheme.shapes.medium,
                    enabled = chosen.size == trial.expected.size && !evaluated,
                    onClick = { evaluated = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.games_submit)) }
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { chosen = emptyList(); evaluated = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.games_clear)) }
            }
            Button(
                shape = MaterialTheme.shapes.medium,
                onClick = { seed += 29L },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}
