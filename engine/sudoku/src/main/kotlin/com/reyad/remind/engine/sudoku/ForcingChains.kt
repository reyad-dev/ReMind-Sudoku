package com.reyad.remind.engine.sudoku

/**
 * Bounded Cell Forcing Chain (proof-by-contradiction & common elimination).
 *
 * For a bivalue cell `{a, b}`, propagate singles + hidden singles deterministically under each
 * assumption up to [MAX_PROP_STEPS] placements:
 * - Contradiction: if assuming `cell = a` hits a contradiction, eliminate `a` (and place `b`).
 * - Verity elimination: if BOTH branches eliminate `(target, v)`, eliminate `(target, v)`.
 *
 * [Step.premises] holds the pivot cell; [Step.pattern] holds its candidates.
 */
internal object ForcingChain : TechniqueRule {
    internal const val MAX_PROP_STEPS: Int = 40

    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        for (cell in 0 until spec.cellCount) {
            val mask = board.candidates(cell)
            if (mask.count != 2) continue
            val (a, b) = mask.values()
            val resA = propagate(board, cell, a)
            val resB = propagate(board, cell, b)

            if (resA.contradiction && !resB.contradiction) {
                return board.step(
                    technique = Technique.FORCING_CHAIN,
                    units = emptyList(),
                    premiseCells = listOf(cell),
                    pattern = listOf(Candidate(cell, a), Candidate(cell, b)),
                    placements = listOf(Candidate(cell, b)),
                    eliminations = listOf(Candidate(cell, a)),
                )
            }
            if (resB.contradiction && !resA.contradiction) {
                return board.step(
                    technique = Technique.FORCING_CHAIN,
                    units = emptyList(),
                    premiseCells = listOf(cell),
                    pattern = listOf(Candidate(cell, a), Candidate(cell, b)),
                    placements = listOf(Candidate(cell, a)),
                    eliminations = listOf(Candidate(cell, b)),
                )
            }
            if (!resA.contradiction && !resB.contradiction) {
                val commonElims = findCommonEliminations(board, resA, resB, excludeCell = cell)
                if (commonElims.isNotEmpty()) {
                    return board.step(
                        technique = Technique.FORCING_CHAIN,
                        units = emptyList(),
                        premiseCells = listOf(cell),
                        pattern = listOf(Candidate(cell, a), Candidate(cell, b)),
                        eliminations = commonElims,
                    )
                }
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.isNotEmpty() || step.premises.size != 1) return false
        val cell = step.premises.single().cell
        val mask = board.candidates(cell)
        if (mask.count != 2) return false
        val (a, b) = mask.values()
        if (step.pattern != listOf(Candidate(cell, a), Candidate(cell, b))) return false

        val resA = propagate(board, cell, a)
        val resB = propagate(board, cell, b)

        if (step.placements.isNotEmpty()) {
            return (resA.contradiction && !resB.contradiction &&
                step.placements == listOf(Candidate(cell, b)) &&
                step.eliminations == listOf(Candidate(cell, a))) ||
                (resB.contradiction && !resA.contradiction &&
                    step.placements == listOf(Candidate(cell, a)) &&
                    step.eliminations == listOf(Candidate(cell, b)))
        }
        if (resA.contradiction || resB.contradiction || step.eliminations.isEmpty()) return false
        return step.eliminations == findCommonEliminations(board, resA, resB, excludeCell = cell)
    }

    private data class PropResult(
        val contradiction: Boolean,
        val eliminated: Set<Candidate>,
    )

    private fun propagate(start: CandidateBoard, assumeCell: Int, assumeVal: Int): PropResult {
        val spec = start.spec
        var current = start.place(Candidate(assumeCell, assumeVal))
        val initialCands = (0 until spec.cellCount).flatMap { c ->
            start.candidates(c).values().map { Candidate(c, it) }
        }.toSet()

        repeat(MAX_PROP_STEPS) {
            if (current.hasContradiction()) {
                return PropResult(contradiction = true, eliminated = emptySet())
            }
            val single = NakedSingle.find(current) ?: HiddenSingle.find(current) ?: return PropResult(
                contradiction = false,
                eliminated = initialCands.filter { (c, v) -> v !in current.candidates(c) && current.grid[c] != v }.toSet(),
            )
            current = single.placements.fold(current) { b, p -> b.place(p) }
        }
        if (current.hasContradiction()) {
            return PropResult(contradiction = true, eliminated = emptySet())
        }
        return PropResult(
            contradiction = false,
            eliminated = initialCands.filter { (c, v) -> v !in current.candidates(c) && current.grid[c] != v }.toSet(),
        )
    }

    private fun findCommonEliminations(
        board: CandidateBoard,
        resA: PropResult,
        resB: PropResult,
        excludeCell: Int,
    ): List<Candidate> = (resA.eliminated intersect resB.eliminated)
        .filter { it.cell != excludeCell && it.value in board.candidates(it.cell) }
        .sortedWith(compareBy<Candidate> { it.cell }.thenBy { it.value })
}
