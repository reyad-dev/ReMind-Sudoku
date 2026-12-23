package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId

// ── G17 Color-Word Interference (Stroop-style) ───────────────────────────────

public enum class StroopColor(public val labelEn: String, public val labelAr: String, public val altShape: StroopShape) {
    RED("Red", "أحمر", StroopShape.CIRCLE),
    BLUE("Blue", "أزرق", StroopShape.SQUARE),
    GREEN("Green", "أخضر", StroopShape.TRIANGLE),
    YELLOW("Yellow", "أصفر", StroopShape.DIAMOND),
}

public enum class StroopShape(public val labelEn: String, public val labelAr: String) {
    CIRCLE("Circle", "دائرة"),
    SQUARE("Square", "مربع"),
    TRIANGLE("Triangle", "مثلث"),
    DIAMOND("Diamond", "معين"),
}

public data class StroopTrial(
    val wordColor: StroopColor,
    val inkColor: StroopColor,
    val accessibleShapeMode: Boolean = false,
) {
    val isCongruent: Boolean get() = wordColor == inkColor
    val wordEn: String get() = if (accessibleShapeMode) wordColor.altShape.labelEn else wordColor.labelEn
    val wordAr: String get() = if (accessibleShapeMode) wordColor.altShape.labelAr else wordColor.labelAr
    val expectedAnswer: StroopColor get() = inkColor
}

public data class StroopScore(
    val congruentCorrect: Int,
    val congruentTotal: Int,
    val incongruentCorrect: Int,
    val incongruentTotal: Int,
) {
    val totalCorrect: Int get() = congruentCorrect + incongruentCorrect
    val totalTrials: Int get() = congruentTotal + incongruentTotal
}

public object ColorWordInterferenceEngine {
    public val GAME_ID: GameId = GameId("color_word_interference")
    public const val CODEC_VERSION: Int = 1

    public fun generateTrials(
        count: Int,
        seed: Long,
        incongruentRatio: Double = 0.5,
        accessibleShapeMode: Boolean = false,
    ): List<StroopTrial> {
        require(count >= 2) { "count must be >= 2" }
        require(incongruentRatio in 0.0..1.0) { "incongruentRatio must be in 0.0..1.0" }
        val rng = SeededRandom(seed)
        val colors = StroopColor.entries
        val targetIncongruent = (count * incongruentRatio).toInt().coerceIn(0, count)
        val flags = MutableList(count) { idx -> idx < targetIncongruent }
        // Fisher-Yates shuffle
        for (i in flags.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = flags[i]
            flags[i] = flags[j]
            flags[j] = tmp
        }
        return flags.map { incongruent ->
            val ink = colors[rng.nextInt(colors.size)]
            val word = if (incongruent) {
                var w = colors[rng.nextInt(colors.size)]
                if (w == ink) w = colors[(ink.ordinal + 1) % colors.size]
                w
            } else {
                ink
            }
            StroopTrial(wordColor = word, inkColor = ink, accessibleShapeMode = accessibleShapeMode)
        }
    }

    public fun score(trials: List<StroopTrial>, answers: List<StroopColor>): StroopScore {
        require(trials.size == answers.size) { "Length mismatch" }
        var cc = 0
        var ct = 0
        var ic = 0
        var it = 0
        for (i in trials.indices) {
            val t = trials[i]
            val correct = answers[i] == t.expectedAnswer
            if (t.isCongruent) {
                ct++
                if (correct) cc++
            } else {
                it++
                if (correct) ic++
            }
        }
        return StroopScore(cc, ct, ic, it)
    }

    public fun encode(trials: List<StroopTrial>): String =
        "$CODEC_VERSION|" + trials.joinToString(",") {
            "${it.wordColor.ordinal}:${it.inkColor.ordinal}:${if (it.accessibleShapeMode) 1 else 0}"
        }

