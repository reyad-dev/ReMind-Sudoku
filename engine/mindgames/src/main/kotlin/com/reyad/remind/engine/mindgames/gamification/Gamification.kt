package com.reyad.remind.engine.mindgames.gamification

import com.reyad.remind.core.model.GameId

public data class XpEntry(
    val rewardKey: String,
    val sessionId: String,
    val xp: Int,
    val ruleVersion: Int,
    val grantedAtEpochMs: Long,
) {
    init {
        require(rewardKey.isNotBlank()) { "rewardKey is blank" }
        require(xp >= 0) { "xp must be non-negative" }
        require(ruleVersion > 0) { "ruleVersion must be positive" }
    }
}

/**
 * Versioned idempotent XP ledger (M6-01).
 * Rank represents practice progress ONLY — never IQ or intelligence.
 */
public data class XpLedger(
    val entries: Map<String, XpEntry> = emptyMap(),
    val ruleVersion: Int = RULE_VERSION,
) {
    public val totalXp: Int get() = entries.values.sumOf { it.xp }

    public val rankTitle: String
        get() = when {
            totalXp < 100 -> "PRACTICE_NOVICE"
            totalXp < 300 -> "PRACTICE_APPRENTICE"
            totalXp < 700 -> "PRACTICE_ADEPT"
            totalXp < 1500 -> "PRACTICE_SPECIALIST"
            else -> "PRACTICE_VETERAN"
        }

    public fun grant(entry: XpEntry): Pair<XpLedger, Boolean> {
        if (entry.rewardKey in entries) return this to false
        return copy(entries = entries + (entry.rewardKey to entry)) to true
    }

    public fun reset(): XpLedger = XpLedger(emptyMap(), ruleVersion)

    public companion object {
        public const val RULE_VERSION: Int = 1
    }
}

public data class MasteryRequirement(
    val gameId: GameId,
    val skillId: String,
    val requiredDistinctCompletions: Int,
)

public data class MasteryRecord(
    val gameId: GameId,
    val skillId: String,
    val qualifiedFingerprints: Set<String> = emptySet(),
    val stage: Int = 0,
    val lastPracticedAtEpochMs: Long? = null,
    val nextReviewAtEpochMs: Long? = null,
) {
    public fun isMastered(req: MasteryRequirement): Boolean =
        qualifiedFingerprints.size >= req.requiredDistinctCompletions

    public fun recordCompletion(fingerprint: String, nowEpochMs: Long, reviewIntervalDays: Int): MasteryRecord =
        copy(
            qualifiedFingerprints = qualifiedFingerprints + fingerprint,
            stage = if (fingerprint !in qualifiedFingerprints) stage + 1 else stage,
            lastPracticedAtEpochMs = nowEpochMs,
            nextReviewAtEpochMs = nowEpochMs + reviewIntervalDays * 86_400_000L,
        )
}

public data class AchievementDefinition(
    val achievementId: String,
    val titleKey: String,
    val requiredVerifiedCompletions: Int,
    val requiredUniqueGames: Int = 1,
)

public data class AchievementUnlock(
    val achievementId: String,
    val unlockedAtEpochMs: Long,
    val ruleVersion: Int,
)

public data class SkillTreeNode(
    val nodeId: String,
    val prerequisiteIds: Set<String> = emptySet(),
    val requiredCompletions: Int = 1,
)

/**
 * Achievement rules, skill tree and non-punitive goals (M6-02).
 * No streak penalties ever!
 */
public object AchievementEngine {
    public const val RULE_VERSION: Int = 1

    public fun evaluate(
        definitions: List<AchievementDefinition>,
        alreadyUnlocked: Set<String>,
        verifiedCompletions: Int,
        uniqueGamesPlayed: Int,
        nowEpochMs: Long,
    ): List<AchievementUnlock> = definitions.mapNotNull { def ->
        if (def.achievementId in alreadyUnlocked) return@mapNotNull null
        if (verifiedCompletions >= def.requiredVerifiedCompletions &&
            uniqueGamesPlayed >= def.requiredUniqueGames
        ) {
            AchievementUnlock(def.achievementId, nowEpochMs, RULE_VERSION)
        } else {
            null
        }
    }

    public fun isNodeUnlocked(
        node: SkillTreeNode,
        completedNodes: Set<String>,
        nodeCompletionCount: Int,
    ): Boolean = node.prerequisiteIds.all { it in completedNodes } &&
        nodeCompletionCount >= node.requiredCompletions
}
