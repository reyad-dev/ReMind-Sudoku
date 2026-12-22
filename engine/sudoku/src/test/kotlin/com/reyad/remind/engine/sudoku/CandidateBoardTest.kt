package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateBoardTest {
    private val spec = BoardSpec.CLASSIC_9
    private val board = CandidateBoard.of(Grid.ofGivens(spec, Fixtures.puzzle).grid())
    private val empty = CandidateBoard.of(Grid.empty(spec))

    @Test
    fun `starts from the grid candidates`() {
        (0 until 81).forEach { assertEquals(board.grid.candidates(it), board.candidates(it)) }
    }

    @Test
    fun `placing removes the value from peers only`() {
        val placed = empty.place(Candidate(40, 5))
        assertEquals(5, placed.grid[40])
        assertEquals(CandidateMask.EMPTY, placed.candidates(40))
        (0 until 81).filter { it != 40 }.forEach { cell ->
            assertEquals("cell $cell", cell !in spec.peers(40), 5 in placed.candidates(cell))
        }
        assertEquals(CandidateMask.all(9), empty.candidates(40))
    }

    @Test
    fun `eliminations survive later placements`() {
        val next = empty.without(listOf(Candidate(0, 3), Candidate(0, 4))).place(Candidate(80, 9))
        assertEquals(CandidateMask.of(1, 2, 5, 6, 7, 8, 9), next.candidates(0))
    }

    @Test
    fun `rejects anything that is not a current candidate`() {
        listOf(Candidate(0, 5), Candidate(2, 5), Candidate(2, 0), Candidate(2, 10), Candidate(81, 1), Candidate(-1, 1))
            .forEach {
                assertThrows(IllegalArgumentException::class.java) { board.place(it) }
                assertThrows(IllegalArgumentException::class.java) { board.without(listOf(it)) }
            }
    }

    @Test
    fun `detects each kind of contradiction`() {
        assertFalse(board.hasContradiction())
        assertFalse(CandidateBoard.of(Grid.of(spec, Fixtures.solution).grid()).hasContradiction())
        assertTrue(CandidateBoard.of(board.grid.with(2, 5)).hasContradiction())
        assertTrue(empty.without((1..9).map { Candidate(0, it) }).hasContradiction())
        spec.units.forEach { unit ->
            assertTrue("$unit", empty.without(unit.cells.map { Candidate(it, 7) }).hasContradiction())
        }
    }

    @Test
    fun `state hash is pinned and sees values, candidates and shape`() {
        assertEquals(board.stateHash, CandidateBoard.of(Grid.of(spec, Fixtures.puzzle).grid()).stateHash)
        val sixes = listOf(2 to 3, 3 to 2).map { (r, c) -> CandidateBoard.of(Grid.empty(BoardSpec.classic(r, c))) }
        val hashes = (sixes + empty + board + board.place(Candidate(40, 5)) + board.without(listOf(Candidate(2, 1))))
            .map { it.stateHash }
        assertEquals(hashes.size, hashes.toSet().size)
        assertEquals(PINNED_HASH, board.stateHash)
    }

    @Test
    fun `is compared by content`() {
        val eliminated = board.without(listOf(Candidate(2, 1)))
        assertEquals(eliminated, board.without(listOf(Candidate(2, 1))))
        assertEquals(eliminated.hashCode(), board.without(listOf(Candidate(2, 1))).hashCode())
        assertNotEquals(board, eliminated)
    }

    private companion object {
        /** Computed by a separate Python script from the algorithm in the documentation. */
        const val PINNED_HASH = 0x69ff576f7a20e55bL
    }
}
