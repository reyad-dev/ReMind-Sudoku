package com.reyad.remind.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "puzzle",
    indices = [
        Index(value = ["gameId", "rulesetId", "fingerprint"], unique = true),
    ],
)
data class PuzzleEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val rulesetId: String,
    val size: Int,
    val difficultyId: String,
    val generatorVersion: Int,
    val difficultyVersion: Int,
    val seed: Long,
    val fingerprint: String,
    val givensPayload: String,
    val solutionPayload: String,
    val traceMeta: String,
    val createdAt: Long,
)

@Entity(
    tableName = "session",
    foreignKeys = [
        ForeignKey(
            entity = PuzzleEntity::class,
            parentColumns = ["id"],
            childColumns = ["puzzleId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["status", "gameId"]),
        Index(value = ["puzzleId"]),
    ],
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val puzzleId: String,
    val gameId: String,
    val modeId: String,
    val status: String,
    val rulesSnapshotJson: String,
    val stateJson: String,
    val codecVersion: Int,
    val revision: Long,
    val activeMs: Long,
    val activeCheckpointAt: Long,
    val mistakes: Int,
    val hintRequests: Int,
    val attempts: Int,
    val correctAttempts: Int,
    val assisted: Boolean,
    val continuedAfterFail: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val finishedAt: Long?,
)

@Entity(
    tableName = "active_slot",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sessionId"], unique = true),
    ],
)
data class ActiveSlotEntity(
    @PrimaryKey val slotKey: String,
    val sessionId: String,
)

@Entity(
    tableName = "move",
    primaryKeys = ["sessionId", "sequence"],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MoveEntity(
    val sessionId: String,
    val sequence: Int,
    val beforeDeltaJson: String,
    val afterDeltaJson: String,
    val actionType: String,
    val applied: Boolean,
    val createdAt: Long,
)

@Entity(
    tableName = "result",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["cohortKey", "finishedAt"]),
    ],
)
data class ResultEntity(
    @PrimaryKey val sessionId: String,
    val puzzleId: String,
    val cohortKey: String,
    val completed: Boolean,
    val ranked: Boolean,
    val activeMs: Long,
    val attempts: Int,
    val correct: Int,
    val hints: Int,
    val mistakes: Int,
    val assisted: Boolean,
    val scoringVersion: Int,
    val finishedAt: Long,
)

@Entity(
    tableName = "daily",
    primaryKeys = ["utcDate", "challengeVersion"],
    indices = [
        Index(value = ["creditedSessionId"], unique = true),
    ],
)
data class DailyEntity(
    val utcDate: String,
    val challengeVersion: Int,
    val puzzleId: String,
    val creditedSessionId: String?,
    val completedAt: Long?,
)

@Entity(
    tableName = "mind_game_result",
    indices = [
        Index(value = ["gameId", "finishedAt"]),
    ],
)
data class MindGameResultEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val difficultyId: String,
    val completed: Boolean,
    val attempts: Int,
    val correct: Int,
    val mistakes: Int,
    val activeMs: Long,
    val finishedAt: Long,
)