    public fun decode(encoded: String): List<StroopTrial> {
        val parts = encoded.split("|", limit = 2)
        require(parts.size == 2 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        if (parts[1].isBlank()) return emptyList()
        val colors = StroopColor.entries
        return parts[1].split(",").map { token ->
            val f = token.split(":")
            require(f.size == 3) { "Malformed trial token" }
            StroopTrial(
                wordColor = colors[f[0].toInt()],
                inkColor = colors[f[1].toInt()],
                accessibleShapeMode = f[2] == "1",
            )
        }
    }
}

// ── G18 Visual Search ────────────────────────────────────────────────────────

public data class SearchItem(
    val symbolId: Int,
    val isTarget: Boolean,
    val labelEn: String,
    val labelAr: String,
)

public data class VisualSearchPuzzle(
    val rows: Int,
    val cols: Int,
    val targetSymbolId: Int,
    val similarityLevel: Int,
    val items: List<SearchItem>,
) {
    init {
        require(rows in 2..12 && cols in 2..12) { "Grid size must be in 2..12" }
        require(items.size == rows * cols) { "Item count must equal rows * cols" }
    }

    val targetIndices: Set<Int> get() = items.indices.filterTo(mutableSetOf()) { items[it].isTarget }
    val targetCount: Int get() = targetIndices.size
}

public data class VisualSearchResult(
    val hits: Int,
    val misses: Int,
    val falseAlarms: Int,
    val exactMatch: Boolean,
)

public object VisualSearchEngine {
    public val GAME_ID: GameId = GameId("visual_search")
    public const val CODEC_VERSION: Int = 1

    public fun generate(
        rows: Int,
        cols: Int,
        targetCount: Int,
        similarityLevel: Int,
        seed: Long,
    ): VisualSearchPuzzle {
        val total = rows * cols
        require(rows in 2..12 && cols in 2..12) { "Grid size must be in 2..12" }
        require(targetCount in 1 until total) { "targetCount must be in 1 until rows*cols" }
        require(similarityLevel in 1..3) { "similarityLevel must be in 1..3" }
        val rng = SeededRandom(seed)
        val targetId = 0
        val distractorPool = when (similarityLevel) {
            1 -> listOf(1, 2, 3)
            2 -> listOf(1, 2)
            else -> listOf(1)
        }
        val indices = (0 until total).toMutableList()
        for (i in indices.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = indices[i]
            indices[i] = indices[j]
            indices[j] = tmp
        }
        val targetSet = indices.take(targetCount).toSet()
        val items = List(total) { idx ->
            val isTarget = idx in targetSet
            val sym = if (isTarget) targetId else distractorPool[rng.nextInt(distractorPool.size)]
            SearchItem(
                symbolId = sym,
                isTarget = isTarget,
                labelEn = if (isTarget) "Target" else "Distractor $sym",
                labelAr = if (isTarget) "هدف" else "مشتت $sym",
            )
        }
        return VisualSearchPuzzle(rows, cols, targetId, similarityLevel, items)
    }

    public fun evaluate(puzzle: VisualSearchPuzzle, selectedIndices: Set<Int>): VisualSearchResult {
        val targets = puzzle.targetIndices
        val validSelected = selectedIndices.filterTo(mutableSetOf()) { it in puzzle.items.indices }
        val hits = validSelected.count { it in targets }
        val misses = targets.count { it !in validSelected }
        val falseAlarms = validSelected.count { it !in targets }
        return VisualSearchResult(hits, misses, falseAlarms, exactMatch = misses == 0 && falseAlarms == 0)
    }

    public fun encode(puzzle: VisualSearchPuzzle): String =
        "$CODEC_VERSION|${puzzle.rows}x${puzzle.cols}|${puzzle.targetSymbolId}|${puzzle.similarityLevel}|" +
            puzzle.items.joinToString(",") { "${it.symbolId}:${if (it.isTarget) 1 else 0}" }

    public fun decode(encoded: String): VisualSearchPuzzle {
        val parts = encoded.split("|")
        require(parts.size == 5 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        val dims = parts[1].split("x")
        val rows = dims[0].toInt()
        val cols = dims[1].toInt()
        val targetId = parts[2].toInt()
        val sim = parts[3].toInt()
        val items = parts[4].split(",").map { tok ->
            val f = tok.split(":")
            val sym = f[0].toInt()
            val isT = f[1] == "1"
            SearchItem(sym, isT, if (isT) "Target" else "Distractor $sym", if (isT) "هدف" else "مشتت $sym")
        }
        return VisualSearchPuzzle(rows, cols, targetId, sim, items)
    }
}

// ── G19 Number Hunt ──────────────────────────────────────────────────────────

public data class NumberHuntPuzzle(
    val size: Int,
    val grid: List<Int>,
) {
    init {
        require(size in 3..7) { "size must be in 3..7" }
        require(grid.size == size * size) { "grid must have size*size cells" }
        require(grid.toSet().size == size * size && grid.min() == 1 && grid.max() == size * size) {
            "grid must contain each number 1..size*size exactly once"
        }
    }
}

public data class NumberHuntState(
    val puzzle: NumberHuntPuzzle,
    val nextExpected: Int = 1,
    val mistakes: Int = 0,
    val isPaused: Boolean = false,
) {
    val completed: Boolean get() = nextExpected > puzzle.size * puzzle.size

    public fun tapCell(index: Int): NumberHuntState {
        if (isPaused || completed || index !in puzzle.grid.indices) return this
        return if (puzzle.grid[index] == nextExpected) {
            copy(nextExpected = nextExpected + 1)
        } else {
            copy(mistakes = mistakes + 1)
        }
    }
}

public object NumberHuntEngine {
    public val GAME_ID: GameId = GameId("number_hunt")
    public const val CODEC_VERSION: Int = 1

