package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId

// ── G27 Tangram-style (discrete grid rotations, exact cover validation) ───────

public data class TangramPiece(
    val id: String,
    val baseCells: Set<GridPoint>,
)

public data class TangramPlacement(
    val pieceId: String,
    val offsetX: Int,
    val offsetY: Int,
    val rotationSteps: Int, // 0..3 (90 deg steps)
)

public data class TangramPuzzle(
    val silhouette: Set<GridPoint>,
    val pieces: List<TangramPiece>,
)

public object TangramEngine {
    public val GAME_ID: GameId = GameId("tangram")
    public const val CODEC_VERSION: Int = 1

    public fun placedCells(piece: TangramPiece, placement: TangramPlacement): Set<GridPoint> {
        var shape = MentalRotationEngine.normalize(piece.baseCells)
        val steps = ((placement.rotationSteps % 4) + 4) % 4
        repeat(steps) { shape = MentalRotationEngine.rotate90(shape) }
        return shape.mapTo(mutableSetOf()) { GridPoint(it.x + placement.offsetX, it.y + placement.offsetY) }
    }

    /** Exact cover validator: every piece used once, no overlaps, covers silhouette exactly. */
    public fun isExactCover(puzzle: TangramPuzzle, placements: List<TangramPlacement>): Boolean {
        if (placements.size != puzzle.pieces.size) return false
        val pieceMap = puzzle.pieces.associateBy { it.id }
        val usedIds = mutableSetOf<String>()
        val covered = mutableSetOf<GridPoint>()
        for (p in placements) {
            val piece = pieceMap[p.pieceId] ?: return false
            if (!usedIds.add(p.pieceId)) return false
            val cells = placedCells(piece, p)
            for (c in cells) {
                if (c !in puzzle.silhouette) return false
                if (!covered.add(c)) return false
            }
        }
        return covered == puzzle.silhouette
    }

    public fun builtInPuzzle(): TangramPuzzle = TangramPuzzle(
        silhouette = buildSet {
            for (x in 0..2) for (y in 0..1) add(GridPoint(x, y))
        },
        pieces = listOf(
            TangramPiece("L", setOf(GridPoint(0, 0), GridPoint(0, 1), GridPoint(1, 0))),
            TangramPiece("I", setOf(GridPoint(0, 1), GridPoint(1, 0), GridPoint(1, 1))),
        ),
    )

    public fun encode(puzzle: TangramPuzzle): String =
        "$CODEC_VERSION|" + puzzle.silhouette.sortedWith(compareBy({ it.y }, { it.x }))
            .joinToString(",") { "${it.x}:${it.y}" } + "|" +
            puzzle.pieces.joinToString(";") { piece ->
                "${piece.id}=" + piece.baseCells.sortedWith(compareBy({ it.y }, { it.x }))
                    .joinToString(",") { "${it.x}:${it.y}" }
            }
}

// ── G28 Connect Paths (disjoint paths, full coverage check) ──────────────────

public data class PathEndpoint(val colorId: Int, val a: GridPoint, val b: GridPoint)

public data class ConnectPathsPuzzle(
    val rows: Int,
    val cols: Int,
    val endpoints: List<PathEndpoint>,
    val requireFullCoverage: Boolean = true,
) {
    init {
        require(rows in 2..10 && cols in 2..10) { "Grid size must be in 2..10" }
        val seen = mutableSetOf<GridPoint>()
        for (ep in endpoints) {
            require(ep.a.x in 0 until cols && ep.a.y in 0 until rows) { "Endpoint out of bounds" }
            require(ep.b.x in 0 until cols && ep.b.y in 0 until rows) { "Endpoint out of bounds" }
            require(seen.add(ep.a) && seen.add(ep.b)) { "Duplicate endpoint cell" }
        }
    }
}

public object ConnectPathsEngine {
    public val GAME_ID: GameId = GameId("connect_paths")
    public const val CODEC_VERSION: Int = 1

    /** Validates orthogonally contiguous disjoint paths matching every endpoint pair. */
    public fun isValidSolution(
        puzzle: ConnectPathsPuzzle,
        paths: Map<Int, List<GridPoint>>,
    ): Boolean {
        if (paths.keys != puzzle.endpoints.map { it.colorId }.toSet()) return false
        val used = mutableSetOf<GridPoint>()
        for (ep in puzzle.endpoints) {
            val path = paths[ep.colorId] ?: return false
            if (path.size < 2) return false
            val endsOk = (path.first() == ep.a && path.last() == ep.b) ||
                (path.first() == ep.b && path.last() == ep.a)
            if (!endsOk) return false
            for (i in path.indices) {
                val p = path[i]
                if (p.x !in 0 until puzzle.cols || p.y !in 0 until puzzle.rows) return false
                if (!used.add(p)) return false
                if (i > 0) {
                    val prev = path[i - 1]
                    val dist = kotlin.math.abs(p.x - prev.x) + kotlin.math.abs(p.y - prev.y)
                    if (dist != 1) return false
                }
            }
        }
        return if (puzzle.requireFullCoverage) used.size == puzzle.rows * puzzle.cols else true
    }

    public fun builtInPuzzle(): ConnectPathsPuzzle = ConnectPathsPuzzle(
        rows = 3,
        cols = 3,
        endpoints = listOf(
            PathEndpoint(1, GridPoint(0, 0), GridPoint(0, 2)),
            PathEndpoint(2, GridPoint(1, 0), GridPoint(2, 2)),
        ),
        requireFullCoverage = true,
    )

    public fun encode(puzzle: ConnectPathsPuzzle): String =
        "$CODEC_VERSION|${puzzle.rows}x${puzzle.cols}|${if (puzzle.requireFullCoverage) 1 else 0}|" +
            puzzle.endpoints.joinToString(";") {
                "${it.colorId}:${it.a.x},${it.a.y}:${it.b.x},${it.b.y}"
            }
}

