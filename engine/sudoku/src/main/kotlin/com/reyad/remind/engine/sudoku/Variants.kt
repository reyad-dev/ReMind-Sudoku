package com.reyad.remind.engine.sudoku

/**
 * Extra constraint contract for Sudoku variants (M3-02..M3-07, docs/04 & docs/05).
 * Every variant declares its own legality check, candidate restriction, and full validation.
 */
public interface ExtraConstraint {
    public val id: String

    /** Returns true if placing [value] at [cell] does not violate this constraint on [grid]. */
    public fun isPlacementAllowed(grid: Grid, cell: Int, value: Int): Boolean

    /** Cells that must be considered conflicting if this constraint is violated in [grid]. */
    public fun conflicts(grid: Grid): Set<Int>

    /** Validates structural invariants of the constraint itself against [spec] (geometry, coverage, etc.). */
    public fun isValidGeometry(spec: BoardSpec): Boolean
}

/**
 * M3-02: Diagonal (X-Sudoku) — both main diagonals must contain distinct values.
 */
public class DiagonalConstraint(private val size: Int = 9) : ExtraConstraint {
    override val id: String = "diagonal"

    public val mainDiagonal: List<Int> = List(size) { r -> r * size + r }
    public val antiDiagonal: List<Int> = List(size) { r -> r * size + (size - 1 - r) }
    public val diagonals: List<List<Int>> = listOf(mainDiagonal, antiDiagonal)

    override fun isPlacementAllowed(grid: Grid, cell: Int, value: Int): Boolean {
        for (diag in diagonals) {
            if (cell in diag) {
                if (diag.any { it != cell && grid[it] == value }) return false
            }
        }
        return true
    }

    override fun conflicts(grid: Grid): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (diag in diagonals) {
            val byVal = diag.filter { grid[it] != Grid.EMPTY }.groupBy { grid[it] }
            byVal.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
        }
        return bad
    }

    override fun isValidGeometry(spec: BoardSpec): Boolean = spec.size == size
}

/**
 * M3-03: Killer Sudoku — partitioned connected cages with target sum and no duplicate values inside a cage.
 */
public data class KillerCage(
    val cells: List<Int>,
    val targetSum: Int,
)

public class KillerConstraint(public val cages: List<KillerCage>) : ExtraConstraint {
    override val id: String = "killer"

    override fun isPlacementAllowed(grid: Grid, cell: Int, value: Int): Boolean {
        val cage = cages.firstOrNull { cell in it.cells } ?: return true
        // Distinctness inside cage.
        if (cage.cells.any { it != cell && grid[it] == value }) return false
        val filledSum = cage.cells.sumOf { if (it == cell) value else grid[it] }
        val emptyCount = cage.cells.count { it != cell && grid[it] == Grid.EMPTY }
        // Sum propagation bounds: remaining cells must be achievable with distinct values 1..size.
        if (emptyCount == 0) return filledSum == cage.targetSum
        val maxVal = grid.spec.size
        val minRemaining = emptyCount * (emptyCount + 1) / 2
        val maxRemaining = emptyCount * (2 * maxVal - emptyCount + 1) / 2
        return (cage.targetSum - filledSum) in minRemaining..maxRemaining
    }

    override fun conflicts(grid: Grid): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (cage in cages) {
            val filled = cage.cells.filter { grid[it] != Grid.EMPTY }
            filled.groupBy { grid[it] }.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
            if (filled.size == cage.cells.size && filled.sumOf { grid[it] } != cage.targetSum) {
                bad.addAll(cage.cells)
            }
        }
        return bad
    }

    override fun isValidGeometry(spec: BoardSpec): Boolean {
        if (cages.isEmpty()) return false
        val allCells = cages.flatMap { it.cells }
        if (allCells.size != spec.cellCount || allCells.toSet().size != spec.cellCount) return false
        if (allCells.any { it !in 0 until spec.cellCount }) return false
        return cages.all { it.cells.isNotEmpty() && it.targetSum > 0 && isConnected(spec, it.cells) }
    }

    private fun isConnected(spec: BoardSpec, cells: List<Int>): Boolean {
        if (cells.size <= 1) return true
        val cellSet = cells.toSet()
        val visited = mutableSetOf(cells.first())
        val queue = ArrayDeque<Int>().apply { add(cells.first()) }
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val r = spec.rowOf(u)
            val c = spec.colOf(u)
            for ((nr, nc) in listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)) {
                if (nr in 0 until spec.size && nc in 0 until spec.size) {
                    val v = nr * spec.size + nc
                    if (v in cellSet && visited.add(v)) queue.add(v)
                }
            }
        }
        return visited.size == cells.size
    }
}

