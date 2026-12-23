package com.reyad.remind.core.data

import com.reyad.remind.core.data.db.ResultEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressAndBackupTest {
    private fun result(
        id: String,
        cohort: String,
        activeMs: Long,
        attempts: Int,
        correct: Int,
        mistakes: Int,
        hints: Int,
        ranked: Boolean = true,
        completed: Boolean = true,
    ) = ResultEntity(
        sessionId = id,
        puzzleId = "p-$id",
        cohortKey = cohort,
        completed = completed,
        ranked = ranked,
        activeMs = activeMs,
        attempts = attempts,
        correct = correct,
        hints = hints,
        mistakes = mistakes,
        assisted = !ranked,
        scoringVersion = 1,
        finishedAt = 1000L,
    )

    @Test
    fun `empty results produce honest empty progress summary`() {
        val summary = ProgressCalculator.summarize(emptyList(), cohortKey = "sudoku/classic/9/easy")
        assertTrue(summary.isEmpty)
        assertEquals(0, summary.completedCount)
        assertNull(summary.medianActiveMs)
        assertNull(summary.accuracyPercent)
    }

    @Test
    fun `progress calculator filters by cohort and computes exact median and accuracy`() {
        val items = listOf(
            result("1", "easy", activeMs = 60_000, attempts = 10, correct = 9, mistakes = 1, hints = 0),
            result("2", "easy", activeMs = 120_000, attempts = 10, correct = 10, mistakes = 0, hints = 0),
            result("3", "easy", activeMs = 90_000, attempts = 20, correct = 15, mistakes = 5, hints = 2, ranked = false),
            result("4", "hard", activeMs = 500_000, attempts = 50, correct = 40, mistakes = 10, hints = 1),
        )
        val easy = ProgressCalculator.summarize(items, cohortKey = "easy")
        assertEquals(3, easy.completedCount)
        assertEquals(2, easy.rankedCount)
        assertEquals(90_000L, easy.medianActiveMs)
        assertEquals(85.0, easy.accuracyPercent!!, 0.001) // 34 / 40
        assertEquals(6, easy.totalMistakes)
        assertEquals(2, easy.totalHints)
    }

    @Test
    fun `backup codec roundtrips valid payload and rejects tampered, wrong header, wrong version, and empty`() {
        val raw = BackupCodec.encode(payloadJson = """{"sessions":[]}""", exportedAt = 123456L, appVersion = "0.1.0")
        val ok = BackupCodec.decodeAndValidate(raw.toByteArray(Charsets.UTF_8))
        assertTrue(ok is BackupValidationResult.Valid)
        assertEquals("""{"sessions":[]}""", (ok as BackupValidationResult.Valid).envelope.payloadJson)

        val tampered = raw.replace("[]", "[1]")
        val badChecksum = BackupCodec.decodeAndValidate(tampered.toByteArray(Charsets.UTF_8))
        assertTrue(badChecksum is BackupValidationResult.Invalid)

        val badHeader = raw.replace("remind-backup", "other-app")
        assertTrue(BackupCodec.decodeAndValidate(badHeader.toByteArray(Charsets.UTF_8)) is BackupValidationResult.Invalid)

        val badVersion = raw.replace(""""schemaVersion":1""", """"schemaVersion":99""")
        assertTrue(BackupCodec.decodeAndValidate(badVersion.toByteArray(Charsets.UTF_8)) is BackupValidationResult.Invalid)

        assertTrue(BackupCodec.decodeAndValidate(ByteArray(0)) is BackupValidationResult.Invalid)
    }
}
