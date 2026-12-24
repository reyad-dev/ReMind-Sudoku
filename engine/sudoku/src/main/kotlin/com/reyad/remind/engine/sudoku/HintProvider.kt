package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.CheckPolicy

/** 4-stage progressive hint disclosure matching docs/04. */
public enum class HintStage {
    FOCUS_UNIT,
    IDENTIFY_RULE,
    EXPLAIN,
    APPLY,
}

public sealed interface HintContent {
    /** Wrong player entry detected before logical deduction. Never silently overwritten. */
    public data class WrongEntry(
        val cell: Int,
        val enteredValue: Int,
        val policy: CheckPolicy,
    ) : HintContent

    /** Proven logical step computed from legal candidates (ignoring player notes). */
    public data class LogicalStep(val step: Step) : HintContent

    /** No supported logical step applies from the current board. Honest fallback, no guessing. */
    public data class Unavailable(val reason: String) : HintContent
}

/** Active hint tied to a specific board hash and monotonically increasing sequence ID. */
public data class HintState(
    val sequenceId: Long,
    val stateHash: Long,
    val stage: HintStage,
    val content: HintContent,
)

/**
 * Pure logical hint provider.
 * Checks wrong entries first (under [CheckPolicy.SOLUTION] or [CheckPolicy.RULES]),
 * then runs [LogicalSolver] on derived candidates (never trusting player notes).
 */
public class HintProvider(
    private val logicalSolver: LogicalSolver = LogicalSolver(),
) {
    public fun next(state: SudokuSessionState): HintContent {
        val policy = state.rules.checkPolicy
        if (policy != CheckPolicy.OFF) {
            val wrongCell = (0 until state.spec.cellCount).firstOrNull { cell ->
                !state.isGiven(cell) && state.board[cell] != Grid.EMPTY && state.isErrorCell(cell)
            }
            if (wrongCell != null) {
                return HintContent.WrongEntry(
                    cell = wrongCell,
                    enteredValue = state.board[wrongCell],
                    policy = policy,
                )
            }
        }

        val derived = CandidateBoard.of(state.board)
        if (derived.hasContradiction()) {
            return HintContent.Unavailable("Board has a contradiction; fix errors first")
        }
        // An undetected wrong entry can make an earlier elimination false, so each is checked again.
        val ruledOut = state.ruledOut.filter { (cell, value) ->
            value != state.solution[cell] && value in derived.candidates(cell)
        }
        val step = logicalSolver.next(derived.without(ruledOut))
            ?: logicalSolver.next(derived)
            ?: return HintContent.Unavailable("No supported logical step from current board")
        return HintContent.LogicalStep(step)
    }
}
