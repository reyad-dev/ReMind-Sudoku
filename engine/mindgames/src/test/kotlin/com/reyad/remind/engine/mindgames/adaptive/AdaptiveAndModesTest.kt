package com.reyad.remind.engine.mindgames.adaptive

import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.gamification.AchievementDefinition
import com.reyad.remind.engine.mindgames.gamification.AchievementEngine
import com.reyad.remind.engine.mindgames.gamification.MasteryRecord
import com.reyad.remind.engine.mindgames.gamification.MasteryRequirement
import com.reyad.remind.engine.mindgames.gamification.SkillTreeNode
import com.reyad.remind.engine.mindgames.gamification.XpEntry
import com.reyad.remind.engine.mindgames.gamification.XpLedger
import com.reyad.remind.engine.mindgames.modes.AdventureGraph
import com.reyad.remind.engine.mindgames.modes.AdventureNode
import com.reyad.remind.engine.mindgames.modes.CustomModeConfig
import com.reyad.remind.engine.mindgames.modes.GhostRunRecord
import com.reyad.remind.engine.mindgames.modes.SpecialModeKind
import com.reyad.remind.engine.mindgames.modes.SpecialModeRulesFactory
import com.reyad.remind.engine.mindgames.modes.SurvivalRunState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveAndModesTest {

    private fun cohort(tier: Int = 2): CohortKey = CohortKey(
        gameId = GameId("code_breaker"),
        rulesetId = "default",
        engineVersion = 1,
        scoringVersion = 1,
        difficultyTier = tier,
        modeId = "practice",
        accessibilityMode = "standard",
    )

    private fun sampleBaseline(id: String, tier: Int, acc: Double, timeMs: Long): BaselineAssessment {
        val c = cohort(tier)
        var b = BaselineAssessment(
            assessmentId = id,
            cohortKey = c,
            items = List(5) { i -> AssessmentItem(i, "$id-fp-$i", i.toLong(), c) },
        )
        repeat(5) { i -> b = b.recordItem(i, acc, timeMs, 1_700_000_000_000L + i * 1000L) }
        return b
    }

    @Test
    fun m5_03_and_m5_06_baselineAndWeeklyReassessment() {
        val b = sampleBaseline("base1", tier = 2, acc = 0.80, timeMs = 20_000L)
        assertEquals(AssessmentStatus.READY, b.status)
        assertEquals(86, b.localPracticeIndex()) // round(100 * (0.7*0.8 + 0.3*1.0)) = 86
        assertTrue(BaselineAssessment.isReservedForAssessment("base1-fp-0", listOf(b)))

        val f = sampleBaseline("fol1", tier = 2, acc = 0.90, timeMs = 18_000L)
        val cmp = WeeklyReassessmentComparator.compare(b, f)
        assertEquals(ComparabilityStatus.COMPARABLE, cmp.status)
        assertEquals(10.0, cmp.medianAccuracyDeltaPp!!, 0.001)
        assertEquals(-2_000L, cmp.medianActiveMsDelta)
        assertEquals(2, WeeklyReassessmentComparator.scheduleRetention(b).size)

        // Different tier must be non-comparable.
        val wrongCohort = sampleBaseline("fol2", tier = 3, acc = 0.95, timeMs = 15_000L)
        assertEquals(
            ComparabilityStatus.NON_COMPARABLE_COHORT_CHANGED,
            WeeklyReassessmentComparator.compare(b, wrongCohort).status,
        )
        // Skip works.
        assertEquals(AssessmentStatus.SKIPPED, b.skip().status)
    }

    @Test
    fun m5_04_workoutPlannerBudgetsAndSpacing() {
        val games = listOf(
            PlannerInputGame(GameId("code_breaker"), GameCategory.DEDUCTION, 1, true, false, "fp1"),
            PlannerInputGame(GameId("logic_grid"), GameCategory.LOGIC, 0, false, true, "fp2"),
            PlannerInputGame(GameId("memory_matrix"), GameCategory.MEMORY, 2, false, false, "fp3"),
            PlannerInputGame(GameId("tower_of_hanoi"), GameCategory.PLANNING, 0, true, false, "fp4"),
            PlannerInputGame(GameId("nonogram"), GameCategory.SPATIAL, 3, false, false, "fp5"),
        )
        val p15 = WorkoutPlanner.plan("2026-12-23", 1, WorkoutDuration.SHORT_15, games)
        assertEquals(15, p15.plannedMinutes)
        assertEquals(5, p15.blocks.mapNotNull { it.fingerprint }.toSet().size)

        val p30 = WorkoutPlanner.plan("2026-12-23", 1, WorkoutDuration.STANDARD_30, games)
        assertEquals(30, p30.plannedMinutes)

        val p60 = WorkoutPlanner.plan("2026-12-23", 1, WorkoutDuration.DEEP_60, games)
        assertEquals(60, p60.plannedMinutes)

        // Spaced review intervals: 1 -> 3 -> 7 -> 14, wrong resets to 1.
        assertEquals(1, WorkoutPlanner.nextReviewIntervalDays(0, true))
        assertEquals(3, WorkoutPlanner.nextReviewIntervalDays(1, true))
        assertEquals(7, WorkoutPlanner.nextReviewIntervalDays(2, true))
        assertEquals(14, WorkoutPlanner.nextReviewIntervalDays(3, true))
        assertEquals(1, WorkoutPlanner.nextReviewIntervalDays(3, false))
    }

    @Test
    fun m5_05_m5_07_m5_08_trainingUiDashboardAndCopyAudit() {
        val games = listOf(
            PlannerInputGame(GameId("code_breaker"), GameCategory.DEDUCTION, 0, false, false, "a"),
            PlannerInputGame(GameId("memory_matrix"), GameCategory.MEMORY, 0, false, false, "b"),
        )
        val plan = WorkoutPlanner.plan("2026-12-23", 1, WorkoutDuration.SHORT_15, games)
        var ui = TrainingUiState(plan = plan)
        ui = TrainingUiReducer.reduce(ui, TrainingUiAction.TakeBreak)
        assertTrue(ui.isOnBreak)
        ui = TrainingUiReducer.reduce(ui, TrainingUiAction.ResumeFromBreak)
        assertFalse(ui.isOnBreak)
        ui = TrainingUiReducer.reduce(ui, TrainingUiAction.OverrideRecommendation(4))
        assertEquals(4, ui.userOverriddenTier)
        ui = TrainingUiReducer.reduce(ui, TrainingUiAction.SkipCurrentBlock)
        assertEquals(BlockStatus.SKIPPED, ui.plan.blocks[0].status)

        val events = List(3) { i ->
            AdaptiveResultEvent(
                sessionId = "s$i",
                fingerprint = "fp$i",
                cohortKey = cohort(2),
                completed = true,
                failed = false,
                assisted = false,
                continuedAfterFail = false,
                isTutorial = false,
                interrupted = false,
                activeMs = 5_000L + i * 1000L,
                attempts = 10,
                correct = 8,
                finishedAtEpochMs = 1_700_000_000_000L,
            )
        }
        val cards = ProgressDashboardBuilder.buildCards(events)
        assertEquals(1, cards.size)
        assertTrue(cards[0].insufficientData) // 3 < 5

        assertTrue(CopyAndPrivacyAudit.findViolations(listOf("Track your practice progress")).isEmpty())
        assertTrue(CopyAndPrivacyAudit.findViolations(listOf("Boost your IQ score")).isNotEmpty())
        assertTrue(CopyAndPrivacyAudit.findViolations(listOf("تحسين نسبة ذكاء طفلك")).isNotEmpty())
    }

    @Test
    fun m6_01_and_m6_02_xpLedgerMasteryAndAchievements() {
        var ledger = XpLedger()
        val entry = XpEntry("rk1", "s1", 120, 1, 1000L)
        val (l1, added1) = ledger.grant(entry)
        val (l2, added2) = l1.grant(entry)
        assertTrue(added1)
        assertFalse(added2)
        assertEquals(120, l2.totalXp)
        assertEquals("PRACTICE_APPRENTICE", l2.rankTitle)
        assertEquals(0, l2.reset().totalXp)

        val req = MasteryRequirement(GameId("code_breaker"), "deduction", 2)
        var mastery = MasteryRecord(GameId("code_breaker"), "deduction")
        mastery = mastery.recordCompletion("fp1", 1000L, 1)
        assertFalse(mastery.isMastered(req))
        mastery = mastery.recordCompletion("fp2", 2000L, 3)
        assertTrue(mastery.isMastered(req))

        val unlocks = AchievementEngine.evaluate(
            definitions = listOf(AchievementDefinition("first_3", "ach_3", 3, 2)),
            alreadyUnlocked = emptySet(),
            verifiedCompletions = 3,
            uniqueGamesPlayed = 2,
            nowEpochMs = 5000L,
        )
        assertEquals(1, unlocks.size)
        assertTrue(AchievementEngine.isNodeUnlocked(SkillTreeNode("n2", setOf("n1"), 1), setOf("n1"), 1))
        assertFalse(AchievementEngine.isNodeUnlocked(SkillTreeNode("n2", setOf("n1"), 1), emptySet(), 1))
    }

    @Test
    fun m6_03_and_m6_04_specialAndAdventureModes() {
        assertFalse(SpecialModeRulesFactory.createRules(SpecialModeKind.NO_HINT).hintsAllowed)
        assertEquals("blind", SpecialModeRulesFactory.createRules(SpecialModeKind.BLIND).modeId)

        val ghost = GhostRunRecord(GameId("tower_of_hanoi"), "fp1", 30_000L, listOf(10_000L, 20_000L, 30_000L))
        assertEquals(-2_000L, ghost.compareDeltaMs(8_000L, 1))
        assertNull(ghost.compareDeltaMs(5_000L, 5))

        var survival = SurvivalRunState("run1", livesRemaining = 2)
        survival = survival.onStageCleared().onMistake().onMistake()
        assertFalse(survival.isActive)
        assertEquals(1, survival.stagesCleared)

        val graph = AdventureGraph(
            nodes = mapOf(
                "start" to AdventureNode("start", GameId("code_breaker"), "EASY", nextNodeIds = listOf("boss")),
                "boss" to AdventureNode("boss", GameId("tower_of_hanoi"), "HARD", isBoss = true),
            ),
            startNodeId = "start",
        )
        assertEquals(setOf("start", "boss"), graph.reachableFromStart())

        val custom = CustomModeConfig("c1", GameId("nonogram"), size = 7, mistakeLimit = 3, allowHints = false, timeLimitSec = 300)
        assertEquals("custom_7_3_nh", custom.asCohortModeId())
    }
}
