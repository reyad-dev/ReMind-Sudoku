package com.reyad.remind.engine.mindgames.codebreaker

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.CommonGameResult
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.gameapi.GameDefinition
import com.reyad.remind.core.gameapi.GameEngine
import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.PuzzleRequest
import com.reyad.remind.core.gameapi.RegisteredGame
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.core.model.GameId

public data class CodeFeedback(
    val exact: Int,
    val misplaced: Int,
)

/**
 * Exact multiset feedback oracle (never double-counts duplicates).
 * Symbol IDs are 0 until colorCount.
 */
public object CodeBreakerOracle {
    public fun evaluate(secret: List<Int>, guess: List<Int>): CodeFeedback {
        require(secret.size == guess.size) { "Guess length ${guess.size} != secret length ${secret.size}" }
        var exact = 0
        val secretCounts = HashMap<Int, Int>()
        val guessCounts = HashMap<Int, Int>()
        for (i in secret.indices) {
            if (secret[i] == guess[i]) {
                exact++
            } else {
                secretCounts[secret[i]] = (secretCounts[secret[i]] ?: 0) + 1
                guessCounts[guess[i]] = (guessCounts[guess[i]] ?: 0) + 1
            }
        }
        var misplaced = 0
        for ((symbol, sCount) in secretCounts) {
            val gCount = guessCounts[symbol] ?: 0
            misplaced += minOf(sCount, gCount)
        }
        return CodeFeedback(exact = exact, misplaced = misplaced)
    }
}

public data class CodeBreakerPuzzle(
    val length: Int,
    val colorCount: Int,
    val maxGuesses: Int,
    val allowDuplicates: Boolean,
    val secret: List<Int>,
    val seed: Long,
    val difficultyId: String,
    val isTutorial: Boolean = false,
) {
    init {
        require(length in 3..6) { "length must be in 3..6" }
        require(colorCount in 4..8) { "colorCount must be in 4..8" }
        require(maxGuesses >= 1) { "maxGuesses must be >= 1" }
        require(secret.size == length) { "secret size must match length" }
        require(secret.all { it in 0 until colorCount }) { "secret symbol out of range" }
        if (!allowDuplicates) {
            require(secret.toSet().size == secret.size) { "duplicate in secret when allowDuplicates=false" }
        }
    }
}

public data class CodeBreakerGuessRecord(
    val guess: List<Int>,
    val feedback: CodeFeedback,
)

public data class CodeBreakerState(
    val puzzle: CodeBreakerPuzzle,
    val rules: SessionRules,
    val history: List<CodeBreakerGuessRecord> = emptyList(),
    val outcome: Outcome = Outcome.ACTIVE,
    val attempts: Int = 0,
    val correctAttempts: Int = 0,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val activeMs: Long = 0L,
) {
    val remainingGuesses: Int get() = (puzzle.maxGuesses - history.size).coerceAtLeast(0)
    val lastFeedback: CodeFeedback? get() = history.lastOrNull()?.feedback
}

public sealed interface CodeBreakerAction {
    public data class SubmitGuess(val guess: List<Int>) : CodeBreakerAction
    public data object UndoLastGuess : CodeBreakerAction
    public data object Pause : CodeBreakerAction
    public data object Resume : CodeBreakerAction
    public data object Abandon : CodeBreakerAction
}

public data class CodeBreakerTutorialStep(
    val stepIndex: Int,
    val titleKey: String,
    val bodyKey: String,
    val exampleSecret: List<Int>,
    val exampleGuess: List<Int>,
    val expectedFeedback: CodeFeedback,
)

public object CodeBreakerTutorial {
    public fun steps(): List<CodeBreakerTutorialStep> = listOf(
        CodeBreakerTutorialStep(
            stepIndex = 0,
            titleKey = "cb_tut_exact_title",
            bodyKey = "cb_tut_exact_body",
            exampleSecret = listOf(0, 1, 2, 3),
            exampleGuess = listOf(0, 1, 4, 5),
            expectedFeedback = CodeBreakerOracle.evaluate(listOf(0, 1, 2, 3), listOf(0, 1, 4, 5)),
        ),
        CodeBreakerTutorialStep(
            stepIndex = 1,
            titleKey = "cb_tut_dup_title",
            bodyKey = "cb_tut_dup_body",
            exampleSecret = listOf(0, 0, 1, 2),
            exampleGuess = listOf(0, 2, 0, 0),
            expectedFeedback = CodeBreakerOracle.evaluate(listOf(0, 0, 1, 2), listOf(0, 2, 0, 0)),
        ),
    )
}

