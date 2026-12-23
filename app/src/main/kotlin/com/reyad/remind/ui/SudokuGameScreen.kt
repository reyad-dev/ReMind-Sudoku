package com.reyad.remind.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.LocalBoardColors
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.engine.sudoku.BoardUnit
import com.reyad.remind.engine.sudoku.HintContent
import com.reyad.remind.engine.sudoku.HintStage
import com.reyad.remind.engine.sudoku.HintState
import com.reyad.remind.engine.sudoku.Step
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.Technique
import com.reyad.remind.engine.sudoku.UnitKind

@Composable
fun SudokuGameScreen(
    uiState: SudokuUiState,
    onSelectCell: (Int) -> Unit,
    onEnterDigit: (Int) -> Unit,
    onErase: () -> Unit,
    onToggleNoteMode: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHint: () -> Unit,
    onApplyHint: () -> Unit,
    onRevealCell: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onContinuePractice: () -> Unit,
    onRequestRestart: () -> Unit,
    onConfirmRestart: () -> Unit,
    onDismissRestart: () -> Unit,
    onToggleReview: () -> Unit,
    onBackHome: () -> Unit,
    onGameVisible: () -> Unit,
    onGameBackgrounded: () -> Unit,
) {
    val session = uiState.session ?: return
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> onGameVisible()
                Lifecycle.Event.ON_PAUSE -> onGameBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler { onBackHome() }

    if (session.outcome == Outcome.COMPLETED && !uiState.showReviewBoard) {
        CompleteScreen(
            uiState = uiState,
            session = session,
            onReview = onToggleReview,
            onNewGame = onBackHome,
            onHome = onBackHome,
        )
        return
    }

    val digitStyle = LocalDigitStyle.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val useSplitPad = maxWidth < 420.dp || isLandscape

        val headerContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBackHome) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.game_back),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(uiState.currentDifficulty.labelRes()),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val mistakeLimit = session.rules.mistakeLimit
                    val mistakeText = if (mistakeLimit != null) {
                        stringResource(R.string.mistakes_format, session.mistakes, mistakeLimit)
                    } else {
                        stringResource(R.string.mistakes_zen_format, session.mistakes)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            digitStyle.format(mistakeText),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "·",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            digitStyle.format(formatElapsed(uiState.elapsedMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (session.outcome == Outcome.COMPLETED) {
                    TextButton(onClick = onToggleReview) {
                        Text(stringResource(R.string.complete_hide_review))
                    }
                } else {
                    IconButton(onClick = onPause, enabled = session.outcome == Outcome.ACTIVE) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pause),
                            contentDescription = stringResource(R.string.game_pause),
                        )
                    }
                }
            }
        }

        val boardContent: @Composable (Modifier) -> Unit = { boardModifier ->
            if (session.outcome == Outcome.PAUSED) {
                Surface(
                    modifier = boardModifier.aspectRatio(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.pause_board_hidden),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(Spacing.md),
                        )
                    }
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    SudokuBoard(
                        session = session,
                        onSelectCell = onSelectCell,
                        modifier = boardModifier,
                    )
                }
            }
        }

        val controlsContent: @Composable () -> Unit = {
            session.activeHint?.let { hint ->
                HintBanner(
                    hint = hint,
                    canReveal = session.selectedCell != null && !session.isGiven(session.selectedCell!!),
                    onNext = onHint,
                    onApply = onApplyHint,
                    onReveal = onRevealCell,
                )
            }

            if (session.outcome == Outcome.ACTIVE) {
                val notesState = stringResource(
                    if (uiState.noteMode) R.string.game_notes_on else R.string.game_notes_off,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolButton(
                        icon = R.drawable.ic_undo,
                        label = stringResource(R.string.game_undo),
                        enabled = session.canUndo,
                        active = false,
                        onClick = onUndo,
                    )
                    ToolButton(
                        icon = R.drawable.ic_redo,
                        label = stringResource(R.string.game_redo),
                        enabled = session.canRedo,
                        active = false,
                        onClick = onRedo,
                    )
                    ToolButton(
                        icon = R.drawable.ic_erase,
                        label = stringResource(R.string.game_erase),
                        enabled = session.selectedCell != null && !session.isGiven(session.selectedCell!!),
                        active = false,
                        onClick = onErase,
                    )
                    ToolButton(
                        icon = R.drawable.ic_notes,
                        label = stringResource(R.string.game_notes),
                        enabled = true,
                        active = uiState.noteMode,
                        stateDescriptionText = notesState,
                        onClick = onToggleNoteMode,
                    )
                    ToolButton(
                        icon = R.drawable.ic_hint,
                        label = stringResource(R.string.game_hint),
                        enabled = session.rules.hintsAllowed,
                        active = session.activeHint != null,
                        onClick = onHint,
                    )
                }

                // Number pad (always LTR); 5+4 split on compact/landscape widths keeps targets >= 48dp.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (useSplitPad) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (digit in 1..5) {
                                    DigitKey(
                                        digit = digit,
                                        noteMode = uiState.noteMode,
                                        onClick = { onEnterDigit(digit) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (digit in 6..9) {
                                    DigitKey(
                                        digit = digit,
                                        noteMode = uiState.noteMode,
                                        onClick = { onEnterDigit(digit) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (digit in 1..9) {
                                DigitKey(
                                    digit = digit,
                                    noteMode = uiState.noteMode,
                                    onClick = { onEnterDigit(digit) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    boardContent(Modifier.fillMaxHeight())
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    headerContent()
                    controlsContent()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                headerContent()
                boardContent(Modifier.fillMaxWidth())
                controlsContent()
            }
        }
    }

    // Pause dialog (M1-18)
    if (session.outcome == Outcome.PAUSED) {
        AlertDialog(
            onDismissRequest = onResume,
            title = { Text(stringResource(R.string.pause_title)) },
            text = { Text(stringResource(R.string.pause_board_hidden)) },
            confirmButton = {
                Button(onClick = onResume) {
                    Text(stringResource(R.string.pause_resume))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    TextButton(onClick = onRequestRestart) {
                        Text(stringResource(R.string.pause_restart))
                    }
                    TextButton(onClick = onBackHome) {
                        Text(stringResource(R.string.pause_home))
                    }
                }
            },
        )
    }

    // Failed dialog (M1-18)
    if (session.outcome == Outcome.FAILED) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.failed_title)) },
            text = { Text(stringResource(R.string.failed_body, session.mistakes)) },
            confirmButton = {
                Button(onClick = onContinuePractice) {
                    Text(stringResource(R.string.failed_continue_practice))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    TextButton(onClick = onRequestRestart) {
                        Text(stringResource(R.string.pause_restart))
                    }
                    TextButton(onClick = onBackHome) {
                        Text(stringResource(R.string.pause_home))
                    }
                }
            },
        )
    }

    // Restart confirmation dialog (M1-15 / M1-18)
    if (uiState.showRestartConfirm) {
        AlertDialog(
            onDismissRequest = onDismissRestart,
            title = { Text(stringResource(R.string.restart_confirm_title)) },
            text = { Text(stringResource(R.string.restart_confirm_body)) },
            confirmButton = {
                Button(onClick = onConfirmRestart) {
                    Text(stringResource(R.string.pause_restart))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestart) {
                    Text(stringResource(R.string.home_cancel))
                }
            },
        )
    }
}

@Composable
private fun DigitKey(
    digit: Int,
    noteMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val digitStyle = LocalDigitStyle.current
    val cd = stringResource(R.string.game_digit_cd, digit)
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .height(52.dp)
            .semantics { contentDescription = cd },
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(
            text = digitStyle.format(digit),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (noteMode) FontWeight.Normal else FontWeight.SemiBold,
        )
    }
}

