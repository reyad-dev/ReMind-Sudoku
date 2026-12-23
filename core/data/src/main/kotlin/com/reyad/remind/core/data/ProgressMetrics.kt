package com.reyad.remind.core.data

import com.reyad.remind.core.data.db.ResultEntity

/** Aggregated real metrics computed strictly from committed `result` rows (M2-07). */
data class ProgressSummary(
    val cohortKey: String?,
    val completedCount: Int,
    val rankedCount: Int,
    val medianActiveMs: Long?,
    val accuracyPercent: Double?,
    val totalMistakes: Int,
    val totalHints: Int,
) {
    val isEmpty: Boolean get() = completedCount == 0
}

object ProgressCalculator {
    fun summarize(results: List<ResultEntity>, cohortKey: String? = null): ProgressSummary {
        val filtered = if (cohortKey == null) results else results.filter { it.cohortKey == cohortKey }
        val completed = filtered.filter { it.completed }
        if (completed.isEmpty()) {
            return ProgressSummary(
                cohortKey = cohortKey,
                completedCount = 0,
                rankedCount = 0,
                medianActiveMs = null,
                accuracyPercent = null,
                totalMistakes = 0,
                totalHints = 0,
            )
        }
        val sortedTimes = completed.map { it.activeMs }.sorted()
        val median = if (sortedTimes.size % 2 == 1) {
            sortedTimes[sortedTimes.size / 2]
        } else {
            val mid = sortedTimes.size / 2
            (sortedTimes[mid - 1] + sortedTimes[mid]) / 2L
        }
        val totalAttempts = completed.sumOf { it.attempts }
        val totalCorrect = completed.sumOf { it.correct }
        val accuracy = if (totalAttempts > 0) (totalCorrect.toDouble() / totalAttempts.toDouble()) * 100.0 else null

        return ProgressSummary(
            cohortKey = cohortKey,
            completedCount = completed.size,
            rankedCount = completed.count { it.ranked },
            medianActiveMs = median,
            accuracyPercent = accuracy,
            totalMistakes = completed.sumOf { it.mistakes },
            totalHints = completed.sumOf { it.hints },
        )
    }
}
