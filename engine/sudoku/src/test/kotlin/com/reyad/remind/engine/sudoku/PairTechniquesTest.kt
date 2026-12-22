package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairTechniquesTest {
    private val spec = BoardSpec.CLASSIC_9
    private val empty = CandidateBoard.of(Grid.empty(spec))
    private val row0 = spec.units[0]
    private val region0 = spec.units[18]
    private val techniques = listOf(Technique.LOCKED_CANDIDATES, Technique.NAKED_PAIR, Technique.HIDDEN_PAIR)

    private fun CandidateBoard.next(technique: Technique) = LogicalSolver(setOf(technique)).next(this)
    private fun CandidateBoard.removing(cells: List<Int>, vararg values: Int) =
        without(cells.flatMap { cell -> values.map { Candidate(cell, it) } })
    private fun CandidateBoard.keeping(cells: List<Int>, vararg values: Int) =
        removing(cells, *(1..9).filter { it !in values }.toIntArray())
    private fun all(cells: List<Int>, vararg values: Int) = cells.flatMap { c -> values.map { Candidate(c, it) } }

    private fun check(
        technique: Technique, board: CandidateBoard, units: List<BoardUnit>, premises: List<Int>,
        pattern: List<Candidate>, eliminations: List<Candidate>,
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

    private val pointing = empty.removing(listOf(9, 10, 11, 18, 19, 20), 5)
    private val claiming = empty.removing((3..8).toList(), 5)
    private val nakedPair = empty.keeping(listOf(1, 7), 3, 8)
    private val hiddenPair = empty.removing(row0.cells - setOf(1, 7), 3, 8)

    @Test
    fun `pointing clears the rest of the line`() = check(
        Technique.LOCKED_CANDIDATES, pointing, listOf(region0, row0), region0.cells,
        all(listOf(0, 1, 2), 5), all((3..8).toList(), 5),
    )

    @Test
    fun `claiming clears the rest of the region`() = check(
        Technique.LOCKED_CANDIDATES, claiming, listOf(row0, region0), row0.cells,
        all(listOf(0, 1, 2), 5), all(listOf(9, 10, 11, 18, 19, 20), 5),
    )

    @Test
    fun `naked pair clears both values from the rest of the unit`() = check(
        Technique.NAKED_PAIR, nakedPair, listOf(row0), listOf(1, 7),
        all(listOf(1, 7), 3, 8), all(listOf(0, 2, 3, 4, 5, 6, 8), 3, 8),
    )

    @Test
    fun `hidden pair clears the other values from both cells`() = check(
        Technique.HIDDEN_PAIR, hiddenPair, listOf(row0), row0.cells,
        all(listOf(1, 7), 3, 8), all(listOf(1, 7), 1, 2, 4, 5, 6, 7, 9),
    )

    @Test
    fun `one extra candidate breaks each pattern`() {
        techniques.forEach { assertNull("$it", empty.next(it)) }
        // A place for 5 outside row 0, or outside region 0.
        assertNull(empty.removing(listOf(9, 10, 11, 18, 19), 5).next(Technique.LOCKED_CANDIDATES))
        assertNull(empty.removing((4..8).toList(), 5).next(Technique.LOCKED_CANDIDATES))
        // A third value, two different pairs, and matching cells that share no unit.
        assertNull(empty.keeping(listOf(1), 3, 8).keeping(listOf(7), 3, 8, 9).next(Technique.NAKED_PAIR))
        assertNull(empty.keeping(listOf(1), 3, 8).keeping(listOf(7), 3, 9).next(Technique.NAKED_PAIR))
        assertNull(empty.keeping(listOf(1, 13), 3, 8).next(Technique.NAKED_PAIR))
        // A third place for one value, and two values with different places.
        assertNull(empty.removing(row0.cells - setOf(1, 7), 3).removing(row0.cells - setOf(1, 7, 8), 8)
            .next(Technique.HIDDEN_PAIR))
        assertNull(empty.removing(row0.cells - setOf(1, 7), 3).removing(row0.cells - setOf(1, 8), 8)
            .next(Technique.HIDDEN_PAIR))
    }

    @Test
    fun `patterns that remove nothing are not steps`() {
        assertNull(pointing.removing((3..8).toList(), 5).next(Technique.LOCKED_CANDIDATES))
        assertNull(nakedPair.removing(row0.cells - setOf(1, 7), 3, 8).next(Technique.NAKED_PAIR))
        assertNull(hiddenPair.keeping(listOf(1, 7), 3, 8).next(Technique.HIDDEN_PAIR))
    }

    @Test
    fun `singles are tried before pairs and locked candidates`() {
        val order = Technique.entries.map { it.id }
        assertEquals(
            listOf("naked_single", "hidden_single", "locked_candidates", "naked_pair", "hidden_pair"),
            order.take(5),
        )
        assertEquals(Technique.NAKED_SINGLE, LogicalSolver().next(nakedPair.keeping(listOf(80), 4))?.technique)
    }

    @Test
    fun `a changed step is never applied`() {
        val boards = listOf(pointing, claiming).map { it to Technique.LOCKED_CANDIDATES } +
            (nakedPair to Technique.NAKED_PAIR) + (hiddenPair to Technique.HIDDEN_PAIR)
        boards.forEach { (board, technique) ->
            val step = board.next(technique)!!
            fun rejected(changed: Step) =
                assertEquals("$changed", StepResult.Rejected(StepRejection.NOT_PROVEN), board.apply(changed))

            step.premises.forEach { rejected(step.copy(premises = step.premises - it)) }
            rejected(step.copy(premises = step.premises.reversed()))
            rejected(step.copy(premises = step.premises + step.premises[0]))
            step.pattern.forEach { rejected(step.copy(pattern = step.pattern - it)) }
            step.eliminations.forEach { rejected(step.copy(eliminations = step.eliminations - it)) }
            for (cell in -1..81) for (value in 0..17) {
                val extra = Candidate(cell, value)
                rejected(step.copy(pattern = step.pattern + extra))
                rejected(step.copy(eliminations = step.eliminations + extra))
                rejected(step.copy(placements = listOf(extra)))
            }
            rejected(step.copy(eliminations = emptyList()))
            rejected(step.copy(units = emptyList()))
            rejected(step.copy(units = step.units + step.units))
            spec.units.filter { it != step.units[0] }.forEach {
                rejected(step.copy(units = listOf(it) + step.units.drop(1)))
            }
            Technique.entries.filter { it != technique }.forEach { rejected(step.copy(technique = it)) }
        }
    }

    /**
     * Boards with one or several solutions. No step may remove any solution the independent solver
     * lists, and each technique must be found exactly when a separate search on raw coordinates sees it.
     */
    @Test
    fun `steps keep every solution and no pattern is missed`() {
        val used = mutableMapOf<Technique, Int>()
        var solved = 0
        var stalled = 0
        var severalSolutions = 0
        val generator = PuzzleGenerator(nanoTime = { 0L })
        listOf(Triple(2, 3, 20), Triple(3, 3, 60)).forEach { (rows, cols, count) ->
            (0L until count).forEach { seed ->
                val shape = BoardSpec.classic(rows, cols)
                val puzzle = runBlocking {
                    (generator.generate(shape, seed, 0) as GenerationResult.Success).puzzle
                }
                var givens = puzzle.givens
                if (seed % 3 == 0L) {
                    val clues = givens.values.indices.filter { givens[it] != 0 }.toIntArray()
                    SeededRandom(seed).shuffle(clues)
                    givens = clues.take(2).fold(givens) { grid, cell -> grid.with(cell, 0) }
                }
                val solutions = ReferenceSolver(rows, cols).solve(givens.values, 200)
                if (solutions.size > 1) severalSolutions++
                val start = CandidateBoard.of(givens)
                val trace = LogicalSolver().solve(start)
                assertEquals(StepResult.Applied(trace.end), LogicalSolver.replay(start, trace.steps))

                var board = start
                (trace.steps + null).forEach { step ->
                    techniques.forEach { technique ->
                        val found = board.next(technique)
                        assertEquals("seed $seed $technique", patternExists(board, technique, rows, cols), found != null)
                        if (found != null) {
                            val after = (board.apply(found) as StepResult.Applied).board
                            assertKeeps(solutions, after, "seed $seed $found")
                        }
                    }
                    if (step != null) {
                        board = (board.apply(step) as StepResult.Applied).board
                        assertKeeps(solutions, board, "seed $seed $step")
                        used.merge(step.technique, 1, Int::plus)
                    }
                }
                if (trace.outcome == TraceOutcome.SOLVED) {
                    assertEquals(solutions.single(), trace.end.grid.values)
                    solved++
                } else {
                    assertEquals(TraceOutcome.STALLED, trace.outcome)
                    stalled++
                }
            }
        }
        println("Traces: $solved solved, $stalled stalled, $severalSolutions with several solutions, steps $used")
        assertTrue(severalSolutions > 10)
        techniques.forEach { assertNotNull("$it never used", used[it]) }
    }

    private fun assertKeeps(solutions: List<List<Int>>, board: CandidateBoard, message: String) =
        solutions.forEach { solution ->
            solution.forEachIndexed { cell, value ->
                assertTrue(message, board.grid[cell] == value || value in board.candidates(cell))
            }
        }

    /** Plain set logic over raw coordinates, sharing no unit or rule code with production. */
    private fun patternExists(board: CandidateBoard, technique: Technique, boxRows: Int, boxCols: Int): Boolean {
        val n = boxRows * boxCols
        val open = (0 until n * n).associateWith { board.candidates(it).values().toSet() }
        val groupings = listOf<(Int) -> Int>(
            { it / n }, { it % n }, { it / n / boxRows * boxRows + it % n / boxCols },
        )
        val groups = groupings.flatMap { group -> open.keys.groupBy(group).values }
        fun places(cells: List<Int>, value: Int) = cells.filter { value in open.getValue(it) }.toSet()
        return groups.any { cells ->
            when (technique) {
                Technique.LOCKED_CANDIDATES -> (1..n).any { value ->
                    val places = places(cells, value)
                    places.size > 1 && groups.any { it.containsAll(places) && places(it, value) != places && it != cells }
                }
                Technique.NAKED_PAIR -> cells.any { a ->
                    val pair = open.getValue(a)
                    pair.size == 2 && cells.any { b ->
                        b != a && open.getValue(b) == pair &&
                            cells.any { it != a && it != b && open.getValue(it).any(pair::contains) }
                    }
                }
                Technique.HIDDEN_PAIR -> (1..n).any { v ->
                    val places = places(cells, v)
                    places.size == 2 && (1..n).any { it != v && places(cells, it) == places } &&
                        places.any { open.getValue(it).size > 2 }
                }
                else -> error("Not covered: $technique")
            }
        }
    }
}
