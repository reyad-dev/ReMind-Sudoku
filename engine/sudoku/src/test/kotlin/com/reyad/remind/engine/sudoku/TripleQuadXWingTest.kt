package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripleQuadXWingTest {
    private val spec = BoardSpec.CLASSIC_9
    private val empty = CandidateBoard.of(Grid.empty(spec))
    private val row0 = spec.units[0]
    private val row1 = spec.units[1]
    private val row5 = spec.units[5]
    private val col1 = spec.units[10]
    private val col2 = spec.units[11]
    private val col6 = spec.units[15]
    private val col7 = spec.units[16]
    private val techniques = listOf(
        Technique.NAKED_TRIPLE,
        Technique.HIDDEN_TRIPLE,
        Technique.NAKED_QUAD,
        Technique.HIDDEN_QUAD,
        Technique.X_WING,
    )

    private fun CandidateBoard.next(technique: Technique) = LogicalSolver(setOf(technique)).next(this)
    private fun CandidateBoard.removing(cells: List<Int>, vararg values: Int) =
        without(cells.flatMap { cell -> values.map { Candidate(cell, it) } })
    private fun CandidateBoard.keeping(cells: List<Int>, vararg values: Int) =
        removing(cells, *(1..9).filter { it !in values }.toIntArray())
    private fun all(cells: List<Int>, vararg values: Int) = cells.flatMap { c -> values.map { Candidate(c, it) } }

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

    // Naked triple in row 0: cells 0={1,2}, 3={2,3}, 7={1,3}
    private val nakedTriple = empty
        .keeping(listOf(0), 1, 2)
        .keeping(listOf(3), 2, 3)
        .keeping(listOf(7), 1, 3)

    // Hidden triple in row 0: values 1,2,3 restricted to cells 0,3,7
    private val hiddenTriple = empty.removing(row0.cells - setOf(0, 3, 7), 1, 2, 3)

    // Naked quad in row 0: cells 0={1,2}, 2={2,3}, 5={3,4}, 8={1,4}
    private val nakedQuad = empty
        .keeping(listOf(0), 1, 2)
        .keeping(listOf(2), 2, 3)
        .keeping(listOf(5), 3, 4)
        .keeping(listOf(8), 1, 4)

    // Hidden quad in row 0: values 1,2,3,4 restricted to cells 0,2,5,8
    private val hiddenQuad = empty.removing(row0.cells - setOf(0, 2, 5, 8), 1, 2, 3, 4)

    // Row-based X-Wing on value 5: rows 1 and 5 restricted to cols 2 and 7
    private val xWingRows = empty
        .removing(row1.cells - setOf(1 * 9 + 2, 1 * 9 + 7), 5)
        .removing(row5.cells - setOf(5 * 9 + 2, 5 * 9 + 7), 5)

    // Column-based X-Wing on value 8: cols 1 and 6 restricted to rows 0 and 5
    private val xWingCols = empty
        .removing(col1.cells - setOf(0 * 9 + 1, 5 * 9 + 1), 8)
        .removing(col6.cells - setOf(0 * 9 + 6, 5 * 9 + 6), 8)

    @Test
    fun `naked triple clears its three values from the rest of the unit`() = check(
        Technique.NAKED_TRIPLE, nakedTriple, listOf(row0), listOf(0, 3, 7),
        listOf(Candidate(0, 1), Candidate(0, 2), Candidate(3, 2), Candidate(3, 3), Candidate(7, 1), Candidate(7, 3)),
        all(listOf(1, 2, 4, 5, 6, 8), 1, 2, 3),
    )

    @Test
    fun `hidden triple clears the other values from the three cells`() = check(
        Technique.HIDDEN_TRIPLE, hiddenTriple, listOf(row0), row0.cells,
        all(listOf(0, 3, 7), 1, 2, 3),
        all(listOf(0, 3, 7), 4, 5, 6, 7, 8, 9),
    )

    @Test
    fun `naked quad clears its four values from the rest of the unit`() = check(
        Technique.NAKED_QUAD, nakedQuad, listOf(row0), listOf(0, 2, 5, 8),
        listOf(
            Candidate(0, 1), Candidate(0, 2),
            Candidate(2, 2), Candidate(2, 3),
            Candidate(5, 3), Candidate(5, 4),
            Candidate(8, 1), Candidate(8, 4),
        ),
        all(listOf(1, 3, 4, 6, 7), 1, 2, 3, 4),
    )

    @Test
    fun `hidden quad clears the other values from the four cells`() = check(
        Technique.HIDDEN_QUAD, hiddenQuad, listOf(row0), row0.cells,
        all(listOf(0, 2, 5, 8), 1, 2, 3, 4),
        all(listOf(0, 2, 5, 8), 5, 6, 7, 8, 9),
    )

    @Test
    fun `row based x wing clears value from the cover columns`() = check(
        Technique.X_WING,
        xWingRows,
        listOf(row1, row5, col2, col7),
        row1.cells + row5.cells,
        listOf(Candidate(11, 5), Candidate(16, 5), Candidate(47, 5), Candidate(52, 5)),
        all((col2.cells - setOf(11, 47)) + (col7.cells - setOf(16, 52)), 5),
    )

    @Test
    fun `column based x wing clears value from the cover rows`() = check(
        Technique.X_WING,
        xWingCols,
        listOf(col1, col6, row0, row5),
        col1.cells + col6.cells,
        listOf(Candidate(1, 8), Candidate(46, 8), Candidate(6, 8), Candidate(51, 8)),
        all((row0.cells - setOf(1, 6)) + (row5.cells - setOf(46, 51)), 8),
    )

    @Test
    fun `negative and mutated near-miss fixtures do not trigger`() {
        techniques.forEach { assertNull("$it", empty.next(it)) }

        // Naked triple: adding a 4th candidate to one cell breaks it.
        assertNull(
            empty.keeping(listOf(0), 1, 2, 4).keeping(listOf(3), 2, 3).keeping(listOf(7), 1, 3)
                .next(Technique.NAKED_TRIPLE),
        )
        // Hidden triple: a 4th place for value 1 breaks it.
        assertNull(empty.removing(row0.cells - setOf(0, 3, 7, 8), 1).removing(row0.cells - setOf(0, 3, 7), 2, 3)
            .next(Technique.HIDDEN_TRIPLE))
        // Naked quad: adding a 5th candidate breaks it.
        assertNull(empty.keeping(listOf(0), 1, 2, 5).keeping(listOf(2), 2, 3).keeping(listOf(5), 3, 4)
            .keeping(listOf(8), 1, 4).next(Technique.NAKED_QUAD))
        // Hidden quad: a 5th place for value 4 breaks it.
        assertNull(empty.removing(row0.cells - setOf(0, 2, 5, 8), 1, 2, 3)
            .removing(row0.cells - setOf(0, 2, 5, 8, 7), 4).next(Technique.HIDDEN_QUAD))
        // X-Wing: an extra candidate in one of the base rows breaks it.
        assertNull(
            empty.removing(row1.cells - setOf(11, 16, 17), 5)
                .removing(row5.cells - setOf(47, 52), 5)
                .next(Technique.X_WING),
        )
        // X-Wing: different columns in the two rows break it.
        assertNull(
            empty.removing(row1.cells - setOf(11, 16), 5)
                .removing(row5.cells - setOf(47, 53), 5)
                .next(Technique.X_WING),
        )
    }

    @Test
    fun `patterns that remove nothing are not steps`() {
        assertNull(nakedTriple.removing(row0.cells - setOf(0, 3, 7), 1, 2, 3).next(Technique.NAKED_TRIPLE))
        assertNull(hiddenTriple.keeping(listOf(0, 3, 7), 1, 2, 3).next(Technique.HIDDEN_TRIPLE))
        assertNull(nakedQuad.removing(row0.cells - setOf(0, 2, 5, 8), 1, 2, 3, 4).next(Technique.NAKED_QUAD))
        assertNull(hiddenQuad.keeping(listOf(0, 2, 5, 8), 1, 2, 3, 4).next(Technique.HIDDEN_QUAD))
        assertNull(
            xWingRows.removing((col2.cells - setOf(11, 47)) + (col7.cells - setOf(16, 52)), 5)
                .next(Technique.X_WING),
        )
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
            ),
            Technique.entries.map { it.id }.take(10),
        )
        // A naked single must win over an X-Wing when both are present.
        assertEquals(Technique.NAKED_SINGLE, LogicalSolver().next(xWingRows.keeping(listOf(80), 4))?.technique)
    }

    @Test
    fun `tampered steps are rejected`() {
        val cases = listOf(
            nakedTriple to Technique.NAKED_TRIPLE,
            hiddenTriple to Technique.HIDDEN_TRIPLE,
            nakedQuad to Technique.NAKED_QUAD,
            hiddenQuad to Technique.HIDDEN_QUAD,
            xWingRows to Technique.X_WING,
            xWingCols to Technique.X_WING,
        )
        cases.forEach { (board, technique) ->
            val step = board.next(technique)!!
            fun rejected(changed: Step) =
                assertEquals("$technique $changed", StepResult.Rejected(StepRejection.NOT_PROVEN), board.apply(changed))

            // Premises mutations.
            rejected(step.copy(premises = step.premises.drop(1)))
            rejected(step.copy(premises = step.premises.reversed()))
            rejected(step.copy(premises = step.premises + step.premises.first()))
            // Pattern mutations.
            rejected(step.copy(pattern = step.pattern.drop(1)))
            rejected(step.copy(pattern = step.pattern + Candidate(80, 9)))
            // Eliminations mutations.
            rejected(step.copy(eliminations = step.eliminations.drop(1)))
            rejected(step.copy(eliminations = emptyList()))
            rejected(step.copy(eliminations = step.eliminations + Candidate(80, 9)))
            // Placement injected.
            rejected(step.copy(placements = listOf(Candidate(0, 1))))
            // Unit mutations.
            rejected(step.copy(units = emptyList()))
            if (step.units.size > 1) rejected(step.copy(units = step.units.reversed()))
            rejected(step.copy(units = step.units + step.units.first()))
            // Technique swapped.
            Technique.entries.filter { it != technique }.forEach { rejected(step.copy(technique = it)) }
        }
    }

    @Test
    fun `x wing step keeps every solution on generated and multi-solution boards`() {
        val generator = PuzzleGenerator(nanoTime = { 0L })
        var totalSteps = 0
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
                totalSteps++
            }
            if (trace.outcome == TraceOutcome.SOLVED) {
                assertEquals(solutions.single(), trace.end.grid.values)
                solved++
            } else {
                assertEquals(TraceOutcome.STALLED, trace.outcome)
                stalled++
            }
        }
        println("M1-06 traces (80 9x9): $solved solved, $stalled stalled, $totalSteps steps, used=$used")
        assertTrue(totalSteps > 0)
        assertTrue(solved > 0)
    }

    private fun assertKeeps(solutions: List<List<Int>>, board: CandidateBoard, message: String) =
        solutions.forEach { solution ->
            solution.forEachIndexed { cell, value ->
                assertTrue(message, board.grid[cell] == value || value in board.candidates(cell))
            }
        }
}
