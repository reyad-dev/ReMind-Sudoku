package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules

/** Exact before/after state for one cell changed by a reversible move. */
public data class CellDelta(
    val cell: Int,
    val beforeValue: Int,
    val afterValue: Int,
    val beforeNotes: CandidateMask,
    val afterNotes: CandidateMask,
)

/** Reversible atomic delta covering the target cell and any auto-cleaned peer notes. */
public data class MoveDelta(
    val actionType: String,
    val changes: List<CellDelta>,
)

/**
 * Immutable session state for Classic Sudoku.
 * [rules] is frozen at creation time; [givens] is never mutated by player actions.
 * Cumulative counters ([moveCount], [mistakes], [attempts], [correctAttempts], [hintRequests])
 * are monotonic and never rolled back by undo/erase.
 */
public data class SudokuSessionState(
    val givens: Grid,
    val solution: Grid,
    val board: Grid,
    val rules: SessionRules,
    val outcome: Outcome = Outcome.ACTIVE,
    val selectedCell: Int? = null,
    val moveCount: Int = 0,
    val notes: List<CandidateMask> = List(givens.spec.cellCount) { CandidateMask.EMPTY },
    val history: List<MoveDelta> = emptyList(),
    val historyCursor: Int = 0,
    val mistakes: Int = 0,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val continuedAfterFail: Boolean = false,
    val hintRequests: Int = 0,
    val assisted: Boolean = false,
    val activeHint: HintState? = null,
    val nextHintSequenceId: Long = 1L,
    /** Candidates removed by applied hints, so the next hint moves on instead of repeating them. */
    val ruledOut: Set<Candidate> = emptySet(),
) {
    public val spec: BoardSpec get() = givens.spec
    public val canUndo: Boolean get() = historyCursor > 0
    public val canRedo: Boolean get() = historyCursor < history.size

    init {
        require(solution.spec == givens.spec && board.spec == givens.spec) {
            "givens, solution, and board must share the same BoardSpec"
        }
        require(notes.size == spec.cellCount) {
            "notes size ${notes.size} does not match cellCount ${spec.cellCount}"
        }
        require(historyCursor in 0..history.size) {
            "historyCursor $historyCursor out of bounds 0..${history.size}"
        }
        require(moveCount >= 0) { "moveCount cannot be negative: $moveCount" }
        require(mistakes >= 0) { "mistakes cannot be negative: $mistakes" }
        require(attempts >= 0) { "attempts cannot be negative: $attempts" }
        require(correctAttempts >= 0) { "correctAttempts cannot be negative: $correctAttempts" }
        require(hintRequests >= 0) { "hintRequests cannot be negative: $hintRequests" }
        require(nextHintSequenceId >= 1L) { "nextHintSequenceId must be >= 1: $nextHintSequenceId" }
        require(selectedCell == null || selectedCell in 0 until spec.cellCount) {
            "selectedCell out of range: $selectedCell"
        }
    }

    public fun isGiven(cell: Int): Boolean {
        require(cell in 0 until spec.cellCount) { "Cell out of range: $cell" }
        return givens[cell] != Grid.EMPTY
    }

    public fun notesOf(cell: Int): CandidateMask {
        require(cell in 0 until spec.cellCount) { "Cell out of range: $cell" }
        return notes[cell]
    }

    /** True when [cell] holds a player entry flagged as wrong under [rules.checkPolicy]. */
    public fun isErrorCell(cell: Int): Boolean {
        require(cell in 0 until spec.cellCount) { "Cell out of range: $cell" }
        val value = board[cell]
        if (value == Grid.EMPTY || isGiven(cell)) return false
        return when (rules.checkPolicy) {
            CheckPolicy.SOLUTION -> value != solution[cell]
            CheckPolicy.RULES -> spec.peers(cell).any { board[it] == value }
            CheckPolicy.OFF -> false
        }
    }

    public fun boardStateHash(): Long = CandidateBoard.of(board).stateHash
}

/**
 * Pure, deterministic state transition reducer for Classic Sudoku.
 * Enforces bounds, locked givens, note masks, auto-clean, reversible undo/redo,
 * mistake policies, progressive hints, and exact completion.
 */
public object SudokuReducer {
    private val defaultHintProvider = HintProvider()

