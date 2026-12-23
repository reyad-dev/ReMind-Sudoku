package com.reyad.remind.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PuzzleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(puzzle: PuzzleEntity)

    @Query("SELECT * FROM puzzle WHERE id = :id")
    suspend fun getById(id: String): PuzzleEntity?

    @Query(
        "SELECT * FROM puzzle WHERE gameId = :gameId AND rulesetId = :rulesetId AND fingerprint = :fingerprint LIMIT 1",
    )
    suspend fun findByFingerprint(gameId: String, rulesetId: String, fingerprint: String): PuzzleEntity?
}

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(session: SessionEntity)

    @Query("SELECT * FROM session WHERE id = :id")
    fun observeById(id: String): Flow<SessionEntity?>

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun getById(id: String): SessionEntity?

    @Query(
        """
        UPDATE session
        SET status = :status,
            stateJson = :stateJson,
            codecVersion = :codecVersion,
            revision = :newRevision,
            activeMs = :activeMs,
            activeCheckpointAt = :activeCheckpointAt,
            mistakes = :mistakes,
            hintRequests = :hintRequests,
            attempts = :attempts,
            correctAttempts = :correctAttempts,
            assisted = :assisted,
            continuedAfterFail = :continuedAfterFail,
            updatedAt = :updatedAt,
            finishedAt = :finishedAt
        WHERE id = :id AND revision = :expectedRevision
        """,
    )
    suspend fun updateIfRevisionMatches(
        id: String,
        expectedRevision: Long,
        newRevision: Long,
        status: String,
        stateJson: String,
        codecVersion: Int,
        activeMs: Long,
        activeCheckpointAt: Long,
        mistakes: Int,
        hintRequests: Int,
        attempts: Int,
        correctAttempts: Int,
        assisted: Boolean,
        continuedAfterFail: Boolean,
        updatedAt: Long,
        finishedAt: Long?,
    ): Int
}

@Dao
interface ActiveSlotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: ActiveSlotEntity)

    @Query("SELECT * FROM active_slot WHERE slotKey = :slotKey")
    suspend fun getByKey(slotKey: String): ActiveSlotEntity?

    @Query("DELETE FROM active_slot WHERE slotKey = :slotKey")
    suspend fun deleteByKey(slotKey: String)

    @Query("DELETE FROM active_slot WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)
}

@Dao
interface MoveDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(move: MoveEntity)

    @Query("SELECT * FROM move WHERE sessionId = :sessionId ORDER BY sequence ASC")
    suspend fun getForSession(sessionId: String): List<MoveEntity>

    @Query("DELETE FROM move WHERE sessionId = :sessionId AND sequence >= :fromSequence")
    suspend fun deleteFromSequence(sessionId: String, fromSequence: Int)
}

@Dao
interface ResultDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(result: ResultEntity): Long

    @Query("SELECT * FROM result WHERE sessionId = :sessionId")
    suspend fun getBySessionId(sessionId: String): ResultEntity?

    @Query("SELECT * FROM result ORDER BY finishedAt DESC")
    suspend fun getAll(): List<ResultEntity>

    @Query("SELECT * FROM result WHERE cohortKey = :cohortKey ORDER BY finishedAt DESC")
    suspend fun getByCohort(cohortKey: String): List<ResultEntity>

    @Query("SELECT DISTINCT cohortKey FROM result ORDER BY cohortKey ASC")
    suspend fun getCohorts(): List<String>
}

@Dao
interface DailyDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(daily: DailyEntity): Long

    @Query("SELECT * FROM daily WHERE utcDate = :utcDate AND challengeVersion = :version LIMIT 1")
    suspend fun getByDate(utcDate: String, version: Int): DailyEntity?

    @Query("SELECT * FROM daily ORDER BY utcDate DESC")
    suspend fun getAll(): List<DailyEntity>

    /** Credits a daily challenge once only if it has not been credited yet. */
    @Query(
        """
        UPDATE daily
        SET creditedSessionId = :sessionId, completedAt = :completedAt
        WHERE utcDate = :utcDate AND challengeVersion = :version AND creditedSessionId IS NULL
        """,
    )
    suspend fun creditOnce(utcDate: String, version: Int, sessionId: String, completedAt: Long): Int
}

@Dao
interface MindGameResultDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(result: MindGameResultEntity): Long

    @Query("SELECT * FROM mind_game_result WHERE gameId = :gameId ORDER BY finishedAt DESC")
    suspend fun getForGame(gameId: String): List<MindGameResultEntity>

    @Query("SELECT * FROM mind_game_result ORDER BY finishedAt DESC")
    suspend fun getAll(): List<MindGameResultEntity>

    @Query("SELECT * FROM mind_game_result ORDER BY finishedAt ASC")
    fun observeAll(): Flow<List<MindGameResultEntity>>

    @Query("SELECT COUNT(*) FROM mind_game_result WHERE completed = 1")
    suspend fun countCompleted(): Int
}
