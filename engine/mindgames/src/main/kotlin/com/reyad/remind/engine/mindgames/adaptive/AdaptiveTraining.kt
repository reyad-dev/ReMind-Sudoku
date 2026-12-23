package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.model.GameId

/**
 * Comparable cohort identifier (M5-01).
 * Results from different games, rulesets, engine/scoring versions, difficulty tiers,
 * modes or accessibility settings must never be mixed.
 */
public data class CohortKey(
    val gameId: GameId,
    val rulesetId: String,
    val engineVersion: Int,
    val scoringVersion: Int,
    val difficultyTier: Int,
    val modeId: String,
    val accessibilityMode: String,
) {
    init {
        require(rulesetId.isNotBlank()) { "rulesetId is blank" }
        require(engineVersion > 0) { "engineVersion must be positive" }
        require(scoringVersion > 0) { "scoringVersion must be positive" }
        require(difficultyTier >= 1) { "difficultyTier must be >= 1" }
        require(modeId.isNotBlank()) { "modeId is blank" }
        require(accessibilityMode.isNotBlank()) { "accessibilityMode is blank" }
    }

    public fun asStorageKey(): String =
        "${gameId.value}|$rulesetId|e$engineVersion|s$scoringVersion|t$difficultyTier|$modeId|$accessibilityMode"
}

/** Input event emitted from a finished/failed session for adaptive evaluation (M5-01). */
public data class AdaptiveResultEvent(
    val sessionId: String,
    val fingerprint: String,
    val cohortKey: CohortKey,
    val completed: Boolean,
    val failed: Boolean,
    val assisted: Boolean,
    val continuedAfterFail: Boolean,
    val isTutorial: Boolean,
    val interrupted: Boolean,
    val activeMs: Long,
    val attempts: Int,
    val correct: Int,
    val finishedAtEpochMs: Long,
) {
    /** Accuracy = correct / attempts; null when attempts == 0 (never 100%). */
    public val accuracy: Double?
        get() = if (attempts > 0) correct.toDouble() / attempts.toDouble() else null
}

public enum class AdaptiveReason {
    DUPLICATE_SESSION,
    INELIGIBLE_COHORT_MISMATCH,
    INELIGIBLE_TUTORIAL,
    INELIGIBLE_REPLAY,
    INELIGIBLE_CONTINUED_FAIL,
    INELIGIBLE_INVALID_TIMING,
    INELIGIBLE_NOT_FINISHED,
    INELIGIBLE_ASSISTED_NO_PROMOTION,
    INSUFFICIENT_SAMPLES,
    NULL_ACCURACY_HOLD,
    PROMOTE_HIGH_ACCURACY,
    PROMOTE_BOUND_MAX,
    RECOMMEND_LOWER_LOW_COMPLETION,
    RECOMMEND_LOWER_LOW_ACCURACY,
    LOWER_BOUND_MIN,
    HOLD_IN_BAND,
}

public enum class AdaptiveActionType {
    IGNORE,
    HOLD,
    PROMOTE,
    RECOMMEND_LOWER,
}

public data class AdaptiveWindowSample(
    val sessionId: String,
    val completed: Boolean,
    val assisted: Boolean,
    val accuracy: Double?,
)

public data class AdaptiveState(
    val cohortKey: CohortKey,
    val currentTier: Int,
    val enabledMaxTier: Int,
    val algorithmVersion: Int = AdaptiveRuleV1.ALGORITHM_VERSION,
    val window: List<AdaptiveWindowSample> = emptyList(),
    val processedSessionIds: Set<String> = emptySet(),
    val seenFingerprints: Set<String> = emptySet(),
    val isFreePlayOverride: Boolean = false,
) {
    init {
        require(enabledMaxTier >= 1) { "enabledMaxTier must be >= 1" }
        require(currentTier in 1..enabledMaxTier) { "currentTier must be in 1..enabledMaxTier" }
    }
}

