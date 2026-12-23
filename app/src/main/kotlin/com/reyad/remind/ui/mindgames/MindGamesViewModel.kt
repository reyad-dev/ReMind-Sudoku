package com.reyad.remind.ui.mindgames

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reyad.remind.core.data.SessionTimer
import com.reyad.remind.core.data.db.MindGameResultDao
import com.reyad.remind.core.data.db.MindGameResultEntity
import com.reyad.remind.core.gameapi.Clock
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.adaptive.PracticeRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Stores finished mind-game rounds and exposes them as the only source for the training plan. */
@HiltViewModel
class MindGamesViewModel @Inject constructor(
    private val results: MindGameResultDao,
    private val clock: Clock,
) : ViewModel() {
    private val seeds = SeededRandom(clock.utcNowMillis())

    /** Null until the stored results are read, so an empty history is never mistaken for a new player. */
    val history: StateFlow<List<PracticeRecord>?> = results.observeAll()
        .map { rows ->
            rows.map { row ->
                PracticeRecord(
                    gameId = GameId(row.gameId),
                    epochDay = localDay(row.finishedAt).toEpochDay(),
                    completed = row.completed,
                    attempts = row.attempts,
                    correct = row.correct,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun today(): LocalDate = localDay(clock.utcNowMillis())

    private fun localDay(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun hostFor(gameId: GameId): RoundHost = object : RoundHost {
        private var active = false
        private var timer: SessionTimer? = null

        override fun newSeed(): Long = seeds.nextInt(SEED_RANGE).toLong()

        override fun begin() {
            timer = SessionTimer(clock).also { if (active) it.onResume() }
        }

        override fun setActive(active: Boolean) {
            this.active = active
            timer?.run { if (active) onResume() else onPause() }
        }

        override fun finish(outcome: RoundOutcome) {
            // Clearing the timer closes the round: checking the same answer again is not a second result.
            val activeMs = timer?.onPause() ?: return
            timer = null
            viewModelScope.launch {
                results.insertIgnore(
                    MindGameResultEntity(
                        id = UUID.randomUUID().toString(),
                        gameId = gameId.value,
                        difficultyId = outcome.difficultyId,
                        completed = outcome.completed,
                        attempts = outcome.attempts,
                        correct = outcome.correct,
                        mistakes = outcome.mistakes,
                        activeMs = activeMs,
                        finishedAt = clock.utcNowMillis(),
                    ),
                )
            }
        }
    }

    private companion object {
        const val SEED_RANGE = 1_000_000
    }
}
