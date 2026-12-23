package com.reyad.remind.engine.mindgames.extended

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedGamesG17toG26Test {

    @Test
    fun g17_colorWordInterferenceScoresSeparatelyAndCodecRoundtrips() {
        val trials = ColorWordInterferenceEngine.generateTrials(
            count = 10,
            seed = 17L,
            incongruentRatio = 0.6,
            accessibleShapeMode = true,
        )
        assertEquals(10, trials.size)
        assertEquals(6, trials.count { !it.isCongruent })
        assertTrue(trials.all { it.wordEn.isNotBlank() && it.wordAr.isNotBlank() })

        val decoded = ColorWordInterferenceEngine.decode(ColorWordInterferenceEngine.encode(trials))
        assertEquals(trials, decoded)

        val answers = trials.map { it.inkColor }
        val result = ColorWordInterferenceEngine.score(trials, answers)
        assertEquals(4, result.congruentCorrect)
        assertEquals(6, result.incongruentCorrect)
        assertEquals(10, result.totalCorrect)
    }

    @Test
    fun g18_visualSearchCountsVerifiedAndEvaluates() {
        val puzzle = VisualSearchEngine.generate(rows = 4, cols = 4, targetCount = 3, similarityLevel = 2, seed = 18L)
        assertEquals(3, puzzle.targetCount)
        val decoded = VisualSearchEngine.decode(VisualSearchEngine.encode(puzzle))
        assertEquals(puzzle, decoded)

        val perfect = VisualSearchEngine.evaluate(puzzle, puzzle.targetIndices)
        assertTrue(perfect.exactMatch)
        assertEquals(3, perfect.hits)
        assertEquals(0, perfect.falseAlarms)

        val partial = VisualSearchEngine.evaluate(puzzle, setOf(puzzle.targetIndices.first()))
        assertFalse(partial.exactMatch)
        assertEquals(1, partial.hits)
        assertEquals(2, partial.misses)
    }

    @Test
    fun g19_numberHuntOrderedOracleAndPause() {
        val puzzle = NumberHuntEngine.generate(size = 4, seed = 19L)
        assertEquals(16, puzzle.grid.toSet().size)
        var state = NumberHuntState(puzzle)
        val idx1 = puzzle.grid.indexOf(1)
        val idx2 = puzzle.grid.indexOf(2)

        // Wrong tap increments mistakes
        state = state.tapCell(idx2)
        assertEquals(1, state.mistakes)
        assertEquals(1, state.nextExpected)

        // Pause blocks input
        state = state.copy(isPaused = true).tapCell(idx1)
        assertEquals(1, state.nextExpected)

        // Resume and complete in order
        state = state.copy(isPaused = false)
        for (n in 1..16) state = state.tapCell(puzzle.grid.indexOf(n))
        assertTrue(state.completed)

        val decoded = NumberHuntEngine.decode(NumberHuntEngine.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun g20_findDifferenceKnownMutationsAndTextMode() {
        val puzzle = FindDifferenceEngine.generate(rows = 4, cols = 4, differenceCount = 4, seed = 20L)
        assertEquals(4, puzzle.mutatedIndices.size)
        assertEquals(4, puzzle.textDiffDescriptionsEn().size)
        assertEquals(4, puzzle.textDiffDescriptionsAr().size)
        for (i in puzzle.original.indices) {
            if (i in puzzle.mutatedIndices) assertTrue(puzzle.original[i] != puzzle.mutated[i])
            else assertEquals(puzzle.original[i], puzzle.mutated[i])
        }
        val decoded = FindDifferenceEngine.decode(FindDifferenceEngine.encode(puzzle))
        assertEquals(puzzle, decoded)
    }

    @Test
    fun g21_selectiveAttentionCountsHitsMissesFalseAlarms() {
        val stream = SelectiveAttentionEngine.generateStream(count = 10, targetRate = 0.4, similarity = 3, seed = 21L)
        assertEquals(4, stream.count { it.isTarget })
        val decoded = SelectiveAttentionEngine.decode(SelectiveAttentionEngine.encode(stream))
        assertEquals(stream, decoded)

        val perfect = SelectiveAttentionEngine.score(stream, stream.map { it.isTarget })
        assertEquals(4, perfect.hits)
        assertEquals(0, perfect.misses)
        assertEquals(0, perfect.falseAlarms)
        assertEquals(6, perfect.correctRejections)
    }

    @Test
    fun g22_chessTacticsMateInOneAndCodec() {
        val pos = ChessTacticsEngine.builtInMateInOne()
        val mates = ChessTacticsEngine.findMateInOne(pos)
        assertTrue(mates.contains(ChessMove(ChessSquare(0, 0), ChessSquare(0, 7)))) // Ra8#
        val decoded = ChessTacticsEngine.decode(ChessTacticsEngine.encode(pos))
        assertEquals(pos, decoded)
    }

    @Test
    fun g23_slidingCarsBfsMinMovesAndCodec() {
        val board = SlidingCarsEngine.builtInPuzzle()
        val min = SlidingCarsEngine.minMoves(board)
        assertNotNull(min)
        assertEquals(3, min) // Move B to clear col 3, move A down to clear row 2, then slide X out.
        val decoded = SlidingCarsEngine.decode(SlidingCarsEngine.encode(board))
        assertEquals(board, decoded)
    }

    @Test
    fun g24_sokobanSolverAndDeadlockDetection() {
        val map = SokobanEngine.builtInMap()
        assertEquals(1, SokobanEngine.solveMinMoves(map))
        assertTrue(SokobanEngine.isCornerDeadlock(map, 1 to 1))
        assertFalse(SokobanEngine.isCornerDeadlock(map, 2 to 3)) // goal cell
        assertTrue(SokobanEngine.encode(map, SokobanEngine.initialState(map)).startsWith("1|5x5|"))
    }

    @Test
    fun g25_routePlanningDijkstraAndOptimalTies() {
        val graph = RouteGraph(
            nodeCount = 4,
            edges = listOf(
                RouteEdge(0, 1, 2),
                RouteEdge(1, 3, 2),
                RouteEdge(0, 2, 1),
                RouteEdge(2, 3, 3),
            ),
            start = 0,
            goal = 3,
        )
        assertEquals(4, RoutePlanningEngine.shortestCost(graph))
        assertTrue(RoutePlanningEngine.isOptimalRoute(graph, listOf(0, 1, 3)))
        assertTrue(RoutePlanningEngine.isOptimalRoute(graph, listOf(0, 2, 3))) // tie accepted
        assertFalse(RoutePlanningEngine.isOptimalRoute(graph, listOf(0, 3)))

        val blocked = graph.copy(blockedNodes = setOf(1, 2))
        assertNull(RoutePlanningEngine.shortestCost(blocked))
    }

    @Test
    fun g26_mentalRotationRejectsMirrorAndAcceptsRotations() {
        val shape = MentalRotationEngine.generateAsymmetricShape(26L)
        assertTrue(MentalRotationEngine.isAsymmetric(shape))
        val rot90 = MentalRotationEngine.rotate90(shape)
        val rot180 = MentalRotationEngine.rotate90(rot90)
        val mirror = MentalRotationEngine.mirrorX(shape)
        assertTrue(MentalRotationEngine.isRotationEquivalent(shape, rot90))
        assertTrue(MentalRotationEngine.isRotationEquivalent(shape, rot180))
        assertFalse(MentalRotationEngine.isRotationEquivalent(shape, mirror))
    }
}
