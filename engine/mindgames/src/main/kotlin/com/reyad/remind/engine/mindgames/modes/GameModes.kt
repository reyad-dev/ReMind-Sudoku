package com.reyad.remind.engine.mindgames.modes

import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.core.model.GameId

/** Special challenge modes with fixed rules and separate scoring cohorts (M6-03). */
public enum class SpecialModeKind {
    STANDARD,
    NO_HINT,
    BLIND,
    GHOST,
}

public object SpecialModeRulesFactory {
    public fun createRules(mode: SpecialModeKind): SessionRules = when (mode) {
        SpecialModeKind.STANDARD -> SessionRules(
            modeId = "standard",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = null,
            autoCleanNotes = true,
            hintsAllowed = true,
        )
        SpecialModeKind.NO_HINT -> SessionRules(
            modeId = "no_hint",
            checkPolicy = CheckPolicy.RULES,
            mistakeLimit = null,
            autoCleanNotes = false,
            hintsAllowed = false,
        )
        SpecialModeKind.BLIND -> SessionRules(
            modeId = "blind",
            checkPolicy = CheckPolicy.OFF,
            mistakeLimit = null,
            autoCleanNotes = false,
            hintsAllowed = false,
        )
        SpecialModeKind.GHOST -> SessionRules(
            modeId = "ghost_personal",
            checkPolicy = CheckPolicy.RULES,
            mistakeLimit = null,
            autoCleanNotes = false,
            hintsAllowed = false,
        )
    }
}

/** Personal-only ghost run checkpoint timestamps (no external leaderboard). */
public data class GhostRunRecord(
    val gameId: GameId,
    val fingerprint: String,
    val completionMs: Long,
    val checkpointTimesMs: List<Long>,
) {
    init {
        require(completionMs >= 0L) { "completionMs must be non-negative" }
        require(checkpointTimesMs == checkpointTimesMs.sorted()) { "checkpointTimesMs must be monotonic" }
    }

    public fun compareDeltaMs(currentElapsedMs: Long, completedCheckpoints: Int): Long? {
        val idx = completedCheckpoints - 1
        if (idx !in checkpointTimesMs.indices) return null
        return currentElapsedMs - checkpointTimesMs[idx]
    }
}

/** Survival run state (M6-04). Separate scoring, zero paid gates. */
public data class SurvivalRunState(
    val runId: String,
    val livesRemaining: Int,
    val stagesCleared: Int = 0,
    val isActive: Boolean = true,
) {
    public fun onStageCleared(): SurvivalRunState =
        if (!isActive) this else copy(stagesCleared = stagesCleared + 1)

    public fun onMistake(): SurvivalRunState {
        if (!isActive) return this
        val nextLives = (livesRemaining - 1).coerceAtLeast(0)
        return copy(livesRemaining = nextLives, isActive = nextLives > 0)
    }
}

public data class AdventureNode(
    val nodeId: String,
    val gameId: GameId,
    val difficultyId: String,
    val isBoss: Boolean = false,
    val nextNodeIds: List<String> = emptyList(),
)

/** Validated adventure level graph (acyclic, no paid gates) (M6-04). */
public class AdventureGraph(public val nodes: Map<String, AdventureNode>, public val startNodeId: String) {
    init {
        require(startNodeId in nodes) { "startNodeId missing from graph" }
        for (node in nodes.values) {
            for (next in node.nextNodeIds) {
                require(next in nodes) { "Edge points to missing node: $next" }
            }
        }
        require(!hasCycle()) { "AdventureGraph must be acyclic" }
    }

    public fun reachableFromStart(): Set<String> {
        val visited = mutableSetOf<String>()
        val stack = ArrayDeque<String>()
        stack.add(startNodeId)
        while (stack.isNotEmpty()) {
            val cur = stack.removeLast()
            if (visited.add(cur)) {
                nodes[cur]?.nextNodeIds?.forEach { stack.add(it) }
            }
        }
        return visited
    }

    private fun hasCycle(): Boolean {
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun dfs(id: String): Boolean {
            if (id in visiting) return true
            if (id in visited) return false
            visiting.add(id)
            for (next in nodes[id]?.nextNodeIds.orEmpty()) {
                if (dfs(next)) return true
            }
            visiting.remove(id)
            visited.add(id)
            return false
        }
        return nodes.keys.any { dfs(it) }
    }
}

/** Custom user-configured local mode (M6-04). Separate cohort key. */
public data class CustomModeConfig(
    val configId: String,
    val gameId: GameId,
    val size: Int,
    val mistakeLimit: Int?,
    val allowHints: Boolean,
    val timeLimitSec: Int?,
) {
    init {
        require(configId.isNotBlank()) { "configId is blank" }
        require(size > 0) { "size must be positive" }
        require(mistakeLimit == null || mistakeLimit > 0) { "mistakeLimit must be positive" }
        require(timeLimitSec == null || timeLimitSec > 0) { "timeLimitSec must be positive" }
    }

    public fun asCohortModeId(): String = "custom_${size}_${mistakeLimit ?: "u"}_${if (allowHints) "h" else "nh"}"
}
