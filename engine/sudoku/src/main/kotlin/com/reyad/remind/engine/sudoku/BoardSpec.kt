package com.reyad.remind.engine.sudoku

public enum class UnitKind { ROW, COLUMN, REGION }

/** Cells that must hold different values. [index] is zero-based within its [kind]. */
public data class BoardUnit(val kind: UnitKind, val index: Int, val cells: List<Int>)

/**
 * Immutable board shape. Cells are zero-based and row-major.
 * [regions] maps each cell to its region and must form [size] regions of [size] cells.
 */
public class BoardSpec(
    public val size: Int,
    public val boxRows: Int,
    public val boxCols: Int,
    regions: List<Int>,
) {
    public val regions: List<Int> = java.util.List.copyOf(regions)
    public val cellCount: Int = size * size

    init {
        require(size in SUPPORTED_SIZES) { "Unsupported size: $size" }
        require(boxRows > 0 && boxCols > 0 && boxRows * boxCols == size) {
            "A ${boxRows}x$boxCols box does not fit size $size"
        }
        require(this.regions.size == cellCount) { "Expected $cellCount region entries, got ${this.regions.size}" }
        require(this.regions.all { it in 0 until size }) { "Region index out of range" }
        val cellsPerRegion = this.regions.groupingBy { it }.eachCount()
        require((0 until size).all { cellsPerRegion[it] == size }) { "Every region needs exactly $size cells" }
    }

    /** Rows, then columns, then regions, each in index order. */
    public val units: List<BoardUnit> = java.util.List.copyOf(
        unitsOf(UnitKind.ROW, ::rowOf) + unitsOf(UnitKind.COLUMN, ::colOf) +
            unitsOf(UnitKind.REGION) { this.regions[it] },
    )

    private val peersByCell: List<List<Int>> = (0 until cellCount).map { cell ->
        java.util.List.copyOf(
            units.filter { cell in it.cells }.flatMap { it.cells }.filter { it != cell }.toSortedSet(),
        )
    }

    public fun rowOf(cell: Int): Int = checked(cell) / size
    public fun colOf(cell: Int): Int = checked(cell) % size

    /** Cells sharing a unit with [cell], ascending and without [cell] itself. */
    public fun peers(cell: Int): List<Int> = peersByCell[checked(cell)]

    private fun checked(cell: Int): Int {
        require(cell in 0 until cellCount) { "Cell out of range: $cell" }
        return cell
    }

    private fun unitsOf(kind: UnitKind, indexOf: (Int) -> Int): List<BoardUnit> {
        val cells = (0 until cellCount).groupBy(indexOf)
        return (0 until size).map { BoardUnit(kind, it, java.util.List.copyOf(cells.getValue(it))) }
    }

    override fun equals(other: Any?): Boolean = this === other ||
        other is BoardSpec && size == other.size && boxRows == other.boxRows &&
        boxCols == other.boxCols && regions == other.regions

    override fun hashCode(): Int = listOf(size, boxRows, boxCols, regions).hashCode()

    override fun toString(): String = "BoardSpec(size=$size, box=${boxRows}x$boxCols)"

    public companion object {
        public const val MAX_SIZE: Int = 16
        public val SUPPORTED_SIZES: Set<Int> = java.util.Set.of(4, 6, 9, 12, 16)

        /** Rectangular regions numbered left to right, then top to bottom. */
        public fun classic(boxRows: Int, boxCols: Int): BoardSpec {
            require(boxRows in 1..MAX_SIZE && boxCols in 1..MAX_SIZE) { "Invalid box: ${boxRows}x$boxCols" }
            val size = boxRows * boxCols
            require(size in SUPPORTED_SIZES) { "Unsupported size: $size" }
            val regions = List(size * size) { cell ->
                (cell / size / boxRows) * boxRows + (cell % size) / boxCols
            }
            return BoardSpec(size, boxRows, boxCols, regions)
        }

        public val CLASSIC_9: BoardSpec = classic(boxRows = 3, boxCols = 3)
    }
}
