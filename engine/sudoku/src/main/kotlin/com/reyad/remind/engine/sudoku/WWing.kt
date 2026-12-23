package com.reyad.remind.engine.sudoku

/**
 * W-Wing: two bivalue cells `a < b` sharing the same pair `{x, y}` and a strong link `(s1, s2)`
 * on `x` in some unit such that `s1` sees `a` and `s2` sees `b` (or vice versa), with `{s1, s2}`
 * disjoint from `{a, b}`. One of `a, b` must be `y`, so `y` leaves every cell seeing both `a` and `b`.
 *
 * [Step.units] holds the single strong-link unit.
 * [Step.premises] holds `[a, b, s1, s2]` with `a < b` and `s1 < s2`.
 */
internal object WWing : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        val bivalueCells = (0 until spec.cellCount).filter { board.candidates(it).count == 2 }
        val byMask = bivalueCells.groupBy { board.candidates(it) }

        for ((mask, cells) in byMask) {
            if (cells.size < 2) continue
            val (v1, v2) = mask.values()
            for (pair in cells.combinations(2)) {
                val (a, b) = pair
                val commonPeers = (spec.peers(a).toSet() intersect spec.peers(b).toSet()) - setOf(a, b)
                if (commonPeers.isEmpty()) continue
                for ((linkVal, elimVal) in listOf(v1 to v2, v2 to v1)) {
                    val eliminations = board.candidatesIn(commonPeers.sorted(), CandidateMask.of(elimVal))
                    if (eliminations.isEmpty()) continue
                    for (unit in spec.units) {
                        val places = unit.cells.filter { linkVal in board.candidates(it) }
                        if (places.size != 2) continue
                        val (s1, s2) = places
                        if (s1 == a || s1 == b || s2 == a || s2 == b) continue
                        if (!linksPair(spec, a, b, s1, s2)) continue
                        return board.step(
                            technique = Technique.W_WING,
                            units = listOf(unit),
                            premiseCells = listOf(a, b, s1, s2),
                            pattern = listOf(
                                Candidate(a, v1), Candidate(a, v2),
                                Candidate(b, v1), Candidate(b, v2),
                                Candidate(s1, linkVal), Candidate(s2, linkVal),
                            ),
                            eliminations = eliminations,
                        )
                    }
                }
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.size != 1 || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        val unit = step.units.single()
        if (unit !in board.spec.units || step.premises.size != 4) return false
        val (pa, pb, ps1, ps2) = step.premises
        val a = pa.cell
        val b = pb.cell
        val s1 = ps1.cell
        val s2 = ps2.cell
        if (a >= b || s1 >= s2 || s1 == a || s1 == b || s2 == a || s2 == b) return false
        if (pa.candidates.count != 2 || pa.candidates != pb.candidates) return false
        if (!linksPair(board.spec, a, b, s1, s2)) return false
        if (s1 !in unit.cells || s2 !in unit.cells) return false

        val (v1, v2) = pa.candidates.values()
        val elimVal = step.eliminations.map { it.value }.distinct().singleOrNull() ?: return false
        val linkVal = when (elimVal) {
            v1 -> v2
            v2 -> v1
            else -> return false
        }
        val places = unit.cells.filter { linkVal in board.candidates(it) }
        if (places != listOf(s1, s2)) return false

        val commonPeers = (board.spec.peers(a).toSet() intersect board.spec.peers(b).toSet()) - setOf(a, b)
        val expectedElims = board.candidatesIn(commonPeers.sorted(), CandidateMask.of(elimVal))
        return expectedElims == step.eliminations
    }

    private fun linksPair(spec: BoardSpec, a: Int, b: Int, s1: Int, s2: Int): Boolean {
        val peersS1 = spec.peers(s1)
        val peersS2 = spec.peers(s2)
        return (a in peersS1 && b in peersS2) || (b in peersS1 && a in peersS2)
    }
}
