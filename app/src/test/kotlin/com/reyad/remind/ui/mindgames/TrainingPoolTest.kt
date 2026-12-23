package com.reyad.remind.ui.mindgames

import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.engine.mindgames.adaptive.PracticeSummary
import com.reyad.remind.engine.mindgames.adaptive.TrainingPlan
import com.reyad.remind.engine.mindgames.adaptive.WorkoutBlockKind
import com.reyad.remind.engine.mindgames.adaptive.WorkoutDuration
import com.reyad.remind.engine.mindgames.adaptive.WorkoutPlanner
import com.reyad.remind.core.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingPoolTest {
    private val today = 20_000L

    private fun plan(practice: Map<GameId, PracticeSummary>): TrainingPlan =
        WorkoutPlanner.plan("2026-12-23", 1, WorkoutDuration.STANDARD_30, trainingPool(practice, today))

    @Test
    fun `stored ids are unique and a new player gets five different suitable games`() {
        assertEquals(MiniGameId.entries.size, MiniGameId.entries.map { it.gameId }.toSet().size)
        val categories = MiniGameId.entries.associate { it.gameId to it.trainingCategory }
        val blocks = plan(emptyMap()).blocks
        assertEquals(5, blocks.mapNotNull { it.gameId }.toSet().size)
        assertTrue(blocks.all { it.note == null })
        assertEquals(GameCategory.MEMORY, categories[blocks.first { it.kind == WorkoutBlockKind.MEMORY }.gameId])
    }

    @Test
    fun `a game due for review is chosen over new ones, and one not yet due is not`() {
        val game = MiniGameId.N_BACK.gameId
        val memory = { due: Long ->
            plan(mapOf(game to PracticeSummary(3, due))).blocks.first { it.kind == WorkoutBlockKind.MEMORY }
        }
        assertEquals(game, memory(today).gameId)
        assertTrue(memory(today).isDueReview)
        assertFalse(memory(today + 1).gameId == game)
    }

    @Test
    fun `target number needs each given number exactly once`() {
        val given = listOf(2, 3, 5)
        assertTrue(usesExactly("(2+3)*5", given))
        assertFalse(usesExactly("25", given))
        assertFalse(usesExactly("5*5", given))
        assertFalse(usesExactly("23+2", given))
        assertTrue(usesExactly("4*4+1", listOf(4, 4, 1)))
    }
}
