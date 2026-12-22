package com.reyad.remind.engine.sudoku

public sealed interface GridProblem {
    public data class WrongCellCount(val expected: Int, val actual: Int) : GridProblem
    public data class ValueOutOfRange(val cell: Int, val value: Int) : GridProblem

    /** [value] appears in every one of [cells], which all belong to the same unit. */
    public data class Duplicate(
        val kind: UnitKind,
        val unitIndex: Int,
        val value: Int,
        val cells: List<Int>,
    ) : GridProblem
}

public sealed interface GridResult {
    public data class Valid(val grid: Grid) : GridResult
    public data class Invalid(val problems: List<GridProblem>) : GridResult
}

/**
 * Immutable cell values, compared by content. [EMPTY] marks an empty cell.
 * Shape and range always hold. Conflicts may exist, because a player can enter a wrong value.
 */
public class Grid private constructor(public val spec: BoardSpec, private val cells: IntArray) {
    public val values: List<Int> get() = cells.toList()
    public val isFull: Boolean get() = cells.none { it == EMPTY }

    public operator fun get(cell: Int): Int {
        requireCell(cell)
        return cells[cell]
    }

    /** Copy with [cell] set to [value], or cleared when [value] is [EMPTY]. */
    public fun with(cell: Int, value: Int): Grid {
        requireCell(cell)
        require(value in EMPTY..spec.size) { "Value out of range: $value" }
        return Grid(spec, cells.copyOf().also { it[cell] = value })
    }

    /** Values no peer uses. A filled cell has no candidates. */
    public fun candidates(cell: Int): CandidateMask {
        if (this[cell] != EMPTY) return CandidateMask.EMPTY
        return spec.peers(cell).fold(CandidateMask.all(spec.size)) { mask, peer ->
            if (cells[peer] == EMPTY) mask else mask - cells[peer]
        }
    }

    /** Every repeated value per unit, ordered by unit, then value. */
    public fun conflicts(): List<GridProblem.Duplicate> = spec.units.flatMap { unit ->
        unit.cells.filter { cells[it] != EMPTY }
            .groupBy { cells[it] }
            .filterValues { it.size > 1 }
            .toSortedMap()
            .map { (value, repeated) -> GridProblem.Duplicate(unit.kind, unit.index, value, repeated) }
    }

    /** Full and free of conflicts. */
    public fun isSolved(): Boolean = isFull && conflicts().isEmpty()

    private fun requireCell(cell: Int) {
        require(cell in cells.indices) { "Cell out of range: $cell" }
    }

    override fun equals(other: Any?): Boolean = this === other ||
        other is Grid && spec == other.spec && cells.contentEquals(other.cells)

    override fun hashCode(): Int = 31 * spec.hashCode() + cells.contentHashCode()

    override fun toString(): String = cells.toList().chunked(spec.size).joinToString("\n") { it.joinToString(" ") }

    public companion object {
        public const val EMPTY: Int = 0

        public fun empty(spec: BoardSpec): Grid = Grid(spec, IntArray(spec.cellCount))

        /** Checks shape and range only; the grid may contain conflicts. */
        public fun of(spec: BoardSpec, values: List<Int>): GridResult {
            if (values.size != spec.cellCount) {
                return GridResult.Invalid(listOf(GridProblem.WrongCellCount(spec.cellCount, values.size)))
            }
            val outOfRange = values.withIndex()
                .filter { it.value !in EMPTY..spec.size }
                .map { GridProblem.ValueOutOfRange(it.index, it.value) }
            return if (outOfRange.isEmpty()) {
                GridResult.Valid(Grid(spec, values.toIntArray()))
            } else {
                GridResult.Invalid(outOfRange)
            }
        }

        /** Like [of], and also rejects repeated values. Does not prove that a solution exists. */
        public fun ofGivens(spec: BoardSpec, values: List<Int>): GridResult {
            val result = of(spec, values)
            if (result !is GridResult.Valid) return result
            val conflicts = result.grid.conflicts()
            return if (conflicts.isEmpty()) result else GridResult.Invalid(conflicts)
        }
    }
}