    public fun generate(size: Int, seed: Long): NumberHuntPuzzle {
        require(size in 3..7) { "size must be in 3..7" }
        val rng = SeededRandom(seed)
        val nums = (1..size * size).toMutableList()
        for (i in nums.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = nums[i]
            nums[i] = nums[j]
            nums[j] = tmp
        }
        return NumberHuntPuzzle(size, nums)
    }

    public fun encode(state: NumberHuntState): String =
        "$CODEC_VERSION|${state.puzzle.size}|${state.nextExpected}|${state.mistakes}|" +
            "${if (state.isPaused) 1 else 0}|${state.puzzle.grid.joinToString(",")}"

    public fun decode(encoded: String): NumberHuntState {
        val parts = encoded.split("|")
        require(parts.size == 6 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        val size = parts[1].toInt()
        val next = parts[2].toInt()
        val mistakes = parts[3].toInt()
        val paused = parts[4] == "1"
        val grid = parts[5].split(",").map { it.toInt() }
        return NumberHuntState(NumberHuntPuzzle(size, grid), next, mistakes, paused)
    }
}

// ── G20 Find Difference ──────────────────────────────────────────────────────

public data class PatternCell(
    val shapeIndex: Int,
    val colorIndex: Int,
    val rotationSteps: Int,
) {
    public fun describeEn(): String = "shape $shapeIndex, color $colorIndex, rot ${rotationSteps * 90}"
    public fun describeAr(): String = "شكل $shapeIndex، لون $colorIndex، دوران ${rotationSteps * 90}"
}

public data class FindDifferencePuzzle(
    val rows: Int,
    val cols: Int,
    val original: List<PatternCell>,
    val mutated: List<PatternCell>,
    val mutatedIndices: Set<Int>,
) {
    init {
        require(rows in 2..8 && cols in 2..8) { "Grid size must be in 2..8" }
        require(original.size == rows * cols && mutated.size == rows * cols) { "Grid size mismatch" }
        require(mutatedIndices.size in 1..8) { "Must have 1..8 known mutations" }
    }

    public fun textDiffDescriptionsEn(): List<String> =
        mutatedIndices.sorted().map { idx ->
            val r = idx / cols
            val c = idx % cols
            "Cell ($r,$c): ${original[idx].describeEn()} -> ${mutated[idx].describeEn()}"
        }

    public fun textDiffDescriptionsAr(): List<String> =
        mutatedIndices.sorted().map { idx ->
            val r = idx / cols
            val c = idx % cols
            "خلية ($r,$c): ${original[idx].describeAr()} -> ${mutated[idx].describeAr()}"
        }
}

public object FindDifferenceEngine {
    public val GAME_ID: GameId = GameId("find_difference")
    public const val CODEC_VERSION: Int = 1

    public fun generate(rows: Int, cols: Int, differenceCount: Int, seed: Long): FindDifferencePuzzle {
        val total = rows * cols
        require(rows in 2..8 && cols in 2..8) { "Grid size must be in 2..8" }
        require(differenceCount in 1..8 && differenceCount <= total) { "differenceCount must be in 1..8" }
        val rng = SeededRandom(seed)
        val original = List(total) {
            PatternCell(
                shapeIndex = rng.nextInt(5),
                colorIndex = rng.nextInt(5),
                rotationSteps = rng.nextInt(4),
            )
        }
        val order = (0 until total).toMutableList()
        for (i in order.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = order[i]
            order[i] = order[j]
            order[j] = tmp
        }
        val mutatedSet = order.take(differenceCount).toSet()
        val mutated = original.mapIndexed { idx, cell ->
            if (idx !in mutatedSet) {
                cell
            } else {
                when (rng.nextInt(3)) {
                    0 -> cell.copy(shapeIndex = (cell.shapeIndex + 1) % 5)
                    1 -> cell.copy(colorIndex = (cell.colorIndex + 1) % 5)
                    else -> cell.copy(rotationSteps = (cell.rotationSteps + 1) % 4)
                }
            }
        }
        return FindDifferencePuzzle(rows, cols, original, mutated, mutatedSet)
    }

