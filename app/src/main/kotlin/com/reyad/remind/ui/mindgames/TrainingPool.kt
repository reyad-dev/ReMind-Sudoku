package com.reyad.remind.ui.mindgames

import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.adaptive.PlannerInputGame
import com.reyad.remind.engine.mindgames.adaptive.PracticeSummary

/** Planner category of each game; the mixed challenge is made of other games, so it is never planned itself. */
internal val MiniGameId.trainingCategory: GameCategory?
    get() = when (this) {
        MiniGameId.ARITHMETIC_CAGES, MiniGameId.NONOGRAM, MiniGameId.LOGIC_GRID, MiniGameId.KAKURO,
        MiniGameId.BINARY_PUZZLE, MiniGameId.FUTOSHIKI, MiniGameId.SHAPE_REASONING,
        -> GameCategory.LOGIC
        MiniGameId.CODE_BREAKER, MiniGameId.NUMBER_SEQUENCES -> GameCategory.DEDUCTION
        MiniGameId.MENTAL_MATH, MiniGameId.TARGET_NUMBER -> GameCategory.CALCULATION
        MiniGameId.MEMORY_MATRIX, MiniGameId.NUMBER_RECALL, MiniGameId.PATTERN_RECALL,
        MiniGameId.N_BACK, MiniGameId.SEQUENCE_MEMORY,
        -> GameCategory.MEMORY
        MiniGameId.STROOP, MiniGameId.VISUAL_SEARCH, MiniGameId.NUMBER_HUNT,
        MiniGameId.FIND_DIFFERENCE, MiniGameId.SELECTIVE_ATTENTION,
        -> GameCategory.ATTENTION
        MiniGameId.HANOI, MiniGameId.CHESS_TACTICS, MiniGameId.SLIDING_CARS,
        MiniGameId.SOKOBAN, MiniGameId.ROUTE_PLANNING,
        -> GameCategory.PLANNING
        MiniGameId.MENTAL_ROTATION, MiniGameId.TANGRAM, MiniGameId.CONNECT_PATHS -> GameCategory.SPATIAL
        MiniGameId.MIXED_LOGIC -> null
    }

private val highEffort = setOf(
    MiniGameId.ARITHMETIC_CAGES, MiniGameId.NONOGRAM, MiniGameId.LOGIC_GRID, MiniGameId.KAKURO,
    MiniGameId.FUTOSHIKI, MiniGameId.CHESS_TACTICS, MiniGameId.SLIDING_CARS, MiniGameId.SOKOBAN,
    MiniGameId.ROUTE_PLANNING, MiniGameId.N_BACK,
)

/** Every playable game with the player's own practice count and review date. */
internal fun trainingPool(practice: Map<GameId, PracticeSummary>, today: Long): List<PlannerInputGame> =
    MiniGameId.entries.mapNotNull { game ->
        val category = game.trainingCategory ?: return@mapNotNull null
        val summary = practice[game.gameId]
        PlannerInputGame(
            gameId = game.gameId,
            category = category,
            practiceCount = summary?.practiceCount ?: 0,
            isDueReview = summary != null && summary.nextReviewDay <= today,
            isHighEffort = game in highEffort,
            // The game picks a fresh puzzle when it opens, so within a plan the game itself is the unit.
            nextFingerprint = game.gameId.value,
        )
    }