public class CodeBreakerEngine : GameEngine<CodeBreakerPuzzle, CodeBreakerState, CodeBreakerAction> {
    override val gameId: GameId = GAME_ID
    override val codecVersion: Int = CODEC_VERSION

    override suspend fun generate(request: PuzzleRequest): GenerationResult<CodeBreakerPuzzle> {
        val (length, colors, maxGuesses, allowDup) = when (request.difficultyId.uppercase()) {
            "EASY" -> Config(length = 4, colors = 4, maxGuesses = 10, allowDup = false)
            "MEDIUM" -> Config(length = 4, colors = 6, maxGuesses = 10, allowDup = true)
            "HARD" -> Config(length = 5, colors = 7, maxGuesses = 10, allowDup = true)
            "EXPERT" -> Config(length = 6, colors = 8, maxGuesses = 12, allowDup = true)
            else -> return GenerationResult.Unavailable("Unsupported Code Breaker difficulty: ${request.difficultyId}")
        }
        val effectiveLen = if (request.size in 3..6) request.size else length
        if (!allowDup && effectiveLen > colors) {
            return GenerationResult.Unavailable("Cannot generate unique code of length $effectiveLen with $colors colors")
        }
        val rng = SeededRandom(request.seed)
        val secret = if (allowDup) {
            List(effectiveLen) { rng.nextInt(colors) }
        } else {
            val pool = (0 until colors).toMutableList()
            for (i in pool.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                val tmp = pool[i]
                pool[i] = pool[j]
                pool[j] = tmp
            }
            pool.take(effectiveLen)
        }
        return GenerationResult.Success(
            CodeBreakerPuzzle(
                length = effectiveLen,
                colorCount = colors,
                maxGuesses = maxGuesses,
                allowDuplicates = allowDup,
                secret = secret,
                seed = request.seed,
                difficultyId = request.difficultyId.uppercase(),
            ),
        )
    }

    override fun initial(puzzle: CodeBreakerPuzzle, rules: SessionRules): CodeBreakerState =
        CodeBreakerState(puzzle = puzzle, rules = rules)

