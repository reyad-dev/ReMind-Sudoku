package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.mindgames.arithmeticcages.Rational
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerGuessRecord
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerOracle
import com.reyad.remind.engine.mindgames.extended.MathOp
import com.reyad.remind.engine.mindgames.extended.MentalMathGenerator
import com.reyad.remind.engine.mindgames.extended.NumberSequenceGenerator
import com.reyad.remind.engine.mindgames.extended.SequenceRuleFamily
import com.reyad.remind.engine.mindgames.hanoi.HanoiAction
import com.reyad.remind.engine.mindgames.hanoi.HanoiEngine
import com.reyad.remind.engine.mindgames.hanoi.HanoiPuzzle
import com.reyad.remind.ui.MoveRow

@Composable
fun CodeBreakerMiniScreen() {
    var seed by rememberRoundSeed()
    val secret = remember(seed) {
        val rng = SeededRandom(seed)
        List(4) { rng.nextInt(6) }
    }
    var draft by remember(seed) { mutableStateOf(emptyList<Int>()) }
    val history = remember(seed) { mutableStateListOf<CodeBreakerGuessRecord>() }
    val maxGuesses = 10
    val solved = history.lastOrNull()?.feedback?.exact == 4

    val lost = !solved && history.size >= maxGuesses

    ReportRound(
        round = seed,
        outcome = when {
            solved -> RoundOutcome.solved(mistakes = history.size - 1)
            lost -> RoundOutcome(completed = false, attempts = 1, correct = 0, mistakes = history.size)
            else -> null
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.cb_remaining_format, (maxGuesses - history.size).coerceAtLeast(0)))
        LeftToRight {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(4) { idx ->
                        Text(
                            draft.getOrNull(idx)?.toString() ?: "—",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    }
                }
            }
        }
        MoveRow {
            (0..5).forEach { digit ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    onClick = { if (draft.size < 4 && !solved && !lost) draft = draft + digit },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(digit.toString())
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(
                shape = MaterialTheme.shapes.medium,
                enabled = draft.size == 4 && !solved && history.size < maxGuesses,
                onClick = {
                    val fb = CodeBreakerOracle.evaluate(secret, draft)
                    history.add(CodeBreakerGuessRecord(draft, fb))
                    draft = emptyList()
                },
            ) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { draft = emptyList() }) { Text(stringResource(R.string.games_clear)) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { seed += 7L }) { Text(stringResource(R.string.games_new_round)) }
        }
        if (solved) {
            Text(stringResource(R.string.cb_solved), color = MaterialTheme.colorScheme.primary)
        }
        if (lost) {
            Text(
                stringResource(R.string.cb_lost_format, "\u2066" + secret.joinToString(" ") + "\u2069"),
                color = MaterialTheme.colorScheme.error,
            )
        }

        history.asReversed().forEach { rec ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LeftToRight { Text(rec.guess.joinToString(" "), style = MaterialTheme.typography.titleMedium) }
                    Text(stringResource(R.string.cb_feedback_format, rec.feedback.exact, rec.feedback.misplaced))
                }
            }
        }
    }
}