public data class AdaptiveDecision(
    val nextState: AdaptiveState,
    val action: AdaptiveActionType,
    val recommendedTier: Int,
    val reason: AdaptiveReason,
    val requiresUserConfirmation: Boolean,
    val algorithmVersion: Int = AdaptiveRuleV1.ALGORITHM_VERSION,
)

/**
 * M5-01 & M5-02: Deterministic local Adaptive Rule v1.
 *
 * Rules from docs/07_ADAPTIVE_TRAINING.md:
 * - Rolling last 5 eligible fresh results at current tier.
 * - Deduplicate by sessionId.
 * - Repeat fingerprints, tutorials, continued failures, interrupted/abandoned, invalid timings rejected.
 * - Assisted sessions are reported separately and never trigger promotion.
 * - >= 5 samples, >= 4 unassisted completions, median accuracy >= 0.90 -> PROMOTE one tier.
 * - >= 5 samples, <= 2 completions OR median accuracy < 0.65 -> RECOMMEND_LOWER one tier.
 * - Null median accuracy -> HOLD.
 * - Clear window on tier change.
 * - Never auto-override chosen free-play tier.
 * - Speed is never used for promotion.
 */
public object AdaptiveRuleV1 {
    public const val ALGORITHM_VERSION: Int = 1
    public const val WINDOW_SIZE: Int = 5
    public const val PROMOTE_MIN_COMPLETIONS: Int = 4
    public const val PROMOTE_MIN_MEDIAN_ACCURACY: Double = 0.90
    public const val LOWER_MAX_COMPLETIONS: Int = 2
    public const val LOWER_MAX_MEDIAN_ACCURACY_EXCLUSIVE: Double = 0.65

    public fun process(state: AdaptiveState, event: AdaptiveResultEvent): AdaptiveDecision {
        // 1. Dedupe by sessionId.
        if (event.sessionId in state.processedSessionIds) {
            return hold(state, AdaptiveActionType.IGNORE, AdaptiveReason.DUPLICATE_SESSION)
        }
        // 2. Comparable cohort check.
        if (event.cohortKey != state.cohortKey) {
            return hold(state, AdaptiveActionType.IGNORE, AdaptiveReason.INELIGIBLE_COHORT_MISMATCH)
        }
        // 3. Eligibility gates.
        if (event.isTutorial) {
            return ignore(state, event, AdaptiveReason.INELIGIBLE_TUTORIAL)
        }
        if (event.activeMs < 0L || event.attempts < 0 || event.correct < 0 || event.correct > event.attempts) {
            return ignore(state, event, AdaptiveReason.INELIGIBLE_INVALID_TIMING)
        }
        if (event.interrupted || (!event.completed && !event.failed)) {
            return ignore(state, event, AdaptiveReason.INELIGIBLE_NOT_FINISHED)
        }
        if (event.continuedAfterFail) {
            return ignore(state, event, AdaptiveReason.INELIGIBLE_CONTINUED_FAIL)
        }
        if (event.fingerprint in state.seenFingerprints) {
            return ignore(state, event, AdaptiveReason.INELIGIBLE_REPLAY)
        }

        val updatedProcessed = state.processedSessionIds + event.sessionId
        val updatedFingerprints = state.seenFingerprints + event.fingerprint

        // Assisted sessions never trigger promotion; keep separate from unassisted promotion window.
        if (event.assisted && event.completed) {
            return AdaptiveDecision(
                nextState = state.copy(
                    processedSessionIds = updatedProcessed,
                    seenFingerprints = updatedFingerprints,
                ),
                action = AdaptiveActionType.IGNORE,
                recommendedTier = state.currentTier,
                reason = AdaptiveReason.INELIGIBLE_ASSISTED_NO_PROMOTION,
                requiresUserConfirmation = false,
            )
        }

        val sample = AdaptiveWindowSample(
            sessionId = event.sessionId,
            completed = event.completed,
            assisted = event.assisted,
            accuracy = event.accuracy,
        )
        val newWindow = (state.window + sample).takeLast(WINDOW_SIZE)
        val baseNext = state.copy(
            window = newWindow,
            processedSessionIds = updatedProcessed,
            seenFingerprints = updatedFingerprints,
        )

        if (newWindow.size < WINDOW_SIZE) {
            return hold(baseNext, AdaptiveActionType.HOLD, AdaptiveReason.INSUFFICIENT_SAMPLES)
        }

        val unassistedCompletions = newWindow.count { it.completed && !it.assisted }
        val totalCompletions = newWindow.count { it.completed }
        val validAccuracies = newWindow.mapNotNull { it.accuracy }.sorted()

        // Lower check for low completion count even if accuracy is null.
        if (totalCompletions <= LOWER_MAX_COMPLETIONS) {
            return lower(baseNext, AdaptiveReason.RECOMMEND_LOWER_LOW_COMPLETION)
        }

        val medianAccuracy = median(validAccuracies)
            ?: return hold(baseNext, AdaptiveActionType.HOLD, AdaptiveReason.NULL_ACCURACY_HOLD)

        return when {
            unassistedCompletions >= PROMOTE_MIN_COMPLETIONS &&
                medianAccuracy >= PROMOTE_MIN_MEDIAN_ACCURACY -> promote(baseNext)

            medianAccuracy < LOWER_MAX_MEDIAN_ACCURACY_EXCLUSIVE ->
                lower(baseNext, AdaptiveReason.RECOMMEND_LOWER_LOW_ACCURACY)

            else -> hold(baseNext, AdaptiveActionType.HOLD, AdaptiveReason.HOLD_IN_BAND)
        }
    }

