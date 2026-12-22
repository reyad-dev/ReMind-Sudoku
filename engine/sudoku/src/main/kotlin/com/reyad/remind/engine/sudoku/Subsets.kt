package com.reyad.remind.engine.sudoku

/**
 * [size] cells of a unit that hold only [size] values between them. Those values fill those cells, so
 * they leave the rest of the unit. The premises are the subset cells.
 */
internal class NakedSubset(private val size: Int) : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        for (unit in board.spec.units) {
            // One candidate is a naked single.
            val options = unit.cells.filter { board.candidates(it).count in 2..size }
            for (cells in options.combinations(size)) {
                val values = union(cells.map(board::candidates))
                if (values.count != size) continue
                val eliminations = board.candidatesIn(unit.cells - cells.toSet(), values)
                if (eliminations.isEmpty()) continue
                return board.step(
                    technique(), listOf(unit), cells, board.candidatesIn(cells, values), eliminations = eliminations,
                )
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        val unit = step.units.singleOrNull() ?: return false
        val cells = step.premises.map { it.cell }
        val values = union(step.premises.map { it.candidates })
        return unit in board.spec.units && step.placements.isEmpty() && step.eliminations.isNotEmpty() &&
            cells.size == size && cells == unit.cells.filter { it in cells } &&
            step.premises.all { it.candidates.count >= 2 } && values.count == size &&
            step.pattern == board.candidatesIn(cells, values) &&
            step.eliminations == board.candidatesIn(unit.cells - cells.toSet(), values)
    }

    private fun technique() = Technique.entries.first { it.rule === this }
}

/**
 * [size] values of a unit whose only places are the same [size] cells. Those cells hold those values,
 * so their other candidates go. The premises are every empty cell of the unit.
 */
internal class HiddenSubset(private val size: Int) : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        for (unit in board.spec.units) {
            // One place is a hidden single.
            val options = (1..board.spec.size).filter { value ->
                unit.cells.count { value in board.candidates(it) } in 2..size
            }
            for (combination in options.combinations(size)) {
                val values = CandidateMask.of(*combination.toIntArray())
                val pattern = board.candidatesIn(unit.cells, values)
                val cells = pattern.map { it.cell }.distinct()
                if (cells.size != size) continue
                val eliminations = others(board, cells, values)
                if (eliminations.isEmpty()) continue
                return board.step(
                    technique(), listOf(unit), board.emptyCells(unit), pattern, eliminations = eliminations,
                )
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        val unit = step.units.singleOrNull() ?: return false
        val cells = step.pattern.map { it.cell }.distinct()
        val listed = step.pattern.map { it.value }.distinct()
        if (unit !in board.spec.units || listed.any { it !in 1..board.spec.size }) return false
        val values = CandidateMask.of(*listed.toIntArray())
        return step.placements.isEmpty() && step.eliminations.isNotEmpty() &&
            cells.size == size && values.count == size &&
            step.premises.map { it.cell } == board.emptyCells(unit) &&
            // Comparing with the whole unit proves that the values have no place outside the pattern.
            step.pattern == board.candidatesIn(unit.cells, values) &&
            values.values().all { value -> step.pattern.count { it.value == value } >= 2 } &&
            step.eliminations == others(board, cells, values)
    }

    private fun others(board: CandidateBoard, cells: List<Int>, values: CandidateMask) =
        board.candidatesIn(cells, CandidateMask(CandidateMask.all(board.spec.size).bits and values.bits.inv()))

    private fun technique() = Technique.entries.first { it.rule === this }
}

private fun union(masks: List<CandidateMask>) = CandidateMask(masks.fold(0) { bits, mask -> bits or mask.bits })

/** Every choice of [size] items in list order, first items first. */
internal fun <T> List<T>.combinations(size: Int): Sequence<List<T>> =
    if (size == 0) {
        sequenceOf(emptyList())
    } else {
        indices.asSequence().flatMap { i ->
            subList(i + 1, this.size).combinations(size - 1).map { listOf(this[i]) + it }
        }
    }
