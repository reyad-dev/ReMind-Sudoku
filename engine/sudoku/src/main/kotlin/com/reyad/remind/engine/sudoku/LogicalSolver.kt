package com.reyad.remind.engine.sudoku

public enum class TraceOutcome {
    SOLVED,
    /** No enabled technique applies. The puzzle may still be solvable. */
    STALLED,
    /** The board cannot lead to a solution. */
    CONTRADICTION,
}

public data class LogicalTrace(
    val start: CandidateBoard,
    val steps: List<Step>,
    val end: CandidateBoard,
    val outcome: TraceOutcome,
)

/**
 * Solves the way a person does, one proven step at a time, without guessing or backtracking.
 * [enabled] techniques are always tried in [Technique] order, so a board always gives the same trace.
 */
public class LogicalSolver(enabled: Set<Technique> = Technique.entries.toSet()) {
    private val techniques = Technique.entries.filter { it in enabled }

    /** The next step, or null when [board] is contradictory or no technique applies. */
    public fun next(board: CandidateBoard): Step? =
        if (board.hasContradiction()) null else techniques.firstNotNullOfOrNull { it.rule.find(board) }

    public fun solve(start: CandidateBoard): LogicalTrace {
        val steps = mutableListOf<Step>()
        var board = start
        while (true) {
            val step = next(board) ?: break
            val result = board.apply(step)
            check(result is StepResult.Applied) { "${step.technique} failed its own proof: $result" }
            steps += step
            board = result.board
        }
        val outcome = when {
            board.hasContradiction() -> TraceOutcome.CONTRADICTION
            board.grid.isFull -> TraceOutcome.SOLVED
            else -> TraceOutcome.STALLED
        }
        return LogicalTrace(start, steps.toList(), board, outcome)
    }

    public companion object {
        /** Re-proves [steps] in order from [start] and stops at the first one that fails. */
        public fun replay(start: CandidateBoard, steps: List<Step>): StepResult =
            steps.fold(StepResult.Applied(start) as StepResult) { result, step ->
                if (result is StepResult.Applied) result.board.apply(step) else result
            }
    }
}