    public fun initial(puzzle: SudokuPuzzle, rules: SessionRules): SudokuSessionState =
        SudokuSessionState(
            givens = puzzle.givens,
            solution = puzzle.solution,
            board = puzzle.givens,
            rules = rules,
            outcome = Outcome.ACTIVE,
            selectedCell = null,
            moveCount = 0,
            notes = List(puzzle.givens.spec.cellCount) { CandidateMask.EMPTY },
        )

    public fun reduce(
        state: SudokuSessionState,
        action: SudokuAction,
        hintProvider: HintProvider = defaultHintProvider,
    ): ActionResult<SudokuSessionState> =
        when (action) {
            is SudokuAction.Select -> select(state, action.cell)
            is SudokuAction.Place -> place(state, action.cell, action.value)
            is SudokuAction.ToggleNote -> toggleNote(state, action.cell, action.value)
            is SudokuAction.Erase -> erase(state, action.cell)
            SudokuAction.Undo -> undo(state)
            SudokuAction.Redo -> redo(state)
            SudokuAction.Pause -> pause(state)
            SudokuAction.Resume -> resume(state)
            SudokuAction.ContinuePractice -> continuePractice(state)
            SudokuAction.Abandon -> abandon(state)
            SudokuAction.RequestHint -> requestHint(state, hintProvider)
            SudokuAction.DismissHint -> if (state.activeHint == null) ActionResult.NoOp
                else ActionResult.Accepted(state.copy(activeHint = null))
            is SudokuAction.AdvanceHint -> advanceHint(state, action.expectedSequenceId, action.expectedStateHash)
            is SudokuAction.ApplyHint -> applyHint(state, action.expectedSequenceId, action.expectedStateHash)
            is SudokuAction.RevealCell -> revealCell(state, action.cell)
        }

    private fun select(state: SudokuSessionState, cell: Int?): ActionResult<SudokuSessionState> {
        if (cell != null && cell !in 0 until state.spec.cellCount) {
            return ActionResult.Rejected("Cell out of range: $cell")
        }
        if (state.selectedCell == cell) return ActionResult.NoOp
        return ActionResult.Accepted(state.copy(selectedCell = cell))
    }

