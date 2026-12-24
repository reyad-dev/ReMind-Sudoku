package com.reyad.remind.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.sudoku.BoardUnit
import com.reyad.remind.engine.sudoku.HintContent
import com.reyad.remind.engine.sudoku.HintStage
import com.reyad.remind.engine.sudoku.HintState
import com.reyad.remind.engine.sudoku.Step
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.Technique
import com.reyad.remind.engine.sudoku.UnitKind

/** A placed digit at [from] that keeps the same digit out of [to]. */
internal data class HintLink(val from: Int, val to: Int)

/** What the board draws for a hint. Each stage adds signs; only the last one shows the answer. */
internal data class HintMarks(
    val focus: Set<Int> = emptySet(),
    val evidence: Set<Int> = emptySet(),
    val result: Set<Int> = emptySet(),
    /** Empty cells that cannot take the digit, drawn with a cross. */
    val crossed: Set<Int> = emptySet(),
    val links: List<HintLink> = emptyList(),
    /** Candidates that form the pattern, by cell. */
    val follow: Map<Int, Set<Int>> = emptyMap(),
    /** Candidates the step removes, by cell. */
    val struck: Map<Int, Set<Int>> = emptyMap(),
    /** The digit to place, by cell. */
    val answer: Map<Int, Int> = emptyMap(),
)

internal fun SudokuSessionState.hintMarks(): HintMarks {
    val hint = activeHint ?: return HintMarks()
    return when (val content = hint.content) {
        is HintContent.WrongEntry -> HintMarks(result = setOf(content.cell))
        is HintContent.Unavailable -> HintMarks()
        is HintContent.LogicalStep -> stepMarks(content.step, hint.stage)
    }
}

private fun SudokuSessionState.stepMarks(step: Step, stage: HintStage): HintMarks {
    val focus = HintMarks(
        focus = step.units.firstOrNull()?.cells?.toSet() ?: step.premises.mapTo(mutableSetOf()) { it.cell },
    )
    if (stage == HintStage.FOCUS_UNIT) return focus

    val placement = step.placements.firstOrNull()
    val rule = when {
        placement == null -> focus.copy(
            evidence = step.pattern.mapTo(mutableSetOf()) { it.cell },
            follow = step.pattern.groupBy({ it.cell }, { it.value }).mapValues { it.value.toSet() },
        )
        // One example of each digit that is already used is enough to follow the argument.
        step.technique == Technique.NAKED_SINGLE -> focus.copy(
            evidence = spec.peers(placement.cell).filter { board[it] != 0 }.distinctBy { board[it] }.toSet(),
        )
        else -> hiddenSingleMarks(focus, step, placement.cell, placement.value)
    }
    if (stage == HintStage.IDENTIFY_RULE) return rule

    return rule.copy(
        result = (step.placements + step.eliminations).mapTo(mutableSetOf()) { it.cell },
        struck = step.eliminations.groupBy({ it.cell }, { it.value }).mapValues { it.value.toSet() },
        answer = step.placements.associate { it.cell to it.value },
    )
}

/** Finds the fewest placed digits that explain why the other cells of the unit are closed. */
private fun SudokuSessionState.hiddenSingleMarks(base: HintMarks, step: Step, target: Int, digit: Int): HintMarks {
    val closed = step.premises.map { it.cell }.filter { it != target }
    val open = closed.toMutableSet()
    val links = mutableListOf<HintLink>()
    while (true) {
        val source = (0 until spec.cellCount).filter { board[it] == digit }
            .maxByOrNull { from -> spec.peers(from).count { it in open } } ?: break
        val reached = spec.peers(source).filter { it in open }
        if (reached.isEmpty()) break
        reached.forEach { links += HintLink(source, it) }
        open -= reached.toSet()
    }
    return base.copy(evidence = links.mapTo(mutableSetOf()) { it.from }, crossed = closed.toSet(), links = links)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun SudokuHintGuide(
    hint: HintState,
    canReveal: Boolean,
    onNext: () -> Unit,
    onApply: () -> Unit,
    onReveal: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            when (val content = hint.content) {
                is HintContent.WrongEntry -> {
                    HintText(stringResource(R.string.game_hint_fix_title)) {
                        Text(
                            LocalDigitStyle.current.format(
                                stringResource(
                                    R.string.game_hint_wrong_entry,
                                    content.cell / 9 + 1,
                                    content.cell % 9 + 1,
                                    content.enteredValue,
                                ),
                            ),
                        )
                    }
                    HintActions(R.string.game_erase, onApply, onDismiss)
                }
                is HintContent.LogicalStep -> {
                    val title = when (hint.stage) {
                        HintStage.FOCUS_UNIT -> R.string.game_hint_stage_focus
                        HintStage.IDENTIFY_RULE -> R.string.game_hint_stage_rule
                        HintStage.EXPLAIN, HintStage.APPLY -> R.string.game_hint_stage_result
                    }
                    HintText(stringResource(title)) {
                        LogicalHintText(content.step, hint.stage)
                    }
                    val isExplanation = hint.stage == HintStage.EXPLAIN || hint.stage == HintStage.APPLY
                    HintActions(
                        if (isExplanation) R.string.game_hint_apply else R.string.game_hint_next,
                        if (isExplanation) onApply else onNext,
                        onDismiss,
                    )
                }
                is HintContent.Unavailable -> {
                    HintText(stringResource(R.string.game_hint)) {
                        Text(stringResource(R.string.game_hint_unavailable))
                    }
                    if (canReveal) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            OutlinedButton(onClick = onReveal) { Text(stringResource(R.string.game_hint_reveal)) }
                            TextButton(onClick = onDismiss) { Text(stringResource(R.string.game_hint_close)) }
                        }
                    } else {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.game_hint_close)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HintText(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun HintActions(primaryLabel: Int, onPrimary: () -> Unit, onDismiss: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Button(onClick = onPrimary) { Text(stringResource(primaryLabel)) }
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.game_hint_close)) }
    }
}

