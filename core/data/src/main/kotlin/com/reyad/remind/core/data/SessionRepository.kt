package com.reyad.remind.core.data

import androidx.room.withTransaction
import com.reyad.remind.core.data.db.ActiveSlotEntity
import com.reyad.remind.core.data.db.MoveEntity
import com.reyad.remind.core.data.db.PuzzleEntity
import com.reyad.remind.core.data.db.ReMindDatabase
import com.reyad.remind.core.data.db.ResultEntity
import com.reyad.remind.core.data.db.SessionEntity
import kotlinx.coroutines.flow.Flow

sealed interface CommitResult {
    data class Committed(val session: SessionEntity) : CommitResult
    data class RevisionConflict(val expected: Long, val actual: Long?) : CommitResult
}

sealed interface FinalizeResult {
    data class Finalized(val session: SessionEntity, val result: ResultEntity) : FinalizeResult
    data class AlreadyFinalized(val result: ResultEntity) : FinalizeResult
    data class RevisionConflict(val expected: Long, val actual: Long?) : FinalizeResult
    data class InvalidState(val reason: String) : FinalizeResult
}

data class SessionUpdate(
    val status: String,
    val stateJson: String,
    val codecVersion: Int,
    val activeMs: Long,
    val activeCheckpointAt: Long,
    val mistakes: Int,
    val hintRequests: Int,
    val attempts: Int,
    val correctAttempts: Int,
    val assisted: Boolean,
    val continuedAfterFail: Boolean,
    val updatedAt: Long,
    val finishedAt: Long? = null,
)

interface SessionRepository {
    fun observeSession(id: String): Flow<SessionEntity?>
    suspend fun getSession(id: String): SessionEntity?
    suspend fun getPuzzle(id: String): PuzzleEntity?
    suspend fun getActiveSlot(slotKey: String): ActiveSlotEntity?
    suspend fun getMoves(sessionId: String): List<MoveEntity>
    suspend fun getResult(sessionId: String): ResultEntity?
    suspend fun createSession(puzzle: PuzzleEntity, session: SessionEntity, slotKey: String)
    suspend fun commitAction(
        sessionId: String,
        expectedRevision: Long,
        update: SessionUpdate,
        truncateMovesFrom: Int? = null,
        move: MoveEntity? = null,
    ): CommitResult
    suspend fun finalizeSession(
        sessionId: String,
        expectedRevision: Long,
        finalUpdate: SessionUpdate,
        cohortKey: String,
        scoringVersion: Int,
        finishedAt: Long,
        validatedCompleted: Boolean,
    ): FinalizeResult
    suspend fun abandonAndClearSlot(
        sessionId: String,
        slotKey: String,
        updatedAt: Long,
    )
}