    private fun place(state: SudokuSessionState, cell: Int, value: Int): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot place while session is ${state.outcome}")
        }
        if (cell !in 0 until state.spec.cellCount) {
            return ActionResult.Rejected("Cell out of range: $cell")
        }
        if (value !in 1..state.spec.size) {
            return ActionResult.Rejected("Value out of range: $value")
        }
        if (state.isGiven(cell)) {
            return ActionResult.Rejected("Cannot modify a given cell: $cell")
        }
        if (state.board[cell] == value) {
            return ActionResult.NoOp
        }

        val (nextBoard, nextNotes, delta) = applyPlacementWithDelta(state, cell, value, "PLACE")

        val isMistake = when (state.rules.checkPolicy) {
            CheckPolicy.SOLUTION -> value != state.solution[cell]
            CheckPolicy.RULES -> state.spec.peers(cell).any { state.board[it] == value }
            CheckPolicy.OFF -> false
        }
        val nextAttempts = state.attempts + 1
        val nextMistakes = if (isMistake) state.mistakes + 1 else state.mistakes
        val nextCorrect = if (state.rules.checkPolicy != CheckPolicy.OFF && !isMistake) {
            state.correctAttempts + 1
        } else {
            state.correctAttempts
        }

        val completed = nextBoard.isSolved() && nextBoard == state.solution
        val failed = !completed &&
            state.rules.mistakeLimit != null &&
            !state.continuedAfterFail &&
            nextMistakes >= state.rules.mistakeLimit!!
        val nextOutcome = when {
            completed -> Outcome.COMPLETED
            failed -> Outcome.FAILED
            else -> Outcome.ACTIVE
        }

        val nextHistory = state.history.take(state.historyCursor) + delta
        return ActionResult.Accepted(
            state.copy(
                board = nextBoard,
                notes = nextNotes,
                selectedCell = cell,
                outcome = nextOutcome,
                moveCount = state.moveCount + 1,
                history = nextHistory,
                historyCursor = nextHistory.size,
                mistakes = nextMistakes,
                attempts = nextAttempts,
                correctAttempts = nextCorrect,
                activeHint = null,
            ),
        )
    }

    private fun toggleNote(state: SudokuSessionState, cell: Int, value: Int): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot toggle note while session is ${state.outcome}")
        }
        if (cell !in 0 until state.spec.cellCount) {
            return ActionResult.Rejected("Cell out of range: $cell")
        }
        if (value !in 1..state.spec.size) {
            return ActionResult.Rejected("Value out of range: $value")
        }
        if (state.isGiven(cell)) {
            return ActionResult.Rejected("Cannot edit notes on a given cell: $cell")
        }
        if (state.board[cell] != Grid.EMPTY) {
            return ActionResult.Rejected("Cannot edit notes on a filled cell: $cell")
        }

        val before = state.notes[cell]
        val after = if (value in before) before - value else before + value
        val nextNotes = state.notes.toMutableList().also { it[cell] = after }
        val delta = MoveDelta(
            actionType = "TOGGLE_NOTE",
            changes = listOf(CellDelta(cell, Grid.EMPTY, Grid.EMPTY, before, after)),
        )
        val nextHistory = state.history.take(state.historyCursor) + delta
        return ActionResult.Accepted(
            state.copy(
                notes = nextNotes,
                selectedCell = cell,
                moveCount = state.moveCount + 1,
                history = nextHistory,
                historyCursor = nextHistory.size,
                activeHint = null,
            ),
        )
    }

    private fun erase(state: SudokuSessionState, cell: Int): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot erase while session is ${state.outcome}")
        }
        if (cell !in 0 until state.spec.cellCount) {
            return ActionResult.Rejected("Cell out of range: $cell")
        }
        if (state.isGiven(cell)) {
            return ActionResult.Rejected("Cannot erase a given cell: $cell")
        }
        val beforeValue = state.board[cell]
        val beforeNotes = state.notes[cell]
        if (beforeValue == Grid.EMPTY && beforeNotes.isEmpty) {
            return ActionResult.NoOp
        }
        val delta = MoveDelta(
            actionType = "ERASE",
            changes = listOf(
                CellDelta(cell, beforeValue, Grid.EMPTY, beforeNotes, CandidateMask.EMPTY),
            ),
        )
        val nextHistory = state.history.take(state.historyCursor) + delta
        return ActionResult.Accepted(
            state.copy(
                board = state.board.with(cell, Grid.EMPTY),
                notes = state.notes.toMutableList().also { it[cell] = CandidateMask.EMPTY },
                selectedCell = cell,
                moveCount = state.moveCount + 1,
                history = nextHistory,
                historyCursor = nextHistory.size,
                activeHint = null,
            ),
        )
    }

    private fun undo(state: SudokuSessionState): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot undo while session is ${state.outcome}")
        }
        if (state.historyCursor == 0) return ActionResult.NoOp

        val delta = state.history[state.historyCursor - 1]
        var nextBoard = state.board
        val nextNotes = state.notes.toMutableList()
        for (change in delta.changes) {
            if (change.beforeValue != change.afterValue) {
                nextBoard = nextBoard.with(change.cell, change.beforeValue)
            }
            nextNotes[change.cell] = change.beforeNotes
        }
        return ActionResult.Accepted(
            state.copy(
                board = nextBoard,
                notes = nextNotes,
                historyCursor = state.historyCursor - 1,
                activeHint = null,
            ),
        )
    }

    private fun redo(state: SudokuSessionState): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot redo while session is ${state.outcome}")
        }
        if (state.historyCursor >= state.history.size) return ActionResult.NoOp

        val delta = state.history[state.historyCursor]
        var nextBoard = state.board
        val nextNotes = state.notes.toMutableList()
        for (change in delta.changes) {
            if (change.beforeValue != change.afterValue) {
                nextBoard = nextBoard.with(change.cell, change.afterValue)
            }
            nextNotes[change.cell] = change.afterNotes
        }
        val completed = nextBoard.isSolved() && nextBoard == state.solution
        return ActionResult.Accepted(
            state.copy(
                board = nextBoard,
                notes = nextNotes,
                historyCursor = state.historyCursor + 1,
                outcome = if (completed) Outcome.COMPLETED else Outcome.ACTIVE,
                activeHint = null,
            ),
        )
    }

    private fun pause(state: SudokuSessionState): ActionResult<SudokuSessionState> =
        when (state.outcome) {
            Outcome.ACTIVE -> ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
            Outcome.PAUSED -> ActionResult.NoOp
            else -> ActionResult.Rejected("Cannot pause while session is ${state.outcome}")
        }

    private fun resume(state: SudokuSessionState): ActionResult<SudokuSessionState> =
        when (state.outcome) {
            Outcome.PAUSED -> ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
            Outcome.ACTIVE -> ActionResult.NoOp
            else -> ActionResult.Rejected("Cannot resume while session is ${state.outcome}")
        }

    private fun continuePractice(state: SudokuSessionState): ActionResult<SudokuSessionState> =
        when (state.outcome) {
            Outcome.FAILED -> ActionResult.Accepted(
                state.copy(outcome = Outcome.ACTIVE, continuedAfterFail = true),
            )
            else -> ActionResult.Rejected("Continue practice is only allowed from FAILED state")
        }

    private fun abandon(state: SudokuSessionState): ActionResult<SudokuSessionState> =
        when (state.outcome) {
            Outcome.ACTIVE, Outcome.PAUSED, Outcome.FAILED ->
                ActionResult.Accepted(state.copy(outcome = Outcome.ABANDONED, activeHint = null))
            Outcome.ABANDONED -> ActionResult.NoOp
            Outcome.COMPLETED -> ActionResult.Rejected("Cannot abandon a completed session")
        }

    private fun requestHint(
        state: SudokuSessionState,
        hintProvider: HintProvider,
    ): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot request hint while session is ${state.outcome}")
        }
        if (!state.rules.hintsAllowed) {
            return ActionResult.Rejected("Hints are disabled for this session")
        }
        val stateHash = state.boardStateHash()
        val content = hintProvider.next(state)
        val hint = HintState(
            sequenceId = state.nextHintSequenceId,
            stateHash = stateHash,
            stage = HintStage.FOCUS_UNIT,
            content = content,
        )
        return ActionResult.Accepted(
            state.copy(
                activeHint = hint,
                hintRequests = state.hintRequests + 1,
                assisted = true,
                nextHintSequenceId = state.nextHintSequenceId + 1L,
            ),
        )
    }

    private fun advanceHint(
        state: SudokuSessionState,
        expectedSequenceId: Long,
        expectedStateHash: Long,
    ): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot advance hint while session is ${state.outcome}")
        }
        val hint = state.activeHint ?: return ActionResult.Rejected("No active hint")
        if (hint.sequenceId != expectedSequenceId ||
            hint.stateHash != expectedStateHash ||
            state.boardStateHash() != expectedStateHash
        ) {
            return ActionResult.Rejected("Stale hint")
        }
        val nextStage = when (hint.stage) {
            HintStage.FOCUS_UNIT -> HintStage.IDENTIFY_RULE
            HintStage.IDENTIFY_RULE -> HintStage.EXPLAIN
            HintStage.EXPLAIN, HintStage.APPLY -> return ActionResult.NoOp
        }
        return ActionResult.Accepted(state.copy(activeHint = hint.copy(stage = nextStage)))
    }

    private fun applyHint(
        state: SudokuSessionState,
        expectedSequenceId: Long,
        expectedStateHash: Long,
    ): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot apply hint while session is ${state.outcome}")
        }
        val hint = state.activeHint ?: return ActionResult.Rejected("No active hint")
        if (hint.sequenceId != expectedSequenceId ||
            hint.stateHash != expectedStateHash ||
            state.boardStateHash() != expectedStateHash
        ) {
            return ActionResult.Rejected("Stale hint")
        }
        return when (val content = hint.content) {
            is HintContent.WrongEntry -> {
                val beforeValue = state.board[content.cell]
                val delta = MoveDelta(
                    actionType = "HINT_FIX",
                    changes = listOf(
                        CellDelta(
                            content.cell,
                            beforeValue,
                            Grid.EMPTY,
                            state.notes[content.cell],
                            state.notes[content.cell],
                        ),
                    ),
                )
                val nextHistory = state.history.take(state.historyCursor) + delta
                ActionResult.Accepted(
                    state.copy(
                        board = state.board.with(content.cell, Grid.EMPTY),
                        selectedCell = content.cell,
                        moveCount = state.moveCount + 1,
                        history = nextHistory,
                        historyCursor = nextHistory.size,
                        assisted = true,
                        activeHint = null,
                    ),
                )
            }
            is HintContent.LogicalStep -> {
                if (hint.stage != HintStage.EXPLAIN && hint.stage != HintStage.APPLY) {
                    return ActionResult.Rejected("Read the hint explanation before applying it")
                }
                val step = content.step
                if (step.placements.isNotEmpty()) {
                    val placement = step.placements.first()
                    val (nextBoard, nextNotes, delta) = applyPlacementWithDelta(
                        state,
                        placement.cell,
                        placement.value,
                        "HINT_APPLY",
                    )
                    val completed = nextBoard.isSolved() && nextBoard == state.solution
                    val nextHistory = state.history.take(state.historyCursor) + delta
                    ActionResult.Accepted(
                        state.copy(
                            board = nextBoard,
                            notes = nextNotes,
                            selectedCell = placement.cell,
                            outcome = if (completed) Outcome.COMPLETED else Outcome.ACTIVE,
                            moveCount = state.moveCount + 1,
                            history = nextHistory,
                            historyCursor = nextHistory.size,
                            assisted = true,
                            activeHint = null,
                        ),
                    )
                } else if (step.eliminations.isNotEmpty()) {
                    val nextNotes = state.notes.toMutableList()
                    val changes = mutableListOf<CellDelta>()
                    val byCell = step.eliminations.groupBy { it.cell }
                    for ((cell, cands) in byCell) {
                        val before = nextNotes[cell]
                        var after = before
                        for (c in cands) {
                            after = after - c.value
                        }
                        if (after != before) {
                            nextNotes[cell] = after
                            changes += CellDelta(cell, state.board[cell], state.board[cell], before, after)
                        }
                    }
                    val nextHistory = if (changes.isNotEmpty()) {
                        state.history.take(state.historyCursor) + MoveDelta("HINT_ELIMINATE", changes)
                    } else {
                        state.history
                    }
                    val nextCursor = if (changes.isNotEmpty()) nextHistory.size else state.historyCursor
                    ActionResult.Accepted(
                        state.copy(
                            notes = nextNotes,
                            moveCount = if (changes.isNotEmpty()) state.moveCount + 1 else state.moveCount,
                            history = nextHistory,
                            historyCursor = nextCursor,
                            ruledOut = state.ruledOut + step.eliminations,
                            assisted = true,
                            activeHint = null,
                        ),
                    )
                } else {
                    ActionResult.Rejected("Hint step has no applicable change")
                }
            }
            is HintContent.Unavailable -> ActionResult.Rejected("No applicable hint to apply")
        }
    }

    private fun revealCell(state: SudokuSessionState, cell: Int): ActionResult<SudokuSessionState> {
        if (state.outcome != Outcome.ACTIVE) {
            return ActionResult.Rejected("Cannot reveal cell while session is ${state.outcome}")
        }
        if (!state.rules.hintsAllowed) {
            return ActionResult.Rejected("Hints are disabled for this session")
        }
        if (cell !in 0 until state.spec.cellCount) {
            return ActionResult.Rejected("Cell out of range: $cell")
        }
        if (state.isGiven(cell)) {
            return ActionResult.Rejected("Cannot reveal a given cell: $cell")
        }
        val value = state.solution[cell]
        if (state.board[cell] == value) return ActionResult.NoOp

        val (nextBoard, nextNotes, delta) = applyPlacementWithDelta(state, cell, value, "REVEAL_CELL")
        val completed = nextBoard.isSolved() && nextBoard == state.solution
        val nextHistory = state.history.take(state.historyCursor) + delta
        return ActionResult.Accepted(
            state.copy(
                board = nextBoard,
                notes = nextNotes,
                selectedCell = cell,
                outcome = if (completed) Outcome.COMPLETED else Outcome.ACTIVE,
                moveCount = state.moveCount + 1,
                history = nextHistory,
                historyCursor = nextHistory.size,
                hintRequests = state.hintRequests + 1,
                assisted = true,
                activeHint = null,
            ),
        )
    }

    private fun applyPlacementWithDelta(
        state: SudokuSessionState,
        cell: Int,
        value: Int,
        actionType: String,
    ): Triple<Grid, List<CandidateMask>, MoveDelta> {
        val beforeValue = state.board[cell]
        val beforeNotes = state.notes[cell]
        val nextBoard = state.board.with(cell, value)
        val nextNotes = state.notes.toMutableList()
        val changes = mutableListOf<CellDelta>()

        nextNotes[cell] = CandidateMask.EMPTY
        changes += CellDelta(cell, beforeValue, value, beforeNotes, CandidateMask.EMPTY)

        if (state.rules.autoCleanNotes) {
            for (peer in state.spec.peers(cell)) {
                val peerBefore = nextNotes[peer]
                if (value in peerBefore) {
                    val peerAfter = peerBefore - value
                    nextNotes[peer] = peerAfter
                    changes += CellDelta(peer, state.board[peer], state.board[peer], peerBefore, peerAfter)
                }
            }
        }
        return Triple(nextBoard, nextNotes, MoveDelta(actionType, changes))
    }
}
