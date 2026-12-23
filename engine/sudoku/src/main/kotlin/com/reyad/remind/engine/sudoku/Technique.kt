package com.reyad.remind.engine.sudoku

/**
 * Human solving techniques. Declaration order is the priority order, easiest first.
 * [id] is stable and may be stored. Raise [version] when a technique finds or proves steps differently.
 */
public enum class Technique(public val id: String, public val version: Int, internal val rule: TechniqueRule) {
    NAKED_SINGLE("naked_single", 1, NakedSingle),
    HIDDEN_SINGLE("hidden_single", 1, HiddenSingle),
    LOCKED_CANDIDATES("locked_candidates", 1, LockedCandidates),
    NAKED_PAIR("naked_pair", 1, NakedSubset(2)),
    HIDDEN_PAIR("hidden_pair", 1, HiddenSubset(2)),
    NAKED_TRIPLE("naked_triple", 1, NakedSubset(3)),
    HIDDEN_TRIPLE("hidden_triple", 1, HiddenSubset(3)),
    NAKED_QUAD("naked_quad", 1, NakedSubset(4)),
    HIDDEN_QUAD("hidden_quad", 1, HiddenSubset(4)),
    X_WING("x_wing", 1, BasicFish(2)),
    SWORDFISH("swordfish", 1, BasicFish(3)),
    XY_WING("xy_wing", 1, XYWing),
    XYZ_WING("xyz_wing", 1, XYZWing),
    JELLYFISH("jellyfish", 1, BasicFish(4)),
    SIMPLE_COLORING("simple_coloring", 1, SimpleColoring),
    W_WING("w_wing", 1, WWing),
    AIC("aic", 1, BoundedAic),
    GROUPED_AIC("grouped_aic", 1, GroupedAic),
    FORCING_CHAIN("forcing_chain", 1, ForcingChain),
    ;

    /** Key of the localized explanation template. */
    public val explanationKey: String get() = "technique_$id"
}

internal interface TechniqueRule {
    /** The first step in a fixed order, or null when the pattern is absent. */
    fun find(board: CandidateBoard): Step?

    /** Whether the conclusions follow from premises that are already known to match [board]. */
    fun proves(board: CandidateBoard, step: Step): Boolean
}

/** A cell with one candidate left. Lowest cell first. */
internal object NakedSingle : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val cell = (0 until board.spec.cellCount).firstOrNull { board.candidates(it).count == 1 } ?: return null
        val placement = Candidate(cell, board.candidates(cell).values().single())
        return board.step(
            Technique.NAKED_SINGLE, emptyList(), listOf(cell), listOf(placement), placements = listOf(placement),
        )
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        val premise = step.premises.singleOrNull() ?: return false
        return step.units.isEmpty() && step.eliminations.isEmpty() && premise.candidates.count == 1 &&
            step.pattern == step.placements &&
            step.placements == listOf(Candidate(premise.cell, premise.candidates.values().single()))
    }
}

/** A value with one place left in a unit. Units in [BoardSpec.units] order, then lowest value first. */
internal object HiddenSingle : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        for (unit in board.spec.units) for (value in 1..board.spec.size) {
            val cell = unit.cells.filter { value in board.candidates(it) }.singleOrNull() ?: continue
            val placement = listOf(Candidate(cell, value))
            return board.step(
                Technique.HIDDEN_SINGLE, listOf(unit), board.emptyCells(unit), placement, placements = placement,
            )
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        val unit = step.units.singleOrNull() ?: return false
        val placement = step.placements.singleOrNull() ?: return false
        // The proof needs every empty cell of the unit, to show that no other one can take the value.
        return unit in board.spec.units && step.eliminations.isEmpty() &&
            step.pattern == step.placements &&
            step.premises.map { it.cell } == board.emptyCells(unit) &&
            step.premises.filter { placement.value in it.candidates }.map { it.cell } == listOf(placement.cell)
    }
}

internal fun CandidateBoard.emptyCells(unit: BoardUnit): List<Int> = unit.cells.filter { grid[it] == Grid.EMPTY }

/** The [values] still possible in [cells], by cell and then value. */
internal fun CandidateBoard.candidatesIn(cells: List<Int>, values: CandidateMask): List<Candidate> =
    cells.flatMap { cell ->
        CandidateMask(candidates(cell).bits and values.bits).values().map { Candidate(cell, it) }
    }

internal fun CandidateBoard.step(
    technique: Technique,
    units: List<BoardUnit>,
    premiseCells: List<Int>,
    pattern: List<Candidate>,
    placements: List<Candidate> = emptyList(),
    eliminations: List<Candidate> = emptyList(),
): Step = Step(
    technique = technique,
    techniqueVersion = technique.version,
    units = units,
    premises = premiseCells.map { CellPremise(it, candidates(it)) },
    pattern = pattern,
    placements = placements,
    eliminations = eliminations,
    beforeHash = stateHash,
)