@Composable
private fun LogicalHintText(step: Step, stage: HintStage) {
    val digits = LocalDigitStyle.current
    val unit = step.units.firstOrNull()
    val placement = step.placements.firstOrNull()
    when (stage) {
        HintStage.FOCUS_UNIT -> Text(
            when {
                unit != null -> stringResource(R.string.game_hint_focus_unit, unitLabel(unit))
                placement != null -> stringResource(R.string.game_hint_focus_cell, cellLabel(placement.cell))
                else -> stringResource(R.string.game_hint_focus_cells)
            },
        )
        HintStage.IDENTIFY_RULE -> {
            Text(stringResource(step.technique.labelRes()), fontWeight = FontWeight.SemiBold)
            Text(stringResource(step.technique.hintRuleRes()))
            val showsDigit = step.placements.isEmpty() || step.technique == Technique.HIDDEN_SINGLE
            if (showsDigit && step.pattern.isNotEmpty()) {
                val patternDigits = step.pattern.map { it.value }.distinct().sorted()
                Text(stringResource(R.string.game_hint_pattern_digits, patternDigits.joinToString(" / ") { digits.format(it) }))
            }
        }
        HintStage.EXPLAIN, HintStage.APPLY -> {
            if (placement != null) {
                val digit = digits.format(placement.value)
                Text(
                    stringResource(R.string.game_hint_place_result, digit, cellLabel(placement.cell)),
                    fontWeight = FontWeight.SemiBold,
                )
                val reason = when (step.technique) {
                    Technique.NAKED_SINGLE -> stringResource(R.string.game_hint_reason_naked_single, digit)
                    Technique.HIDDEN_SINGLE -> stringResource(
                        R.string.game_hint_reason_hidden_single, unitLabel(step.units.single()), digit,
                    )
                    else -> stringResource(step.technique.hintRuleRes())
                }
                Text(reason)
            } else {
                Text(stringResource(step.technique.hintRuleRes()))
                val results = step.eliminations.take(4).map {
                    stringResource(R.string.game_hint_elimination, digits.format(it.value), cellLabel(it.cell))
                }
                val separator = stringResource(R.string.game_hint_list_separator)
                Text(results.joinToString(separator), fontWeight = FontWeight.SemiBold)
                if (step.eliminations.size > results.size) {
                    Text(stringResource(R.string.game_hint_more_eliminations))
                } else {
                    Text(stringResource(R.string.game_hint_notes_only))
                }
            }
        }
    }
}

@Composable
private fun unitLabel(unit: BoardUnit): String = stringResource(
    when (unit.kind) {
        UnitKind.ROW -> R.string.game_hint_row
        UnitKind.COLUMN -> R.string.game_hint_column
        UnitKind.REGION -> R.string.game_hint_box
    },
    LocalDigitStyle.current.format(unit.index + 1),
)

@Composable
private fun cellLabel(cell: Int): String = stringResource(
    R.string.game_hint_cell,
    LocalDigitStyle.current.format(cell / 9 + 1),
    LocalDigitStyle.current.format(cell % 9 + 1),
)

private fun Technique.hintRuleRes(): Int = when (this) {
    Technique.NAKED_SINGLE -> R.string.game_hint_rule_naked_single
    Technique.HIDDEN_SINGLE -> R.string.game_hint_rule_hidden_single
    Technique.LOCKED_CANDIDATES -> R.string.game_hint_rule_locked
    Technique.NAKED_PAIR, Technique.NAKED_TRIPLE, Technique.NAKED_QUAD -> R.string.game_hint_rule_naked_subset
    Technique.HIDDEN_PAIR, Technique.HIDDEN_TRIPLE, Technique.HIDDEN_QUAD -> R.string.game_hint_rule_hidden_subset
    Technique.X_WING, Technique.SWORDFISH, Technique.JELLYFISH -> R.string.game_hint_rule_fish
    Technique.XY_WING, Technique.XYZ_WING, Technique.W_WING -> R.string.game_hint_rule_wing
    Technique.SIMPLE_COLORING -> R.string.game_hint_rule_coloring
    Technique.AIC, Technique.GROUPED_AIC, Technique.FORCING_CHAIN -> R.string.game_hint_rule_chain
}
