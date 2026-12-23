package com.reyad.remind.core.gameapi

import com.reyad.remind.core.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRegistryTest {

    private class FakeEngine(
        override val gameId: GameId,
        override val codecVersion: Int = 1,
    ) : GameEngine<Int, Int, Int> {
        override suspend fun generate(request: PuzzleRequest): GenerationResult<Int> =
            GenerationResult.Success(request.size)

        override fun initial(puzzle: Int, rules: SessionRules): Int = puzzle

        override fun reduce(state: Int, action: Int): ActionResult<Int> =
            if (action >= 0) ActionResult.Accepted(state + action) else ActionResult.Rejected("negative")

        override fun outcome(state: Int): Outcome = if (state >= 10) Outcome.COMPLETED else Outcome.ACTIVE

        override fun encode(state: Int): String = state.toString()

        override fun decode(payload: String, version: Int): DecodeResult<Int> {
            if (version != codecVersion) return DecodeResult.UnsupportedVersion(version)
            val parsed = payload.toIntOrNull() ?: return DecodeResult.Invalid("not int")
            return DecodeResult.Valid(parsed)
        }
    }

    private fun reg(id: String, category: GameCategory, version: Int = 1): RegisteredGame<Int, Int, Int> =
        RegisteredGame(
            definition = GameDefinition(
                gameId = GameId(id),
                catalogId = "TEST_$id",
                category = category,
                supportedSizes = listOf(3, 4),
                supportedDifficulties = listOf("EASY"),
                codecVersion = version,
            ),
            engine = FakeEngine(GameId(id), version),
        )

    @Test
    fun multipleEnginesRegisterWithoutCoreSwitch() {
        val registry = GameRegistry.of(
            reg("alpha", GameCategory.DEDUCTION),
            reg("beta", GameCategory.PLANNING),
        )
        assertTrue(registry.isRegistered(GameId("alpha")))
        assertTrue(registry.isRegistered(GameId("beta")))
        assertEquals(1, registry.byCategory(GameCategory.DEDUCTION).size)
        assertEquals(1, registry.byCategory(GameCategory.PLANNING).size)
        assertFalse(registry.isRegistered(GameId("unknown")))
    }

    @Test
    fun envelopeRoundtripAndUnsupportedVersionRejected() {
        val registry = GameRegistry.of(reg("alpha", GameCategory.DEDUCTION, version = 2))
        val encoded = CodecEnvelope(GameId("alpha"), 2, "7").format()
        val decoded = registry.decodeEnvelope(encoded)
        assertTrue(decoded is DecodeResult.Valid)
        decoded as DecodeResult.Valid
        assertEquals(7, decoded.state.state)
        assertEquals(2, decoded.state.codecVersion)

        val oldVersion = CodecEnvelope(GameId("alpha"), 1, "7").format()
        assertTrue(registry.decodeEnvelope(oldVersion) is DecodeResult.UnsupportedVersion)

        val wrongGame = CodecEnvelope(GameId("missing"), 2, "7").format()
        assertTrue(registry.decodeEnvelope(wrongGame) is DecodeResult.Invalid)

        assertTrue(registry.decodeEnvelope("bad|header").let { it is DecodeResult.Invalid })
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateGameIdRejected() {
        GameRegistry.of(
            reg("alpha", GameCategory.DEDUCTION),
            reg("alpha", GameCategory.LOGIC),
        )
    }

    @Test
    fun commonGameResultAccuracyNullOnZeroAttempts() {
        val r = CommonGameResult(
            gameId = GameId("alpha"),
            rulesetId = "default",
            codecVersion = 1,
            difficultyId = "EASY",
            activeMs = 1000L,
            attempts = 0,
            correct = 0,
            mistakes = 0,
            hints = 0,
            assisted = false,
            outcome = Outcome.ACTIVE,
        )
        assertEquals(null, r.accuracy)
        assertFalse(r.completed)
    }
}
