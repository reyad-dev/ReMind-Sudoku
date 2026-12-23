package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.model.GameId

/** One finished round, reduced to what the planner needs. [epochDay] is the player's local day. */
public data class PracticeRecord(
    val gameId: GameId,
    val epochDay: Long,
    val completed: Boolean,
    val attempts: Int,
    val correct: Int,
) {
    /** Completed with at least [PASS_ACCURACY]; a round without scored decisions counts by completion alone. */
    public val passed: Boolean
        get() = completed && (attempts == 0 || correct >= attempts * PASS_ACCURACY)

    public companion object {
        public const val PASS_ACCURACY: Double = 0.8
    }
}

public data class PracticeSummary(val practiceCount: Int, val nextReviewDay: Long)

/** Turns real results into planner input (docs/07: review after 1, 3, 7, 14 days; a miss repeats after 1). */
public object PracticeHistory {
    /**
     * Only days before [today] count, so a plan does not reshuffle while the player is working through it.
     * The last round of a day decides that day. An early success does not lengthen the interval.
     */
    public fun summarize(records: List<PracticeRecord>, today: Long): Map<GameId, PracticeSummary> =
        records.filter { it.epochDay < today }
            .groupBy { it.gameId }
            .mapValues { (_, rounds) ->
                var stage = 0
                var due = Long.MIN_VALUE
                rounds.groupBy { it.epochDay }.toSortedMap().forEach { (day, sameDay) ->
                    val passed = sameDay.last().passed
                    if (!passed || day >= due) {
                        due = day + WorkoutPlanner.nextReviewIntervalDays(stage, passed)
                        stage = if (passed) stage + 1 else 1
                    }
                }
                PracticeSummary(rounds.size, due)
            }
}
