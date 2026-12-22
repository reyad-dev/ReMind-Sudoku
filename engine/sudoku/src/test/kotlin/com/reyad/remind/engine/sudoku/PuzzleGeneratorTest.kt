package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

class PuzzleGeneratorTest {
    /** Frozen clock: these results never depend on machine speed. */
    private val generator = PuzzleGenerator(nanoTime = { 0L })
    private val spec = BoardSpec.CLASSIC_9
    private val reference = ReferenceSolver(3, 3)

    private fun generate(seed: Long, minClues: Int = 0, symmetric: Boolean = false, board: BoardSpec = spec) =
        runBlocking {
            (generator.generate(board, seed, minClues, symmetric) as GenerationResult.Success).puzzle
        }

    private fun Grid.text() = values.joinToString("")

    @Test
    fun `golden seeds for version 1`() {
        assertEquals(1, PuzzleGenerator.VERSION)
        val plain = generate(20261222)
        val symmetric = generate(20261222, minClues = 30, symmetric = true)
        assertEquals(
            listOf(
                "006840000800109000005000000030000000609301040004000301040020076302080005000600090",
                "296845137873169524415732689138476952629351748754298361941523876362987415587614293",
                "290000100870069000000730080038006000009301700000200360040023000000980015007000093",
            ),
            listOf(plain.givens, plain.solution, symmetric.givens).map { it.text() },
        )
    }

    @Test
    fun `same seed repeats and different seeds differ`() {
        assertEquals(generate(5), generate(5))
        assertNotEquals(generate(5).solution, generate(6).solution)
    }

    @Test
    fun `independent solver confirms uniqueness and the stored solution`() {
        (0L until 40L).forEach { seed ->
            val puzzle = generate(seed, minClues = if (seed % 2 == 0L) 0 else 32, symmetric = seed % 4 < 2)
            assertEquals("seed $seed", listOf(puzzle.solution.values), reference.solve(puzzle.givens.values, 2))
            puzzle.givens.values.forEachIndexed { cell, value ->
                if (value != 0) assertEquals("seed $seed", puzzle.solution[cell], value)
            }
        }
    }

    @Test
    fun `every board between the solution and the puzzle is unique`() {
        val puzzle = generate(11)
        val removed = (0 until 81).filter { puzzle.givens[it] == 0 }.toIntArray()
        SeededRandom(1).shuffle(removed)
        var board = puzzle.solution
        removed.forEach { cell ->
            board = board.with(cell, 0)
            assertEquals(listOf(puzzle.solution.values), reference.solve(board.values, 2))
        }
        assertEquals(puzzle.givens, board)
    }

    @Test
    fun `without a clue floor no remaining clue can be removed`() {
        val puzzle = generate(12)
        (0 until 81).filter { puzzle.givens[it] != 0 }.forEach { cell ->
            assertEquals("cell $cell", 2, reference.solve(puzzle.givens.with(cell, 0).values, 2).size)
        }
    }

    @Test
    fun `respects the clue floor and rotational symmetry`() {
        (0L until 10L).forEach { seed ->
            assertEquals(36, generate(seed, minClues = 36).clueCount)
            val symmetric = generate(seed, minClues = 30, symmetric = true)
            assertTrue(symmetric.clueCount >= 30)
            (0 until 81).forEach { cell ->
                assertEquals(symmetric.givens[cell] == 0, symmetric.givens[80 - cell] == 0)
            }
        }
        assertEquals(generate(1).solution, generate(1, minClues = 81).givens)
    }

    @Test
    fun `supports smaller boards`() {
        listOf(2 to 2, 2 to 3).forEach { (rows, cols) ->
            val puzzle = generate(3, board = BoardSpec.classic(rows, cols))
            assertEquals(
                listOf(puzzle.solution.values),
                ReferenceSolver(rows, cols).solve(puzzle.givens.values, 2),
            )
        }
    }

    @Test
    fun `an exhausted budget is unavailable at every stage, never a partial puzzle`() = runBlocking {
        val full = generate(9)
        var stopped = 0
        var finished = 0
        for (budget in listOf(0L, 1L, 60L, 100L, 300L, 1_000L, 1_000_000L)) {
            var now = 0L
            val ticking = PuzzleGenerator(nanoTime = { now.also { now += 1_000_000 } })
            when (val result = ticking.generate(spec, 9, 0, budgetMillis = budget)) {
                is GenerationResult.Unavailable -> stopped++
                is GenerationResult.Success -> {
                    assertEquals(full, result.puzzle)
                    finished++
                }
            }
        }
        assertTrue("stopped $stopped, finished $finished", stopped >= 3 && finished >= 1)
    }

    @Test
    fun `never works on the calling thread`() = runBlocking {
        val threads = ConcurrentHashMap.newKeySet<Thread>()
        val recording = PuzzleGenerator(nanoTime = { threads += Thread.currentThread(); 0L })
        recording.generate(spec, 1, 30)
        assertTrue(threads.isNotEmpty())
        assertTrue(Thread.currentThread() !in threads)
    }

    @Test
    fun `cancellation stops the search instead of returning a result`() = runBlocking {
        val job = CompletableDeferred<Job>()
        var calls = 0
        var callsAfterCancel = 0
        val cancelling = PuzzleGenerator(nanoTime = {
            calls++
            if (calls > 200) callsAfterCancel++
            if (calls == 200) runBlocking { job.await() }.cancel()
            0L
        })
        val generation = CoroutineScope(Job()).async { cancelling.generate(spec, 1, 0) }
        job.complete(generation)
        val failure = runCatching { generation.await() }.exceptionOrNull()
        generation.join()
        assertTrue("$failure", failure is CancellationException)
        assertTrue("$callsAfterCancel clock reads after cancel", callsAfterCancel <= 2)
    }

    @Test
    fun `rejects invalid arguments`() {
        assertThrows(IllegalArgumentException::class.java) { generate(1, minClues = 82) }
        assertThrows(IllegalArgumentException::class.java) { generate(1, minClues = -1) }
    }

    /** Reports real timings; the only limit asserted is the generation budget itself. */
    @Test
    fun `sampled generation finishes within the default budget`() = runBlocking {
        val real = PuzzleGenerator()
        val samples = (100L until 200L).map { seed ->
            val start = System.nanoTime()
            val result = real.generate(spec, seed, minClues = 0)
            assertTrue("seed $seed: $result", result is GenerationResult.Success)
            val puzzle = (result as GenerationResult.Success).puzzle
            (System.nanoTime() - start) / 1_000_000 to puzzle.clueCount
        }
        val times = samples.map { it.first }.sorted()
        val clues = samples.map { it.second }
        println("Generated 100: p50 ${times[50]} ms, p95 ${times[95]} ms, max ${times[99]} ms, " +
            "clues ${clues.min()}..${clues.max()}")
    }
}