/**
 * M3-04: Jigsaw (Irregular) Sudoku — connected regions of N cells replacing standard boxes.
 */
public object JigsawRegions {
    /** Validates that [regions] partitions [size]×[size] into [size] orthogonally connected regions of size [size]. */
    public fun isValid(size: Int, regions: List<Int>): Boolean {
        if (regions.size != size * size) return false
        val groups = (0 until size * size).groupBy { regions[it] }
        if (groups.size != size || groups.values.any { it.size != size }) return false
        return groups.values.all { cells -> isConnected(size, cells) }
    }

    private fun isConnected(size: Int, cells: List<Int>): Boolean {
        val cellSet = cells.toSet()
        val visited = mutableSetOf(cells.first())
        val queue = ArrayDeque<Int>().apply { add(cells.first()) }
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val r = u / size
            val c = u % size
            for ((nr, nc) in listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)) {
                if (nr in 0 until size && nc in 0 until size) {
                    val v = nr * size + nc
                    if (v in cellSet && visited.add(v)) queue.add(v)
                }
            }
        }
        return visited.size == cells.size
    }
}

/**
 * M3-05: Thermo Sudoku — values along each thermometer strictly increase from bulb (index 0) to tip.
 */
public class ThermoConstraint(public val paths: List<List<Int>>) : ExtraConstraint {
    override val id: String = "thermo"

    override fun isPlacementAllowed(grid: Grid, cell: Int, value: Int): Boolean {
        val maxVal = grid.spec.size
        for (path in paths) {
            val idx = path.indexOf(cell)
            if (idx == -1) continue
            // Minimum / maximum bound based on position in the path.
            val minPossible = idx + 1
            val maxPossible = maxVal - (path.lastIndex - idx)
            if (value !in minPossible..maxPossible) return false
            // Compare with all already-filled predecessors and successors.
            for (i in 0 until idx) {
                val prev = grid[path[i]]
                if (prev != Grid.EMPTY && value <= prev + (idx - i - 1)) return false
            }
            for (i in (idx + 1)..path.lastIndex) {
                val next = grid[path[i]]
                if (next != Grid.EMPTY && value >= next - (i - idx - 1)) return false
            }
        }
        return true
    }

    override fun conflicts(grid: Grid): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (path in paths) {
            for (i in path.indices) {
                val vi = grid[path[i]]
                if (vi == Grid.EMPTY) continue
                for (j in (i + 1)..path.lastIndex) {
                    val vj = grid[path[j]]
                    if (vj != Grid.EMPTY && vj <= vi) {
                        bad.add(path[i])
                        bad.add(path[j])
                    }
                }
            }
        }
        return bad
    }

    override fun isValidGeometry(spec: BoardSpec): Boolean = paths.isNotEmpty() && paths.all { path ->
        path.size in 2..spec.size &&
            path.distinct().size == path.size &&
            path.all { it in 0 until spec.cellCount } &&
            path.zipWithNext().all { (a, b) -> areAdjacent(spec, a, b) }
    }

    private fun areAdjacent(spec: BoardSpec, a: Int, b: Int): Boolean {
        val dr = kotlin.math.abs(spec.rowOf(a) - spec.rowOf(b))
        val dc = kotlin.math.abs(spec.colOf(a) - spec.colOf(b))
        return dr <= 1 && dc <= 1 && (dr + dc > 0)
    }
}

/**
 * M3-06: Arrow Sudoku — circle cell value equals the sum of all cells along the contiguous arrow path.
 */
public data class ArrowSpec(
    val circleCell: Int,
    val pathCells: List<Int>,
)

public class ArrowConstraint(public val arrows: List<ArrowSpec>) : ExtraConstraint {
    override val id: String = "arrow"

    override fun isPlacementAllowed(grid: Grid, cell: Int, value: Int): Boolean {
        val maxVal = grid.spec.size
        for (arrow in arrows) {
            if (cell == arrow.circleCell) {
                val pathFilled = arrow.pathCells.sumOf { grid[it] }
                val pathEmpty = arrow.pathCells.count { grid[it] == Grid.EMPTY }
                if (pathEmpty == 0 && value != pathFilled) return false
                if (value < pathFilled + pathEmpty || value > pathFilled + pathEmpty * maxVal) return false
            } else if (cell in arrow.pathCells) {
                val circleVal = grid[arrow.circleCell]
                val pathFilled = arrow.pathCells.sumOf { if (it == cell) value else grid[it] }
                val pathEmpty = arrow.pathCells.count { it != cell && grid[it] == Grid.EMPTY }
                if (circleVal != Grid.EMPTY) {
                    if (pathEmpty == 0 && pathFilled != circleVal) return false
                    if (pathFilled + pathEmpty > circleVal || pathFilled + pathEmpty * maxVal < circleVal) return false
                } else {
                    if (pathFilled + pathEmpty > maxVal) return false
                }
            }
        }
        return true
    }

