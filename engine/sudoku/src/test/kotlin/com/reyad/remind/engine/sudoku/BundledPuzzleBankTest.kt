package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledPuzzleBankTest {
    private val spec = BoardSpec.CLASSIC_9
    private val classifier = DifficultyClassifier()

    @Test
    fun `every bundled puzzle has one solution and its stated tier`() {
        assertEquals(setOf(Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT), BundledPuzzleBank.ENTRIES.keys)
        BundledPuzzleBank.ENTRIES.forEach { (tier, puzzles) ->
            assertTrue("$tier has ${puzzles.size}", puzzles.size >= 60)
            assertEquals(puzzles.size, puzzles.toSet().size)
            puzzles.forEach { clues ->
                val grid = (Grid.of(spec, clues.map { it.digitToInt() }) as GridResult.Valid).grid
                val solved = ExactSolver().countSolutions(grid)
                assertTrue(clues, solved is SolveResult.Unique)
                val rating = classifier.classify(CandidateBoard.of(grid)) as DifficultyClassification.Ranked
                assertEquals(clues, tier, rating.difficulty)
                assertEquals((solved as SolveResult.Unique).solution, rating.trace.end.grid)
            }
        }
    }

    @Test
    fun `drawn puzzles are new, unique and exactly in the tier`() {
        val bank = BundledPuzzleBank()
        BundledPuzzleBank.ENTRIES.keys.forEach { tier ->
            val drawn = (1L..100L).map { seed -> checkNotNull(bank.draw(spec, tier, seed)) { "$tier seed $seed" } }
            assertEquals(100, drawn.map { it.fingerprint }.toSet().size)
            drawn.forEach {
                assertEquals(tier, it.classification.difficulty)
                assertEquals(it.puzzle.solution, it.classification.trace.end.grid)
                assertTrue(ExactSolver().countSolutions(it.puzzle.givens) is SolveResult.Unique)
            }
        }
        assertEquals(bank.draw(spec, Difficulty.HARD, 7L), bank.draw(spec, Difficulty.HARD, 7L))
    }

    @Test
    fun `tiers that are not bundled are not substituted`() {
        assertNull(BundledPuzzleBank().draw(spec, Difficulty.EASY, 1L))
        assertNull(BundledPuzzleBank().draw(spec, Difficulty.GRANDMASTER, 1L))
    }
}
