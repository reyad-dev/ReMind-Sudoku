package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveTrainingTest {

    private fun baseCohort(tier: Int = 2): CohortKey = CohortKey(
        gameId = GameId("code_breaker"),
        rulesetId = "default",
        engineVersion = 1,
        scoringVersion = 1,
        difficultyTier = tier,
        modeId = "practice",
        accessibilityMode = "standard",
    )

    private fun event(
        id: String,
        fp: String = "fp-$id",
        cohort: CohortKey = baseCohort(),
        completed: Boolean = true,
        failed: Boolean = false,
        assisted: Boolean = false,
        continuedAfterFail: Boolean = false,
        isTutorial: Boolean = false,
        interrupted: Boolean = false,
        activeMs: Long = 10_000L,
        attempts: Int = 10,
        correct: Int = 10,
    ): AdaptiveResultEvent = AdaptiveResultEvent(
        sessionId = id,
        fingerprint = fp,
        cohortKey = cohort,
        completed = completed,
        failed = failed,
        assisted = assisted,
        continuedAfterFail = continuedAfterFail,
        isTutorial = isTutorial,
        interrupted = interrupted,
        activeMs = activeMs,
        attempts = attempts,
        correct = correct,
        finishedAtEpochMs = 1_700_000_000_000L,
    )

    @Test
    fun eligibilityAndDedupeFilterInvalidSamples() {
        var state = AdaptiveState(cohortKey = baseCohort(2), currentTier = 2, enabledMaxTier = 5)
        // Tutorial ignored.
        val dTut = AdaptiveRuleV1.process(state, event("s1", isTutorial = true))
        assertEquals(AdaptiveReason.INELIGIBLE_TUTORIAL, dTut.reason)
        state = dTut.nextState
        // Duplicate sessionId ignored.
        val dDup = AdaptiveRuleV1.process(state, event("s1"))
        assertEquals(AdaptiveReason.DUPLICATE_SESSION, dDup.reason)
        // Continued fail ignored.
        val dCf = AdaptiveRuleV1.process(state, event("s2", continuedAfterFail = true))
        assertEquals(AdaptiveReason.INELIGIBLE_CONTINUED_FAIL, dCf.reason)
        state = dCf.nextState
        // Zero attempts gives null accuracy, never 100%.
        assertEquals(null, event("s3", attempts = 0, correct = 0).accuracy)
        // Assisted completion ignored for promotion.
        val dAssist = AdaptiveRuleV1.process(state, event("s4", assisted = true))
        assertEquals(AdaptiveReason.INELIGIBLE_ASSISTED_NO_PROMOTION, dAssist.reason)
        assertEquals(0, dAssist.nextState.window.size)
        // Valid first exposure accepted; replay of same fingerprint rejected.
        val dOk = AdaptiveRuleV1.process(dAssist.nextState, event("s5", fp = "same"))
        assertEquals(AdaptiveReason.INSUFFICIENT_SAMPLES, dOk.reason)
        val dReplay = AdaptiveRuleV1.process(dOk.nextState, event("s6", fp = "same"))
        assertEquals(AdaptiveReason.INELIGIBLE_REPLAY, dReplay.reason)
    }

    @Test
    fun promoteAtExactThresholdAndClearWindow() {
        var state = AdaptiveState(cohortKey = baseCohort(2), currentTier = 2, enabledMaxTier = 5)
        // 4 completions at 90% and 1 completion at 90% -> median 0.90 -> PROMOTE.
        repeat(4) { i ->
            val d = AdaptiveRuleV1.process(state, event("p$i", attempts = 10, correct = 9))
            assertEquals(AdaptiveActionType.HOLD, d.action)
            state = d.nextState
        }
        val d5 = AdaptiveRuleV1.process(state, event("p4", attempts = 10, correct = 9))
        assertEquals(AdaptiveActionType.PROMOTE, d5.action)
        assertEquals(3, d5.recommendedTier)
        assertEquals(3, d5.nextState.currentTier)
        assertTrue(d5.nextState.window.isEmpty())
        assertFalse(d5.requiresUserConfirmation)
    }

    @Test
    fun recommendLowerOnLowCompletionAndRespectFreePlayOverride() {
        var state = AdaptiveState(
            cohortKey = baseCohort(3),
            currentTier = 3,
            enabledMaxTier = 5,
            isFreePlayOverride = true,
        )
        // 2 completions, 3 failures -> RECOMMEND_LOWER with user confirmation.
        val outcomes = listOf(true, true, false, false, false)
        var lastDecision: AdaptiveDecision? = null
        outcomes.forEachIndexed { idx, ok ->
            val d = AdaptiveRuleV1.process(
                state,
                event(
                    "l$idx",
                    cohort = baseCohort(3),
                    completed = ok,
                    failed = !ok,
                    attempts = 10,
                    correct = if (ok) 8 else 4,
                ),
            )
            state = d.nextState
            lastDecision = d
        }
        assertEquals(AdaptiveActionType.RECOMMEND_LOWER, lastDecision!!.action)
        assertEquals(2, lastDecision.recommendedTier)
        assertEquals(3, lastDecision.nextState.currentTier)
        assertTrue(lastDecision.requiresUserConfirmation)
    }

    @Test
    fun boundsPreventExceedingMaxOrDroppingBelowOne() {
        var maxState = AdaptiveState(cohortKey = baseCohort(5), currentTier = 5, enabledMaxTier = 5)
        repeat(5) { i -> maxState = AdaptiveRuleV1.process(maxState, event("m$i", attempts = 10, correct = 10)).nextState }
        assertEquals(5, maxState.currentTier)

        var minState = AdaptiveState(cohortKey = baseCohort(1), currentTier = 1, enabledMaxTier = 5)
        repeat(5) { i -> minState = AdaptiveRuleV1.process(minState, event("n$i", completed = false, failed = true, attempts = 10, correct = 2)).nextState }
        assertEquals(1, minState.currentTier)
    }

    @Test
    fun nullAccuracyHoldsWhenCompletionsSufficient() {
        var state = AdaptiveState(cohortKey = baseCohort(2), currentTier = 2, enabledMaxTier = 5)
        var last: AdaptiveDecision? = null
        repeat(5) { i ->
            val d = AdaptiveRuleV1.process(state, event("z$i", attempts = 0, correct = 0))
            state = d.nextState
            last = d
        }
        assertEquals(AdaptiveActionType.HOLD, last!!.action)
        assertEquals(AdaptiveReason.NULL_ACCURACY_HOLD, last.reason)
    }
}
