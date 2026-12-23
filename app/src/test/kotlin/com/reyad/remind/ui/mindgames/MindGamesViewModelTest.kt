package com.reyad.remind.ui.mindgames

import com.reyad.remind.core.data.db.MindGameResultDao
import com.reyad.remind.core.data.db.MindGameResultEntity
import com.reyad.remind.core.gameapi.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MindGamesViewModelTest {
    private class FakeDao : MindGameResultDao {
        val rows = MutableStateFlow(emptyList<MindGameResultEntity>())
        override suspend fun insertIgnore(result: MindGameResultEntity): Long {
            rows.value += result
            return rows.value.size.toLong()
        }
        override suspend fun getForGame(gameId: String) = rows.value.filter { it.gameId == gameId }
        override suspend fun getAll() = rows.value
        override fun observeAll() = rows
        override suspend fun countCompleted() = rows.value.count { it.completed }
    }

    private class FakeClock : Clock {
        var elapsed = 0L
        var utc = LocalDate.of(2026, 12, 23).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        override fun elapsedMillis() = elapsed
        override fun utcNowMillis() = utc
    }

    private val dao = FakeDao()
    private val clock = FakeClock()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a round is stored once, under the engine id, without background time`() {
        val viewModel = MindGamesViewModel(dao, clock)
        val host = viewModel.hostFor(MiniGameId.STROOP.gameId)
        host.setActive(true)
        host.begin()
        clock.elapsed += 4_000
        host.setActive(false)
        clock.elapsed += 60_000
        host.setActive(true)
        clock.elapsed += 1_000

        host.finish(RoundOutcome(completed = true, attempts = 8, correct = 6))
        host.finish(RoundOutcome(completed = true, attempts = 8, correct = 8))

        val row = dao.rows.value.single()
        assertEquals("color_word_interference", row.gameId)
        assertEquals(5_000L, row.activeMs)
        assertEquals(listOf(8, 6, 2), listOf(row.attempts, row.correct, row.mistakes))
        assertEquals(setOf(MiniGameId.STROOP), viewModel.history.value.orEmpty().gamesFinishedOn(viewModel.today().toEpochDay()))
    }

    @Test
    fun `each new round is stored and an unfinished one is not`() {
        val host = MindGamesViewModel(dao, clock).hostFor(MiniGameId.HANOI.gameId)
        repeat(2) {
            host.begin()
            host.finish(RoundOutcome.solved())
        }
        host.begin()
        assertEquals(2, dao.rows.value.size)
    }

    @Test
    fun `a lost game is kept in history but does not count as finished today`() {
        val viewModel = MindGamesViewModel(dao, clock)
        val host = viewModel.hostFor(MiniGameId.CODE_BREAKER.gameId)
        host.begin()
        host.finish(RoundOutcome(completed = false, attempts = 1, correct = 0, mistakes = 10))
        assertEquals(1, viewModel.history.value?.size)
        assertEquals(emptySet<MiniGameId>(), viewModel.history.value.orEmpty().gamesFinishedOn(viewModel.today().toEpochDay()))
    }
}
