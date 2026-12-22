package com.reyad.remind.core.model

/** Stable identifier of a game. Persisted, so an existing value must never change meaning. */
@JvmInline
public value class GameId(public val value: String) {
    init {
        require(PATTERN.matches(value)) { "Invalid game id: '$value'" }
    }

    private companion object {
        val PATTERN = Regex("[a-z][a-z0-9_]{0,31}")
    }
}