@Composable
fun HanoiMiniScreen() {
    val engine = remember { HanoiEngine() }
    val defaultRules = remember {
        SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.RULES,
            mistakeLimit = null,
            autoCleanNotes = false,
            hintsAllowed = false,
        )
    }
    var state by remember {
        mutableStateOf(engine.initial(HanoiPuzzle(diskCount = 3, difficultyId = "EASY", seed = 1L), defaultRules))
    }
    var selectedPeg by remember { mutableStateOf<Int?>(null) }
    var errorFlag by remember { mutableStateOf(false) }

    var round by remember { mutableIntStateOf(0) }
    var illegalMoves by remember(round) { mutableIntStateOf(0) }
    ReportRound(
        round = round,
        outcome = if (state.outcome == Outcome.COMPLETED) RoundOutcome.solved(illegalMoves) else null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.hanoi_moves_format, state.moveCount, state.puzzle.optimalMoves))
        MoveRow {
            (0..2).forEach { peg ->
                val isSelected = selectedPeg == peg
                Card(
                    onClick = {
                        if (state.outcome != Outcome.ACTIVE) return@Card
                        val from = selectedPeg
                        if (from == null) {
                            if (state.rods[peg].isNotEmpty()) selectedPeg = peg
                        } else if (from == peg) {
                            selectedPeg = null
                        } else {
                            when (val res = engine.reduce(state, HanoiAction.Move(from, peg))) {
                                is ActionResult.Accepted -> {
                                    state = res.state
                                    errorFlag = false
                                }
                                else -> {
                                    errorFlag = true
                                    illegalMoves++
                                }
                            }
                            selectedPeg = null
                        }
                    },
                    modifier = Modifier.weight(1f),
                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            stringResource(R.string.hanoi_peg_format, peg + 1),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        // Empty slots keep every peg the same height, with the disks resting on the base.
                        val disks = state.rods[peg].asReversed()
                        repeat(state.puzzle.diskCount - disks.size) { Spacer(Modifier.height(28.dp)) }
                        
                        disks.forEach { d ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth(0.25f + 0.75f * d / state.puzzle.diskCount)
                                    .height(28.dp),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d.toString(), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (errorFlag) {
            Text(stringResource(R.string.hanoi_illegal), color = MaterialTheme.colorScheme.error)
        }
        if (state.outcome == Outcome.COMPLETED) {
            Text(stringResource(R.string.hanoi_solved), color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = {
                val res = engine.reduce(state, HanoiAction.Undo)
                if (res is ActionResult.Accepted) state = res.state
                selectedPeg = null
                errorFlag = false
            }) { Text(stringResource(R.string.game_undo)) }
            Button(shape = MaterialTheme.shapes.medium, onClick = {
                state = engine.initial(HanoiPuzzle(diskCount = 3, difficultyId = "EASY", seed = 1L), defaultRules)
                selectedPeg = null
                errorFlag = false
                round++
            }) { Text(stringResource(R.string.games_new_round)) }
        }
    }
}

@Composable
fun MentalMathMiniScreen() {
    var seed by rememberRoundSeed()
    val tally = rememberQuizTally()
    val problem = remember(seed) {
        val op = MathOp.entries[(seed.toInt().and(Int.MAX_VALUE)) % MathOp.entries.size]
        MentalMathGenerator.generate(op, seed, maxOperand = 12)
    }
    var input by remember(seed) { mutableStateOf("") }
    var feedback by remember(seed) { mutableStateOf<Boolean?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        tally.Score()
        LeftToRight {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "${problem.left} ${mathSign(problem.op.symbol.toString())} ${problem.right} = ?",
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.padding(Spacing.lg),
                )
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(stringResource(R.string.math_answer_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(shape = MaterialTheme.shapes.medium, enabled = feedback == null, onClick = {
                val n = input.trim().toIntOrNull()
                if (n != null) {
                    val ok = problem.checkAnswer(Rational.of(n))
                    feedback = ok
                    tally.answer(ok)
                }
            }) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = feedback != null,
                onClick = {
                    tally.nextQuestion()
                    seed += 13L
                },
            ) { Text(stringResource(R.string.games_next)) }
        }
        feedback?.let { ok ->
            Text(
                if (ok) stringResource(R.string.games_correct)
                else stringResource(R.string.math_expected_format, problem.expected.num.toString()),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
fun NumberSequencesMiniScreen() {
    var seed by rememberRoundSeed()
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    val seq = remember(seed) {
        val fam = SequenceRuleFamily.entries[(seed.toInt().and(Int.MAX_VALUE)) % SequenceRuleFamily.entries.size]
        NumberSequenceGenerator.generate(fam, seed)
    }
    val tally = rememberQuizTally()
    var input by remember(seed) { mutableStateOf("") }
    var feedback by remember(seed) { mutableStateOf<Boolean?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        tally.Score()
        LeftToRight {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    seq.terms.joinToString(", ") + ", ?",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(Spacing.lg),
                )
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(stringResource(R.string.math_answer_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(shape = MaterialTheme.shapes.medium, enabled = feedback == null, onClick = {
                val n = input.trim().toLongOrNull()
                if (n != null) {
                    val ok = n == seq.expectedNext
                    feedback = ok
                    tally.answer(ok)
                }
            }) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                enabled = feedback != null,
                onClick = {
                    tally.nextQuestion()
                    seed += 17L
                },
            ) { Text(stringResource(R.string.games_next)) }
        }
        feedback?.let { ok ->
            Text(
                if (ok) stringResource(R.string.games_correct)
                else stringResource(R.string.math_expected_format, seq.expectedNext.toString()),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            Text(
                if (isAr) seq.ruleExplanationAr else seq.ruleExplanationEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