    override fun reduce(state: CodeBreakerState, action: CodeBreakerAction): ActionResult<CodeBreakerState> =
        when (action) {
            is CodeBreakerAction.Pause -> {
                if (state.outcome == Outcome.ACTIVE) ActionResult.Accepted(state.copy(outcome = Outcome.PAUSED))
                else ActionResult.NoOp
            }
            is CodeBreakerAction.Resume -> {
                if (state.outcome == Outcome.PAUSED) ActionResult.Accepted(state.copy(outcome = Outcome.ACTIVE))
                else ActionResult.NoOp
            }
            is CodeBreakerAction.Abandon -> {
                if (state.outcome == Outcome.ACTIVE || state.outcome == Outcome.PAUSED) {
                    ActionResult.Accepted(state.copy(outcome = Outcome.ABANDONED))
                } else {
                    ActionResult.NoOp
                }
            }
            is CodeBreakerAction.UndoLastGuess -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (state.history.isEmpty()) return ActionResult.NoOp
                // Counters stay monotonic across undo.
                ActionResult.Accepted(state.copy(history = state.history.dropLast(1)))
            }
            is CodeBreakerAction.SubmitGuess -> {
                if (state.outcome != Outcome.ACTIVE) return ActionResult.Rejected("Game is not active")
                if (action.guess.size != state.puzzle.length) {
                    return ActionResult.Rejected("Guess length must be ${state.puzzle.length}")
                }
                if (action.guess.any { it !in 0 until state.puzzle.colorCount }) {
                    return ActionResult.Rejected("Guess symbol out of range")
                }
                if (!state.puzzle.allowDuplicates && action.guess.toSet().size != action.guess.size) {
                    return ActionResult.Rejected("Duplicates not allowed in this ruleset")
                }
                val feedback = CodeBreakerOracle.evaluate(state.puzzle.secret, action.guess)
                val newHistory = state.history + CodeBreakerGuessRecord(action.guess, feedback)
                val won = feedback.exact == state.puzzle.length
                val lost = !won && newHistory.size >= state.puzzle.maxGuesses
                val nextOutcome = when {
                    won -> Outcome.COMPLETED
                    lost -> Outcome.FAILED
                    else -> Outcome.ACTIVE
                }
                ActionResult.Accepted(
                    state.copy(
                        history = newHistory,
                        outcome = nextOutcome,
                        attempts = state.attempts + 1,
                        correctAttempts = state.correctAttempts + if (won) 1 else 0,
                        mistakes = state.mistakes + if (!won) 1 else 0,
                    ),
                )
            }
        }

    override fun outcome(state: CodeBreakerState): Outcome = state.outcome

    override fun encode(state: CodeBreakerState): String {
        val p = state.puzzle
        val hist = state.history.joinToString(";") { rec ->
            "${rec.guess.joinToString(",")}:${rec.feedback.exact}:${rec.feedback.misplaced}"
        }
        return listOf(
            p.length,
            p.colorCount,
            p.maxGuesses,
            if (p.allowDuplicates) 1 else 0,
            p.secret.joinToString(","),
            p.seed,
            p.difficultyId,
            if (p.isTutorial) 1 else 0,
            state.outcome.name,
            state.attempts,
            state.correctAttempts,
            state.mistakes,
            state.hintsUsed,
            state.activeMs,
            state.rules.modeId,
            hist,
        ).joinToString("~")
    }

    override fun decode(payload: String, version: Int): DecodeResult<CodeBreakerState> {
        if (version != CODEC_VERSION) return DecodeResult.UnsupportedVersion(version)
        val parts = payload.split('~')
        if (parts.size != 16) return DecodeResult.Invalid("Expected 16 fields, got ${parts.size}")
        return runCatching {
            val length = parts[0].toInt()
            val colorCount = parts[1].toInt()
            val maxGuesses = parts[2].toInt()
            val allowDup = parts[3] == "1"
            val secret = parts[4].split(',').map { it.toInt() }
            val seed = parts[5].toLong()
            val diff = parts[6]
            val isTut = parts[7] == "1"
            val outcome = Outcome.valueOf(parts[8])
            val attempts = parts[9].toInt()
            val correctAttempts = parts[10].toInt()
            val mistakes = parts[11].toInt()
            val hintsUsed = parts[12].toInt()
            val activeMs = parts[13].toLong()
            val modeId = parts[14]
            val history = if (parts[15].isEmpty()) {
                emptyList()
            } else {
                parts[15].split(';').map { entry ->
                    val seg = entry.split(':')
                    require(seg.size == 3)
                    val g = seg[0].split(',').map { it.toInt() }
                    val fb = CodeFeedback(seg[1].toInt(), seg[2].toInt())
                    CodeBreakerGuessRecord(g, fb)
                }
            }
            val puzzle = CodeBreakerPuzzle(length, colorCount, maxGuesses, allowDup, secret, seed, diff, isTut)
            CodeBreakerState(
                puzzle = puzzle,
                rules = SessionRules(
                    modeId = modeId,
                    checkPolicy = CheckPolicy.SOLUTION,
                    mistakeLimit = null,
                    autoCleanNotes = false,
                    hintsAllowed = false,
                ),
                history = history,
                outcome = outcome,
                attempts = attempts,
                correctAttempts = correctAttempts,
                mistakes = mistakes,
                hintsUsed = hintsUsed,
                activeMs = activeMs,
            )
        }.fold(
            onSuccess = { DecodeResult.Valid(it) },
            onFailure = { DecodeResult.Invalid(it.message ?: "Invalid CodeBreaker payload") },
        )
    }

    private data class Config(val length: Int, val colors: Int, val maxGuesses: Int, val allowDup: Boolean)

    public companion object {
        public val GAME_ID: GameId = GameId("code_breaker")
        public const val CODEC_VERSION: Int = 1

        public fun registered(): RegisteredGame<CodeBreakerPuzzle, CodeBreakerState, CodeBreakerAction> =
            RegisteredGame(
                definition = GameDefinition(
                    gameId = GAME_ID,
                    catalogId = "G01",
                    category = GameCategory.DEDUCTION,
                    supportedSizes = listOf(3, 4, 5, 6),
                    supportedDifficulties = listOf("EASY", "MEDIUM", "HARD", "EXPERT"),
                    codecVersion = CODEC_VERSION,
                    hasTutorial = true,
                ),
                engine = CodeBreakerEngine(),
                resultExtractor = { s ->
                    CommonGameResult(
                        gameId = GAME_ID,
                        rulesetId = s.rules.modeId,
                        codecVersion = CODEC_VERSION,
                        difficultyId = s.puzzle.difficultyId,
                        activeMs = s.activeMs,
                        attempts = s.attempts,
                        correct = s.correctAttempts,
                        mistakes = s.mistakes,
                        hints = s.hintsUsed,
                        assisted = s.hintsUsed > 0,
                        outcome = s.outcome,
                    )
                },
            )
    }
}
