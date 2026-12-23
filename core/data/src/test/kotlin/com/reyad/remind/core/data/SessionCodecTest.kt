package com.reyad.remind.core.data

import com.reyad.remind.core.data.codec.CellDeltaPayload
import com.reyad.remind.core.data.codec.SessionCodec
import com.reyad.remind.core.data.codec.SudokuStatePayload
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.SessionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionCodecTest {
    @Test
    fun `rules snapshot roundtrips and rejects unsupported version or malformed json`() {
        val rules = SessionRules(
            modeId = "classic",
            checkPolicy = CheckPolicy.SOLUTION,
            mistakeLimit = 3,
            autoCleanNotes = true,
            hintsAllowed = true,
        )
        val encoded = SessionCodec.encodeRules(rules)
        val decoded = SessionCodec.decodeRules(encoded, SessionCodec.CURRENT_VERSION)
        assertEquals(DecodeResult.Valid(rules), decoded)

        assertTrue(SessionCodec.decodeRules(encoded, 99) is DecodeResult.UnsupportedVersion)
        assertTrue(SessionCodec.decodeRules("{bad json", SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)
        assertTrue(
            SessionCodec.decodeRules(
                encoded.replace("\"SOLUTION\"", "\"NO_SUCH_POLICY\""),
                SessionCodec.CURRENT_VERSION,
            ) is DecodeResult.Invalid,
        )
    }

    @Test
    fun `sudoku state payload roundtrips and validates shape and bounds`() {
        val state = SudokuStatePayload(
            size = 4,
            givens = List(16) { if (it < 4) it + 1 else 0 },
            solution = listOf(1, 2, 3, 4, 3, 4, 1, 2, 2, 1, 4, 3, 4, 3, 2, 1),
            board = List(16) { if (it < 5) (it % 4) + 1 else 0 },
            notesBits = List(16) { if (it == 6) 0b0101 else 0 },
            selectedCell = 6,
            historyCursor = 2,
            outcome = "ACTIVE",
            moveCount = 2,
            mistakes = 1,
            attempts = 2,
            correctAttempts = 1,
            continuedAfterFail = false,
            hintRequests = 1,
            assisted = true,
            nextHintSequenceId = 2L,
        )
        val encoded = SessionCodec.encodeState(state)
        assertEquals(DecodeResult.Valid(state), SessionCodec.decodeState(encoded, SessionCodec.CURRENT_VERSION))
        assertTrue(SessionCodec.decodeState(encoded, 2) is DecodeResult.UnsupportedVersion)
        assertTrue(SessionCodec.decodeState("not json", SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)

        val badSize = SessionCodec.encodeState(state.copy(size = 5))
        assertTrue(SessionCodec.decodeState(badSize, SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)

        val badLen = SessionCodec.encodeState(state.copy(board = listOf(1, 2)))
        assertTrue(SessionCodec.decodeState(badLen, SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)

        val badSelected = SessionCodec.encodeState(state.copy(selectedCell = 99))
        assertTrue(SessionCodec.decodeState(badSelected, SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)

        val badCounters = SessionCodec.encodeState(state.copy(mistakes = -1))
        assertTrue(SessionCodec.decodeState(badCounters, SessionCodec.CURRENT_VERSION) is DecodeResult.Invalid)
    }

    @Test
    fun `cell deltas roundtrip and reject unsupported version`() {
        val deltas = listOf(
            CellDeltaPayload(cell = 0, beforeValue = 0, afterValue = 1, beforeNotesBits = 0b11, afterNotesBits = 0),
            CellDeltaPayload(cell = 1, beforeValue = 0, afterValue = 0, beforeNotesBits = 0b101, afterNotesBits = 0b100),
        )
        val encoded = SessionCodec.encodeDeltas(deltas)
        assertEquals(DecodeResult.Valid(deltas), SessionCodec.decodeDeltas(encoded, SessionCodec.CURRENT_VERSION))
        assertTrue(SessionCodec.decodeDeltas(encoded, 0) is DecodeResult.UnsupportedVersion)
    }
}
