package com.reyad.remind.ui.mindgames

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.reyad.remind.R

/**
 * Result of one finished round. Games made of trials report every scored trial;
 * a puzzle with a single solution reports one decision, and wrong tries go to [mistakes].
 */
data class RoundOutcome(
    val completed: Boolean,
    val attempts: Int,
    val correct: Int,
    val mistakes: Int = attempts - correct,
    val difficultyId: String = "EASY",
) {
    init {
        require(correct in 0..attempts) { "correct must be in 0..attempts" }
        require(mistakes >= 0) { "mistakes must be non-negative" }
    }

    companion object {
        fun solved(mistakes: Int = 0) = RoundOutcome(completed = true, attempts = 1, correct = 1, mistakes = mistakes)
    }
}

/** Connects a mini-game to storage; provided by the games hub for the open game. */
interface RoundHost {
    fun newSeed(): Long
    fun begin()
    fun setActive(active: Boolean)
    fun finish(outcome: RoundOutcome)
}

val LocalRoundHost = staticCompositionLocalOf<RoundHost> { error("No RoundHost provided") }

/** First seed of a game, different each time it is opened. */
@Composable
fun rememberRoundSeed(): MutableLongState {
    val host = LocalRoundHost.current
    return remember { mutableLongStateOf(host.newSeed()) }
}

/**
 * Times the round identified by [round] and stores [outcome] once, when it first becomes non-null.
 * Time does not run while the app is in the background or the game is [paused].
 */
@Composable
fun ReportRound(round: Any, outcome: RoundOutcome?, paused: Boolean = false) {
    val host = LocalRoundHost.current
    LifecycleResumeEffect(host, round, paused) {
        host.setActive(!paused)
        onPauseOrDispose { host.setActive(false) }
    }
    LaunchedEffect(host, round) { host.begin() }
    LaunchedEffect(host, round, outcome != null) { outcome?.let(host::finish) }
}

/** Groups single questions into rounds of [ROUND_SIZE], so one quick answer is not stored as a whole round. */
class QuizTally {
    private var answered by mutableIntStateOf(0)
    private var correct by mutableIntStateOf(0)
    var round by mutableIntStateOf(0)
        private set

    val isRoundOver: Boolean get() = answered == ROUND_SIZE
    val outcome: RoundOutcome? get() = if (isRoundOver) RoundOutcome(true, answered, correct) else null

    fun answer(isCorrect: Boolean) {
        check(!isRoundOver) { "Round is over" }
        answered++
        if (isCorrect) correct++
    }

    fun nextQuestion() {
        if (isRoundOver) {
            answered = 0
            correct = 0
            round++
        }
    }

    @Composable
    fun Score() {
        ReportRound(round, outcome)
        Text(
            stringResource(R.string.games_quiz_format, answered, ROUND_SIZE, correct),
            style = MaterialTheme.typography.titleMedium,
        )
    }

    companion object {
        const val ROUND_SIZE = 5
    }
}

@Composable
fun rememberQuizTally(): QuizTally = remember { QuizTally() }

/** Numbers, expressions and digit fields read left to right in Arabic too; without this "20 / 10" shows as "10 / 20". */
@Composable
internal fun LeftToRight(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)

/** Spoken description of a grid cell. */
@Composable
internal fun cellDescription(row: Int, column: Int, content: String): String =
    stringResource(R.string.cell_cd, row + 1, column + 1, content)

@Composable
internal fun cellDescription(row: Int, column: Int, value: Int?): String =
    cellDescription(row, column, value?.toString() ?: stringResource(R.string.cell_empty))

/** Expressions are kept in ASCII for the parser and shown with the usual signs. */
internal fun mathSign(operator: String): String = when (operator) {
    "*" -> "×"
    "/" -> "÷"
    "-" -> "−"
    else -> operator
}
