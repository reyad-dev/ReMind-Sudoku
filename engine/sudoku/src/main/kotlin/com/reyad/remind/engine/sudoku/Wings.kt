package com.reyad.remind.engine.sudoku

/**
 * Pivot `{x, y}` seeing two pincers `{x, z}` and `{y, z}`. Since the pivot must take `x` or `y`,
 * one pincer must hold `z`, so `z` leaves every cell that sees both pincers.
 *
 * [Step.premises] holds `[pivot, pincerA, pincerB]` with `pincerA < pincerB`.
 */
internal object XYWing : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        val all = CandidateMask.all(spec.size)
        for (pivot in 0 until spec.cellCount) {
            val pivotMask = board.candidates(pivot)
            if (pivotMask.count != 2) continue
            val pincers = spec.peers(pivot).filter { board.candidates(it).count == 2 }
            for (pair in pincers.combinations(2)) {
                val (a, b) = pair
                val z = commonWingValue(pivotMask, board.candidates(a), board.candidates(b)) ?: continue
                val eliminations = eliminations(board, listOf(a, b), exclude = setOf(pivot, a, b), value = z)
                if (eliminations.isEmpty()) continue
                val cells = listOf(pivot, a, b)
                return board.step(
                    technique = Technique.XY_WING,
                    units = emptyList(),
                    premiseCells = cells,
                    pattern = board.candidatesIn(cells, all),
                    eliminations = eliminations,
                )
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.isNotEmpty() || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        if (step.premises.size != 3) return false
        val (p, a, b) = step.premises
        val spec = board.spec
        if (p.cell == a.cell || p.cell == b.cell || a.cell >= b.cell) return false
        val pivotPeers = spec.peers(p.cell)
        if (a.cell !in pivotPeers || b.cell !in pivotPeers) return false
        val z = commonWingValue(p.candidates, a.candidates, b.candidates) ?: return false
        val cells = listOf(p.cell, a.cell, b.cell)
        return step.pattern == board.candidatesIn(cells, CandidateMask.all(spec.size)) &&
            step.eliminations == eliminations(board, listOf(a.cell, b.cell), exclude = cells.toSet(), value = z)
    }

    private fun commonWingValue(pivot: CandidateMask, a: CandidateMask, b: CandidateMask): Int? {
        if (pivot.count != 2 || a.count != 2 || b.count != 2) return null
        val sharedA = pivot.bits and a.bits
        val sharedB = pivot.bits and b.bits
        if (sharedA.countOneBits() != 1 || sharedB.countOneBits() != 1) return null
        if ((sharedA or sharedB) != pivot.bits) return null
        val zBits = a.bits and pivot.bits.inv()
        if (zBits.countOneBits() != 1 || zBits != (b.bits and pivot.bits.inv())) return null
        return CandidateMask(zBits).values().single()
    }
}

/**
 * Pivot `{x, y, z}` seeing two pincers `{x, z}` and `{y, z}`. One of the three cells must hold `z`,
 * so `z` leaves every cell that sees all three.
 *
 * [Step.premises] holds `[pivot, pincerA, pincerB]` with `pincerA < pincerB`.
 */
internal object XYZWing : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        val all = CandidateMask.all(spec.size)
        for (pivot in 0 until spec.cellCount) {
            val pivotMask = board.candidates(pivot)
            if (pivotMask.count != 3) continue
            val pincers = spec.peers(pivot).filter {
                val m = board.candidates(it)
                m.count == 2 && (m.bits and pivotMask.bits) == m.bits
            }
            for (pair in pincers.combinations(2)) {
                val (a, b) = pair
                val z = commonWingValue(pivotMask, board.candidates(a), board.candidates(b)) ?: continue
                val cells = listOf(pivot, a, b)
                val eliminations = eliminations(board, cells, exclude = cells.toSet(), value = z)
                if (eliminations.isEmpty()) continue
                return board.step(
                    technique = Technique.XYZ_WING,
                    units = emptyList(),
                    premiseCells = cells,
                    pattern = board.candidatesIn(cells, all),
                    eliminations = eliminations,
                )
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.isNotEmpty() || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        if (step.premises.size != 3) return false
        val (p, a, b) = step.premises
        val spec = board.spec
        if (p.cell == a.cell || p.cell == b.cell || a.cell >= b.cell) return false
        val pivotPeers = spec.peers(p.cell)
        if (a.cell !in pivotPeers || b.cell !in pivotPeers) return false
        val z = commonWingValue(p.candidates, a.candidates, b.candidates) ?: return false
        val cells = listOf(p.cell, a.cell, b.cell)
        return step.pattern == board.candidatesIn(cells, CandidateMask.all(spec.size)) &&
            step.eliminations == eliminations(board, cells, exclude = cells.toSet(), value = z)
    }

    private fun commonWingValue(pivot: CandidateMask, a: CandidateMask, b: CandidateMask): Int? {
        if (pivot.count != 3 || a.count != 2 || b.count != 2) return null
        if ((a.bits or b.bits) != pivot.bits) return null
        val zBits = a.bits and b.bits
        if (zBits.countOneBits() != 1) return null
        return CandidateMask(zBits).values().single()
    }
}

/** Cells outside [exclude] that see every cell in [seen] and still allow [value], ascending. */
private fun eliminations(
    board: CandidateBoard,
    seen: List<Int>,
    exclude: Set<Int>,
    value: Int,
): List<Candidate> {
    val common = seen.map { board.spec.peers(it).toSet() }.reduce { acc, next -> acc intersect next }
    val targets = (common - exclude).sorted()
    return board.candidatesIn(targets, CandidateMask.of(value))
}