    public fun encode(puzzle: FindDifferencePuzzle): String =
        "$CODEC_VERSION|${puzzle.rows}x${puzzle.cols}|${puzzle.mutatedIndices.sorted().joinToString(",")}|" +
            puzzle.original.joinToString(",") { "${it.shapeIndex}:${it.colorIndex}:${it.rotationSteps}" } + "|" +
            puzzle.mutated.joinToString(",") { "${it.shapeIndex}:${it.colorIndex}:${it.rotationSteps}" }

    public fun decode(encoded: String): FindDifferencePuzzle {
        val parts = encoded.split("|")
        require(parts.size == 5 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        val dims = parts[1].split("x")
        val rows = dims[0].toInt()
        val cols = dims[1].toInt()
        val diffSet = parts[2].split(",").map { it.toInt() }.toSet()
        fun parseCells(raw: String): List<PatternCell> = raw.split(",").map { tok ->
            val f = tok.split(":")
            PatternCell(f[0].toInt(), f[1].toInt(), f[2].toInt())
        }
        return FindDifferencePuzzle(rows, cols, parseCells(parts[3]), parseCells(parts[4]), diffSet)
    }
}

// ── G21 Selective Attention ──────────────────────────────────────────────────

public data class AttentionStimulus(
    val symbolId: Int,
    val isTarget: Boolean,
    val similarity: Int,
)

public data class SelectiveAttentionResult(
    val hits: Int,
    val misses: Int,
    val falseAlarms: Int,
    val correctRejections: Int,
) {
    val totalTrials: Int get() = hits + misses + falseAlarms + correctRejections
}

public object SelectiveAttentionEngine {
    public val GAME_ID: GameId = GameId("selective_attention")
    public const val CODEC_VERSION: Int = 1

    public fun generateStream(
        count: Int,
        targetRate: Double,
        similarity: Int,
        seed: Long,
    ): List<AttentionStimulus> {
        require(count >= 1) { "count must be >= 1" }
        require(targetRate in 0.0..1.0) { "targetRate must be in 0.0..1.0" }
        require(similarity in 1..3) { "similarity must be in 1..3" }
        val rng = SeededRandom(seed)
        val numTargets = (count * targetRate).toInt().coerceIn(0, count)
        val flags = MutableList(count) { idx -> idx < numTargets }
        for (i in flags.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = flags[i]
            flags[i] = flags[j]
            flags[j] = tmp
        }
        val distractors = when (similarity) {
            1 -> listOf(1, 2, 3)
            2 -> listOf(1, 2)
            else -> listOf(1)
        }
        return flags.map { isT ->
            AttentionStimulus(
                symbolId = if (isT) 0 else distractors[rng.nextInt(distractors.size)],
                isTarget = isT,
                similarity = similarity,
            )
        }
    }

    public fun score(
        stream: List<AttentionStimulus>,
        responses: List<Boolean>,
    ): SelectiveAttentionResult {
        require(stream.size == responses.size) { "Length mismatch" }
        var hits = 0
        var misses = 0
        var falseAlarms = 0
        var correctRejections = 0
        for (i in stream.indices) {
            val t = stream[i].isTarget
            val r = responses[i]
            when {
                t && r -> hits++
                t && !r -> misses++
                !t && r -> falseAlarms++
                else -> correctRejections++
            }
        }
        return SelectiveAttentionResult(hits, misses, falseAlarms, correctRejections)
    }

    public fun encode(stream: List<AttentionStimulus>): String =
        "$CODEC_VERSION|" + stream.joinToString(",") { "${it.symbolId}:${if (it.isTarget) 1 else 0}:${it.similarity}" }

    public fun decode(encoded: String): List<AttentionStimulus> {
        val parts = encoded.split("|", limit = 2)
        require(parts.size == 2 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        if (parts[1].isBlank()) return emptyList()
        return parts[1].split(",").map { tok ->
            val f = tok.split(":")
            AttentionStimulus(f[0].toInt(), f[1] == "1", f[2].toInt())
        }
    }
}
