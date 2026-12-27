package com.reyad.remind.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyad.remind.core.data.CommitResult
import com.reyad.remind.core.data.FinalizeResult
import com.reyad.remind.core.data.SessionRepository
import com.reyad.remind.core.data.SessionTimer
import com.reyad.remind.core.data.SessionUpdate
import com.reyad.remind.core.data.codec.CellDeltaPayload
import com.reyad.remind.core.data.codec.SessionCodec
import com.reyad.remind.core.data.codec.SudokuStatePayload
import com.reyad.remind.core.data.db.MoveEntity
import com.reyad.remind.core.data.db.PuzzleEntity
import com.reyad.remind.core.data.db.SessionEntity
import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.Clock
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.sudoku.BoardSpec
import com.reyad.remind.engine.sudoku.CandidateMask
import com.reyad.remind.engine.sudoku.CellDelta
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.engine.sudoku.DifficultyClassifier
import com.reyad.remind.engine.sudoku.Grid
import com.reyad.remind.engine.sudoku.GridResult
import com.reyad.remind.engine.sudoku.HintProvider
import com.reyad.remind.engine.sudoku.MoveDelta
import com.reyad.remind.engine.sudoku.PuzzleGenerator
import com.reyad.remind.engine.sudoku.SudokuAction
import com.reyad.remind.engine.sudoku.SudokuPuzzle
import com.reyad.remind.engine.sudoku.SudokuReducer
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.engine.sudoku.TieredPuzzleGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ActiveSessionSummary(
    val sessionId: String,
    val difficulty: Difficulty,
    val activeMs: Long,
    val mistakes: Int,
    val mistakeLimit: Int?,
    /** Digits on the saved board (0 is empty) for the home preview; empty when it could not be read. */
    val board: List<Int> = emptyList(),
    val givenCells: Set<Int> = emptySet(),
)

private fun SudokuSessionState.boardDigits(): List<Int> = List(spec.cellCount) { board[it] }

private fun SudokuSessionState.givenCells(): Set<Int> = (0 until spec.cellCount).filterTo(mutableSetOf()) { isGiven(it) }

data class SudokuUiState(
    val activeSessionSummary: ActiveSessionSummary? = null,
    val isGenerating: Boolean = false,
    val generationError: String? = null,
    val pendingReplaceDifficulty: Difficulty? = null,
    val currentSessionId: String? = null,
    val currentDifficulty: Difficulty = Difficulty.EASY,
    val session: SudokuSessionState? = null,
    val elapsedMs: Long = 0L,
    val noteMode: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showReviewBoard: Boolean = false,
    val finalizedRanked: Boolean = false,
    val navigateToGame: Boolean = false,
    val navigateBackHome: Boolean = false,
    val completion: SudokuCompletion? = null,
)