class RoomSessionRepository(
    private val database: ReMindDatabase,
) : SessionRepository {
    private val puzzleDao = database.puzzleDao()
    private val sessionDao = database.sessionDao()
    private val activeSlotDao = database.activeSlotDao()
    private val moveDao = database.moveDao()
    private val resultDao = database.resultDao()

    override fun observeSession(id: String): Flow<SessionEntity?> = sessionDao.observeById(id)

    override suspend fun getSession(id: String): SessionEntity? = sessionDao.getById(id)

    override suspend fun getPuzzle(id: String): PuzzleEntity? = puzzleDao.getById(id)

    override suspend fun getActiveSlot(slotKey: String): ActiveSlotEntity? = activeSlotDao.getByKey(slotKey)

    override suspend fun getMoves(sessionId: String): List<MoveEntity> = moveDao.getForSession(sessionId)

    override suspend fun getResult(sessionId: String): ResultEntity? = resultDao.getBySessionId(sessionId)

    override suspend fun createSession(puzzle: PuzzleEntity, session: SessionEntity, slotKey: String) {
        database.withTransaction {
            val existing = puzzleDao.findByFingerprint(puzzle.gameId, puzzle.rulesetId, puzzle.fingerprint)
            val resolvedPuzzleId = if (existing == null) {
                puzzleDao.insert(puzzle)
                puzzle.id
            } else {
                existing.id
            }
            val toInsert = if (session.puzzleId == resolvedPuzzleId) {
                session
            } else {
                session.copy(puzzleId = resolvedPuzzleId)
            }
            sessionDao.insert(toInsert)
            activeSlotDao.upsert(ActiveSlotEntity(slotKey = slotKey, sessionId = toInsert.id))
        }
    }

    override suspend fun commitAction(
        sessionId: String,
        expectedRevision: Long,
        update: SessionUpdate,
        truncateMovesFrom: Int?,
        move: MoveEntity?,
    ): CommitResult = database.withTransaction {
        val current = sessionDao.getById(sessionId)
            ?: return@withTransaction CommitResult.RevisionConflict(expectedRevision, null)
        if (current.revision != expectedRevision) {
            return@withTransaction CommitResult.RevisionConflict(expectedRevision, current.revision)
        }
        val newRevision = expectedRevision + 1L
        val rowsUpdated = sessionDao.updateIfRevisionMatches(
            id = sessionId,
            expectedRevision = expectedRevision,
            newRevision = newRevision,
            status = update.status,
            stateJson = update.stateJson,
            codecVersion = update.codecVersion,
            activeMs = update.activeMs,
            activeCheckpointAt = update.activeCheckpointAt,
            mistakes = update.mistakes,
            hintRequests = update.hintRequests,
            attempts = update.attempts,
            correctAttempts = update.correctAttempts,
            assisted = update.assisted,
            continuedAfterFail = update.continuedAfterFail,
            updatedAt = update.updatedAt,
            finishedAt = update.finishedAt,
        )
        if (rowsUpdated != 1) {
            val actual = sessionDao.getById(sessionId)?.revision
            return@withTransaction CommitResult.RevisionConflict(expectedRevision, actual)
        }
        if (truncateMovesFrom != null) {
            moveDao.deleteFromSequence(sessionId, truncateMovesFrom)
        }
        if (move != null) {
            moveDao.insert(move)
        }
        val committed = sessionDao.getById(sessionId)!!
        CommitResult.Committed(committed)
    }

    override suspend fun finalizeSession(
        sessionId: String,
        expectedRevision: Long,
        finalUpdate: SessionUpdate,
        cohortKey: String,
        scoringVersion: Int,
        finishedAt: Long,
        validatedCompleted: Boolean,
    ): FinalizeResult = database.withTransaction {
        if (!validatedCompleted) {
            return@withTransaction FinalizeResult.InvalidState(
                "Cannot finalize a result unless the board is validly completed",
            )
        }
        val existingResult = resultDao.getBySessionId(sessionId)
        if (existingResult != null) {
            return@withTransaction FinalizeResult.AlreadyFinalized(existingResult)
        }
        val current = sessionDao.getById(sessionId)
            ?: return@withTransaction FinalizeResult.RevisionConflict(expectedRevision, null)
        if (current.revision != expectedRevision) {
            return@withTransaction FinalizeResult.RevisionConflict(expectedRevision, current.revision)
        }
        val newRevision = expectedRevision + 1L
        val rowsUpdated = sessionDao.updateIfRevisionMatches(
            id = sessionId,
            expectedRevision = expectedRevision,
            newRevision = newRevision,
            status = "COMPLETED",
            stateJson = finalUpdate.stateJson,
            codecVersion = finalUpdate.codecVersion,
            activeMs = finalUpdate.activeMs,
            activeCheckpointAt = finalUpdate.activeCheckpointAt,
            mistakes = finalUpdate.mistakes,
            hintRequests = finalUpdate.hintRequests,
            attempts = finalUpdate.attempts,
            correctAttempts = finalUpdate.correctAttempts,
            assisted = finalUpdate.assisted,
            continuedAfterFail = finalUpdate.continuedAfterFail,
            updatedAt = finishedAt,
            finishedAt = finishedAt,
        )
        if (rowsUpdated != 1) {
            val actual = sessionDao.getById(sessionId)?.revision
            return@withTransaction FinalizeResult.RevisionConflict(expectedRevision, actual)
        }
        val result = ResultEntity(
            sessionId = sessionId,
            puzzleId = current.puzzleId,
            cohortKey = cohortKey,
            completed = true,
            ranked = !finalUpdate.assisted && !finalUpdate.continuedAfterFail,
            activeMs = finalUpdate.activeMs,
            attempts = finalUpdate.attempts,
            correct = finalUpdate.correctAttempts,
            hints = finalUpdate.hintRequests,
            mistakes = finalUpdate.mistakes,
            assisted = finalUpdate.assisted,
            scoringVersion = scoringVersion,
            finishedAt = finishedAt,
        )
        val insertedId = resultDao.insertIgnore(result)
        if (insertedId == -1L) {
            val existing = resultDao.getBySessionId(sessionId)!!
            return@withTransaction FinalizeResult.AlreadyFinalized(existing)
        }
        activeSlotDao.deleteBySessionId(sessionId)
        val committed = sessionDao.getById(sessionId)!!
        FinalizeResult.Finalized(committed, result)
    }

    override suspend fun abandonAndClearSlot(
        sessionId: String,
        slotKey: String,
        updatedAt: Long,
    ) {
        database.withTransaction {
            val current = sessionDao.getById(sessionId)
            if (current != null && current.status != "COMPLETED") {
                sessionDao.updateIfRevisionMatches(
                    id = sessionId,
                    expectedRevision = current.revision,
                    newRevision = current.revision + 1L,
                    status = "ABANDONED",
                    stateJson = current.stateJson,
                    codecVersion = current.codecVersion,
                    activeMs = current.activeMs,
                    activeCheckpointAt = current.activeCheckpointAt,
                    mistakes = current.mistakes,
                    hintRequests = current.hintRequests,
                    attempts = current.attempts,
                    correctAttempts = current.correctAttempts,
                    assisted = current.assisted,
                    continuedAfterFail = current.continuedAfterFail,
                    updatedAt = updatedAt,
                    finishedAt = updatedAt,
                )
            }
            activeSlotDao.deleteByKey(slotKey)
        }
    }
}
