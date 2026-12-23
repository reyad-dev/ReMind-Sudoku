package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwordfishWingsTest {
    private val spec = BoardSpec.CLASSIC_9
    private val empty = CandidateBoard.of(Grid.empty(spec))
    private val row0 = spec.units[0]
    private val row3 = spec.units[3]
    private val row7 = spec.units[7]
    private val col1 = spec.units[10]
    private val col4 = spec.units[13]
    private val col8 = spec.units[17]
    private val techniques = listOf(Technique.SWORDFISH, Technique.XY_WING, Technique.XYZ_WING)

    private fun CandidateBoard.next(technique: Technique) = LogicalSolver(setOf(technique)).next(this)
    private fun CandidateBoard.removing(cells: List<Int>, vararg values: Int) =
        without(cells.flatMap { cell -> values.map { Candidate(cell, it) } })
    private fun CandidateBoard.keeping(cells: List<Int>, vararg values: Int) =
        removing(cells, *(1..9).filter { it !in values }.toIntArray())
    private fun all(cells: List<Int>, vararg values: Int) = cells.flatMap { c -> values.map { Candidate(c, it) } }

    private fun cell(r: Int, c: Int) = r * 9 + c

    private fun check(
        technique: Technique,
        board: CandidateBoard,
        units: List<BoardUnit>,
        premises: List<Int>,
        pattern: List<Candidate>,
        eliminations: List<Candidate>,
    ) {
        val step = board.next(technique)
        assertEquals(
            Step(
                technique, 1, units, premises.map { CellPremise(it, board.candidates(it)) }, pattern,
                emptyList(), eliminations, board.stateHash,
            ),
            step,
        )
        assertEquals(StepResult.Applied(board.without(eliminations)), board.apply(step!!))
    }

    // Row-based Swordfish on value 4:
    // row 0 -> cols 1, 4
    // row 3 -> cols 4, 8
    // row 7 -> cols 1, 8
    private val swordfishRows = empty
        .removing(row0.cells - setOf(cell(0, 1), cell(0, 4)), 4)
        .removing(row3.cells - setOf(cell(3, 4), cell(3, 8)), 4)
        .removing(row7.cells - setOf(cell(7, 1), cell(7, 8)), 4)

    // XY-Wing:
    // Pivot (0,0) = {1,2}
    // Pincer A (0,5) = {1,3} (same row as pivot)
    // Pincer B (4,0) = {2,3} (same col as pivot)
    // Common peer of A and B: (4,5) loses 3.
    private val xyWing = empty
        .keeping(listOf(cell(0, 0)), 1, 2)
        .keeping(listOf(cell(0, 5)), 1, 3)
        .keeping(listOf(cell(4, 0)), 2, 3)

    // XYZ-Wing:
    // Pivot (0,0) = {1,2,3}
    // Pincer A (0,1) = {1,3} (same row & box as pivot)
    // Pincer B (2,0) = {2,3} (same col & box as pivot)
    // Cells seeing all three are the remaining cells in box 0: (1,1), (1,2), (2,1), (2,2)...
    // wait: (0,2) sees (0,0) and (0,1), not (2,0)? Actually (0,2) is in box 0, so it sees ALL THREE!
    private val xyzWing = empty
        .keeping(listOf(cell(0, 0)), 1, 2, 3)
        .keeping(listOf(cell(0, 1)), 1, 3)
        .keeping(listOf(cell(2, 0)), 2, 3)

    @Test
    fun `row based swordfish clears value from the three cover columns`() {
        val patternCells = listOf(cell(0, 1), cell(0, 4), cell(3, 4), cell(3, 8), cell(7, 1), cell(7, 8))
        val elimCells = (col1.cells + col4.cells + col8.cells) - (row0.cells + row3.cells + row7.cells).toSet()
        check(
            Technique.SWORDFISH,
            swordfishRows,
            listOf(row0, row3, row7, col1, col4, col8),
            row0.cells + row3.cells + row7.cells,
            patternCells.map { Candidate(it, 4) },
            all(elimCells, 4),
        )
    }

    @Test
    fun `xy wing clears wing candidate from common peers of pincers`() = check(
        Technique.XY_WING,
        xyWing,
        emptyList(),
        listOf(cell(0, 0), cell(0, 5), cell(4, 0)),
        listOf(
            Candidate(cell(0, 0), 1), Candidate(cell(0, 0), 2),
            Candidate(cell(0, 5), 1), Candidate(cell(0, 5), 3),
            Candidate(cell(4, 0), 2), Candidate(cell(4, 0), 3),
        ),
        listOf(Candidate(cell(4, 5), 3)),
    )

    @Test
    fun `xyz wing clears shared candidate from cells seeing pivot and both pincers`() {
        val box0Rest = listOf(cell(0, 2), cell(1, 0), cell(1, 1), cell(1, 2), cell(2, 1), cell(2, 2))
        check(
            Technique.XYZ_WING,
            xyzWing,
            emptyList(),
            listOf(cell(0, 0), cell(0, 1), cell(2, 0)),
            listOf(
                Candidate(cell(0, 0), 1), Candidate(cell(0, 0), 2), Candidate(cell(0, 0), 3),
                Candidate(cell(0, 1), 1), Candidate(cell(0, 1), 3),
                Candidate(cell(2, 0), 2), Candidate(cell(2, 0), 3),
            ),
            all(box0Rest, 3),
        )
    }

    @Test
    fun `negative and mutated near-miss fixtures do not trigger`() {
        techniques.forEach { assertNull("$it", empty.next(it)) }

        // Swordfish: adding a 4th column in row 7 breaks it.
        assertNull(
            empty
                .removing(row0.cells - setOf(cell(0, 1), cell(0, 4)), 4)
                .removing(row3.cells - setOf(cell(3, 4), cell(3, 8)), 4)
                .removing(row7.cells - setOf(cell(7, 1), cell(7, 8), cell(7, 2)), 4)
                .next(Technique.SWORDFISH),
        )

        // XY-Wing: pincers don't share a common third candidate.
        assertNull(
            empty
                .keeping(listOf(cell(0, 0)), 1, 2)
                .keeping(listOf(cell(0, 5)), 1, 3)
                .keeping(listOf(cell(4, 0)), 2, 4)
                .next(Technique.XY_WING),
        )
        // XY-Wing: pivot has 3 candidates instead of 2.
        assertNull(
            empty
                .keeping(listOf(cell(0, 0)), 1, 2, 3)
                .keeping(listOf(cell(0, 5)), 1, 3)
                .keeping(listOf(cell(4, 0)), 2, 3)
                .next(Technique.XY_WING),
        )

        // XYZ-Wing: pincer doesn't see pivot.
        assertNull(
            empty
                .keeping(listOf(cell(0, 0)), 1, 2, 3)
                .keeping(listOf(cell(0, 1)), 1, 3)
                .keeping(listOf(cell(2, 3)), 2, 3)
                .next(Technique.XYZ_WING),
        )
        // XYZ-Wing: pincers have identical candidates.
        assertNull(
            empty
                .keeping(listOf(cell(0, 0)), 1, 2, 3)
                .keeping(listOf(cell(0, 1)), 1, 3)
                .keeping(listOf(cell(2, 0)), 1, 3)
                .next(Technique.XYZ_WING),
        )
    }

    @Test
    fun `patterns that remove nothing are not steps`() {
        val patternCells = listOf(cell(0, 1), cell(0, 4), cell(3, 4), cell(3, 8), cell(7, 1), cell(7, 8))
        val elimCells = (col1.cells + col4.cells + col8.cells) - (row0.cells + row3.cells + row7.cells).toSet()
        assertNull(swordfishRows.removing(elimCells, 4).next(Technique.SWORDFISH))
        assertNull(xyWing.removing(listOf(cell(4, 5)), 3).next(Technique.XY_WING))
        val box0Rest = listOf(cell(0, 2), cell(1, 0), cell(1, 1), cell(1, 2), cell(2, 1), cell(2, 2))
        assertNull(xyzWing.removing(box0Rest, 3).next(Technique.XYZ_WING))
    }

    @Test
    fun `technique priority order matches docs 04`() {
        assertEquals(
            listOf(
                "naked_single",
                "hidden_single",
                "locked_candidates",
                "naked_pair",
                "hidden_pair",
                "naked_triple",
                "hidden_triple",
                "naked_quad",
                "hidden_quad",
                "x_wing",
                "swordfish",
                "xy_wing",
                "xyz_wing",
                "jellyfish",
                "simple_coloring",
                "w_wing",
                "aic",
                "grouped_aic",
                "forcing_chain",
            ),
            Technique.entries.map { it.id },
        )
        // X-Wing beats Swordfish, and Naked Single beats all of them.
        assertEquals(Technique.NAKED_SINGLE, LogicalSolver().next(xyzWing.keeping(listOf(80), 4))?.technique)
    }

    @Test
    fun `tampered steps are rejected`() {
        val cases = listOf(
            swordfishRows to Technique.SWORDFISH,
            xyWing to Technique.XY_WING,
            xyzWing to Technique.XYZ_WING,
        )
        cases.forEach { (board, technique) ->
            val step = board.next(technique)!!
            fun rejected(changed: Step) =
                assertEquals("$technique $changed", StepResult.Rejected(StepRejection.NOT_PROVEN), board.apply(changed))

            rejected(step.copy(premises = step.premises.drop(1)))
            rejected(step.copy(premises = step.premises.reversed()))
            rejected(step.copy(premises = step.premises + step.premises.first()))
            rejected(step.copy(pattern = step.pattern.drop(1)))
            rejected(step.copy(pattern = step.pattern + Candidate(80, 9)))
            rejected(step.copy(eliminations = step.eliminations.drop(1)))
            rejected(step.copy(eliminations = emptyList()))
            rejected(step.copy(eliminations = step.eliminations + Candidate(80, 9)))
            rejected(step.copy(placements = listOf(Candidate(0, 1))))
            if (step.units.isNotEmpty()) {
                rejected(step.copy(units = emptyList()))
                rejected(step.copy(units = step.units.reversed()))
            } else {
                rejected(step.copy(units = listOf(row0)))
            }
            Technique.entries.filter { it != technique }.forEach { rejected(step.copy(technique = it)) }
        }
    }

    @Test
    fun `full solver keeps every solution on generated and multi-solution boards`() {
        val generator = PuzzleGenerator(nanoTime = { 0L })
        var solved = 0
        var stalled = 0
        val used = mutableMapOf<Technique, Int>()

        (0L until 80L).forEach { seed ->
            val puzzle = runBlocking {
                (generator.generate(spec, seed, 0) as GenerationResult.Success).puzzle
            }
            var givens = puzzle.givens
            if (seed % 4 == 0L) {
                val clues = givens.values.indices.filter { givens[it] != 0 }.toIntArray()
                SeededRandom(seed).shuffle(clues)
                givens = clues.take(2).fold(givens) { grid, cell -> grid.with(cell, 0) }
            }
            val solutions = ReferenceSolver(3, 3).solve(givens.values, 200)
            val start = CandidateBoard.of(givens)
            val trace = LogicalSolver().solve(start)
            assertEquals(StepResult.Applied(trace.end), LogicalSolver.replay(start, trace.steps))

            var board = start
            trace.steps.forEach { step ->
                board = (board.apply(step) as StepResult.Applied).board
                assertKeeps(solutions, board, "seed $seed $step")
                used.merge(step.technique, 1, Int::plus)
            }
            if (trace.outcome == TraceOutcome.SOLVED) {
                assertEquals(solutions.single(), trace.end.grid.values)
                solved++
            } else {
                assertEquals(TraceOutcome.STALLED, trace.outcome)
                stalled++
            }
        }
        println("M1-07 traces (80 9x9): $solved solved, $stalled stalled, used=$used")
        assertTrue(solved > 0)
    }

    private fun assertKeeps(solutions: List<List<Int>>, board: CandidateBoard, message: String) =
        solutions.forEach { solution ->
            solution.forEachIndexed { cell, value ->
                assertTrue(message, board.grid[cell] == value || value in board.candidates(cell))
            }
        }
}
