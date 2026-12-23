package com.reyad.remind.engine.mindgames

import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.CodecEnvelope
import com.reyad.remind.core.gameapi.DecodeResult
import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.Outcome
import com.reyad.remind.core.gameapi.PuzzleRequest
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesAction
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesEngine
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesSolver
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCage
import com.reyad.remind.engine.mindgames.arithmeticcages.CageOp
import com.reyad.remind.engine.mindgames.arithmeticcages.Rational
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerAction
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerEngine
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerOracle
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerTutorial
import com.reyad.remind.engine.mindgames.codebreaker.CodeFeedback
import com.reyad.remind.engine.mindgames.hanoi.HanoiAction
import com.reyad.remind.engine.mindgames.hanoi.HanoiEngine
import com.reyad.remind.engine.mindgames.hanoi.HanoiOracle
import com.reyad.remind.engine.mindgames.logicgrid.GridMark
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridAction
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridEngine
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridSolver
import com.reyad.remind.engine.mindgames.memorymatrix.MatrixPhase
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixAction
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixEngine
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixOracle
import com.reyad.remind.engine.mindgames.nonogram.NonogramAction
import com.reyad.remind.engine.mindgames.nonogram.NonogramCell
import com.reyad.remind.engine.mindgames.nonogram.NonogramEngine
import com.reyad.remind.engine.mindgames.nonogram.NonogramOracle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MindGamesEnginesTest {

    private val defaultRules = SessionRules(
        modeId = "practice",
        checkPolicy = CheckPolicy.SOLUTION,
        mistakeLimit = null,
        autoCleanNotes = false,
        hintsAllowed = false,
    )

    @Test
    fun g01_codeBreakerMultisetAndDuplicates() {
        // Duplicate handling: secret [0,0,1,2], guess [0,2,0,0] -> 1 exact (pos 0), 2 misplaced (one 0, one 2).
        val fb = CodeBreakerOracle.evaluate(listOf(0, 0, 1, 2), listOf(0, 2, 0, 0))
        assertEquals(CodeFeedback(exact = 1, misplaced = 2), fb)
        assertEquals(2, CodeBreakerTutorial.steps().size)

        val engine = CodeBreakerEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 4, "MEDIUM", 42L, 1)) as GenerationResult.Success).puzzle
        }
        val init = engine.initial(puzzle, defaultRules)
        val wrong = (engine.reduce(init, CodeBreakerAction.SubmitGuess(puzzle.secret.map { (it + 1) % puzzle.colorCount })) as ActionResult.Accepted).state
        assertEquals(1, wrong.attempts)
        val undone = (engine.reduce(wrong, CodeBreakerAction.UndoLastGuess) as ActionResult.Accepted).state
        // Counters stay monotonic across undo.
        assertEquals(1, undone.attempts)
        assertEquals(0, undone.history.size)

        val encoded = engine.encode(wrong)
        val decoded = engine.decode(encoded, 1) as DecodeResult.Valid
        assertEquals(wrong.history, decoded.state.history)
        assertTrue(engine.decode(encoded, 99) is DecodeResult.UnsupportedVersion)

        val win = (engine.reduce(undone, CodeBreakerAction.SubmitGuess(puzzle.secret)) as ActionResult.Accepted).state
        assertEquals(Outcome.COMPLETED, win.outcome)
    }

    @Test
    fun g02_arithmeticCagesRationalAndUniqueSolver() {
        assertTrue(Rational(2, 4).equalsExact(Rational(1, 2)))
        assertEquals(null, Rational.divOrNull(4, 0))
        assertTrue(ArithmeticCage(listOf(0, 1), CageOp.DIV, 2).isSatisfied(listOf(2, 4)))
        assertTrue(ArithmeticCage(listOf(0, 1), CageOp.SUB, 1).isSatisfied(listOf(2, 3)))

        val engine = ArithmeticCagesEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 3, "EASY", 101L, 1)) as GenerationResult.Success).puzzle
        }
        val (count, sol) = ArithmeticCagesSolver.countSolutions(puzzle.size, puzzle.cages, limit = 2)
        assertEquals(1, count)
        assertEquals(puzzle.solution, sol)

        var state = engine.initial(puzzle, defaultRules)
        for (i in puzzle.solution.indices) {
            state = (engine.reduce(state, ArithmeticCagesAction.Place(i, puzzle.solution[i])) as ActionResult.Accepted).state
        }
        assertEquals(Outcome.COMPLETED, state.outcome)
        val decoded = engine.decode(engine.encode(state), 1) as DecodeResult.Valid
        assertEquals(state.values, decoded.state.values)
    }

    @Test
    fun g03_nonogramRunCluesAndUniqueGenerator() {
        assertEquals(listOf(2, 1), NonogramOracle.computeRunClues(listOf(true, true, false, true, false)))
        assertEquals(listOf(0), NonogramOracle.computeRunClues(listOf(false, false, false)))

        val engine = NonogramEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 5, "EASY", 77L, 1)) as GenerationResult.Success).puzzle
        }
        assertEquals(1, NonogramOracle.countSolutions(puzzle.rows, puzzle.cols, puzzle.rowClues, puzzle.colClues, 2))
        var state = engine.initial(puzzle, defaultRules)
        for (i in puzzle.solution.indices) {
            if (puzzle.solution[i]) {
                state = (engine.reduce(state, NonogramAction.SetCell(i, NonogramCell.FILLED)) as ActionResult.Accepted).state
            }
        }
        assertEquals(Outcome.COMPLETED, state.outcome)
        assertTrue(engine.decode(engine.encode(state), 1) is DecodeResult.Valid)
    }

    @Test
    fun g04_memoryMatrixPauseSafeAndExactOracle() {
        val eval = MemoryMatrixOracle.evaluate(setOf(0, 1, 2), setOf(0, 2, 5))
        assertEquals(2, eval.correct)
        assertEquals(1, eval.missed)
        assertEquals(1, eval.falseAlarms)
        assertFalse(eval.isExactMatch)

        val engine = MemoryMatrixEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 3, "EASY", 55L, 1)) as GenerationResult.Success).puzzle
        }
        val init = engine.initial(puzzle, defaultRules)
        assertTrue(init.targetsVisible)
        val paused = (engine.reduce(init, MemoryMatrixAction.Pause) as ActionResult.Accepted).state
        assertFalse(paused.targetsVisible)
        assertTrue(engine.reduce(paused, MemoryMatrixAction.TickExposure(500L)) is ActionResult.NoOp)

        val resumed = (engine.reduce(paused, MemoryMatrixAction.Resume) as ActionResult.Accepted).state
        val recall = (engine.reduce(resumed, MemoryMatrixAction.TickExposure(puzzle.exposureMs)) as ActionResult.Accepted).state
        assertEquals(MatrixPhase.RECALL, recall.phase)
        assertFalse(recall.targetsVisible)

        var selected = recall
        for (t in puzzle.targets) {
            selected = (engine.reduce(selected, MemoryMatrixAction.ToggleCell(t)) as ActionResult.Accepted).state
        }
        val done = (engine.reduce(selected, MemoryMatrixAction.Submit) as ActionResult.Accepted).state
        assertEquals(Outcome.COMPLETED, done.outcome)
        assertTrue(engine.decode(engine.encode(done), 1) is DecodeResult.Valid)
    }

    @Test
    fun g05_hanoiOracleAndOptimalCompletion() {
        assertEquals(7L, HanoiOracle.minimumMoves(3))
        assertEquals(255L, HanoiOracle.minimumMoves(8))

        val engine = HanoiEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 3, "EASY", 1L, 1)) as GenerationResult.Success).puzzle
        }
        var s = engine.initial(puzzle, defaultRules)
        val moves = listOf(0 to 2, 0 to 1, 2 to 1, 0 to 2, 1 to 0, 1 to 2, 0 to 2)
        // Illegal move rejected: cannot place disk 2 onto disk 1.
        val first = (engine.reduce(s, HanoiAction.Move(0, 2)) as ActionResult.Accepted).state
        assertTrue(engine.reduce(first, HanoiAction.Move(0, 2)) is ActionResult.Rejected)

        for ((f, t) in moves) {
            s = (engine.reduce(s, HanoiAction.Move(f, t)) as ActionResult.Accepted).state
        }
        assertEquals(Outcome.COMPLETED, s.outcome)
        assertTrue(s.isOptimal)
        assertTrue(engine.decode(engine.encode(s), 1) is DecodeResult.Valid)
    }

    @Test
    fun g06_logicGridUniqueCspAndBilingualClues() {
        val engine = LogicGridEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 3, "EASY", 123L, 1)) as GenerationResult.Success).puzzle
        }
        assertEquals(1, LogicGridSolver.countSolutions(puzzle.size, puzzle.clues, limit = 2))
        assertTrue(puzzle.clues.all { it.format(puzzle.labels, isArabic = true).none { ch -> ch in 'A'..'z' } })
        assertTrue(puzzle.clues.all { it.format(puzzle.labels, isArabic = false).isNotBlank() })

        var s = engine.initial(puzzle, defaultRules)
        for (i in 0 until puzzle.size) {
            s = (engine.reduce(s, LogicGridAction.SetMark(i, puzzle.solution[i], GridMark.YES)) as ActionResult.Accepted).state
        }
        assertEquals(Outcome.COMPLETED, s.outcome)
        assertTrue(engine.decode(engine.encode(s), 1) is DecodeResult.Valid)
    }

    @Test
    fun m4_08_catalogRegistersAllSixMindGames() {
        val ids = MindGameCatalog.catalogIds()
        assertEquals(listOf("G01", "G02", "G03", "G04", "G05", "G06"), ids)
        assertEquals(6, MindGameCatalog.groupedByCategory().keys.size)

        // Envelope decode works across registry without core switch.
        val engine = HanoiEngine()
        val puzzle = runBlocking {
            (engine.generate(PuzzleRequest("default", 3, "EASY", 9L, 1)) as GenerationResult.Success).puzzle
        }
        val state = engine.initial(puzzle, defaultRules)
        val env = CodecEnvelope(HanoiEngine.GAME_ID, HanoiEngine.CODEC_VERSION, engine.encode(state)).format()
        assertTrue(MindGameCatalog.registry.decodeEnvelope(env) is DecodeResult.Valid)
    }
}
