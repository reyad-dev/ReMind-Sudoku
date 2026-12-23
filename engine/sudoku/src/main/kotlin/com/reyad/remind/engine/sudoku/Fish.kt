package com.reyad.remind.engine.sudoku

/**
 * [size] rows (or columns) where a value's only places all lie in the same [size] columns (or rows).
 * Each base line must hold the value once, so the [size] cover lines must hold all [size] occurrences
 * inside the pattern and the value leaves the rest of those cover lines.
 *
 * [Step.units] holds the base lines (rows or columns) in index order, followed by the cover lines in
 * index order. [Step.premises] holds every empty cell of the base lines.
 */
internal class BasicFish(private val size: Int) : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val units = board.spec.units
        val rows = units.filter { it.kind == UnitKind.ROW }
        val cols = units.filter { it.kind == UnitKind.COLUMN }
        for (value in 1..board.spec.size) {
            findFor(board, value, rows, cols)?.let { return it }
            findFor(board, value, cols, rows)?.let { return it }
        }
        return null
    }

    private fun findFor(
        board: CandidateBoard,
        value: Int,
        basePool: List<BoardUnit>,
        coverPool: List<BoardUnit>,
    ): Step? {
        // One place in a base line is a hidden single.
        val options = basePool.filter { unit ->
            unit.cells.count { value in board.candidates(it) } in 2..size
        }
        for (baseUnits in options.combinations(size)) {
            val patternCells = baseUnits.flatMap { unit -> unit.cells.filter { value in board.candidates(it) } }
            val coverIndices = patternCells.map { coverIndex(board.spec, baseUnits[0].kind, it) }.distinct().sorted()
            if (coverIndices.size != size) continue
            val coverUnits = coverIndices.map { coverPool[it] }
            val eliminations = eliminations(board, coverUnits, patternCells, value)
            if (eliminations.isEmpty()) continue
            return board.step(
                technique = technique(),
                units = baseUnits + coverUnits,
                premiseCells = baseUnits.flatMap { board.emptyCells(it) },
                pattern = patternCells.map { Candidate(it, value) },
                eliminations = eliminations,
            )
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.size != size * 2 || !board.spec.units.containsAll(step.units)) return false
        val baseUnits = step.units.take(size)
        val coverUnits = step.units.drop(size)
        val baseKind = baseUnits[0].kind
        if (baseKind != UnitKind.ROW && baseKind != UnitKind.COLUMN) return false
        val coverKind = if (baseKind == UnitKind.ROW) UnitKind.COLUMN else UnitKind.ROW
        if (baseUnits.any { it.kind != baseKind } || coverUnits.any { it.kind != coverKind }) return false
        if (!strictlyAscending(baseUnits) || !strictlyAscending(coverUnits)) return false

        val value = step.pattern.map { it.value }.distinct().singleOrNull() ?: return false
        if (value !in 1..board.spec.size || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        if (step.premises.map { it.cell } != baseUnits.flatMap { board.emptyCells(it) }) return false

        val basePlaces = baseUnits.map { unit -> unit.cells.filter { value in board.candidates(it) } }
        if (basePlaces.any { it.size < 2 }) return false
        val patternCells = basePlaces.flatten()
        val coverIndices = patternCells.map { coverIndex(board.spec, baseKind, it) }.distinct().sorted()
        return coverIndices == coverUnits.map { it.index } &&
            step.pattern == patternCells.map { Candidate(it, value) } &&
            step.eliminations == eliminations(board, coverUnits, patternCells, value)
    }

    private fun coverIndex(spec: BoardSpec, baseKind: UnitKind, cell: Int): Int =
        if (baseKind == UnitKind.ROW) spec.colOf(cell) else spec.rowOf(cell)

    private fun strictlyAscending(units: List<BoardUnit>): Boolean =
        units.zipWithNext().all { (a, b) -> a.index < b.index }

    private fun eliminations(
        board: CandidateBoard,
        coverUnits: List<BoardUnit>,
        patternCells: List<Int>,
        value: Int,
    ): List<Candidate> =
        board.candidatesIn(coverUnits.flatMap { it.cells } - patternCells.toSet(), CandidateMask.of(value))

    private fun technique() = Technique.entries.first { it.rule === this }
}
