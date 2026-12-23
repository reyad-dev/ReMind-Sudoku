package com.reyad.remind.engine.mindgames.adaptive

import kotlin.math.roundToInt

/** Status of an optional baseline or reassessment flow (M5-03, M5-06). */
public enum class AssessmentStatus {
    NOT_STARTED,
    IN_PROGRESS,
    INSUFFICIENT_DATA,
    READY,
    SKIPPED,
}

public data class AssessmentItem(
    val index: Int,
    val fingerprint: String,
    val seed: Long,
    val cohortKey: CohortKey,
    val completed: Boolean = false,
    val accuracy: Double? = null,
    val activeMs: Long? = null,
)

/**
 * Optional baseline calibration state (M5-03).
 * Reserves 5 unseen fingerprints excluded from the practice bank.
 */
public data class BaselineAssessment(
    val assessmentId: String,
    val cohortKey: CohortKey,
    val items: List<AssessmentItem>,
    val status: AssessmentStatus = AssessmentStatus.NOT_STARTED,
    val startedAtEpochMs: Long? = null,
    val finishedAtEpochMs: Long? = null,
) {
    init {
        val fps = items.map { it.fingerprint }
        require(fps.size == fps.toSet().size) { "Duplicate fingerprint in reserved baseline items" }
    }

    public val completedCount: Int get() = items.count { it.completed }
    public val reservedFingerprints: Set<String> get() = items.mapTo(HashSet()) { it.fingerprint }

    public fun skip(): BaselineAssessment = copy(status = AssessmentStatus.SKIPPED)

    public fun recordItem(
        index: Int,
        accuracy: Double?,
        activeMs: Long,
        nowEpochMs: Long,
    ): BaselineAssessment {
        require(index in items.indices) { "Invalid assessment item index: $index" }
        require(activeMs >= 0L) { "activeMs must be non-negative" }
        require(accuracy == null || accuracy in 0.0..1.0) { "accuracy must be in 0..1" }
        val updated = items.map {
            if (it.index == index) it.copy(completed = true, accuracy = accuracy, activeMs = activeMs)
            else it
        }
        val done = updated.count { it.completed }
        val nextStatus = when {
            done >= REQUIRED_SAMPLES -> AssessmentStatus.READY
            done > 0 -> AssessmentStatus.IN_PROGRESS
            else -> status
        }
        return copy(
            items = updated,
            status = nextStatus,
            startedAtEpochMs = startedAtEpochMs ?: nowEpochMs,
            finishedAtEpochMs = if (done >= REQUIRED_SAMPLES) nowEpochMs else finishedAtEpochMs,
        )
    }

    /** Optional local practice index: rounded 100 * (0.7 * accuracy + 0.3 * completionRate). No speed, no IQ. */
    public fun localPracticeIndex(): Int? {
        if (completedCount < REQUIRED_SAMPLES) return null
        val accs = items.mapNotNull { it.accuracy }
        if (accs.isEmpty()) return null
        val medAcc = median(accs.sorted()) ?: return null
        val compRate = completedCount.toDouble() / items.size.toDouble()
        return (100.0 * (0.7 * medAcc + 0.3 * compRate)).roundToInt().coerceIn(0, 100)
    }

    public companion object {
        public const val REQUIRED_SAMPLES: Int = 5

        public fun isReservedForAssessment(fingerprint: String, assessments: List<BaselineAssessment>): Boolean =
            assessments.any { fingerprint in it.reservedFingerprints }
    }
}

public enum class ComparabilityStatus {
    COMPARABLE,
    NON_COMPARABLE_COHORT_CHANGED,
    NON_COMPARABLE_INSUFFICIENT_SAMPLES,
    NON_COMPARABLE_MISSING_ACCURACY,
}

public data class ReassessmentComparison(
    val status: ComparabilityStatus,
    val cohortKey: CohortKey,
    val baselineSampleCount: Int,
    val followUpSampleCount: Int,
    val baselineDateEpochMs: Long?,
    val followUpDateEpochMs: Long?,
    /** Percentage-point change (e.g. +10.0 means 80% -> 90%). */
    val medianAccuracyDeltaPp: Double?,
    val completionDeltaPp: Double?,
    val medianActiveMsDelta: Long?,
    val limitationNoticeKey: String = "limitation_practice_only_no_iq",
)

