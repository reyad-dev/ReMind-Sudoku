package com.reyad.remind.engine.sudoku

/**
 * Solver-based difficulty tiers matching docs/04.
 * Ordinal order is easiest to hardest. [weight] is the initial design effort weight per step.
 */
public enum class Difficulty(public val id: String, public val weight: Int) {
    FAST("fast", 1),
    EASY("easy", 1),
    MEDIUM("medium", 3),
    HARD("hard", 6),
    EXPERT("expert", 10),
    EXTREME("extreme", 16),
    MASTER("master", 24),
    GRANDMASTER("grandmaster", 36),
    ;

    public companion object {
        /** Tiers reachable & verified by smoke generation. Advanced tiers stay hidden until fallback bank is populated. */
        public val ENABLED_CLASSIC_9: List<Difficulty> = listOf(FAST, EASY, MEDIUM, HARD, EXPERT)
    }
}

/** The tier each technique first unlocks. Singles default to EASY; FAST is a step-count exception. */
public val Technique.difficultyTier: Difficulty
    get() = when (this) {
        Technique.NAKED_SINGLE, Technique.HIDDEN_SINGLE -> Difficulty.EASY
        Technique.LOCKED_CANDIDATES, Technique.NAKED_PAIR, Technique.HIDDEN_PAIR -> Difficulty.MEDIUM
        Technique.NAKED_TRIPLE, Technique.HIDDEN_TRIPLE, Technique.NAKED_QUAD, Technique.HIDDEN_QUAD,
        Technique.X_WING,
        -> Difficulty.HARD
        Technique.SWORDFISH, Technique.XY_WING, Technique.XYZ_WING -> Difficulty.EXPERT
        Technique.JELLYFISH, Technique.SIMPLE_COLORING, Technique.W_WING -> Difficulty.EXTREME
        Technique.AIC, Technique.GROUPED_AIC -> Difficulty.MASTER
        Technique.FORCING_CHAIN -> Difficulty.GRANDMASTER
    }

public sealed interface DifficultyClassification {
    public val trace: LogicalTrace

    public data class Ranked(
        val difficulty: Difficulty,
        val effortScore: Int,
        val stepCount: Int,
        val techniqueCounts: Map<Technique, Int>,
        override val trace: LogicalTrace,
    ) : DifficultyClassification

    /** The logical solver did not complete the board, so no tier is assigned. */
    public data class Unranked(
        val outcome: TraceOutcome,
        override val trace: LogicalTrace,
    ) : DifficultyClassification
}

/**
 * Classifies a puzzle strictly from its deterministic [LogicalSolver] trace.
 * Never claims minimal possible technique; never assigns a tier to stalled or contradictory boards.
 */
public class DifficultyClassifier(private val solver: LogicalSolver = LogicalSolver()) {
    public fun classify(puzzle: SudokuPuzzle): DifficultyClassification =
        classify(CandidateBoard.of(puzzle.givens))

    public fun classify(start: CandidateBoard): DifficultyClassification {
        val trace = solver.solve(start)
        if (trace.outcome != TraceOutcome.SOLVED) {
            return DifficultyClassification.Unranked(trace.outcome, trace)
        }
        val counts = trace.steps.groupingBy { it.technique }.eachCount()
        val highest = trace.steps.maxOfOrNull { it.technique.difficultyTier } ?: Difficulty.EASY
        val placementSteps = trace.steps.count { it.placements.isNotEmpty() }
        val difficulty = if (
            highest == Difficulty.EASY &&
            start.spec.size == 9 &&
            placementSteps <= FAST_MAX_PLACEMENTS
        ) {
            Difficulty.FAST
        } else {
            highest
        }
        val effortScore = trace.steps.sumOf { it.technique.difficultyTier.weight }
        return DifficultyClassification.Ranked(
            difficulty = difficulty,
            effortScore = effortScore,
            stepCount = trace.steps.size,
            techniqueCounts = counts,
            trace = trace,
        )
    }

    public companion object {
        /** Raise when technique priority, weights, or FAST threshold changes. */
        public const val MODEL_VERSION: Int = 2
        public const val FAST_MAX_PLACEMENTS: Int = 20
    }
}
