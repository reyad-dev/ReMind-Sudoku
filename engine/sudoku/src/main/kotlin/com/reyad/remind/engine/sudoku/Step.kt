package com.reyad.remind.engine.sudoku

/** The exact candidates a proof relies on in [cell]. */
public data class CellPremise(val cell: Int, val candidates: CandidateMask)

/**
 * One deduction and the evidence for it. [premises] holds every cell the proof depends on, and [pattern]
 * the candidates that form the technique. With [units] and the conclusions they are the arguments for
 * [Technique.explanationKey].
 *
 * A placement also removes its value from the cell's peers. That follows from the rules, so it is not
 * repeated in [eliminations].
 */
public data class Step(
    val technique: Technique,
    val techniqueVersion: Int,
    val units: List<BoardUnit>,
    val premises: List<CellPremise>,
    val pattern: List<Candidate>,
    val placements: List<Candidate>,
    val eliminations: List<Candidate>,
    /** [CandidateBoard.stateHash] of the only board this step applies to. */
    val beforeHash: Long,
)

public enum class StepRejection {
    /** The board changed since the step was found. */
    STALE_BOARD,
    /** The step was made by another version of its technique. */
    UNSUPPORTED_VERSION,
    /** A listed cell does not have the stated candidates. */
    WRONG_PREMISE,
    /** The premises do not justify the conclusions. */
    NOT_PROVEN,
}

public sealed interface StepResult {
    public data class Applied(val board: CandidateBoard) : StepResult
    public data class Rejected(val reason: StepRejection) : StepResult
}

/** Applies [step] only after checking its proof again, without trusting whoever built it. */
public fun CandidateBoard.apply(step: Step): StepResult {
    val rejection = when {
        step.beforeHash != stateHash -> StepRejection.STALE_BOARD
        step.techniqueVersion != step.technique.version -> StepRejection.UNSUPPORTED_VERSION
        step.premises.any { it.cell !in 0 until spec.cellCount || candidates(it.cell) != it.candidates } ->
            StepRejection.WRONG_PREMISE
        !step.technique.rule.proves(this, step) -> StepRejection.NOT_PROVEN
        else -> null
    }
    if (rejection != null) return StepResult.Rejected(rejection)
    return StepResult.Applied(step.placements.fold(without(step.eliminations), CandidateBoard::place))
}
