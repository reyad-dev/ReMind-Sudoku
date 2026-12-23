package com.reyad.remind.core.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

@Serializable
data class BackupEnvelope(
    val format: String,
    val schemaVersion: Int,
    val exportedAt: Long,
    val appVersion: String,
    val checksumSha256: String,
    val payloadJson: String,
)

sealed interface BackupValidationResult {
    data class Valid(val envelope: BackupEnvelope) : BackupValidationResult
    data class Invalid(val reason: String) : BackupValidationResult
}

/**
 * Versioned manual backup codec (M2-09, docs/10 & docs/13).
 * Format header is `remind-backup` (ADR-003). Enforces 20 MiB cap, schema version check,
 * and SHA-256 payload integrity checksum. Never silently ignores corrupt or unknown payloads.
 */
object BackupCodec {
    const val FORMAT_HEADER: String = "remind-backup"
    const val CURRENT_SCHEMA_VERSION: Int = 1
    const val MAX_INPUT_BYTES: Int = 20 * 1024 * 1024 // 20 MiB proposed cap (docs/10)

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun encode(payloadJson: String, exportedAt: Long, appVersion: String): String {
        val checksum = sha256Hex(payloadJson)
        val envelope = BackupEnvelope(
            format = FORMAT_HEADER,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAt,
            appVersion = appVersion,
            checksumSha256 = checksum,
            payloadJson = payloadJson,
        )
        return json.encodeToString(envelope)
    }

    fun decodeAndValidate(rawBytes: ByteArray): BackupValidationResult {
        if (rawBytes.isEmpty()) {
            return BackupValidationResult.Invalid("Backup file is empty")
        }
        if (rawBytes.size > MAX_INPUT_BYTES) {
            return BackupValidationResult.Invalid("Backup exceeds 20 MiB size limit")
        }
        val text = try {
            rawBytes.toString(Charsets.UTF_8)
        } catch (_: Exception) {
            return BackupValidationResult.Invalid("Backup file is not valid UTF-8 text")
        }
        val envelope = try {
            json.decodeFromString<BackupEnvelope>(text)
        } catch (e: Exception) {
            return BackupValidationResult.Invalid("Malformed backup JSON: ${e.message}")
        }
        if (envelope.format != FORMAT_HEADER) {
            return BackupValidationResult.Invalid("Invalid backup header: ${envelope.format}")
        }
        if (envelope.schemaVersion != CURRENT_SCHEMA_VERSION) {
            return BackupValidationResult.Invalid("Unsupported backup schemaVersion: ${envelope.schemaVersion}")
        }
        if (envelope.exportedAt <= 0L) {
            return BackupValidationResult.Invalid("Invalid exportedAt timestamp")
        }
        val computed = sha256Hex(envelope.payloadJson)
        if (!computed.equals(envelope.checksumSha256, ignoreCase = true)) {
            return BackupValidationResult.Invalid("Backup checksum mismatch")
        }
        return BackupValidationResult.Valid(envelope)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                val i = b.toInt() and 0xFF
                append("0123456789abcdef"[i ushr 4])
                append("0123456789abcdef"[i and 0x0F])
            }
        }
    }
}
