package com.reyad.remind.engine.mindgames

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.PuzzleRequest
import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesEngine
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridEngine
import com.reyad.remind.engine.mindgames.nonogram.NonogramEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app starts rounds from arbitrary seeds, so the sizes it asks for must generate for all of them. */
class SeedCoverageTest {
    @Test
    fun `sizes used by the app generate for arbitrary seeds`() = runBlocking {
        val rng = SeededRandom(20_261_223L)
        repeat(100) {
            val seed = rng.nextInt(1_000_000).toLong()
            fun request(size: Int) = PuzzleRequest("classic", size, "EASY", seed, generatorVersion = 1)
            assertTrue("cages $seed", ArithmeticCagesEngine().generate(request(3)) is GenerationResult.Success)
            assertTrue("nonogram $seed", NonogramEngine().generate(request(5)) is GenerationResult.Success)
            assertTrue("logic grid $seed", LogicGridEngine().generate(request(3)) is GenerationResult.Success)
        }
    }
}
