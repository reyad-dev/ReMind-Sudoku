package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.model.GameId

public enum class WorkoutDuration(
    public val totalMinutes: Int,
    public val warmupMin: Int,
    public val logicMin: Int,
    public val memoryMin: Int,
    public val planningMin: Int,
    public val mixedMin: Int,
) {
    SHORT_15(15, warmupMin = 2, logicMin = 5, memoryMin = 3, planningMin = 3, mixedMin = 2),
    STANDARD_30(30, warmupMin = 3, logicMin = 10, memoryMin = 5, planningMin = 7, mixedMin = 5),
    DEEP_60(60, warmupMin = 5, logicMin = 20, memoryMin = 10, planningMin = 15, mixedMin = 10),
}

public enum class WorkoutBlockKind { WARMUP, LOGIC, MEMORY, PLANNING, MIXED }

public enum class BlockStatus { PENDING, ACTIVE, COMPLETED, SKIPPED, OMITTED_UNAVAILABLE }

public data class WorkoutBlock(
    val index: Int,
    val kind: WorkoutBlockKind,
    val durationMinutes: Int,
    val gameId: GameId?,
    val fingerprint: String?,
    val highEffort: Boolean,
    val isDueReview: Boolean = false,
    val note: String? = null,
    val status: BlockStatus = BlockStatus.PENDING,
)

public data class TrainingPlan(
    val planId: String,
    val localDate: String,
    val revision: Int,
    val duration: WorkoutDuration,
    val blocks: List<WorkoutBlock>,
    val plannerVersion: Int = WorkoutPlanner.PLANNER_VERSION,
) {
    public val plannedMinutes: Int
        get() = blocks.filter { it.status != BlockStatus.OMITTED_UNAVAILABLE }.sumOf { it.durationMinutes }
}

public data class PlannerInputGame(
    val gameId: GameId,
    val category: GameCategory,
    val practiceCount: Int,
    val isDueReview: Boolean,
    val isHighEffort: Boolean,
    val nextFingerprint: String,
)

/**
 * Deterministic 15/30/60 minute workout planner (M5-04).
 * Exact budgets per docs/07_ADAPTIVE_TRAINING.md:
 * - 15: 2 / 5 / 3 / 3 / 2
 * - 30: 3 / 10 / 5 / 7 / 5
 * - 60: 5 / 20 / 10 / 15 / 10
 */
public object WorkoutPlanner {
    public const val PLANNER_VERSION: Int = 2

    /** Spaced review interval days: 1 -> 3 -> 7 -> 14; wrong resets to 1. */
    public fun nextReviewIntervalDays(previousStage: Int, answeredCorrectly: Boolean): Int {
        if (!answeredCorrectly) return 1
        return when (previousStage) {
            0 -> 1
            1 -> 3
            2 -> 7
            else -> 14
        }
    }

    public fun plan(
        localDate: String,
        revision: Int,
        duration: WorkoutDuration,
        availableGames: List<PlannerInputGame>,
    ): TrainingPlan {
        val slots = listOf(
            WorkoutBlockKind.WARMUP to duration.warmupMin,
            WorkoutBlockKind.LOGIC to duration.logicMin,
            WorkoutBlockKind.MEMORY to duration.memoryMin,
            WorkoutBlockKind.PLANNING to duration.planningMin,
            WorkoutBlockKind.MIXED to duration.mixedMin,
        )
        val usedFingerprints = mutableSetOf<String>()
        val blocks = mutableListOf<WorkoutBlock>()
        var lastWasHighEffort = false

        slots.forEachIndexed { idx, (kind, minutes) ->
            val preferredCategories = categoriesFor(kind)
            val eligible = availableGames
                .filter { it.nextFingerprint !in usedFingerprints }
                .sortedWith(
                    compareByDescending<PlannerInputGame> { it.category in preferredCategories }
                        .thenByDescending { it.isDueReview }
                        .thenBy { if (lastWasHighEffort && it.isHighEffort) 1 else 0 }
                        .thenBy { it.practiceCount }
                        .thenBy { (it.gameId.value + localDate + revision).hashCode() },
                )
            val picked = eligible.firstOrNull()
            if (picked == null) {
                blocks.add(
                    WorkoutBlock(
                        index = idx,
                        kind = kind,
                        durationMinutes = minutes,
                        gameId = null,
                        fingerprint = null,
                        highEffort = false,
                        note = "No unused verified game available; slot omitted",
                        status = BlockStatus.OMITTED_UNAVAILABLE,
                    ),
                )
            } else {
                usedFingerprints.add(picked.nextFingerprint)
                val substituted = picked.category !in preferredCategories
                blocks.add(
                    WorkoutBlock(
                        index = idx,
                        kind = kind,
                        durationMinutes = minutes,
                        gameId = picked.gameId,
                        fingerprint = picked.nextFingerprint,
                        highEffort = picked.isHighEffort,
                        isDueReview = picked.isDueReview,
                        note = if (substituted) "Substituted with verified alternate ${picked.gameId.value}" else null,
                        status = BlockStatus.PENDING,
                    ),
                )
                lastWasHighEffort = picked.isHighEffort
            }
        }
        return TrainingPlan(
            planId = "plan-$localDate-r$revision-${duration.totalMinutes}",
            localDate = localDate,
            revision = revision,
            duration = duration,
            blocks = blocks,
        )
    }

    private fun categoriesFor(kind: WorkoutBlockKind): Set<GameCategory> = when (kind) {
        WorkoutBlockKind.WARMUP -> setOf(GameCategory.ATTENTION, GameCategory.CALCULATION, GameCategory.DEDUCTION)
        WorkoutBlockKind.LOGIC -> setOf(GameCategory.LOGIC, GameCategory.DEDUCTION)
        WorkoutBlockKind.MEMORY -> setOf(GameCategory.MEMORY)
        WorkoutBlockKind.PLANNING -> setOf(GameCategory.PLANNING, GameCategory.SPATIAL)
        WorkoutBlockKind.MIXED -> GameCategory.entries.toSet()
    }
}
