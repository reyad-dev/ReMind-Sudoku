package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicalSolverTest {
    private val spec = BoardSpec.CLASSIC_9
    private val solver = LogicalSolver()
    private val naked = LogicalSolver(setOf(Technique.NAKED_SINGLE))
    private val hidden = LogicalSolver(setOf(Technique.HIDDEN_SINGLE))
    private val singles = LogicalSolver(setOf(Technique.NAKED_SINGLE, Technique.HIDDEN_SINGLE))
    private val known = board(Fixtures.puzzle)
    private val empty = CandidateBoard.of(Grid.empty(spec))

    private fun board(values: List<Int>, spec: BoardSpec = this.spec) = CandidateBoard.of(Grid.of(spec, values).grid())
    private fun premises(board: CandidateBoard, cells: List<Int>) = cells.map { CellPremise(it, board.candidates(it)) }
    private fun CandidateBoard.applied(step: Step) = (apply(step) as StepResult.Applied).board

    private fun generated(seed: Long, spec: BoardSpec = this.spec, minClues: Int = 0) = runBlocking {
        val result = PuzzleGenerator(nanoTime = { 0L }).generate(spec, seed, minClues)
        (result as GenerationResult.Success).puzzle
    }

    @Test
    fun `naked single names the documented cell and its only candidate`() {
        assertEquals(
            Step(
                Technique.NAKED_SINGLE, 1, emptyList(), listOf(CellPremise(40, CandidateMask.of(5))),
                listOf(Candidate(40, 5)), listOf(Candidate(40, 5)), emptyList(), known.stateHash,
            ),
            naked.next(known),
        )
    }

    @Test
    fun `naked single needs exactly one candidate`() {
        val two = empty.without((1..7).map { Candidate(30, it) })
        assertNull(naked.next(two))
        assertEquals(listOf(Candidate(30, 9)), naked.next(two.without(listOf(Candidate(30, 8))))?.placements)
    }

    @Test
    fun `hidden single is found in every unit and lists all its empty cells`() {
        spec.units.forEach { unit ->
            val target = unit.cells[4]
            val pattern = empty.without((unit.cells - target).map { Candidate(it, 6) })
            assertEquals(
                Step(
                    Technique.HIDDEN_SINGLE, 1, listOf(unit), premises(pattern, unit.cells),
                    listOf(Candidate(target, 6)), listOf(Candidate(target, 6)), emptyList(), pattern.stateHash,
                ),
                hidden.next(pattern),
            )
            assertNull(naked.next(pattern))
        }
    }

    @Test
    fun `hidden single needs exactly one place`() {
        spec.units.forEach { unit ->
            assertNull("$unit", hidden.next(empty.without(unit.cells.drop(2).map { Candidate(it, 6) })))
        }
        assertNull(solver.next(empty))
    }

    @Test
    fun `easier technique and lowest cell come first`() {
        val both = empty.without((1..8).flatMap { listOf(Candidate(50, it), Candidate(20, it)) })
        val step = solver.next(both)
        assertEquals(Technique.NAKED_SINGLE, step?.technique)
        assertEquals(listOf(Candidate(20, 9)), step?.placements)
    }

    @Test
    fun `solves the documented puzzle and replays the trace`() {
        val trace = solver.solve(known)
        assertEquals(TraceOutcome.SOLVED, trace.outcome)
        assertEquals(Fixtures.solution, trace.end.grid.values)
        assertEquals(51, trace.steps.size)
        assertEquals(trace, solver.solve(board(Fixtures.puzzle)))
        assertEquals(StepResult.Applied(trace.end), LogicalSolver.replay(trace.start, trace.steps))
    }

    @Test
    fun `replay rejects missing, reordered and repeated steps`() {
        val steps = solver.solve(known).steps
        val stale = StepResult.Rejected(StepRejection.STALE_BOARD)
        assertEquals(stale, LogicalSolver.replay(known, steps.drop(1)))
        assertEquals(stale, LogicalSolver.replay(known, listOf(steps[1], steps[0])))
        assertEquals(stale, LogicalSolver.replay(known, listOf(steps[0], steps[0])))
    }

    @Test
    fun `a changed step is never applied`() {
        val target = spec.units[0].cells[4]
        val pattern = empty.without((spec.units[0].cells - target).map { Candidate(it, 6) })
        listOf(known to naked.next(known)!!, pattern to hidden.next(pattern)!!).forEach { (board, step) ->
            val placement = step.placements.single()
            val otherUnits = spec.units.filter { it !in step.units }
            fun check(reason: StepRejection, changed: Step) =
                assertEquals("$changed", StepResult.Rejected(reason), board.apply(changed))

            check(StepRejection.STALE_BOARD, step.copy(beforeHash = step.beforeHash + 1))
            check(StepRejection.UNSUPPORTED_VERSION, step.copy(techniqueVersion = 2))
            step.premises.forEach { premise ->
                val wrongMask = CellPremise(premise.cell, CandidateMask(premise.candidates.bits xor 1))
                check(StepRejection.WRONG_PREMISE, step.copy(premises = step.premises - premise + wrongMask))
                check(StepRejection.NOT_PROVEN, step.copy(premises = step.premises - premise))
            }
            check(StepRejection.WRONG_PREMISE, step.copy(premises = listOf(CellPremise(81, CandidateMask.of(1)))))
            (1..9).filter { it != placement.value }.forEach {
                check(StepRejection.NOT_PROVEN, step.copy(placements = listOf(placement.copy(value = it))))
            }
            (-1..81).filter { it != placement.cell }.forEach {
                check(StepRejection.NOT_PROVEN, step.copy(placements = listOf(placement.copy(cell = it))))
            }
            check(StepRejection.NOT_PROVEN, step.copy(placements = emptyList()))
            check(StepRejection.NOT_PROVEN, step.copy(pattern = emptyList()))
            check(StepRejection.NOT_PROVEN, step.copy(placements = listOf(placement, placement)))
            check(StepRejection.NOT_PROVEN, step.copy(eliminations = listOf(Candidate(2, 1))))
            otherUnits.forEach { check(StepRejection.NOT_PROVEN, step.copy(units = listOf(it))) }
            Technique.entries.filter { it != step.technique }.forEach {
                check(StepRejection.NOT_PROVEN, step.copy(technique = it, techniqueVersion = it.version))
            }
        }
    }

    @Test
    fun `a pair of candidates is not accepted as a single`() {
        val two = empty.without((1..7).map { Candidate(30, it) })
        val nakedClaim = Step(
            Technique.NAKED_SINGLE, 1, emptyList(), premises(two, listOf(30)),
            listOf(Candidate(30, 8)), listOf(Candidate(30, 8)), emptyList(), two.stateHash,
        )
        val hiddenClaim = nakedClaim.copy(
            technique = Technique.HIDDEN_SINGLE,
            units = listOf(spec.units[3]),
            premises = premises(two, spec.units[3].cells),
        )
        listOf(nakedClaim, hiddenClaim).forEach {
            assertEquals(StepResult.Rejected(StepRejection.NOT_PROVEN), two.apply(it))
        }
    }

    @Test
    fun `stops honestly on contradictions, open boards and finished boards`() {
        assertEquals(TraceOutcome.STALLED, solver.solve(empty).outcome)
        val solved = solver.solve(board(Fixtures.solution))
        assertEquals(TraceOutcome.SOLVED to 0, solved.outcome to solved.steps.size)
        val conflicting = solver.solve(CandidateBoard.of(known.grid.with(1, 5)))
        assertEquals(TraceOutcome.CONTRADICTION to 0, conflicting.outcome to conflicting.steps.size)
        assertEquals(TraceOutcome.CONTRADICTION, solver.solve(CandidateBoard.of(known.grid.with(2, 1))).outcome)
    }

    /**
     * Checks every step against solutions from the independent solver, and compares where singles stop
     * with a separate fixpoint on raw coordinates.
     */
    @Test
    fun `singles are sound and complete on generated puzzles`() {
        val outcomes = mutableMapOf<TraceOutcome, Int>()
        val used = mutableMapOf<Technique, Int>()
        listOf(Triple(2, 2, 10), Triple(2, 3, 20), Triple(3, 3, 60)).forEach { (rows, cols, count) ->
            (0L until count).forEach { seed ->
                val shape = BoardSpec.classic(rows, cols)
                val puzzle = generated(seed, shape, minClues = if (rows * cols == 9 && seed % 2 == 0L) 32 else 0)
                val solution = ReferenceSolver(rows, cols).solve(puzzle.givens.values, 2).single()
                val trace = singles.solve(CandidateBoard.of(puzzle.givens))
                var board = trace.start
                trace.steps.forEach { step ->
                    step.placements.forEach { assertEquals("seed $seed $step", solution[it.cell], it.value) }
                    step.eliminations.forEach { assertTrue("seed $seed $step", solution[it.cell] != it.value) }
                    board = board.applied(step)
                    used.merge(step.technique, 1, Int::plus)
                    board.grid.values.forEachIndexed { cell, value ->
                        if (value == 0) assertTrue("seed $seed", solution[cell] in board.candidates(cell))
                    }
                }
                assertEquals(trace.end, board)
                assertEquals("seed $seed", singlesFixpoint(puzzle.givens.values, rows, cols), board.grid.values)
                assertEquals(if (0 in board.grid.values) TraceOutcome.STALLED else TraceOutcome.SOLVED, trace.outcome)
                outcomes.merge(trace.outcome, 1, Int::plus)
            }
        }
        println("Singles on generated puzzles: $outcomes, steps $used")
        assertEquals(setOf(TraceOutcome.SOLVED, TraceOutcome.STALLED), outcomes.keys)
        assertEquals(setOf(Technique.NAKED_SINGLE, Technique.HIDDEN_SINGLE), used.keys)
    }

    /** Fills forced cells until none is left, using raw coordinates only. */
    private fun singlesFixpoint(start: List<Int>, boxRows: Int, boxCols: Int): List<Int> {
        val n = boxRows * boxCols
        val values = start.toMutableList()
        val groupings = listOf<(Int) -> Int>(
            { it / n }, { it % n }, { it / n / boxRows * boxRows + it % n / boxCols },
        )
        fun legal(cell: Int, value: Int) = values[cell] == 0 && values.indices.none { other ->
            values[other] == value && groupings.any { it(other) == it(cell) }
        }
        while (true) {
            val move = values.indices.firstNotNullOfOrNull { cell ->
                (1..n).firstOrNull { value ->
                    legal(cell, value) && (
                        (1..n).none { it != value && legal(cell, it) } || groupings.any { group ->
                            values.indices.none { it != cell && group(it) == group(cell) && legal(it, value) }
                        }
                        )
                }?.let { cell to it }
            } ?: return values
            values[move.first] = move.second
        }
    }
}