private fun Technique.labelRes(): Int = when (this) {
    Technique.NAKED_SINGLE -> R.string.technique_naked_single
    Technique.HIDDEN_SINGLE -> R.string.technique_hidden_single
    Technique.LOCKED_CANDIDATES -> R.string.technique_locked_candidates
    Technique.NAKED_PAIR -> R.string.technique_naked_pair
    Technique.HIDDEN_PAIR -> R.string.technique_hidden_pair
    Technique.NAKED_TRIPLE -> R.string.technique_naked_triple
    Technique.HIDDEN_TRIPLE -> R.string.technique_hidden_triple
    Technique.NAKED_QUAD -> R.string.technique_naked_quad
    Technique.HIDDEN_QUAD -> R.string.technique_hidden_quad
    Technique.X_WING -> R.string.technique_x_wing
    Technique.SWORDFISH -> R.string.technique_swordfish
    Technique.XY_WING -> R.string.technique_xy_wing
    Technique.XYZ_WING -> R.string.technique_xyz_wing
    Technique.JELLYFISH -> R.string.technique_jellyfish
    Technique.SIMPLE_COLORING -> R.string.technique_simple_coloring
    Technique.W_WING -> R.string.technique_w_wing
    Technique.AIC -> R.string.technique_aic
    Technique.GROUPED_AIC -> R.string.technique_grouped_aic
    Technique.FORCING_CHAIN -> R.string.technique_forcing_chain
}

