package com.reyad.remind.core.data.codec

import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.SessionRules
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RulesSnapshotPayload(
    val modeId: String,
    val checkPolicy: String,
    val mistakeLimit: Int?,
    val autoCleanNotes: Boolean,
    val hintsAllowed: Boolean,
)

@Serializable
data class CellDeltaPayload(
    val cell: Int,
    val beforeValue: Int,
    val afterValue: Int,
    val beforeNotesBits: Int,
    val afterNotesBits: Int,
)

@Serializable
data class SudokuStatePayload(
    val size: Int,
    val givens: List<Int>,
    val solution: List<Int>,
    val board: List<Int>,
    val notesBits: List<Int>,
    val selectedCell: Int?,
    val historyCursor: Int,
    val outcome: String,
    val moveCount: Int,
    val mistakes: Int,
    val attempts: Int,
    val correctAttempts: Int,
    val continuedAfterFail: Boolean,
    val hintRequests: Int,
    val assisted: Boolean,
    val nextHintSequenceId: Long,
)

/** Versioned JSON codec for session rules, Sudoku state snapshots, and move deltas. */
object SessionCodec {
    const val CURRENT_VERSION: Int = 1

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun encodeRules(rules: SessionRules): String = json.encodeToString(
        RulesSnapshotPayload.serializer(),
        RulesSnapshotPayload(
            modeId = rules.modeId,
            checkPolicy = rules.checkPolicy.name,
            mistakeLimit = rules.mistakeLimit,
            autoCleanNotes = rules.autoCleanNotes,
            hintsAllowed = rules.hintsAllowed,
        ),
    )

    fun decodeRules(payload: String, version: Int): DecodeResult<SessionRules> {
        if (version != CURRENT_VERSION) return DecodeResult.UnsupportedVersion(version)
        return try {
            val decoded = json.decodeFromString(RulesSnapshotPayload.serializer(), payload)
            val policy = CheckPolicy.valueOf(decoded.checkPolicy)
            DecodeResult.Valid(
                SessionRules(
                    modeId = decoded.modeId,
                    checkPolicy = policy,
                    mistakeLimit = decoded.mistakeLimit,
                    autoCleanNotes = decoded.autoCleanNotes,
                    hintsAllowed = decoded.hintsAllowed,
                ),
            )
        } catch (e: IllegalArgumentException) {
            DecodeResult.Invalid("Invalid rules snapshot: ${e.message}")
        }
    }

    fun encodeState(state: SudokuStatePayload): String =
        json.encodeToString(SudokuStatePayload.serializer(), state)

    fun decodeState(payload: String, version: Int): DecodeResult<SudokuStatePayload> {
        if (version != CURRENT_VERSION) return DecodeResult.UnsupportedVersion(version)
        return try {
            val decoded = json.decodeFromString(SudokuStatePayload.serializer(), payload)
            val cellCount = decoded.size * decoded.size
            when {
                decoded.size !in listOf(4, 6, 9, 12, 16) ->
                    DecodeResult.Invalid("Unsupported board size: ${decoded.size}")
                decoded.givens.size != cellCount ||
                    decoded.solution.size != cellCount ||
                    decoded.board.size != cellCount ||
                    decoded.notesBits.size != cellCount ->
                    DecodeResult.Invalid("Payload array lengths do not match ${decoded.size}x${decoded.size}")
                decoded.historyCursor < 0 ->
                    DecodeResult.Invalid("Negative historyCursor: ${decoded.historyCursor}")
                decoded.selectedCell != null && decoded.selectedCell !in 0 until cellCount ->
                    DecodeResult.Invalid("selectedCell out of bounds: ${decoded.selectedCell}")
                decoded.mistakes < 0 || decoded.attempts < 0 || decoded.correctAttempts < 0 ->
                    DecodeResult.Invalid("Negative counters in state payload")
                else -> DecodeResult.Valid(decoded)
            }
        } catch (e: IllegalArgumentException) {
            DecodeResult.Invalid("Invalid state payload: ${e.message}")
        }
    }

    fun encodeDeltas(deltas: List<CellDeltaPayload>): String =
        json.encodeToString(kotlinx.serialization.builtins.ListSerializer(CellDeltaPayload.serializer()), deltas)

    fun decodeDeltas(payload: String, version: Int): DecodeResult<List<CellDeltaPayload>> {
        if (version != CURRENT_VERSION) return DecodeResult.UnsupportedVersion(version)
        return try {
            DecodeResult.Valid(
                json.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(CellDeltaPayload.serializer()),
                    payload,
                ),
            )
        } catch (e: IllegalArgumentException) {
            DecodeResult.Invalid("Invalid deltas payload: ${e.message}")
        }
    }
}
