package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultyAndBankTest {
    private val spec = BoardSpec.CLASSIC_9
    private val generator = PuzzleGenerator(nanoTime = { 0L })
    private val classifier = DifficultyClassifier()

    @Test
    fun `clue fingerprint is stable and sensitive to changes`() {
        val puzzle = runBlocking {
            (generator.generate(spec, 20261222L, 30) as GenerationResult.Success).puzzle
        }
        val fp1 = ClueFingerprint.of(puzzle)
        val fp2 = ClueFingerprint.of(spec, puzzle.givens)
        assertEquals(fp1, fp2)
        assertEquals(64, fp1.length)

        val mutated = puzzle.givens.with(puzzle.givens.values.indexOfFirst { it != 0 }, 0)
        assertNotEquals(fp1, ClueFingerprint.of(spec, mutated))
    }

    @Test
    fun `cache is bounded, deduplicates, and never substitutes another tier`() {
        val cache = PuzzleCache(maxPerTier = 2)
        val items = (1L..3L).map { seed ->
            val p = runBlocking {
                (generator.generate(spec, seed, 62) as GenerationResult.Success).puzzle
            }
            val c = classifier.classify(p) as DifficultyClassification.Ranked
            ClassifiedPuzzle(p, c, ClueFingerprint.of(p))
        }
        val tier = items[0].classification.difficulty
        val sameTier = items.filter { it.classification.difficulty == tier }
        assertTrue(cache.put(sameTier[0]))
        // Duplicate fingerprint is rejected.
        assertEquals(false, cache.put(sameTier[0]))
        if (sameTier.size >= 2) assertTrue(cache.put(sameTier[1]))
        if (sameTier.size >= 3) {
            assertTrue(cache.put(sameTier[2]))
            assertEquals(2, cache.size(spec, tier))
        }
        // Requesting a different tier returns null, never downgrades.
        val otherTier = Difficulty.entries.first { it != tier }
        assertNull(cache.take(spec, otherTier))
        assertNotNull(cache.take(spec, tier))
    }

    @Test
    fun `bounded retries return unavailable instead of downgrading`() = runBlocking {
        val tiered = TieredPuzzleGenerator(generator = generator, classifier = classifier)
        // Grandmaster has no techniques implemented yet, so retries must return Unavailable.
        val result = tiered.generate(spec, Difficulty.GRANDMASTER, baseSeed = 1L, maxAttempts = 5)
        assertTrue(result is GenerationResult.Unavailable)
    }

    @Test
    fun `fallback bank serves only exact matching tier, spec, and version`() {
        val puzzle = runBlocking {
            (generator.generate(spec, 42L, 62) as GenerationResult.Success).puzzle
        }
        val ranked = classifier.classify(puzzle) as DifficultyClassification.Ranked
        val entry = ClassifiedPuzzle(puzzle, ranked, ClueFingerprint.of(puzzle))
        val bank = InMemoryFallbackBank(listOf(entry))

        assertEquals(entry, bank.take(spec, ranked.difficulty, PuzzleGenerator.VERSION))
        assertNull(bank.take(spec, ranked.difficulty, PuzzleGenerator.VERSION + 1))
        assertNull(bank.take(spec, ranked.difficulty, PuzzleGenerator.VERSION, setOf(entry.fingerprint)))
        val other = Difficulty.entries.first { it != ranked.difficulty }
        assertNull(bank.take(spec, other, PuzzleGenerator.VERSION))
    }

    @Test
    fun `smoke classifies fast, easy, medium, hard, and expert exact-band unique puzzles`() = runBlocking {
        val cache = PuzzleCache(maxPerTier = 5)
        val tiered = TieredPuzzleGenerator(generator = generator, classifier = classifier, cache = cache)
        val seen = mutableSetOf<String>()

        Difficulty.ENABLED_CLASSIC_9.forEach { target ->
            val found = mutableListOf<ClassifiedPuzzle>()
            var baseSeed = 1000L + target.ordinal * 10_000L
            val maxAttempts = when (target) {
                Difficulty.HARD -> 1200
                Difficulty.EXPERT -> 1200
                else -> 80
            }
            repeat(10) {
                val res = tiered.generate(
                    spec = spec,
                    target = target,
                    baseSeed = baseSeed++,
                    maxAttempts = maxAttempts,
                    excludedFingerprints = seen,
                )
                assertTrue("Expected $target puzzle #$it, got $res", res is GenerationResult.Success)
                val item = (res as GenerationResult.Success).puzzle
                assertEquals(target, item.classification.difficulty)
                assertTrue(item.classification.trace.outcome == TraceOutcome.SOLVED)
                assertEquals(
                    GridResult.Valid(item.puzzle.solution),
                    Grid.of(spec, item.classification.trace.end.grid.values),
                )
                assertTrue("Duplicate fingerprint for $target", seen.add(item.fingerprint))
                found += item
            }
            assertEquals(10, found.size)
        }
    }

    @Test
    fun `stalled board is unranked`() {
        // An empty 9x9 board stalls immediately with no singles/patterns.
        val classification = classifier.classify(CandidateBoard.of(Grid.empty(spec)))
        assertTrue(classification is DifficultyClassification.Unranked)
        assertEquals(TraceOutcome.STALLED, (classification as DifficultyClassification.Unranked).outcome)
    }
}