// ── G29 Shape Reasoning (bounded rule composition, unique option) ────────────

public data class ReasoningShape(
    val sides: Int,       // 3..6
    val fillLevel: Int,   // 0..2 (empty, half, solid)
    val rotationSteps: Int, // 0..3
)

public data class ShapeReasoningTrial(
    val sequence: List<ReasoningShape>,
    val options: List<ReasoningShape>,
    val correctOptionIndex: Int,
    val ruleDescriptionEn: String,
    val ruleDescriptionAr: String,
)

public object ShapeReasoningEngine {
    public val GAME_ID: GameId = GameId("shape_reasoning")
    public const val CODEC_VERSION: Int = 1

    /**
     * Generates an original bounded-rule progression (not copied from Raven matrices):
     * sides increment mod 4 (in 3..6), fill cycles mod 3, rotation increments mod 4.
     * Guarantees the correct answer appears exactly once among [options].
     */
    public fun generate(seed: Long): ShapeReasoningTrial {
        val rng = SeededRandom(seed)
        val startSides = 3 + rng.nextInt(4)
        val startFill = rng.nextInt(3)
        val startRot = rng.nextInt(4)
        val sideStep = 1
        val rotStep = 1 + rng.nextInt(2)

        fun shapeAt(idx: Int): ReasoningShape = ReasoningShape(
            sides = 3 + ((startSides - 3 + idx * sideStep) % 4),
            fillLevel = (startFill + idx) % 3,
            rotationSteps = (startRot + idx * rotStep) % 4,
        )

        val seq = List(3) { shapeAt(it) }
        val answer = shapeAt(3)
        val distractors = mutableListOf<ReasoningShape>()
        val candidates = listOf(
            answer.copy(sides = 3 + ((answer.sides - 3 + 1) % 4)),
            answer.copy(fillLevel = (answer.fillLevel + 1) % 3),
            answer.copy(rotationSteps = (answer.rotationSteps + 1) % 4),
        )
        for (c in candidates) {
            if (c != answer && c !in distractors) distractors.add(c)
        }
        val allOptions = (distractors + answer).toMutableList()
        for (i in allOptions.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = allOptions[i]
            allOptions[i] = allOptions[j]
            allOptions[j] = tmp
        }
        val correctIdx = allOptions.indexOf(answer)
        require(allOptions.count { it == answer } == 1) { "Answer must be unique among options" }

        return ShapeReasoningTrial(
            sequence = seq,
            options = allOptions,
            correctOptionIndex = correctIdx,
            ruleDescriptionEn = "Sides +$sideStep (3..6 wrap), fill +1 (mod 3), rotation +${rotStep * 90} deg.",
            ruleDescriptionAr = "الأضلاع +$sideStep (تلتف 3..6)، التعبئة +1 (معامل 3)، الدوران +${rotStep * 90} درجة.",
        )
    }

    public fun encode(trial: ShapeReasoningTrial): String =
        "$CODEC_VERSION|${trial.correctOptionIndex}|" +
            trial.sequence.joinToString(",") { "${it.sides}:${it.fillLevel}:${it.rotationSteps}" } + "|" +
            trial.options.joinToString(",") { "${it.sides}:${it.fillLevel}:${it.rotationSteps}" }
}

// ── G30 Mixed Logic Challenge (composite session, no duplicate XP) ───────────

public data class MixedChallengeComponent(
    val componentKey: String,
    val gameId: GameId,
    val allocatedSeconds: Int,
    val completed: Boolean = false,
    val accuracy: Double? = null,
)

public data class MixedChallengeSession(
    val sessionId: String,
    val components: List<MixedChallengeComponent>,
    val awardedComponentKeys: Set<String> = emptySet(),
) {
    val totalAllocatedSeconds: Int get() = components.sumOf { it.allocatedSeconds }

    /** Records completion for one component idempotently without fabricating a composite IQ/score. */
    public fun completeComponent(componentKey: String, accuracy: Double?): MixedChallengeSession {
        if (componentKey in awardedComponentKeys) return this // idempotent, no duplicate XP
        val updated = components.map {
            if (it.componentKey == componentKey) it.copy(completed = true, accuracy = accuracy) else it
        }
        if (updated == components) return this
        return copy(components = updated, awardedComponentKeys = awardedComponentKeys + componentKey)
    }

    public fun completedCount(): Int = components.count { it.completed }
    public fun isFinished(): Boolean = components.all { it.completed }
}

public object MixedLogicChallengeEngine {
    public val GAME_ID: GameId = GameId("mixed_logic_challenge")
    public const val CODEC_VERSION: Int = 1

    public fun createBalancedSession(
        sessionId: String,
        gameIds: List<GameId>,
        totalSeconds: Int,
    ): MixedChallengeSession {
        require(gameIds.isNotEmpty()) { "Must include at least one verified engine" }
        require(totalSeconds >= gameIds.size) { "totalSeconds too small for component count" }
        val base = totalSeconds / gameIds.size
        val rem = totalSeconds % gameIds.size
        val comps = gameIds.mapIndexed { idx, gid ->
            MixedChallengeComponent(
                componentKey = "${sessionId}_${idx}_${gid.value}",
                gameId = gid,
                allocatedSeconds = base + if (idx < rem) 1 else 0,
            )
        }
        return MixedChallengeSession(sessionId, comps)
    }

    public fun encode(session: MixedChallengeSession): String =
        "$CODEC_VERSION|${session.sessionId}|" +
            session.components.joinToString(";") {
                "${it.componentKey},${it.gameId.value},${it.allocatedSeconds},${if (it.completed) 1 else 0},${it.accuracy ?: "null"}"
            }
}