@HiltViewModel
class SudokuGameViewModel @Inject constructor(
    private val repository: SessionRepository,
    private val generator: TieredPuzzleGenerator,
    private val hintProvider: HintProvider,
    private val clock: Clock,
) : ViewModel() {

    private val timer = SessionTimer(clock)
    private val sessionWrites = Mutex()
    private var generationJob: Job? = null
    private var checkpointJob: Job? = null
    private var currentRevision: Long = 0L
    private var currentPuzzleId: String? = null
    private var currentPuzzleSeed: Long = 0L
    private var currentGeneratorVersion: Int = PuzzleGenerator.VERSION

    private val _uiState = MutableStateFlow(SudokuUiState())
    val uiState: StateFlow<SudokuUiState> = _uiState.asStateFlow()

    init {
        refreshActiveSessionSummary()
    }

    fun refreshActiveSessionSummary() {
        viewModelScope.launch {
            val slot = repository.getActiveSlot(SLOT_KEY)
            if (slot == null) {
                _uiState.update { it.copy(activeSessionSummary = null) }
                return@launch
            }
            val session = repository.getSession(slot.sessionId)
            val puzzle = session?.let { repository.getPuzzle(it.puzzleId) }
            if (session == null || puzzle == null || session.status in setOf("COMPLETED", "ABANDONED")) {
                _uiState.update { it.copy(activeSessionSummary = null) }
                return@launch
            }
            val rules = when (val r = SessionCodec.decodeRules(session.rulesSnapshotJson, session.codecVersion)) {
                is DecodeResult.Valid -> r.state
                else -> null
            }
            val saved = rules?.let { r ->
                (SessionCodec.decodeState(session.stateJson, session.codecVersion) as? DecodeResult.Valid)
                    ?.state?.toSessionState(r)
            }
            val diff = Difficulty.entries.firstOrNull { it.id == puzzle.difficultyId } ?: Difficulty.EASY
            _uiState.update {
                it.copy(
                    activeSessionSummary = ActiveSessionSummary(
                        sessionId = session.id,
                        difficulty = diff,
                        activeMs = session.activeMs,
                        mistakes = session.mistakes,
                        mistakeLimit = rules?.mistakeLimit,
                        board = saved?.boardDigits().orEmpty(),
                        givenCells = saved?.givenCells().orEmpty(),
                    ),
                )
            }
        }
    }

    fun requestNewGame(difficulty: Difficulty) {
        if (difficulty !in Difficulty.ENABLED_CLASSIC_9) return
        if (_uiState.value.activeSessionSummary != null) {
            _uiState.update { it.copy(pendingReplaceDifficulty = difficulty) }
            return
        }
        startNewGame(difficulty)
    }

    fun confirmReplaceAndStart() {
        val target = _uiState.value.pendingReplaceDifficulty ?: return
        val activeId = _uiState.value.activeSessionSummary?.sessionId
        _uiState.update { it.copy(pendingReplaceDifficulty = null) }
        viewModelScope.launch {
            if (activeId != null) {
                repository.abandonAndClearSlot(activeId, SLOT_KEY, clock.utcNowMillis())
            }
            _uiState.update { it.copy(activeSessionSummary = null) }
            startNewGame(target)
        }
    }

    fun dismissReplaceDialog() {
        _uiState.update { it.copy(pendingReplaceDifficulty = null) }
    }

    fun startNewGame(difficulty: Difficulty) {
        if (difficulty !in Difficulty.ENABLED_CLASSIC_9) return
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                isGenerating = true,
                generationError = null,
                showReviewBoard = false,
                noteMode = false,
            )
        }
        val baseSeed = clock.utcNowMillis() xor clock.elapsedMillis()
        generationJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                generator.generate(
                    spec = BoardSpec.CLASSIC_9,
                    target = difficulty,
                    baseSeed = baseSeed,
                    maxAttempts = MAX_GENERATION_ATTEMPTS,
                )
            }
            when (result) {
                is GenerationResult.Success -> {
                    val classified = result.puzzle
                    val puzzle = classified.puzzle
                    val now = clock.utcNowMillis()
                    val puzzleId = UUID.randomUUID().toString()
                    val sessionId = UUID.randomUUID().toString()
                    val rules = DEFAULT_RULES
                    val initialState = SudokuReducer.initial(puzzle, rules)

                    val puzzleEntity = PuzzleEntity(
                        id = puzzleId,
                        gameId = GAME_ID,
                        rulesetId = RULESET_ID,
                        size = BoardSpec.CLASSIC_9.size,
                        difficultyId = classified.classification.difficulty.id,
                        generatorVersion = puzzle.generatorVersion,
                        difficultyVersion = DifficultyClassifier.MODEL_VERSION,
                        seed = puzzle.seed,
                        fingerprint = classified.fingerprint,
                        givensPayload = puzzle.givens.values.joinToString(","),
                        solutionPayload = puzzle.solution.values.joinToString(","),
                        traceMeta = "steps=${classified.classification.stepCount};effort=${classified.classification.effortScore}",
                        createdAt = now,
                    )
                    val sessionEntity = SessionEntity(
                        id = sessionId,
                        puzzleId = puzzleId,
                        gameId = GAME_ID,
                        modeId = rules.modeId,
                        status = Outcome.ACTIVE.name,
                        rulesSnapshotJson = SessionCodec.encodeRules(rules),
                        stateJson = SessionCodec.encodeState(initialState.toPayload()),
                        codecVersion = SessionCodec.CURRENT_VERSION,
                        revision = 0L,
                        activeMs = 0L,
                        activeCheckpointAt = now,
                        mistakes = 0,
                        hintRequests = 0,
                        attempts = 0,
                        correctAttempts = 0,
                        assisted = false,
                        continuedAfterFail = false,
                        createdAt = now,
                        updatedAt = now,
                        finishedAt = null,
                    )
                    repository.createSession(puzzleEntity, sessionEntity, SLOT_KEY)
                    currentRevision = 0L
                    currentPuzzleId = puzzleId
                    currentPuzzleSeed = puzzle.seed
                    currentGeneratorVersion = puzzle.generatorVersion
                    timer.restore(0L)
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generationError = null,
                            currentSessionId = sessionId,
                            currentDifficulty = classified.classification.difficulty,
                            session = initialState,
                            completion = null,
                            elapsedMs = 0L,
                            navigateToGame = true,
                            activeSessionSummary = ActiveSessionSummary(
                                sessionId = sessionId,
                                difficulty = classified.classification.difficulty,
                                activeMs = 0L,
                                mistakes = 0,
                                mistakeLimit = rules.mistakeLimit,
                                board = initialState.boardDigits(),
                                givenCells = initialState.givenCells(),
                            ),
                        )
                    }
                    onGameVisible()
                }
                is GenerationResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generationError = result.reason,
                        )
                    }
                }
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _uiState.update { it.copy(isGenerating = false) }
    }

    fun dismissGenerationError() {
        _uiState.update { it.copy(generationError = null) }
    }

    fun resumeActiveSession() {
        val activeId = _uiState.value.activeSessionSummary?.sessionId ?: return
        viewModelScope.launch {
            val savedSession = sessionWrites.withLock {
                val entity = repository.getSession(activeId) ?: return@withLock null
                entity to repository.getMoves(activeId)
            } ?: return@launch
            val (entity, moves) = savedSession
            val puzzle = repository.getPuzzle(entity.puzzleId) ?: return@launch
            val rulesResult = SessionCodec.decodeRules(entity.rulesSnapshotJson, entity.codecVersion)
            val stateResult = SessionCodec.decodeState(entity.stateJson, entity.codecVersion)
            if (rulesResult !is DecodeResult.Valid || stateResult !is DecodeResult.Valid) {
                _uiState.update { it.copy(generationError = "Saved session could not be decoded.") }
                return@launch
            }
            val snapshot = stateResult.state.toSessionState(rulesResult.state) ?: run {
                _uiState.update { it.copy(generationError = "Saved board data is invalid.") }
                return@launch
            }
            val restored = snapshot.restoreHistory(moves, stateResult.state.historyCursor, entity.codecVersion)
            val diff = Difficulty.entries.firstOrNull { it.id == puzzle.difficultyId } ?: Difficulty.EASY
            currentRevision = entity.revision
            currentPuzzleId = puzzle.id
            currentPuzzleSeed = puzzle.seed
            currentGeneratorVersion = puzzle.generatorVersion
            timer.restore(entity.activeMs)
            val normalized = if (restored.outcome == Outcome.PAUSED) {
                (SudokuReducer.reduce(restored, SudokuAction.Resume) as? ActionResult.Accepted)?.state ?: restored
            } else {
                restored
            }
            _uiState.update {
                it.copy(
                    currentSessionId = entity.id,
                    currentDifficulty = diff,
                    session = normalized,
                    completion = null,
                    elapsedMs = entity.activeMs,
                    noteMode = false,
                    showReviewBoard = false,
                    navigateToGame = true,
                )
            }
            onGameVisible()
        }
    }

    fun onGameNavigated() {
        _uiState.update { it.copy(navigateToGame = false) }
    }

    fun onBackHomeNavigated() {
        _uiState.update { it.copy(navigateBackHome = false) }
    }

    fun onGameVisible() {
        val outcome = _uiState.value.session?.outcome
        if (outcome == Outcome.ACTIVE) {
            timer.onResume()
            startCheckpointLoop()
        }
    }

    fun onGameBackgrounded() {
        stopCheckpointLoop()
        val activeMs = timer.onPause()
        _uiState.update { it.copy(elapsedMs = activeMs, completion = null) }
        val state = _uiState.value.session ?: return
        val sessionId = _uiState.value.currentSessionId ?: return
        if (state.outcome == Outcome.ACTIVE) {
            persistState(sessionId, state, activeMs, move = null, truncateFrom = null)
        }
    }

    private fun startCheckpointLoop() {
        checkpointJob?.cancel()
        checkpointJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val state = _uiState.value.session ?: continue
                if (state.outcome != Outcome.ACTIVE || !timer.isRunning) continue
                val liveMs = timer.currentActiveMs()
                _uiState.update { it.copy(elapsedMs = liveMs) }
                if (timer.shouldCheckpoint()) {
                    val committedMs = timer.checkpoint()
                    val sessionId = _uiState.value.currentSessionId ?: continue
                    persistState(sessionId, state, committedMs, move = null, truncateFrom = null)
                }
            }
        }
    }

    private fun stopCheckpointLoop() {
        checkpointJob?.cancel()
        checkpointJob = null
    }

    fun selectCell(cell: Int) {
        dispatch(SudokuAction.Select(cell))
    }

    fun toggleNoteMode() {
        _uiState.update { it.copy(noteMode = !it.noteMode) }
    }

    fun enterDigit(digit: Int) {
        val state = _uiState.value.session ?: return
        val cell = state.selectedCell ?: return
        val action = if (_uiState.value.noteMode) {
            SudokuAction.ToggleNote(cell, digit)
        } else {
            SudokuAction.Place(cell, digit)
        }
        dispatch(action)
    }

    fun eraseSelected() {
        val cell = _uiState.value.session?.selectedCell ?: return
        dispatch(SudokuAction.Erase(cell))
    }

    fun undo() = dispatch(SudokuAction.Undo)

    fun redo() = dispatch(SudokuAction.Redo)

    fun requestHint() = dispatch(SudokuAction.RequestHint)

    fun advanceHint() {
        val hint = _uiState.value.session?.activeHint ?: return
        dispatch(SudokuAction.AdvanceHint(hint.sequenceId, hint.stateHash))
    }

    fun dismissHint() = dispatch(SudokuAction.DismissHint)

    fun applyActiveHint() {
        val hint = _uiState.value.session?.activeHint ?: return
        dispatch(SudokuAction.ApplyHint(hint.sequenceId, hint.stateHash))
    }

    fun revealSelectedCell() {
        val cell = _uiState.value.session?.selectedCell ?: return
        dispatch(SudokuAction.RevealCell(cell))
    }

    fun pauseGame() {
        stopCheckpointLoop()
        val activeMs = timer.onPause()
        _uiState.update { it.copy(elapsedMs = activeMs) }
        dispatch(SudokuAction.Pause)
    }

    fun resumeGame() {
        dispatch(SudokuAction.Resume)
        val outcome = _uiState.value.session?.outcome
        if (outcome == Outcome.ACTIVE) {
            timer.onResume()
            startCheckpointLoop()
        }
    }

    fun continuePractice() {
        dispatch(SudokuAction.ContinuePractice)
        val outcome = _uiState.value.session?.outcome
        if (outcome == Outcome.ACTIVE) {
            timer.onResume()
            startCheckpointLoop()
        }
    }

    fun requestRestart() {
        _uiState.update { it.copy(showRestartConfirm = true) }
    }

    fun dismissRestart() {
        _uiState.update { it.copy(showRestartConfirm = false) }
    }

    fun confirmRestart() {
        val state = _uiState.value.session ?: return
        val oldSessionId = _uiState.value.currentSessionId ?: return
        val difficulty = _uiState.value.currentDifficulty
        val puzzle = SudokuPuzzle(state.givens, state.solution, currentPuzzleSeed, currentGeneratorVersion)
        _uiState.update { it.copy(showRestartConfirm = false, showReviewBoard = false, noteMode = false) }
        stopCheckpointLoop()
        timer.restore(0L)
        viewModelScope.launch {
            repository.abandonAndClearSlot(oldSessionId, SLOT_KEY, clock.utcNowMillis())
            val newSessionId = UUID.randomUUID().toString()
            val now = clock.utcNowMillis()
            val initial = SudokuReducer.initial(puzzle, state.rules)
            val entity = SessionEntity(
                id = newSessionId,
                puzzleId = currentPuzzleId ?: UUID.randomUUID().toString(),
                gameId = GAME_ID,
                modeId = state.rules.modeId,
                status = Outcome.ACTIVE.name,
                rulesSnapshotJson = SessionCodec.encodeRules(state.rules),
                stateJson = SessionCodec.encodeState(initial.toPayload()),
                codecVersion = SessionCodec.CURRENT_VERSION,
                revision = 0L,
                activeMs = 0L,
                activeCheckpointAt = now,
                mistakes = 0,
                hintRequests = 0,
                attempts = 0,
                correctAttempts = 0,
                assisted = false,
                continuedAfterFail = false,
                createdAt = now,
                updatedAt = now,
                finishedAt = null,
            )
            repository.createSession(
                PuzzleEntity(
                    id = entity.puzzleId,
                    gameId = GAME_ID,
                    rulesetId = RULESET_ID,
                    size = BoardSpec.CLASSIC_9.size,
                    difficultyId = difficulty.id,
                    generatorVersion = currentGeneratorVersion,
                    difficultyVersion = DifficultyClassifier.MODEL_VERSION,
                    seed = currentPuzzleSeed,
                    fingerprint = "${currentPuzzleSeed}_${difficulty.id}",
                    givensPayload = puzzle.givens.values.joinToString(","),
                    solutionPayload = puzzle.solution.values.joinToString(","),
                    traceMeta = "restart",
                    createdAt = now,
                ),
                entity,
                SLOT_KEY,
            )
            currentRevision = 0L
            _uiState.update {
                it.copy(
                    currentSessionId = newSessionId,
                    session = initial,
                    completion = null,
                    elapsedMs = 0L,
                    activeSessionSummary = ActiveSessionSummary(
                        sessionId = newSessionId,
                        difficulty = difficulty,
                        activeMs = 0L,
                        mistakes = 0,
                        mistakeLimit = state.rules.mistakeLimit,
                        board = initial.boardDigits(),
                        givenCells = initial.givenCells(),
                    ),
                )
            }
            onGameVisible()
        }
    }

    fun toggleReviewBoard() {
        _uiState.update { it.copy(showReviewBoard = !it.showReviewBoard) }
    }

    fun finishCompletion(completion: SudokuCompletion) {
        _uiState.update { if (it.completion === completion) it.copy(completion = null) else it }
    }

    fun backToHome() {
        onGameBackgrounded()
        refreshActiveSessionSummary()
        _uiState.update { it.copy(navigateBackHome = true) }
    }

    private fun dispatch(action: SudokuAction) {
        val prev = _uiState.value.session ?: return
        val sessionId = _uiState.value.currentSessionId ?: return
        val result = SudokuReducer.reduce(prev, action, hintProvider)
        if (result !is ActionResult.Accepted) return
        val next = result.state
        val completion = sudokuCompletion(prev, next)
        val activeMs = if (next.outcome == Outcome.COMPLETED || next.outcome == Outcome.FAILED) {
            stopCheckpointLoop()
            timer.onPause()
        } else {
            timer.currentActiveMs()
        }

        _uiState.update {
            it.copy(
                session = next,
                completion = if (prev.board == next.board && next.outcome == Outcome.ACTIVE) {
                    it.completion
                } else {
                    completion
                },
                elapsedMs = activeMs,
                activeSessionSummary = if (next.outcome == Outcome.COMPLETED || next.outcome == Outcome.ABANDONED) {
                    null
                } else {
                    ActiveSessionSummary(
                        sessionId = sessionId,
                        difficulty = it.currentDifficulty,
                        activeMs = activeMs,
                        mistakes = next.mistakes,
                        mistakeLimit = next.rules.mistakeLimit,
                        board = next.boardDigits(),
                        givenCells = next.givenCells(),
                    )
                },
            )
        }

        if (next.outcome == Outcome.COMPLETED) {
            finalizeCompletedSession(sessionId, next, activeMs)
        } else {
            // Redo advances the cursor through an existing row. Only a new move needs an insert.
            val lastDelta = if (next.moveCount > prev.moveCount && next.historyCursor > prev.historyCursor) {
                next.history[next.historyCursor - 1]
            } else null
            val moveEntity = lastDelta?.let { delta ->
                val payloads = delta.changes.map {
                    CellDeltaPayload(it.cell, it.beforeValue, it.afterValue, it.beforeNotes.bits, it.afterNotes.bits)
                }
                val encoded = SessionCodec.encodeDeltas(payloads)
                MoveEntity(
                    sessionId = sessionId,
                    sequence = next.historyCursor - 1,
                    beforeDeltaJson = encoded,
                    afterDeltaJson = encoded,
                    actionType = delta.actionType,
                    applied = true,
                    createdAt = clock.utcNowMillis(),
                )
            }
            // Replace the redo tail, including rows left by older builds with an incomplete history.
            persistState(sessionId, next, activeMs, moveEntity, truncateFrom = moveEntity?.sequence)
        }
    }

    private fun persistState(
        sessionId: String,
        state: SudokuSessionState,
        activeMs: Long,
        move: MoveEntity?,
        truncateFrom: Int?,
    ) {
        val now = clock.utcNowMillis()
        val update = SessionUpdate(
            status = state.outcome.name,
            stateJson = SessionCodec.encodeState(state.toPayload()),
            codecVersion = SessionCodec.CURRENT_VERSION,
            activeMs = activeMs,
            activeCheckpointAt = now,
            mistakes = state.mistakes,
            hintRequests = state.hintRequests,
            attempts = state.attempts,
            correctAttempts = state.correctAttempts,
            assisted = state.assisted,
            continuedAfterFail = state.continuedAfterFail,
            updatedAt = now,
        )
        viewModelScope.launch {
            sessionWrites.withLock {
                if (_uiState.value.currentSessionId != sessionId) return@withLock
                when (val commit = repository.commitAction(sessionId, currentRevision, update, truncateFrom, move)) {
                    is CommitResult.Committed -> {
                        if (_uiState.value.currentSessionId == sessionId) currentRevision = commit.session.revision
                    }
                    is CommitResult.RevisionConflict -> {
                        if (_uiState.value.currentSessionId == sessionId) {
                            commit.actual?.let { currentRevision = it }
                        }
                    }
                }
            }
        }
    }

    private fun finalizeCompletedSession(
        sessionId: String,
        state: SudokuSessionState,
        activeMs: Long,
    ) {
        val now = clock.utcNowMillis()
        val diff = _uiState.value.currentDifficulty
        val validatedCompleted = state.board.isSolved() && state.board == state.solution
        val update = SessionUpdate(
            status = Outcome.COMPLETED.name,
            stateJson = SessionCodec.encodeState(state.toPayload()),
            codecVersion = SessionCodec.CURRENT_VERSION,
            activeMs = activeMs,
            activeCheckpointAt = now,
            mistakes = state.mistakes,
            hintRequests = state.hintRequests,
            attempts = state.attempts,
            correctAttempts = state.correctAttempts,
            assisted = state.assisted,
            continuedAfterFail = state.continuedAfterFail,
            updatedAt = now,
            finishedAt = now,
        )
        viewModelScope.launch {
            val res = sessionWrites.withLock {
                if (_uiState.value.currentSessionId != sessionId) return@withLock null
                repository.finalizeSession(
                    sessionId = sessionId,
                    expectedRevision = currentRevision,
                    finalUpdate = update,
                    cohortKey = "$GAME_ID/$RULESET_ID/9/${diff.id}",
                    scoringVersion = SCORING_VERSION,
                    finishedAt = now,
                    validatedCompleted = validatedCompleted,
                )
            } ?: return@launch
            if (_uiState.value.currentSessionId != sessionId) return@launch
            when (res) {
                is FinalizeResult.Finalized -> {
                    currentRevision = res.session.revision
                    _uiState.update { it.copy(finalizedRanked = res.result.ranked) }
                }
                is FinalizeResult.AlreadyFinalized -> {
                    _uiState.update { it.copy(finalizedRanked = res.result.ranked) }
                }
                is FinalizeResult.RevisionConflict -> {
                    res.actual?.let { currentRevision = it }
                }
                is FinalizeResult.InvalidState -> Unit
            }
        }
    }

    private fun SudokuSessionState.toPayload() = SudokuStatePayload(
        size = spec.size,
        givens = givens.values.toList(),
        solution = solution.values.toList(),
        board = board.values.toList(),
        notesBits = notes.map { it.bits },
        selectedCell = selectedCell,
        historyCursor = historyCursor,
        outcome = outcome.name,
        moveCount = moveCount,
        mistakes = mistakes,
        attempts = attempts,
        correctAttempts = correctAttempts,
        continuedAfterFail = continuedAfterFail,
        hintRequests = hintRequests,
        assisted = assisted,
        nextHintSequenceId = nextHintSequenceId,
    )

    private fun SudokuStatePayload.toSessionState(rules: SessionRules): SudokuSessionState? {
        val spec = BoardSpec.CLASSIC_9
        val givensGrid = (Grid.of(spec, givens) as? GridResult.Valid)?.grid ?: return null
        val solutionGrid = (Grid.of(spec, solution) as? GridResult.Valid)?.grid ?: return null
        val boardGrid = (Grid.of(spec, board) as? GridResult.Valid)?.grid ?: return null
        val restoredOutcome = Outcome.entries.firstOrNull { it.name == outcome } ?: Outcome.ACTIVE
        return SudokuSessionState(
            givens = givensGrid,
            solution = solutionGrid,
            board = boardGrid,
            rules = rules,
            outcome = restoredOutcome,
            selectedCell = selectedCell,
            moveCount = moveCount,
            notes = notesBits.map { CandidateMask(it) },
            history = emptyList(),
            historyCursor = 0,
            mistakes = mistakes,
            attempts = attempts,
            correctAttempts = correctAttempts,
            continuedAfterFail = continuedAfterFail,
            hintRequests = hintRequests,
            assisted = assisted,
            nextHintSequenceId = nextHintSequenceId,
        )
    }

    private fun SudokuSessionState.restoreHistory(
        moves: List<MoveEntity>,
        cursor: Int,
        version: Int,
    ): SudokuSessionState {
        if (cursor !in 0..moves.size) return this
        val noteBits = 0..CandidateMask.all(spec.size).bits
        val restoredHistory = moves.mapIndexed { sequence, move ->
            if (move.sequence != sequence) return this
            val changes = (SessionCodec.decodeDeltas(move.afterDeltaJson, version) as? DecodeResult.Valid)
                ?.state ?: return this
            MoveDelta(move.actionType, changes.map { change ->
                if (change.cell !in 0 until spec.cellCount || isGiven(change.cell) ||
                    change.beforeValue !in 0..spec.size || change.afterValue !in 0..spec.size ||
                    change.beforeNotesBits !in noteBits || change.afterNotesBits !in noteBits
                ) return this
                CellDelta(
                    change.cell,
                    change.beforeValue,
                    change.afterValue,
                    CandidateMask(change.beforeNotesBits),
                    CandidateMask(change.afterNotesBits),
                )
            })
        }
        // Older builds could save a snapshot while skipping a move row. Keep the snapshot if its
        // history cannot be replayed consistently in both directions.
        if (!matchesHistory(restoredHistory.take(cursor).asReversed(), undo = true) ||
            !matchesHistory(restoredHistory.drop(cursor), undo = false)
        ) return this
        return copy(history = restoredHistory, historyCursor = cursor)
    }

    private fun SudokuSessionState.matchesHistory(moves: List<MoveDelta>, undo: Boolean): Boolean {
        val values = board.values.toMutableList()
        val candidates = notes.toMutableList()
        for (move in moves) {
            for (change in move.changes) {
                val cell = change.cell
                if (undo) {
                    if (values[cell] != change.afterValue || candidates[cell] != change.afterNotes) return false
                    values[cell] = change.beforeValue
                    candidates[cell] = change.beforeNotes
                } else {
                    if (values[cell] != change.beforeValue || candidates[cell] != change.beforeNotes) return false
                    values[cell] = change.afterValue
                    candidates[cell] = change.afterNotes
                }
            }
        }
        return true
    }

    companion object {
        private const val GAME_ID = "sudoku"
        private const val RULESET_ID = "classic"
        private const val SLOT_KEY = "sudoku/classic/9"
        private const val SCORING_VERSION = 1
        private const val MAX_GENERATION_ATTEMPTS = 1200

        private val DEFAULT_RULES = SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = 3,
            autoCleanNotes = true,
            hintsAllowed = true,
        )
    }
}

fun formatElapsed(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