    override fun conflicts(grid: Grid): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (arrow in arrows) {
            val circleVal = grid[arrow.circleCell]
            val pathFilled = arrow.pathCells.count { grid[it] != Grid.EMPTY }
            if (circleVal != Grid.EMPTY && pathFilled == arrow.pathCells.size) {
                if (arrow.pathCells.sumOf { grid[it] } != circleVal) {
                    bad.add(arrow.circleCell)
                    bad.addAll(arrow.pathCells)
                }
            }
        }
        return bad
    }

    override fun isValidGeometry(spec: BoardSpec): Boolean = arrows.isNotEmpty() && arrows.all { arrow ->
        arrow.circleCell in 0 until spec.cellCount &&
            arrow.pathCells.isNotEmpty() &&
            arrow.circleCell !in arrow.pathCells &&
            arrow.pathCells.distinct().size == arrow.pathCells.size &&
            arrow.pathCells.all { it in 0 until spec.cellCount }
    }
}

/**
 * M3-07: Samurai Sudoku — five overlapping 9×9 sub-boards inside a 21×21 coordinate space.
 * Overlap boxes are shared globally so one canonical value exists per global cell.
 */
public object SamuraiLayout {
    public const val GLOBAL_SIZE: Int = 21

    /** Top-left (row, col) origins of the 5 standard Samurai 9×9 grids. */
    public val SUBGRID_ORIGINS: List<Pair<Int, Int>> = listOf(
        0 to 0,   // Top-left
        0 to 12,  // Top-right
        6 to 6,   // Center
        12 to 0,  // Bottom-left
        12 to 12, // Bottom-right
    )

    /** Global cell index (0..440) for a cell inside subgrid [subgridIndex] (0..4). */
    public fun globalCell(subgridIndex: Int, localRow: Int, localCol: Int): Int {
        require(subgridIndex in SUBGRID_ORIGINS.indices)
        require(localRow in 0 until 9 && localCol in 0 until 9)
        val (or, oc) = SUBGRID_ORIGINS[subgridIndex]
        return (or + localRow) * GLOBAL_SIZE + (oc + localCol)
    }

    /** True if global coordinate `(row, col)` belongs to any of the 5 subgrids. */
    public fun isActiveCell(row: Int, col: Int): Boolean =
        SUBGRID_ORIGINS.any { (or, oc) -> row in or until (or + 9) && col in oc until (oc + 9) }

    /** Total distinct active cells in a Samurai board (5×81 - 4×9 = 369). */
    public fun activeCellCount(): Int =
        (0 until GLOBAL_SIZE).sumOf { r -> (0 until GLOBAL_SIZE).count { c -> isActiveCell(r, c) } }

    /** Validates all 5 subgrids simultaneously using a single global 21×21 value map. */
    public fun conflicts(globalValues: Map<Int, Int>): Set<Int> {
        val spec9 = BoardSpec.classic(3, 3)
        val bad = mutableSetOf<Int>()
        for (idx in SUBGRID_ORIGINS.indices) {
            val local = List(81) { cell ->
                globalValues[globalCell(idx, cell / 9, cell % 9)] ?: 0
            }
            val result = Grid.of(spec9, local)
            if (result is GridResult.Valid) {
                result.grid.conflicts().forEach { problem ->
                    problem.cells.forEach { localCell ->
                        bad.add(globalCell(idx, localCell / 9, localCell % 9))
                    }
                }
            }
        }
        return bad
    }
}

/**
 * M3-08: Verified Mini / Rectangular / Giant classic board formats.
 */
public object SudokuFormats {
    public fun mini4(): BoardSpec = BoardSpec.classic(boxRows = 2, boxCols = 2)
    public fun rect6(): BoardSpec = BoardSpec.classic(boxRows = 2, boxCols = 3)
    public fun classic9(): BoardSpec = BoardSpec.classic(boxRows = 3, boxCols = 3)
    public fun rect12(): BoardSpec = BoardSpec.classic(boxRows = 3, boxCols = 4)
    public fun giant16(): BoardSpec = BoardSpec.classic16()

    public val ALL_CLASSIC: List<BoardSpec> = listOf(mini4(), rect6(), classic9(), rect12(), giant16())
}
