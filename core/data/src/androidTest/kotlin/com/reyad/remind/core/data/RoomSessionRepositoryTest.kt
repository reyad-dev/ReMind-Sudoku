package com.reyad.remind.core.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.reyad.remind.core.data.codec.SessionCodec
import com.reyad.remind.core.data.db.MoveEntity
import com.reyad.remind.core.data.db.PuzzleEntity
import com.reyad.remind.core.data.db.ReMindDatabase
import com.reyad.remind.core.data.db.SessionEntity
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.SessionRules
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomSessionRepositoryTest {
    private lateinit var db: ReMindDatabase
    private lateinit var repo: RoomSessionRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, ReMindDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomSessionRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun samplePuzzle(id: String = "p1", fingerprint: String = "fp1") = PuzzleEntity(
        id = id,
        gameId = "sudoku",
        rulesetId = "classic",
        size = 9,
        difficultyId = "easy",
        generatorVersion = 1,
        difficultyVersion = 1,
        seed = 42L,
        fingerprint = fingerprint,
        givensPayload = "[]",
        solutionPayload = "[]",
        traceMeta = "{}",
        createdAt = 1000L,
    )

    private fun sampleSession(id: String = "s1", puzzleId: String = "p1") = SessionEntity(
        id = id,
        puzzleId = puzzleId,
        gameId = "sudoku",
        modeId = "classic",
        status = "ACTIVE",
        rulesSnapshotJson = SessionCodec.encodeRules(
            SessionRules("classic", CheckPolicy.SOLUTION, 3, true, true),
        ),
        stateJson = "{\"step\":0}",
        codecVersion = SessionCodec.CURRENT_VERSION,
        revision = 0L,
        activeMs = 0L,
        activeCheckpointAt = 1000L,
        mistakes = 0,
        hintRequests = 0,
        attempts = 0,
        correctAttempts = 0,
        assisted = false,
        continuedAfterFail = false,
        createdAt = 1000L,
        updatedAt = 1000L,
        finishedAt = null,
    )

    private fun update(stateJson: String, updatedAt: Long = 2000L) = SessionUpdate(
        status = "ACTIVE",
        stateJson = stateJson,
        codecVersion = SessionCodec.CURRENT_VERSION,
        activeMs = 5000L,
        activeCheckpointAt = updatedAt,
        mistakes = 0,
        hintRequests = 0,
        attempts = 1,
        correctAttempts = 1,
        assisted = false,
        continuedAfterFail = false,
        updatedAt = updatedAt,
    )

    @Test
    fun createAndCommitRoundtripAndActiveSlot() = runBlocking<Unit> {
        repo.createSession(samplePuzzle(), sampleSession(), slotKey = "sudoku/classic/9")
        val slot = repo.getActiveSlot("sudoku/classic/9")
        assertNotNull(slot)
        assertEquals("s1", slot!!.sessionId)

        val move = MoveEntity("s1", sequence = 0, "[]", "[]", "PLACE", true, 2000L)
        val result = repo.commitAction("s1", expectedRevision = 0L, update = update("{\"step\":1}"), move = move)
        assertTrue(result is CommitResult.Committed)
        val committed = (result as CommitResult.Committed).session
        assertEquals(1L, committed.revision)
        assertEquals("{\"step\":1}", committed.stateJson)
        assertEquals(1, repo.getMoves("s1").size)
    }

    @Test
    fun staleRevisionIsRejectedAndPreservesCommittedState() = runBlocking<Unit> {
        repo.createSession(samplePuzzle(), sampleSession(), slotKey = "sudoku/classic/9")
        val r1 = repo.commitAction("s1", expectedRevision = 0L, update = update("{\"step\":1}"))
        assertTrue(r1 is CommitResult.Committed)

        val stale = repo.commitAction("s1", expectedRevision = 0L, update = update("{\"step\":99}"))
        assertTrue(stale is CommitResult.RevisionConflict)
        val conflict = stale as CommitResult.RevisionConflict
        assertEquals(0L, conflict.expected)
        assertEquals(1L, conflict.actual)

        val persisted = repo.getSession("s1")!!
        assertEquals(1L, persisted.revision)
        assertEquals("{\"step\":1}", persisted.stateJson)
    }

    @Test
    fun writeFailureRollsBackSessionUpdateAndPreservesCommittedState() = runBlocking<Unit> {
        repo.createSession(samplePuzzle(), sampleSession(), slotKey = "sudoku/classic/9")
        val firstMove = MoveEntity("s1", sequence = 0, "[]", "[]", "PLACE", true, 2000L)
        val r1 = repo.commitAction("s1", expectedRevision = 0L, update = update("{\"step\":1}"), move = firstMove)
        assertTrue(r1 is CommitResult.Committed)

        // Duplicate PK (sessionId="s1", sequence=0) causes move insert to ABORT inside transaction.
        val duplicateMove = MoveEntity("s1", sequence = 0, "[]", "[]", "PLACE", true, 3000L)
        var failed = false
        try {
            repo.commitAction("s1", expectedRevision = 1L, update = update("{\"step\":2}"), move = duplicateMove)
        } catch (_: Exception) {
            failed = true
        }
        assertTrue("Expected write failure to throw", failed)

        val persisted = repo.getSession("s1")!!
        assertEquals(1L, persisted.revision)
        assertEquals("{\"step\":1}", persisted.stateJson)
        assertEquals(1, repo.getMoves("s1").size)
    }

    @Test
    fun finalizeSessionCreditsOnceClearsSlotAndRejectsInvalidBoard() = runBlocking<Unit> {
        repo.createSession(samplePuzzle(), sampleSession(), slotKey = "sudoku/classic/9")

        // Cannot finalize an unvalidated board.
        val invalid = repo.finalizeSession(
            sessionId = "s1",
            expectedRevision = 0L,
            finalUpdate = update("{\"step\":1}"),
            cohortKey = "sudoku/classic/9/easy",
            scoringVersion = 1,
            finishedAt = 5000L,
            validatedCompleted = false,
        )
        assertTrue(invalid is FinalizeResult.InvalidState)

        // First valid finalization succeeds and clears active slot.
        val ok = repo.finalizeSession(
            sessionId = "s1",
            expectedRevision = 0L,
            finalUpdate = update("{\"step\":1}"),
            cohortKey = "sudoku/classic/9/easy",
            scoringVersion = 1,
            finishedAt = 5000L,
            validatedCompleted = true,
        )
        assertTrue(ok is FinalizeResult.Finalized)
        assertEquals(null, repo.getActiveSlot("sudoku/classic/9"))
        assertEquals("COMPLETED", repo.getSession("s1")!!.status)

        // Double completion returns AlreadyFinalized instead of crediting twice.
        val duplicate = repo.finalizeSession(
            sessionId = "s1",
            expectedRevision = 1L,
            finalUpdate = update("{\"step\":1}"),
            cohortKey = "sudoku/classic/9/easy",
            scoringVersion = 1,
            finishedAt = 6000L,
            validatedCompleted = true,
        )
        assertTrue(duplicate is FinalizeResult.AlreadyFinalized)
    }
}
