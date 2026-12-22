package com.reyad.remind.engine.sudoku

/**
 * All places for a value in one unit also lie in a second unit, so the value leaves the rest of the
 * second unit. Covers both directions: region to line (pointing) and line to region (claiming).
 * [Step.units] holds the unit that locks the value, then the unit that loses it.
 */
internal object LockedCandidates : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val units = board.spec.units
        for (source in units) for (value in 1..board.spec.size) {
            val places = source.cells.filter { value in board.candidates(it) }
            // One place is a hidden single.
            if (places.size < 2) continue
            for (target in units) {
                if (target == source || !target.cells.containsAll(places)) continue
                val eliminations = eliminations(board, source, target, value)
                if (eliminations.isEmpty()) continue
                return board.step(
                    Technique.LOCKED_CANDIDATES, listOf(source, target), board.emptyCells(source),
                    places.map { Candidate(it, value) }, eliminations = eliminations,
                )
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.size != 2 || !board.spec.units.containsAll(step.units)) return false
        val (source, target) = step.units
        val value = step.pattern.map { it.value }.distinct().singleOrNull() ?: return false
        return source != target && step.placements.isEmpty() && step.eliminations.isNotEmpty() &&
            step.premises.map { it.cell } == board.emptyCells(source) &&
            step.pattern.size >= 2 &&
            step.pattern.map { it.cell } == step.premises.filter { value in it.candidates }.map { it.cell } &&
            step.pattern.all { it.cell in target.cells } &&
            step.eliminations == eliminations(board, source, target, value)
    }

    private fun eliminations(board: CandidateBoard, source: BoardUnit, target: BoardUnit, value: Int) =
        board.candidatesIn(target.cells - source.cells.toSet(), CandidateMask.of(value))
}