@Composable
private fun SudokuBoard(
    session: SudokuSessionState,
    onSelectCell: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val digitStyle = LocalDigitStyle.current
    val boardColors = LocalBoardColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val selected = session.selectedCell
    val selectedVal = selected?.let { session.board[it] } ?: 0
    val hintCells: Set<Int> = when (val content = session.activeHint?.content) {
        is HintContent.WrongEntry -> setOf(content.cell)
        is HintContent.LogicalStep -> (
            content.step.premises.map { it.cell } +
                content.step.placements.map { it.cell } +
                content.step.eliminations.map { it.cell }
            ).toSet()
        else -> emptySet()
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .border(2.dp, boardColors.majorLine),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0 until 9) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until 9) {
                        val cell = row * 9 + col
                        val value = session.board[cell]
                        val isGiven = session.isGiven(cell)
                        val isError = session.isErrorCell(cell)
                        val isSelected = selected == cell
                        val isPeer = selected != null && !isSelected && session.spec.peers(selected).contains(cell)
                        val isSameDigit = selectedVal != 0 && value == selectedVal && !isSelected
                        val isHinted = cell in hintCells

                        val bgColor = when {
                            isError -> boardColors.errorFill
                            isSelected -> boardColors.selected
                            isSameDigit -> boardColors.same
                            isPeer -> boardColors.peer
                            else -> boardColors.cell
                        }

                        val mask = session.notesOf(cell)
                        val cd = when {
                            isError -> stringResource(R.string.game_cell_cd_error, row + 1, col + 1, value)
                            isGiven -> stringResource(R.string.game_cell_cd_given, row + 1, col + 1, value)
                            value != 0 -> stringResource(R.string.game_cell_cd_value, row + 1, col + 1, value)
                            !mask.isEmpty -> stringResource(
                                R.string.game_cell_cd_empty_notes,
                                row + 1,
                                col + 1,
                                mask.values().joinToString(" ") { digitStyle.format(it) },
                            )
                            else -> stringResource(R.string.game_cell_cd_empty, row + 1, col + 1)
                        }

                        val rightBorder = if (col == 2 || col == 5) 2.dp else 0.5.dp
                        val bottomBorder = if (row == 2 || row == 5) 2.dp else 0.5.dp
                        val rightColor = if (col == 2 || col == 5) boardColors.majorLine else boardColors.minorLine
                        val bottomColor = if (row == 2 || row == 5) boardColors.majorLine else boardColors.minorLine

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bgColor)
                                .drawBehind {
                                    drawLine(
                                        color = rightColor,
                                        start = Offset(size.width, 0f),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = rightBorder.toPx(),
                                    )
                                    drawLine(
                                        color = bottomColor,
                                        start = Offset(0f, size.height),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = bottomBorder.toPx(),
                                    )
                                }
                                .then(
                                    if (isSelected) Modifier.border(2.dp, primaryColor)
                                    else if (isHinted) Modifier.border(2.dp, MaterialTheme.colorScheme.secondary)
                                    else Modifier,
                                )
                                .clickable(role = Role.Button) { onSelectCell(cell) }
                                .semantics {
                                    contentDescription = cd
                                    semanticsSelected = isSelected
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (value != 0) {
                                Text(
                                    text = digitStyle.format(value),
                                    color = when {
                                        isError -> errorColor
                                        isGiven -> boardColors.given
                                        else -> boardColors.entered
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                )
                                // Non-color error marker (underline bar) for accessibility.
                                if (isError) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 3.dp)
                                            .size(width = 14.dp, height = 2.dp)
                                            .background(errorColor),
                                    )
                                }
                            } else {
                                if (!mask.isEmpty) {
                                    Column(modifier = Modifier.fillMaxSize().padding(1.dp)) {
                                        for (nr in 0 until 3) {
                                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                for (nc in 0 until 3) {
                                                    val d = nr * 3 + nc + 1
                                                    Box(
                                                        modifier = Modifier.weight(1f),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (d in mask) {
                                                            Text(
                                                                text = digitStyle.format(d),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HintBanner(
    hint: HintState,
    canReveal: Boolean,
    onNext: () -> Unit,
    onApply: () -> Unit,
    onReveal: () -> Unit,
) {
    val digitStyle = LocalDigitStyle.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            when (val content = hint.content) {
                is HintContent.WrongEntry -> {
                    Text(
                        digitStyle.format(
                            stringResource(
                                R.string.game_hint_wrong_entry,
                                (content.cell / 9) + 1,
                                (content.cell % 9) + 1,
                                content.enteredValue,
                            ),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    TextButton(onClick = onApply) {
                        Text(stringResource(R.string.game_erase))
                    }
                }
                is HintContent.LogicalStep -> {
                    val isAr = LocalConfiguration.current.locales[0].language == "ar"
                    val techName = stringResource(content.step.technique.labelRes())
                    val step = content.step
                    val text = when (hint.stage) {
                        HintStage.FOCUS_UNIT -> buildFocusHint(step, isAr, digitStyle)
                        HintStage.IDENTIFY_RULE -> buildRuleHint(step, techName, isAr, digitStyle)
                        HintStage.EXPLAIN, HintStage.APPLY -> buildDetailedHintExplanation(step, techName, isAr, digitStyle)
                    }
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        if (hint.stage != HintStage.EXPLAIN) {
                            OutlinedButton(onClick = onNext) {
                                Text(stringResource(R.string.game_hint_next))
                            }
                        }
                        Button(onClick = onApply) {
                            Text(stringResource(R.string.game_hint_apply))
                        }
                    }
                }
                is HintContent.Unavailable -> {
                    Text(
                        stringResource(R.string.game_hint_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (canReveal) {
                        OutlinedButton(onClick = onReveal) {
                            Text(stringResource(R.string.game_hint_reveal))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: Int,
    label: String,
    enabled: Boolean,
    active: Boolean,
    stateDescriptionText: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 48.dp)
                .heightIn(min = 48.dp)
                .semantics {
                    if (stateDescriptionText != null) {
                        stateDescription = stateDescriptionText
                    }
                }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    active -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    active -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun CompleteScreen(
    uiState: SudokuUiState,
    session: SudokuSessionState,
    onReview: () -> Unit,
    onNewGame: () -> Unit,
    onHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.complete_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(uiState.currentDifficulty.labelRes()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val digitStyle = LocalDigitStyle.current
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatRow(stringResource(R.string.complete_time), digitStyle.format(formatElapsed(uiState.elapsedMs)))
                StatRow(stringResource(R.string.complete_mistakes), digitStyle.format(session.mistakes))
                StatRow(stringResource(R.string.complete_hints), digitStyle.format(session.hintRequests))
                StatRow(stringResource(R.string.complete_moves), digitStyle.format(session.moveCount))
                StatRow(
                    label = if (uiState.finalizedRanked) {
                        stringResource(R.string.complete_ranked)
                    } else {
                        stringResource(R.string.complete_assisted)
                    },
                    value = stringResource(uiState.currentDifficulty.labelRes()),
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Button(onClick = onNewGame, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.complete_new_game))
        }
        OutlinedButton(onClick = onReview, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.complete_review))
        }
        TextButton(onClick = onHome) {
            Text(stringResource(R.string.pause_home))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatUnit(unit: BoardUnit, isAr: Boolean, digitStyle: DigitStyle): String {
    val idx = digitStyle.format(unit.index + 1)
    return when (unit.kind) {
        UnitKind.ROW -> if (isAr) "الصف $idx" else "Row $idx"
        UnitKind.COLUMN -> if (isAr) "العمود $idx" else "Column $idx"
        UnitKind.REGION -> if (isAr) "المربع $idx" else "Box $idx"
    }
}

private fun formatCellCoord(cell: Int, isAr: Boolean, digitStyle: DigitStyle): String {
    val r = digitStyle.format((cell / 9) + 1)
    val c = digitStyle.format((cell % 9) + 1)
    val b = digitStyle.format(((cell / 9) / 3) * 3 + ((cell % 9) / 3) + 1)
    return if (isAr) "الصف $r، العمود $c (المربع $b)" else "Row $r, Column $c (Box $b)"
}

private fun buildFocusHint(step: Step, isAr: Boolean, digitStyle: DigitStyle): String {
    val targetUnit = step.units.firstOrNull()
    val placement = step.placements.firstOrNull()
    return when {
        targetUnit != null -> {
            val u = formatUnit(targetUnit, isAr, digitStyle)
            if (isAr) "ركّز في $u — هنا هتلاقي الخطوة المنطقية الجاية."
            else "Focus on $u — the next logical deduction is here."
        }
        placement != null -> {
            val coord = formatCellCoord(placement.cell, isAr, digitStyle)
            if (isAr) "ركّز في الخلية: $coord."
            else "Focus on the cell at $coord."
        }
        else -> if (isAr) "ركّز في الخلايا المحددة." else "Focus on the highlighted cells."
    }
}

private fun buildRuleHint(step: Step, techName: String, isAr: Boolean, digitStyle: DigitStyle): String {
    val targetUnit = step.units.firstOrNull()
    return if (targetUnit != null) {
        val u = formatUnit(targetUnit, isAr, digitStyle)
        if (isAr) "استخدم قاعدة «$techName» في $u."
        else "Apply the \"$techName\" rule in $u."
    } else {
        if (isAr) "استخدم قاعدة «$techName»."
        else "Apply the \"$techName\" rule."
    }
}

internal fun buildDetailedHintExplanation(
    step: Step,
    techName: String,
    isAr: Boolean,
    digitStyle: DigitStyle,
): String {
    val placement = step.placements.firstOrNull()
    if (placement != null) {
        val d = digitStyle.format(placement.value)
        val coord = formatCellCoord(placement.cell, isAr, digitStyle)
        val unitLabel = step.units.firstOrNull()?.let { formatUnit(it, isAr, digitStyle) }
        return when (step.technique) {
            Technique.NAKED_SINGLE -> if (isAr) {
                "ضع الرقم $d في $coord.\nالسبب ($techName): كل الأرقام الأخرى موجودة بالفعل في نفس الصف أو العمود أو المربع، فـ $d هو الاحتمال الوحيد المسموح لهذه الخلية."
            } else {
                "Place $d in $coord.\nWhy ($techName): Every other digit (1–9) already appears in the same row, column, or 3×3 box, so $d is the only legal candidate left for this cell."
            }
            Technique.HIDDEN_SINGLE -> {
                val u = unitLabel ?: if (isAr) "الوحدة" else "this unit"
                if (isAr) {
                    "ضع الرقم $d في $coord.\nالسبب ($techName): داخل $u، دي الخلية الفاضية الوحيدة اللي يقدر الرقم $d يتحط فيها بدون تعارض مع باقي الأرقام."
                } else {
                    "Place $d in $coord.\nWhy ($techName): Inside $u, this is the only empty cell where $d can legally fit without conflicting with existing digits."
                }
            }
            else -> if (isAr) {
                "ضع الرقم $d في $coord باستخدام قاعدة «$techName»."
            } else {
                "Place $d in $coord using \"$techName\"."
            }
        }
    }

    if (step.eliminations.isNotEmpty()) {
        val elims = step.eliminations.take(4).joinToString(if (isAr) "، " else ", ") { elim ->
            val d = digitStyle.format(elim.value)
            val r = digitStyle.format((elim.cell / 9) + 1)
            val c = digitStyle.format((elim.cell % 9) + 1)
            if (isAr) "$d من ($r،$c)" else "$d from (R$r,C$c)"
        }
        val extra = if (step.eliminations.size > 4) "…" else ""
        val unitSuffix = step.units.firstOrNull()?.let {
            val u = formatUnit(it, isAr, digitStyle)
            if (isAr) " داخل $u" else " in $u"
        } ?: ""
        return if (isAr) {
            "قاعدة «$techName»$unitSuffix:\nاحذف الاحتمالات التالية لأنها مستحيلة منطقياً بناءً على الخلايا المحددة: $elims$extra."
        } else {
            "\"$techName\"$unitSuffix:\nEliminate these impossible candidates based on the highlighted cells: $elims$extra."
        }
    }

    return if (isAr) "استخدم قاعدة «$techName» للخطوة التالية." else "Use \"$techName\" for the next step."
}
