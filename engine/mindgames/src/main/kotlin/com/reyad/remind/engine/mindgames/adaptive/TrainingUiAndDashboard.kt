package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.model.GameId

/** Immutable training UI state supporting breaks, skip, restore and recommendation override (M5-05). */
public data class TrainingUiState(
    val plan: TrainingPlan,
    val activeBlockIndex: Int = 0,
    val isOnBreak: Boolean = false,
    val isCompleted: Boolean = false,
    val userOverriddenTier: Int? = null,
    val recommendedTier: Int? = null,
)

public sealed interface TrainingUiAction {
    public data object TakeBreak : TrainingUiAction
    public data object ResumeFromBreak : TrainingUiAction
    public data object SkipCurrentBlock : TrainingUiAction
    public data object CompleteCurrentBlock : TrainingUiAction
    public data class OverrideRecommendation(val chosenTier: Int) : TrainingUiAction
}

public object TrainingUiReducer {
    public fun reduce(state: TrainingUiState, action: TrainingUiAction): TrainingUiState = when (action) {
        is TrainingUiAction.TakeBreak -> state.copy(isOnBreak = true)
        is TrainingUiAction.ResumeFromBreak -> state.copy(isOnBreak = false)
        is TrainingUiAction.OverrideRecommendation -> state.copy(userOverriddenTier = action.chosenTier)
        is TrainingUiAction.SkipCurrentBlock -> advance(state, BlockStatus.SKIPPED)
        is TrainingUiAction.CompleteCurrentBlock -> advance(state, BlockStatus.COMPLETED)
    }

    private fun advance(state: TrainingUiState, status: BlockStatus): TrainingUiState {
        if (state.isCompleted || state.activeBlockIndex !in state.plan.blocks.indices) return state
        val updatedBlocks = state.plan.blocks.mapIndexed { idx, block ->
            if (idx == state.activeBlockIndex) block.copy(status = status) else block
        }
        val nextIndex = (state.activeBlockIndex + 1 until updatedBlocks.size)
            .firstOrNull { updatedBlocks[it].status == BlockStatus.PENDING }
        return state.copy(
            plan = state.plan.copy(blocks = updatedBlocks),
            activeBlockIndex = nextIndex ?: updatedBlocks.size,
            isOnBreak = false,
            isCompleted = nextIndex == null,
        )
    }
}

/** Real per-game skill card with strict insufficient-data guard (M5-07). */
public data class SkillDashboardCard(
    val gameId: GameId,
    val cohortKey: CohortKey,
    val sampleCount: Int,
    val completedCount: Int,
    val medianAccuracy: Double?,
    val medianActiveMs: Long?,
    val insufficientData: Boolean,
)

public object ProgressDashboardBuilder {
    public const val MIN_SAMPLES_FOR_CHART: Int = 5

    /** Builds cards strictly from real events; never emits fake radar or global aggregate. */
    public fun buildCards(events: List<AdaptiveResultEvent>): List<SkillDashboardCard> =
        events
            .filter { !it.isTutorial && !it.interrupted }
            .groupBy { it.cohortKey }
            .map { (cohort, group) ->
                val accs = group.mapNotNull { it.accuracy }.sorted()
                val times = group.map { it.activeMs }.sorted()
                SkillDashboardCard(
                    gameId = cohort.gameId,
                    cohortKey = cohort,
                    sampleCount = group.size,
                    completedCount = group.count { it.completed },
                    medianAccuracy = if (accs.isEmpty()) null else medianD(accs),
                    medianActiveMs = if (times.isEmpty()) null else medianL(times),
                    insufficientData = group.size < MIN_SAMPLES_FOR_CHART,
                )
            }

    private fun medianD(sorted: List<Double>): Double {
        val m = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[m] else (sorted[m - 1] + sorted[m]) / 2.0
    }

    private fun medianL(sorted: List<Long>): Long {
        val m = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[m] else (sorted[m - 1] + sorted[m]) / 2L
    }
}

/** QA14 privacy and copy guard (M5-08): rejects prohibited IQ/medical/clinical claims. */
public object CopyAndPrivacyAudit {
    private val PROHIBITED_TERMS: List<String> = listOf(
        "iq",
        "intelligence quotient",
        "clinical",
        "medical",
        "diagnose",
        "diagnosis",
        "therapy",
        "cure",
        "cognitive age",
        "نسبة ذكاء",
        "علاج",
        "تشخيص",
        "طبي",
        "سريري",
    )

    public fun findViolations(texts: List<String>): List<String> {
        val violations = mutableListOf<String>()
        for (text in texts) {
            val lower = text.lowercase()
            for (term in PROHIBITED_TERMS) {
                val pattern = if (term.all { it.isLetter() && it.code < 128 }) {
                    Regex("\\b${Regex.escape(term)}\\b")
                } else {
                    Regex(Regex.escape(term))
                }
                if (pattern.containsMatchIn(lower)) {
                    violations.add("Prohibited term '$term' in '$text'")
                }
            }
        }
        return violations
    }
}
