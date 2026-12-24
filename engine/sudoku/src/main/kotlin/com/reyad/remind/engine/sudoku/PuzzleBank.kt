package com.reyad.remind.engine.sudoku

import com.reyad.remind.core.gameapi.GenerationResult
import com.reyad.remind.core.gameapi.SeededRandom

/** A generated puzzle paired with its exact logical classification and canonical fingerprint. */
public data class ClassifiedPuzzle(
    val puzzle: SudokuPuzzle,
    val classification: DifficultyClassification.Ranked,
    val fingerprint: String,
)

public interface FallbackPuzzleBank {
    /** Returns a prevalidated puzzle for the exact [spec], [difficulty], and [generatorVersion], or null. */
    public fun take(
        spec: BoardSpec,
        difficulty: Difficulty,
        generatorVersion: Int,
        excludedFingerprints: Set<String> = emptySet(),
    ): ClassifiedPuzzle?
}

public class InMemoryFallbackBank(
    entries: List<ClassifiedPuzzle> = emptyList(),
) : FallbackPuzzleBank {
    private val byKey: Map<BankKey, List<ClassifiedPuzzle>> = entries.groupBy {
        BankKey(it.puzzle.givens.spec, it.classification.difficulty, it.puzzle.generatorVersion)
    }

    override fun take(
        spec: BoardSpec,
        difficulty: Difficulty,
        generatorVersion: Int,
        excludedFingerprints: Set<String>,
    ): ClassifiedPuzzle? = byKey[BankKey(spec, difficulty, generatorVersion)]
        ?.firstOrNull { it.fingerprint !in excludedFingerprints }

    private data class BankKey(val spec: BoardSpec, val difficulty: Difficulty, val generatorVersion: Int)
}

/**
 * Bounded per-tier puzzle cache (docs/04 recommends 3–5 per classic tier).
 * Deduplicates by canonical fingerprint and never substitutes another tier.
 */
public class PuzzleCache(public val maxPerTier: Int = DEFAULT_MAX_PER_TIER) {
    init {
        require(maxPerTier > 0) { "maxPerTier must be positive: $maxPerTier" }
    }

    private val entries = mutableMapOf<Pair<BoardSpec, Difficulty>, ArrayDeque<ClassifiedPuzzle>>()

    public fun size(spec: BoardSpec, difficulty: Difficulty): Int =
        entries[spec to difficulty]?.size ?: 0

    public fun put(item: ClassifiedPuzzle): Boolean {
        val key = item.puzzle.givens.spec to item.classification.difficulty
        val queue = entries.getOrPut(key) { ArrayDeque() }
        if (queue.any { it.fingerprint == item.fingerprint }) return false
        if (queue.size >= maxPerTier) queue.removeFirst()
        queue.addLast(item)
        return true
    }

    public fun take(
        spec: BoardSpec,
        difficulty: Difficulty,
        excludedFingerprints: Set<String> = emptySet(),
    ): ClassifiedPuzzle? {
        val queue = entries[spec to difficulty] ?: return null
        val match = queue.firstOrNull { it.fingerprint !in excludedFingerprints } ?: return null
        queue.remove(match)
        return match
    }

    public companion object {
        public const val DEFAULT_MAX_PER_TIER: Int = 5
    }
}

/**
 * Generates puzzles targeting an exact [Difficulty] with bounded retries and no silent downgrade.
 * Tiers in [bundledBank] are served from it at once.
 * Falls back only to [fallbackBank] entries matching the exact same spec, tier, and generator version.
 */
public class TieredPuzzleGenerator(
    private val generator: PuzzleGenerator = PuzzleGenerator(),
    private val classifier: DifficultyClassifier = DifficultyClassifier(),
    private val fallbackBank: FallbackPuzzleBank = InMemoryFallbackBank(),
    private val cache: PuzzleCache? = null,
    private val bundledBank: BundledPuzzleBank? = null,
) {
    public suspend fun generate(
        spec: BoardSpec,
        target: Difficulty,
        baseSeed: Long,
        maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
        excludedFingerprints: Set<String> = emptySet(),
        perAttemptBudgetMillis: Long = PuzzleGenerator.DEFAULT_BUDGET_MILLIS,
    ): GenerationResult<ClassifiedPuzzle> {
        require(maxAttempts > 0) { "maxAttempts must be positive: $maxAttempts" }
        bundledBank?.draw(spec, target, baseSeed, excludedFingerprints)?.let { return GenerationResult.Success(it) }
        cache?.take(spec, target, excludedFingerprints)?.let { return GenerationResult.Success(it) }

        val random = SeededRandom(baseSeed)
        val minClues = targetMinClues(spec, target)
        repeat(maxAttempts) {
            val seed = random.nextLong()
            val generated = generator.generate(
                spec = spec,
                seed = seed,
                minClues = minClues,
                budgetMillis = perAttemptBudgetMillis,
            )
            if (generated is GenerationResult.Success) {
                val puzzle = generated.puzzle
                val fingerprint = ClueFingerprint.of(puzzle)
                if (fingerprint !in excludedFingerprints) {
                    val classification = classifier.classify(puzzle)
                    if (classification is DifficultyClassification.Ranked) {
                        val classified = ClassifiedPuzzle(puzzle, classification, fingerprint)
                        if (classification.difficulty == target) {
                            return GenerationResult.Success(classified)
                        }
                        // Cache useful exact-band puzzles for other tiers when available.
                        cache?.put(classified)
                    }
                }
            }
        }

        fallbackBank.take(spec, target, PuzzleGenerator.VERSION, excludedFingerprints)
            ?.let { return GenerationResult.Success(it) }

        return GenerationResult.Unavailable(
            "No unique ${target.id} puzzle found within $maxAttempts attempts (no fallback available)",
        )
    }

    private fun targetMinClues(spec: BoardSpec, difficulty: Difficulty): Int =
        if (spec.size == 9) {
            when (difficulty) {
                Difficulty.FAST -> 61
                Difficulty.EASY -> 34
                Difficulty.MEDIUM -> 22
                Difficulty.HARD -> 0
                Difficulty.EXPERT -> 0
                else -> 0
            }
        } else {
            0
        }

    public companion object {
        public const val DEFAULT_MAX_ATTEMPTS: Int = 200
    }
}