    private fun promote(state: AdaptiveState): AdaptiveDecision {
        if (state.currentTier >= state.enabledMaxTier) {
            return hold(state, AdaptiveActionType.HOLD, AdaptiveReason.PROMOTE_BOUND_MAX)
        }
        val targetTier = state.currentTier + 1
        // Never auto-override chosen free-play tier.
        val appliedTier = if (state.isFreePlayOverride) state.currentTier else targetTier
        val nextCohort = state.cohortKey.copy(difficultyTier = appliedTier)
        val nextState = state.copy(
            cohortKey = nextCohort,
            currentTier = appliedTier,
            window = if (state.isFreePlayOverride) state.window else emptyList(),
        )
        return AdaptiveDecision(
            nextState = nextState,
            action = AdaptiveActionType.PROMOTE,
            recommendedTier = targetTier,
            reason = AdaptiveReason.PROMOTE_HIGH_ACCURACY,
            requiresUserConfirmation = state.isFreePlayOverride,
        )
    }

    private fun lower(state: AdaptiveState, reason: AdaptiveReason): AdaptiveDecision {
        if (state.currentTier <= 1) {
            return hold(state, AdaptiveActionType.HOLD, AdaptiveReason.LOWER_BOUND_MIN)
        }
        val targetTier = state.currentTier - 1
        // Lowering always recommends confirmation so user stays in control.
        val nextState = state.copy(
            window = if (state.isFreePlayOverride) state.window else emptyList(),
        )
        return AdaptiveDecision(
            nextState = nextState,
            action = AdaptiveActionType.RECOMMEND_LOWER,
            recommendedTier = targetTier,
            reason = reason,
            requiresUserConfirmation = true,
        )
    }

    private fun ignore(state: AdaptiveState, event: AdaptiveResultEvent, reason: AdaptiveReason): AdaptiveDecision =
        AdaptiveDecision(
            nextState = state.copy(processedSessionIds = state.processedSessionIds + event.sessionId),
            action = AdaptiveActionType.IGNORE,
            recommendedTier = state.currentTier,
            reason = reason,
            requiresUserConfirmation = false,
        )

    private fun hold(state: AdaptiveState, action: AdaptiveActionType, reason: AdaptiveReason): AdaptiveDecision =
        AdaptiveDecision(
            nextState = state,
            action = action,
            recommendedTier = state.currentTier,
            reason = reason,
            requiresUserConfirmation = false,
        )

    private fun median(sorted: List<Double>): Double? {
        if (sorted.isEmpty()) return null
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }
}
