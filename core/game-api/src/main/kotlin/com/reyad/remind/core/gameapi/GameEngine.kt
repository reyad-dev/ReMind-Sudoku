package com.reyad.remind.core.gameapi

import com.reyad.remind.core.model.GameId

/**
 * Contract of a pure game engine: [P] is the puzzle, [S] the immutable session state, [A] the action.
 * Implementations hold no Android, storage or UI dependency.
 */
public interface GameEngine<P : Any, S : Any, A : Any> {
    public val gameId: GameId
    public val codecVersion: Int

    public suspend fun generate(request: PuzzleRequest): GenerationResult<P>
    public fun initial(puzzle: P, rules: SessionRules): S
    public fun reduce(state: S, action: A): ActionResult<S>
    public fun outcome(state: S): Outcome
    public fun encode(state: S): String
    public fun decode(payload: String, version: Int): DecodeResult<S>
}

public data class PuzzleRequest(
    val rulesetId: String,
    val size: Int,
    val difficultyId: String,
    val seed: Long,
    val generatorVersion: Int,
) {
    init {
        require(rulesetId.isNotBlank()) { "rulesetId is blank" }
        require(difficultyId.isNotBlank()) { "difficultyId is blank" }
        require(size > 0) { "size must be positive: $size" }
        require(generatorVersion > 0) { "generatorVersion must be positive: $generatorVersion" }
    }
}

public sealed interface GenerationResult<out P> {
    public data class Success<P>(val puzzle: P) : GenerationResult<P>

    /** No puzzle of the requested difficulty; callers must not substitute another tier silently. */
    public data class Unavailable(val reason: String) : GenerationResult<Nothing>
}

public enum class Outcome { ACTIVE, PAUSED, FAILED, COMPLETED, ABANDONED }

public sealed interface ActionResult<out S> {
    public data class Accepted<S>(val state: S) : ActionResult<S>
    public data class Rejected(val reason: String) : ActionResult<Nothing>
    public data object NoOp : ActionResult<Nothing>
}

public sealed interface DecodeResult<out S> {
    public data class Valid<S>(val state: S) : DecodeResult<S>
    public data class UnsupportedVersion(val version: Int) : DecodeResult<Nothing>
    public data class Invalid(val reason: String) : DecodeResult<Nothing>
}