/** Optional 7-day / 14-day retention follow-up schedule (M5-06). */
public data class RetentionFollowUp(
    val baselineAssessmentId: String,
    val dayOffset: Int,
    val dueAtEpochMs: Long,
    val completed: Boolean = false,
) {
    init {
        require(dayOffset == 7 || dayOffset == 14) { "Retention follow-up must be 7 or 14 days" }
    }
}

public object WeeklyReassessmentComparator {
    public const val MIN_SAMPLES: Int = 5

    public fun compare(
        baseline: BaselineAssessment,
        followUp: BaselineAssessment,
    ): ReassessmentComparison {
        if (baseline.cohortKey != followUp.cohortKey) {
            return ReassessmentComparison(
                status = ComparabilityStatus.NON_COMPARABLE_COHORT_CHANGED,
                cohortKey = baseline.cohortKey,
                baselineSampleCount = baseline.completedCount,
                followUpSampleCount = followUp.completedCount,
                baselineDateEpochMs = baseline.finishedAtEpochMs,
                followUpDateEpochMs = followUp.finishedAtEpochMs,
                medianAccuracyDeltaPp = null,
                completionDeltaPp = null,
                medianActiveMsDelta = null,
            )
        }
        if (baseline.completedCount < MIN_SAMPLES || followUp.completedCount < MIN_SAMPLES) {
            return ReassessmentComparison(
                status = ComparabilityStatus.NON_COMPARABLE_INSUFFICIENT_SAMPLES,
                cohortKey = baseline.cohortKey,
                baselineSampleCount = baseline.completedCount,
                followUpSampleCount = followUp.completedCount,
                baselineDateEpochMs = baseline.finishedAtEpochMs,
                followUpDateEpochMs = followUp.finishedAtEpochMs,
                medianAccuracyDeltaPp = null,
                completionDeltaPp = null,
                medianActiveMsDelta = null,
            )
        }
        val bMed = median(baseline.items.mapNotNull { it.accuracy }.sorted())
        val fMed = median(followUp.items.mapNotNull { it.accuracy }.sorted())
        if (bMed == null || fMed == null) {
            return ReassessmentComparison(
                status = ComparabilityStatus.NON_COMPARABLE_MISSING_ACCURACY,
                cohortKey = baseline.cohortKey,
                baselineSampleCount = baseline.completedCount,
                followUpSampleCount = followUp.completedCount,
                baselineDateEpochMs = baseline.finishedAtEpochMs,
                followUpDateEpochMs = followUp.finishedAtEpochMs,
                medianAccuracyDeltaPp = null,
                completionDeltaPp = null,
                medianActiveMsDelta = null,
            )
        }
        val bComp = baseline.completedCount.toDouble() / baseline.items.size.toDouble()
        val fComp = followUp.completedCount.toDouble() / followUp.items.size.toDouble()
        val bTime = medianLong(baseline.items.mapNotNull { it.activeMs }.sorted())
        val fTime = medianLong(followUp.items.mapNotNull { it.activeMs }.sorted())
        return ReassessmentComparison(
            status = ComparabilityStatus.COMPARABLE,
            cohortKey = baseline.cohortKey,
            baselineSampleCount = baseline.completedCount,
            followUpSampleCount = followUp.completedCount,
            baselineDateEpochMs = baseline.finishedAtEpochMs,
            followUpDateEpochMs = followUp.finishedAtEpochMs,
            medianAccuracyDeltaPp = (fMed - bMed) * 100.0,
            completionDeltaPp = (fComp - bComp) * 100.0,
            medianActiveMsDelta = if (bTime != null && fTime != null) fTime - bTime else null,
        )
    }

    public fun scheduleRetention(baseline: BaselineAssessment): List<RetentionFollowUp> {
        val baseTime = baseline.finishedAtEpochMs ?: return emptyList()
        val dayMs = 86_400_000L
        return listOf(
            RetentionFollowUp(baseline.assessmentId, 7, baseTime + 7L * dayMs),
            RetentionFollowUp(baseline.assessmentId, 14, baseTime + 14L * dayMs),
        )
    }
}

private fun median(sorted: List<Double>): Double? {
    if (sorted.isEmpty()) return null
    val mid = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
}

private fun medianLong(sorted: List<Long>): Long? {
    if (sorted.isEmpty()) return null
    val mid = sorted.size / 2
    return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2L
}
