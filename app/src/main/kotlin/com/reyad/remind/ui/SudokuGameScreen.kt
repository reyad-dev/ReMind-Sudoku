package com.reyad.remind.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.Technique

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
    onNextHint: () -> Unit,
    onDismissHint: () -> Unit,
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
    onCompletionFinished: (SudokuCompletion) -> Unit,
    onPlayCompletionSound: (SudokuSound) -> Unit = {},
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

    val completion = uiState.completion
    val boardProgress = remember(completion) { Animatable(0f) }
    val victoryProgress = remember(completion) { Animatable(if (completion == null) 1f else 0f) }
    val boardCueFinished = remember(completion) { mutableStateOf(completion == null) }
    val won = session.outcome == Outcome.COMPLETED
    val playSound = rememberUpdatedState(onPlayCompletionSound)
    LaunchedEffect(completion) {
        if (completion == null) return@LaunchedEffect
        if (!won) playSound.value(SudokuSound.COMPLETION)
        if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
            boardProgress.animateTo(1f, tween(COMPLETION_DURATION_MS, easing = LinearEasing))
            boardCueFinished.value = true
            if (won) {
                playSound.value(SudokuSound.VICTORY)
                victoryProgress.animateTo(
                    1f,
                    tween(uiState.currentDifficulty.victoryStyle().durationMs, easing = LinearEasing),
                )
            }
        } else if (won) {
            playSound.value(SudokuSound.VICTORY)
        }
        onCompletionFinished(completion)
    }

    val showingFinalMove = won && !boardCueFinished.value
    if (won && !showingFinalMove && !uiState.showReviewBoard) {
        CompleteScreen(
            uiState = uiState,
            session = session,
            victoryProgress = { victoryProgress.value },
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
                val mistakeLimit = session.rules.mistakeLimit
                val mistakeText = if (mistakeLimit != null) {
                    stringResource(R.string.mistakes_format, session.mistakes, mistakeLimit)
                } else {
                    stringResource(R.string.mistakes_zen_format, session.mistakes)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = Spacing.xs)) {
                    Text(
                        stringResource(uiState.currentDifficulty.labelRes()),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        digitStyle.format(mistakeText),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    digitStyle.format(formatElapsed(uiState.elapsedMs)),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                if (uiState.showReviewBoard) {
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
                    shape = MaterialTheme.shapes.medium,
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
                        cellsEnabled = !showingFinalMove,
                        completion = completion,
                        completionProgress = { boardProgress.value },
                        modifier = boardModifier,
                    )
                }
            }
        }

        val controlsContent: @Composable () -> Unit = {
            if (session.outcome == Outcome.ACTIVE || showingFinalMove) {
                session.activeHint?.let { hint ->
                    SudokuHintGuide(
                        hint = hint,
                        canReveal = session.selectedCell?.let { session.board[it] == 0 } == true,
                        onNext = onNextHint,
                        onApply = onApplyHint,
                        onReveal = onRevealCell,
                        onDismiss = onDismissHint,
                    )
                }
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
                        enabled = !won && session.canUndo,
                        active = false,
                        onClick = onUndo,
                    )
                    ToolButton(
                        icon = R.drawable.ic_redo,
                        label = stringResource(R.string.game_redo),
                        enabled = !won && session.canRedo,
                        active = false,
                        onClick = onRedo,
                    )
                    ToolButton(
                        icon = R.drawable.ic_notes,
                        label = stringResource(R.string.game_notes),
                        enabled = !won,
                        active = uiState.noteMode,
                        stateDescriptionText = notesState,
                        onClick = onToggleNoteMode,
                    )
                    ToolButton(
                        icon = R.drawable.ic_hint,
                        label = stringResource(R.string.game_hint),
                        enabled = !won && session.rules.hintsAllowed && session.activeHint == null,
                        active = session.activeHint != null,
                        onClick = onHint,
                    )
                }

                // Nine digits plus erase, always LTR; two rows of five on compact widths keep targets >= 48dp.
                val canErase = !won && session.selectedCell?.let {
                    !session.isGiven(it) && (session.board[it] != 0 || !session.notesOf(it).isEmpty)
                } == true
                val placed = session.board.values.groupingBy { it }.eachCount()
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..10).chunked(if (useSplitPad) 5 else 10).forEach { keys ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                keys.forEach { key ->
                                    if (key <= 9) {
                                        DigitKey(
                                            digit = key,
                                            noteMode = !won && uiState.noteMode,
                                            remaining = (9 - (placed[key] ?: 0)).coerceAtLeast(0),
                                            completionProgress = if (completion?.digits?.containsKey(key) == true) {
                                                { boardProgress.value }
                                            } else null,
                                            onClick = { onEnterDigit(key) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        EraseKey(enabled = canErase, onClick = onErase, modifier = Modifier.weight(1f))
                                    }
                                }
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
                Button(shape = MaterialTheme.shapes.medium, onClick = onResume) {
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
                Button(shape = MaterialTheme.shapes.medium, onClick = onContinuePractice) {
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
                Button(shape = MaterialTheme.shapes.medium, onClick = onConfirmRestart) {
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
    remaining: Int,
    completionProgress: (() -> Float)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val digitStyle = LocalDigitStyle.current
    val cd = stringResource(R.string.game_digit_cd, digit)
    val left = digitStyle.format(stringResource(R.string.game_digit_remaining, remaining))
    // A finished digit has nowhere to go, but its notes can still be edited.
    val enabled = noteMode || remaining > 0
    val accent = MaterialTheme.colorScheme.primary
    val pulse = if (completionProgress == null) Modifier else Modifier.drawWithContent {
        drawContent()
        val strength = completionPulse(completionProgress())
        // Match the shape of the pad, leaving the completion mark readable throughout.
        drawRoundRect(accent, cornerRadius = CornerRadius(12.dp.toPx()), alpha = strength * 0.13f)
        drawRoundRect(
            accent, cornerRadius = CornerRadius(12.dp.toPx()),
            alpha = strength, style = Stroke(2.dp.toPx()),
        )
    }
    PadKey(
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.then(pulse).semantics {
            contentDescription = cd
            stateDescription = left
        },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val strength = completionProgress?.let { completionPulse(it()) } ?: 0f
                scaleX = 1f + strength * 0.13f
                scaleY = scaleX
            },
        ) {
            Text(
                text = digitStyle.format(digit),
                style = if (noteMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                color = LocalBoardColors.current.entered.copy(alpha = if (remaining > 0) 1f else 0.38f),
            )
            Text(
                text = if (remaining > 0) digitStyle.format(remaining) else "✓",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun EraseKey(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PadKey(enabled = enabled, onClick = onClick, modifier = modifier) {
        Icon(
            painterResource(R.drawable.ic_erase),
            contentDescription = stringResource(R.string.game_erase),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
        )
    }
}

@Composable
private fun PadKey(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

internal fun Technique.labelRes(): Int = when (this) {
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
    cellsEnabled: Boolean,
    completion: SudokuCompletion?,
    completionProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val digitStyle = LocalDigitStyle.current
    val boardColors = LocalBoardColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val digitAccent = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val hintFocusColor = MaterialTheme.colorScheme.secondary
    val hintResultColor = MaterialTheme.colorScheme.tertiary
    val hintFill = MaterialTheme.colorScheme.secondaryContainer
    val selected = session.selectedCell
    val selectedVal = selected?.let { session.board[it] } ?: 0
    val hint = session.hintMarks()
    // The hint's own signs replace the selection colours while it is open.
    val guiding = hint.focus.isNotEmpty()

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .border(2.dp, boardColors.majorLine, MaterialTheme.shapes.medium),
    ) {
        // Sized from the cell, not the system font scale, so digits never clip.
        val digitText = with(LocalDensity.current) {
            MaterialTheme.typography.titleLarge.copy(
                fontSize = (maxWidth / 9 * 0.56f).toSp(),
                lineHeight = (maxWidth / 9 * 0.8f).toSp(),
                fontFeatureSettings = "tnum",
            )
        }
        val noteText = with(LocalDensity.current) {
            MaterialTheme.typography.labelSmall.copy(
                fontSize = (maxWidth / 9 * 0.23f).toSp(),
                lineHeight = (maxWidth / 9 * 0.28f).toSp(),
                fontFeatureSettings = "tnum",
            )
        }
        // Rules are drawn over the cells so neighbouring fills cannot thin them.
        val rules = Modifier.drawWithContent {
            drawContent()
            if (completion != null && !guiding) {
                drawSudokuCompletion(completion, completionProgress(), primaryColor, digitAccent)
            }
            val step = size.width / 9
            for (pass in 0..1) {
                for (i in 1..8) {
                    val major = i % 3 == 0
                    if (major != (pass == 1)) continue
                    val color = if (major) boardColors.majorLine else boardColors.minorLine
                    val width = if (major) 2.dp.toPx() else 1.dp.toPx()
                    drawLine(color, Offset(i * step, 0f), Offset(i * step, size.height), width)
                    drawLine(color, Offset(0f, i * step), Offset(size.width, i * step), width)
                }
            }
            fun center(cell: Int) = Offset((cell % 9 + 0.5f) * step, (cell / 9 + 0.5f) * step)
            for ((from, to) in hint.links) {
                // Cells that only share a box have no straight path, so the cross alone marks them.
                if (from / 9 != to / 9 && from % 9 != to % 9) continue
                val next = if (from / 9 == to / 9) 1 else 9
                val stride = if (to > from) next else -next
                val half = (center(from + stride) - center(from)) / 2f
                // Broken at filled cells, so a line never runs through a digit.
                for (cell in generateSequence(from + stride) { it + stride }.takeWhile { it != to }) {
                    if (session.board[cell] != 0) continue
                    drawLine(hintFocusColor, center(cell) - half, center(cell) + half, 2.dp.toPx(), alpha = 0.6f)
                }
                drawLine(hintFocusColor, center(to) - half, center(to), 2.dp.toPx(), alpha = 0.6f)
            }
            for (cell in hint.crossed) {
                val c = center(cell)
                val arm = step * 0.17f
                drawLine(errorColor, c + Offset(-arm, -arm), c + Offset(arm, arm), 2.dp.toPx(), StrokeCap.Round)
                drawLine(errorColor, c + Offset(-arm, arm), c + Offset(arm, -arm), 2.dp.toPx(), StrokeCap.Round)
            }
            val inset = 1.5.dp.toPx()
            for (cell in hint.focus) {
                val row = cell / 9
                val column = cell % 9
                val left = (column * step).coerceAtLeast(inset)
                val top = (row * step).coerceAtLeast(inset)
                val right = ((column + 1) * step).coerceAtMost(size.width - inset)
                val bottom = ((row + 1) * step).coerceAtMost(size.height - inset)
                val width = inset * 2
                if (row == 0 || cell - 9 !in hint.focus)
                    drawLine(hintFocusColor, Offset(left, top), Offset(right, top), width)
                if (row == 8 || cell + 9 !in hint.focus)
                    drawLine(hintFocusColor, Offset(left, bottom), Offset(right, bottom), width)
                if (column == 0 || cell - 1 !in hint.focus)
                    drawLine(hintFocusColor, Offset(left, top), Offset(left, bottom), width)
                if (column == 8 || cell + 1 !in hint.focus)
                    drawLine(hintFocusColor, Offset(right, top), Offset(right, bottom), width)
            }
        }
        Column(modifier = Modifier.fillMaxSize().then(rules)) {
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
                        val isFocus = cell in hint.focus
                        val isEvidence = cell in hint.evidence
                        val isResult = cell in hint.result
                        val hintLabel = when {
                            isResult -> stringResource(R.string.game_hint_cell_result)
                            isEvidence -> stringResource(R.string.game_hint_cell_evidence)
                            cell in hint.crossed -> stringResource(R.string.game_hint_cell_crossed)
                            isFocus -> stringResource(R.string.game_hint_cell_focus)
                            else -> null
                        }

                        val bgColor = when {
                            isError -> boardColors.errorFill
                            isSelected && !guiding -> boardColors.selected
                            isFocus || isEvidence || isResult -> hintFill
                            isSameDigit && !guiding -> boardColors.same
                            isPeer && !guiding -> boardColors.peer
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

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(bgColor)
                                .then(
                                    if (isSelected && !guiding) Modifier.border(2.dp, primaryColor)
                                    else Modifier,
                                )
                                .clickable(enabled = cellsEnabled, role = Role.Button) { onSelectCell(cell) }
                                .semantics {
                                    contentDescription = cd
                                    semanticsSelected = isSelected
                                    if (hintLabel != null) stateDescription = hintLabel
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
                                    style = digitText,
                                    fontWeight = if (isGiven) FontWeight.SemiBold else FontWeight.Medium,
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
                            } else if (cell in hint.answer) {
                                Text(
                                    text = digitStyle.format(hint.answer.getValue(cell)),
                                    color = hintResultColor,
                                    style = digitText,
                                    fontWeight = FontWeight.Medium,
                                )
                            } else if (cell !in hint.crossed) {
                                val follow = hint.follow[cell].orEmpty()
                                val struck = hint.struck[cell].orEmpty()
                                if (!mask.isEmpty || follow.isNotEmpty() || struck.isNotEmpty()) {
                                    Column(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                                        for (nr in 0 until 3) {
                                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                for (nc in 0 until 3) {
                                                    val d = nr * 3 + nc + 1
                                                    Box(
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        val sameNote = !guiding && d == selectedVal && d in mask
                                                        if (d in mask || d in follow || d in struck) {
                                                            Text(
                                                                text = digitStyle.format(d),
                                                                style = noteText,
                                                                color = when {
                                                                    d in struck -> errorColor
                                                                    d in follow || sameNote -> primaryColor
                                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                fontWeight = if (d in struck || d in follow || sameNote) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    null
                                                                },
                                                                textDecoration = if (d in struck) {
                                                                    TextDecoration.LineThrough
                                                                } else {
                                                                    null
                                                                },
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Inset marks remain legible over the grid and on a selected cell.
                            when {
                                isResult -> Box(
                                    Modifier.matchParentSize().padding(3.dp).border(2.dp, hintResultColor),
                                )
                                isEvidence -> Box(
                                    Modifier.matchParentSize().padding(4.dp)
                                        .border(1.dp, hintFocusColor, RoundedCornerShape(4.dp)),
                                )
                                else -> Unit
                            }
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
        shape = MaterialTheme.shapes.medium,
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
                .padding(horizontal = 14.dp, vertical = Spacing.sm),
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
                modifier = Modifier.size(24.dp),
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
    victoryProgress: () -> Float,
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
        val digitStyle = LocalDigitStyle.current
        SudokuVictoryEmblem(
            difficulty = uiState.currentDifficulty,
            progress = victoryProgress,
        )
        Text(
            stringResource(R.string.complete_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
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

        Button(shape = MaterialTheme.shapes.medium, onClick = onNewGame, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.complete_new_game))
        }
        OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = onReview, modifier = Modifier.fillMaxWidth()) {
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
