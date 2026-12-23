package com.reyad.remind.core.gameapi

import com.reyad.remind.core.model.GameId

/** Broad catalog category for grouping games in the library UI (M4-01, M4-08). */
public enum class GameCategory {
    LOGIC,
    DEDUCTION,
    SPATIAL,
    MEMORY,
    PLANNING,
    CALCULATION,
    ATTENTION,
}

/** Static metadata describing a registered game engine without coupling to UI code. */
public data class GameDefinition(
    val gameId: GameId,
    val catalogId: String,
    val category: GameCategory,
    val supportedSizes: List<Int>,
    val supportedDifficulties: List<String>,
    val codecVersion: Int,
    val supportedCodecVersions: Set<Int> = setOf(codecVersion),
    val hasTutorial: Boolean = false,
) {
    init {
        require(catalogId.isNotBlank()) { "catalogId is blank" }
        require(supportedSizes.isNotEmpty()) { "supportedSizes must not be empty" }
        require(supportedSizes.all { it > 0 }) { "supportedSizes must be positive" }
        require(supportedDifficulties.isNotEmpty()) { "supportedDifficulties must not be empty" }
        require(codecVersion > 0) { "codecVersion must be positive" }
        require(codecVersion in supportedCodecVersions) { "codecVersion must be in supportedCodecVersions" }
    }
}

/** Common summary record emitted by any game engine upon session completion/failure (M4-08). */
public data class CommonGameResult(
    val gameId: GameId,
    val rulesetId: String,
    val codecVersion: Int,
    val difficultyId: String,
    val activeMs: Long,
    val attempts: Int,
    val correct: Int,
    val mistakes: Int,
    val hints: Int,
    val assisted: Boolean,
    val outcome: Outcome,
) {
    val completed: Boolean get() = outcome == Outcome.COMPLETED

    /** Returns null when denominator is zero (never 100%). */
    public val accuracy: Double?
        get() = if (attempts > 0) correct.toDouble() / attempts.toDouble() else null

    init {
        require(rulesetId.isNotBlank()) { "rulesetId is blank" }
        require(codecVersion > 0) { "codecVersion must be positive" }
        require(difficultyId.isNotBlank()) { "difficultyId is blank" }
        require(activeMs >= 0L) { "activeMs must be non-negative" }
        require(attempts >= 0) { "attempts must be non-negative" }
        require(correct in 0..attempts) { "correct must be in 0..attempts" }
        require(mistakes >= 0) { "mistakes must be non-negative" }
        require(hints >= 0) { "hints must be non-negative" }
    }
}

/** Typed bridge pairing a [GameDefinition] with its pure [GameEngine]. */
public class RegisteredGame<P : Any, S : Any, A : Any>(
    public val definition: GameDefinition,
    public val engine: GameEngine<P, S, A>,
    private val resultExtractor: ((S) -> CommonGameResult)? = null,
) {
    init {
        require(definition.gameId == engine.gameId) {
            "Definition gameId ${definition.gameId.value} != engine gameId ${engine.gameId.value}"
        }
        require(definition.codecVersion == engine.codecVersion) {
            "Definition codecVersion ${definition.codecVersion} != engine codecVersion ${engine.codecVersion}"
        }
    }

    public fun supportsCodec(version: Int): Boolean = version in definition.supportedCodecVersions

    public fun decodeSafely(payload: String, version: Int): DecodeResult<S> {
        if (!supportsCodec(version)) {
            return DecodeResult.UnsupportedVersion(version)
        }
        return engine.decode(payload, version)
    }

    public fun extractResult(state: S): CommonGameResult? = resultExtractor?.invoke(state)
}

/**
 * Immutable registry mapping stable [GameId] values to typed game engines.
 * Allows registering new engines without modifying core UI dispatch switches.
 */
public class GameRegistry private constructor(
    private val entries: Map<GameId, RegisteredGame<*, *, *>>,
) {
    public val all: List<RegisteredGame<*, *, *>>
        get() = entries.values.toList()

    public val definitions: List<GameDefinition>
        get() = entries.values.map { it.definition }

    public fun isRegistered(gameId: GameId): Boolean = gameId in entries

    public fun find(gameId: GameId): RegisteredGame<*, *, *>? = entries[gameId]

    public fun findDefinition(gameId: GameId): GameDefinition? = entries[gameId]?.definition

    public fun byCategory(category: GameCategory): List<GameDefinition> =
        entries.values.map { it.definition }.filter { it.category == category }

    public fun supportsCodec(gameId: GameId, version: Int): Boolean =
        entries[gameId]?.supportsCodec(version) ?: false

    public fun decodeEnvelope(envelope: String): DecodeResult<DecodedSession> {
        val parsed = CodecEnvelope.parse(envelope) ?: return DecodeResult.Invalid("Malformed codec envelope")
        val game = entries[parsed.gameId]
            ?: return DecodeResult.Invalid("Unregistered gameId: ${parsed.gameId.value}")
        if (!game.supportsCodec(parsed.version)) {
            return DecodeResult.UnsupportedVersion(parsed.version)
        }
        return when (val decoded = game.decodeSafely(parsed.payload, parsed.version)) {
            is DecodeResult.Valid -> DecodeResult.Valid(
                DecodedSession(parsed.gameId, parsed.version, decoded.state),
            )
            is DecodeResult.UnsupportedVersion -> decoded
            is DecodeResult.Invalid -> decoded
        }
    }

    public fun <P : Any, S : Any, A : Any> withGame(game: RegisteredGame<P, S, A>): GameRegistry {
        require(game.definition.gameId !in entries) {
            "GameId already registered: ${game.definition.gameId.value}"
        }
        return GameRegistry(entries + (game.definition.gameId to game))
    }

    public companion object {
        public val EMPTY: GameRegistry = GameRegistry(emptyMap())

        public fun of(vararg games: RegisteredGame<*, *, *>): GameRegistry {
            val map = LinkedHashMap<GameId, RegisteredGame<*, *, *>>()
            for (g in games) {
                require(g.definition.gameId !in map) {
                    "Duplicate GameId: ${g.definition.gameId.value}"
                }
                map[g.definition.gameId] = g
            }
            return GameRegistry(map)
        }
    }
}

public data class DecodedSession(
    val gameId: GameId,
    val codecVersion: Int,
    val state: Any,
)

/** Versioned envelope wrapping any engine's encoded state string safely. */
public data class CodecEnvelope(
    val gameId: GameId,
    val version: Int,
    val payload: String,
) {
    public fun format(): String = "$HEADER|$version|${gameId.value}|$payload"

    public companion object {
        public const val HEADER: String = "remind-state"

        public fun parse(raw: String): CodecEnvelope? {
            val parts = raw.split('|', limit = 4)
            if (parts.size != 4) return null
            if (parts[0] != HEADER) return null
            val version = parts[1].toIntOrNull() ?: return null
            if (version <= 0) return null
            val gameId = runCatching { GameId(parts[2]) }.getOrNull() ?: return null
            return CodecEnvelope(gameId, version, parts[3])
        }
    }
}
