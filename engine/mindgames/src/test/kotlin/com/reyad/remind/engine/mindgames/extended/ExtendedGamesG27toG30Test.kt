package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedGamesG27toG30Test {

    @Test
    fun g27_tangramExactCoverAndOverlapRejection() {
        val puzzle = TangramEngine.builtInPuzzle()
        val valid = listOf(
            TangramPlacement("L", offsetX = 0, offsetY = 0, rotationSteps = 0),
            TangramPlacement("I", offsetX = 1, offsetY = 0, rotationSteps = 0),
        )
        assertTrue(TangramEngine.isExactCover(puzzle, valid))

        val overlap = listOf(
            TangramPlacement("L", offsetX = 0, offsetY = 0, rotationSteps = 0),
            TangramPlacement("I", offsetX = 0, offsetY = 0, rotationSteps = 0),
        )
        assertFalse(TangramEngine.isExactCover(puzzle, overlap))
        assertTrue(TangramEngine.encode(puzzle).startsWith("1|"))
    }

    @Test
    fun g28_connectPathsDisjointFullCoverage() {
        val puzzle = ConnectPathsEngine.builtInPuzzle()
        val validPaths = mapOf(
            1 to listOf(GridPoint(0, 0), GridPoint(0, 1), GridPoint(0, 2)),
            2 to listOf(
                GridPoint(1, 0), GridPoint(2, 0), GridPoint(2, 1),
                GridPoint(1, 1), GridPoint(1, 2), GridPoint(2, 2),
            ),
        )
        assertTrue(ConnectPathsEngine.isValidSolution(puzzle, validPaths))

        val incomplete = mapOf(
            1 to listOf(GridPoint(0, 0), GridPoint(0, 1), GridPoint(0, 2)),
            2 to listOf(GridPoint(1, 0), GridPoint(1, 1), GridPoint(1, 2), GridPoint(2, 2)),
        )
        assertFalse(ConnectPathsEngine.isValidSolution(puzzle, incomplete))
        assertTrue(ConnectPathsEngine.encode(puzzle).startsWith("1|3x3|"))
    }

    @Test
    fun g29_shapeReasoningUniqueOptionAndBilingualRule() {
        val trial = ShapeReasoningEngine.generate(29L)
        assertEquals(3, trial.sequence.size)
        assertEquals(4, trial.options.size)
        assertEquals(4, trial.options.toSet().size) // all distinct
        assertTrue(trial.correctOptionIndex in 0..3)
        assertTrue(trial.ruleDescriptionEn.isNotBlank() && trial.ruleDescriptionAr.isNotBlank())
        assertTrue(ShapeReasoningEngine.encode(trial).startsWith("1|"))
    }

    @Test
    fun g30_mixedLogicChallengeBalancedTimeAndNoDuplicateXp() {
        val session = MixedLogicChallengeEngine.createBalancedSession(
            sessionId = "mix1",
            gameIds = listOf(GameId("kakuro"), GameId("futoshiki"), GameId("sokoban")),
            totalSeconds = 100,
        )
        assertEquals(100, session.totalAllocatedSeconds)
        assertEquals(3, session.components.size)

        val key0 = session.components[0].componentKey
        val once = session.completeComponent(key0, 0.9)
        assertEquals(1, once.completedCount())
        assertEquals(setOf(key0), once.awardedComponentKeys)

        val twice = once.completeComponent(key0, 1.0)
        assertEquals(once, twice) // idempotent, no duplicate XP
        assertTrue(MixedLogicChallengeEngine.encode(once).startsWith("1|mix1|"))
    }
}
