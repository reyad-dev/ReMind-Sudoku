package com.reyad.remind.engine.sudoku

/** [value] at [cell], as something to place or to rule out. */
public data class Candidate(val cell: Int, val value: Int)

/**
 * Immutable grid plus the candidates still possible in each empty cell, compared by content.
 * Candidates come from the grid and from proven steps, never from the player's notes.
 */
public class CandidateBoard private constructor(public val grid: Grid, private val masks: IntArray) {
    public val spec: BoardSpec get() = grid.spec

    /**
     * Identifies this exact shape, grid and candidates: 64-bit FNV-1a over 32-bit words. The algorithm
     * is fixed so stored hashes stay valid. It detects stale steps and is not a security measure.
     */
    public val stateHash: Long by lazy {
        val words = listOf(spec.size, spec.boxRows, spec.boxCols) + spec.regions + grid.values + masks.toList()
        words.fold(FNV_OFFSET) { hash, word -> (hash xor (word.toLong() and 0xffffffffL)) * FNV_PRIME }
    }

    /** Empty for a filled cell. */
    public fun candidates(cell: Int): CandidateMask {
        require(cell in masks.indices) { "Cell out of range: $cell" }
        return CandidateMask(masks[cell])
    }

    /**
     * True when no solution can follow: values repeat, an empty cell has no candidate, or a unit has no
     * place left for a value. False does not prove that a solution exists.
     */
    public fun hasContradiction(): Boolean {
        if (masks.indices.any { grid[it] == Grid.EMPTY && masks[it] == 0 }) return true
        if (grid.conflicts().isNotEmpty()) return true
        val all = CandidateMask.all(spec.size).bits
        return spec.units.any { unit ->
            unit.cells.fold(0) { seen, cell ->
                seen or masks[cell] or if (grid[cell] == Grid.EMPTY) 0 else 1 shl (grid[cell] - 1)
            } != all
        }
    }

    /** Copy without [eliminations], each of which must be a current candidate. */
    public fun without(eliminations: Collection<Candidate>): CandidateBoard {
        val next = masks.copyOf()
        eliminations.toSet().forEach { (cell, value) ->
            require(value in candidates(cell)) { "$value is not a candidate of cell $cell" }
            next[cell] = (CandidateMask(next[cell]) - value).bits
        }
        return CandidateBoard(grid, next)
    }

    /** Copy with a current candidate placed and removed from the cell's peers. */
    public fun place(placement: Candidate): CandidateBoard {
        val (cell, value) = placement
        require(value in candidates(cell)) { "$value is not a candidate of cell $cell" }
        val next = masks.copyOf()
        next[cell] = 0
        spec.peers(cell).forEach { next[it] = (CandidateMask(next[it]) - value).bits }
        return CandidateBoard(grid.with(cell, value), next)
    }

    override fun equals(other: Any?): Boolean = this === other ||
        other is CandidateBoard && grid == other.grid && masks.contentEquals(other.masks)

    override fun hashCode(): Int = 31 * grid.hashCode() + masks.contentHashCode()

    public companion object {
        private const val FNV_OFFSET = -0x340d631b7bdddcdbL
        private const val FNV_PRIME = 0x100000001b3L

        /** Every value that no peer uses. A grid with conflicts is accepted and is a contradiction. */
        public fun of(grid: Grid): CandidateBoard =
            CandidateBoard(grid, IntArray(grid.spec.cellCount) { grid.candidates(it).bits })
    }
}
