package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId
import java.util.ArrayDeque
import java.util.PriorityQueue
import kotlin.math.abs

// ── G22 Chess Tactics (original positions, bounded exact search) ─────────────

public enum class PieceColor { WHITE, BLACK }
public enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

public data class ChessSquare(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 0..7) { "Square out of bounds: ($file,$rank)" }
    }

    public fun toAlgebraic(): String = "${('a' + file)}${rank + 1}"
}

public data class ChessPiece(val type: PieceType, val color: PieceColor)
public data class ChessMove(val from: ChessSquare, val to: ChessSquare)

public data class ChessPosition(
    val board: Map<ChessSquare, ChessPiece>,
    val sideToMove: PieceColor,
) {
    public fun apply(move: ChessMove): ChessPosition {
        val piece = requireNotNull(board[move.from]) { "No piece at ${move.from}" }
        val next = board.toMutableMap()
        next.remove(move.from)
        next[move.to] = piece
        val opp = if (sideToMove == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        return ChessPosition(next, opp)
    }

    public fun kingSquare(color: PieceColor): ChessSquare? =
        board.entries.firstOrNull { it.value.type == PieceType.KING && it.value.color == color }?.key

    public fun isInCheck(color: PieceColor): Boolean {
        val king = kingSquare(color) ?: return false
        val opp = if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        return board.entries.any { (sq, piece) ->
            piece.color == opp && attacksSquare(sq, piece, king)
        }
    }

    private fun attacksSquare(from: ChessSquare, piece: ChessPiece, target: ChessSquare): Boolean {
        val df = target.file - from.file
        val dr = target.rank - from.rank
        return when (piece.type) {
            PieceType.KING -> abs(df) <= 1 && abs(dr) <= 1 && (df != 0 || dr != 0)
            PieceType.KNIGHT -> (abs(df) == 1 && abs(dr) == 2) || (abs(df) == 2 && abs(dr) == 1)
            PieceType.PAWN -> {
                val forward = if (piece.color == PieceColor.WHITE) 1 else -1
                dr == forward && abs(df) == 1
            }
            PieceType.ROOK -> (df == 0 || dr == 0) && isPathClear(from, target)
            PieceType.BISHOP -> abs(df) == abs(dr) && df != 0 && isPathClear(from, target)
            PieceType.QUEEN -> (df == 0 || dr == 0 || abs(df) == abs(dr)) && (df != 0 || dr != 0) && isPathClear(from, target)
        }
    }

    private fun isPathClear(from: ChessSquare, to: ChessSquare): Boolean {
        val stepF = (to.file - from.file).coerceIn(-1, 1)
        val stepR = (to.rank - from.rank).coerceIn(-1, 1)
        var f = from.file + stepF
        var r = from.rank + stepR
        while (f != to.file || r != to.rank) {
            if (board.containsKey(ChessSquare(f, r))) return false
            f += stepF
            r += stepR
        }
        return true
    }

    public fun legalMoves(): List<ChessMove> {
        val pseudo = mutableListOf<ChessMove>()
        for ((from, piece) in board) {
            if (piece.color != sideToMove) continue
            for (r in 0..7) {
                for (f in 0..7) {
                    val to = ChessSquare(f, r)
                    if (from == to) continue
                    val occupant = board[to]
                    if (occupant != null && occupant.color == sideToMove) continue
                    if (canPseudoMove(from, piece, to, occupant != null)) {
                        pseudo.add(ChessMove(from, to))
                    }
                }
            }
        }
        return pseudo.filter { move -> !apply(move).isInCheck(sideToMove) }
    }

    private fun canPseudoMove(from: ChessSquare, piece: ChessPiece, to: ChessSquare, isCapture: Boolean): Boolean {
        val df = to.file - from.file
        val dr = to.rank - from.rank
        return when (piece.type) {
            PieceType.PAWN -> {
                val forward = if (piece.color == PieceColor.WHITE) 1 else -1
                if (isCapture) dr == forward && abs(df) == 1
                else df == 0 && dr == forward
            }
            else -> attacksSquare(from, piece, to)
        }
    }

    public fun isCheckmate(): Boolean = isInCheck(sideToMove) && legalMoves().isEmpty()
}

public object ChessTacticsEngine {
    public val GAME_ID: GameId = GameId("chess_tactics")
    public const val CODEC_VERSION: Int = 1

    /** Finds all legal mate-in-1 moves for the side to move. */
    public fun findMateInOne(position: ChessPosition): List<ChessMove> =
        position.legalMoves().filter { move -> position.apply(move).isCheckmate() }

    /** Original built-in verified mate-in-1 tactical position (no external/copyrighted puzzles). */
    public fun builtInMateInOne(): ChessPosition = ChessPosition(
        board = mapOf(
            ChessSquare(4, 7) to ChessPiece(PieceType.KING, PieceColor.BLACK),   // e8
            ChessSquare(4, 5) to ChessPiece(PieceType.KING, PieceColor.WHITE),   // e6
            ChessSquare(0, 0) to ChessPiece(PieceType.ROOK, PieceColor.WHITE),   // a1
        ),
        sideToMove = PieceColor.WHITE,
    ) // Ra8#

    public fun encode(position: ChessPosition): String {
        val side = if (position.sideToMove == PieceColor.WHITE) "w" else "b"
        val pieces = position.board.entries
            .sortedWith(compareBy({ it.key.rank }, { it.key.file }))
            .joinToString(",") { (sq, p) ->
                val c = if (p.color == PieceColor.WHITE) "w" else "b"
                "${sq.file}:${sq.rank}:$c:${p.type.ordinal}"
            }
        return "$CODEC_VERSION|$side|$pieces"
    }

    public fun decode(encoded: String): ChessPosition {
        val parts = encoded.split("|", limit = 3)
        require(parts.size == 3 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        val side = if (parts[1] == "w") PieceColor.WHITE else PieceColor.BLACK
        val types = PieceType.entries
        val board = mutableMapOf<ChessSquare, ChessPiece>()
        if (parts[2].isNotBlank()) {
            for (tok in parts[2].split(",")) {
                val f = tok.split(":")
                val sq = ChessSquare(f[0].toInt(), f[1].toInt())
                val color = if (f[2] == "w") PieceColor.WHITE else PieceColor.BLACK
                board[sq] = ChessPiece(types[f[3].toInt()], color)
            }
        }
        return ChessPosition(board, side)
    }
}

// ── G23 Sliding Cars (BFS shortest-path oracle) ──────────────────────────────

public enum class Orientation { HORIZONTAL, VERTICAL }

public data class Vehicle(
    val id: String,
    val row: Int,
    val col: Int,
    val length: Int,
    val orientation: Orientation,
    val isTarget: Boolean = false,
) {
    public fun cells(): List<Pair<Int, Int>> = List(length) { i ->
        if (orientation == Orientation.HORIZONTAL) row to (col + i) else (row + i) to col
    }
}

public data class SlidingCarsBoard(
    val size: Int,
    val exitRow: Int,
    val vehicles: List<Vehicle>,
) {
    init {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        for (v in vehicles) {
            for (c in v.cells()) {
                require(c.first in 0 until size && c.second in 0 until size) { "Vehicle ${v.id} out of bounds" }
                require(occupied.add(c)) { "Vehicle overlap at $c" }
            }
        }
    }

    public fun isSolved(): Boolean {
        val target = vehicles.firstOrNull { it.isTarget } ?: return false
        return target.orientation == Orientation.HORIZONTAL &&
            target.row == exitRow &&
            target.col + target.length == size
    }

    public fun legalNextBoards(): List<SlidingCarsBoard> {
        val occupied = mutableMapOf<Pair<Int, Int>, String>()
        vehicles.forEach { v -> v.cells().forEach { occupied[it] = v.id } }
        val next = mutableListOf<SlidingCarsBoard>()
        for (idx in vehicles.indices) {
            val v = vehicles[idx]
            val deltas = listOf(-1, 1)
            for (d in deltas) {
                var step = d
                while (true) {
                    val moved = if (v.orientation == Orientation.HORIZONTAL) v.copy(col = v.col + step)
                    else v.copy(row = v.row + step)
                    val valid = moved.cells().all { (r, c) ->
                        r in 0 until size && c in 0 until size && (occupied[r to c] == null || occupied[r to c] == v.id)
                    }
                    if (!valid) break
                    val updated = vehicles.toMutableList()
                    updated[idx] = moved
                    next.add(copy(vehicles = updated))
                    step += d
                }
            }
        }
        return next
    }

    public fun stateKey(): String =
        vehicles.sortedBy { it.id }.joinToString(",") { "${it.id}:${it.row}:${it.col}" }
}

public object SlidingCarsEngine {
    public val GAME_ID: GameId = GameId("sliding_cars")
    public const val CODEC_VERSION: Int = 1

    /** Returns minimum number of vehicle slides to free the target, or null if unsolvable. */
    public fun minMoves(initial: SlidingCarsBoard, maxStates: Int = 50_000): Int? {
        if (initial.isSolved()) return 0
        val visited = hashSetOf(initial.stateKey())
        val queue = ArrayDeque<Pair<SlidingCarsBoard, Int>>()
        queue.add(initial to 0)
        while (queue.isNotEmpty() && visited.size <= maxStates) {
            val (board, dist) = queue.removeFirst()
            for (next in board.legalNextBoards()) {
                if (next.isSolved()) return dist + 1
                if (visited.add(next.stateKey())) {
                    queue.add(next to (dist + 1))
                }
            }
        }
        return null
    }

    public fun builtInPuzzle(): SlidingCarsBoard = SlidingCarsBoard(
        size = 6,
        exitRow = 2,
        vehicles = listOf(
            Vehicle("X", row = 2, col = 1, length = 2, orientation = Orientation.HORIZONTAL, isTarget = true),
            Vehicle("A", row = 1, col = 3, length = 3, orientation = Orientation.VERTICAL),
            Vehicle("B", row = 4, col = 2, length = 2, orientation = Orientation.HORIZONTAL),
        ),
    )

    public fun encode(board: SlidingCarsBoard): String =
        "$CODEC_VERSION|${board.size}|${board.exitRow}|" + board.vehicles.joinToString(",") {
            val o = if (it.orientation == Orientation.HORIZONTAL) "H" else "V"
            val t = if (it.isTarget) 1 else 0
            "${it.id}:${it.row}:${it.col}:${it.length}:$o:$t"
        }

    public fun decode(encoded: String): SlidingCarsBoard {
        val parts = encoded.split("|", limit = 4)
        require(parts.size == 4 && parts[0] == CODEC_VERSION.toString()) { "Unsupported codec version" }
        val size = parts[1].toInt()
        val exitRow = parts[2].toInt()
        val vehicles = parts[3].split(",").map { tok ->
            val f = tok.split(":")
            Vehicle(
                id = f[0],
                row = f[1].toInt(),
                col = f[2].toInt(),
                length = f[3].toInt(),
                orientation = if (f[4] == "H") Orientation.HORIZONTAL else Orientation.VERTICAL,
                isTarget = f[5] == "1",
            )
        }
        return SlidingCarsBoard(size, exitRow, vehicles)
    }
}

// ── G24 Sokoban-style (push-only, corner-deadlock aware BFS solver) ──────────

public enum class Direction(public val dr: Int, public val dc: Int) {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1),
}

public data class SokobanMap(
    val rows: Int,
    val cols: Int,
    val walls: Set<Pair<Int, Int>>,
    val goals: Set<Pair<Int, Int>>,
    val initialPlayer: Pair<Int, Int>,
    val initialCrates: Set<Pair<Int, Int>>,
) {
    init {
        require(goals.isNotEmpty() && goals.size == initialCrates.size) { "Goals and crate counts must match" }
        require(initialPlayer !in walls && initialPlayer !in initialCrates) { "Invalid player start" }
    }
}

public data class SokobanState(
    val player: Pair<Int, Int>,
    val crates: Set<Pair<Int, Int>>,
) {
    public fun key(): String = "${player.first},${player.second}|" +
        crates.sortedWith(compareBy({ it.first }, { it.second })).joinToString(";") { "${it.first},${it.second}" }
}

public object SokobanEngine {
    public val GAME_ID: GameId = GameId("sokoban")
    public const val CODEC_VERSION: Int = 1

    public fun initialState(map: SokobanMap): SokobanState = SokobanState(map.initialPlayer, map.initialCrates)

    public fun isSolved(map: SokobanMap, state: SokobanState): Boolean = state.crates == map.goals

    public fun step(map: SokobanMap, state: SokobanState, dir: Direction): SokobanState? {
        val nr = state.player.first + dir.dr
        val nc = state.player.second + dir.dc
        val next = nr to nc
        if (next in map.walls) return null
        if (next in state.crates) {
            val br = nr + dir.dr
            val bc = nc + dir.dc
            val beyond = br to bc
            if (beyond in map.walls || beyond in state.crates) return null
            val nextCrates = state.crates.toMutableSet()
            nextCrates.remove(next)
            nextCrates.add(beyond)
            return SokobanState(next, nextCrates)
        }
        return SokobanState(next, state.crates)
    }

    /** Detects a simple corner deadlock for a crate not on a goal. */
    public fun isCornerDeadlock(map: SokobanMap, crate: Pair<Int, Int>): Boolean {
        if (crate in map.goals) return false
        val (r, c) = crate
        val upWall = (r - 1 to c) in map.walls
        val downWall = (r + 1 to c) in map.walls
        val leftWall = (r to c - 1) in map.walls
        val rightWall = (r to c + 1) in map.walls
        return (upWall || downWall) && (leftWall || rightWall)
    }

    /** BFS solver returning minimum moves to push all crates onto goals, or null if unsolvable. */
    public fun solveMinMoves(map: SokobanMap, maxStates: Int = 20_000): Int? {
        val start = initialState(map)
        if (isSolved(map, start)) return 0
        val visited = hashSetOf(start.key())
        val queue = ArrayDeque<Pair<SokobanState, Int>>()
        queue.add(start to 0)
        while (queue.isNotEmpty() && visited.size <= maxStates) {
            val (cur, dist) = queue.removeFirst()
            for (dir in Direction.entries) {
                val next = step(map, cur, dir) ?: continue
                if (next.crates.any { isCornerDeadlock(map, it) }) continue
                if (isSolved(map, next)) return dist + 1
                if (visited.add(next.key())) queue.add(next to (dist + 1))
            }
        }
        return null
    }

    public fun builtInMap(): SokobanMap {
        val walls = buildSet {
            for (c in 0..4) {
                add(0 to c); add(4 to c)
            }
            for (r in 0..4) {
                add(r to 0); add(r to 4)
            }
        }
        return SokobanMap(
            rows = 5,
            cols = 5,
            walls = walls,
            goals = setOf(2 to 3),
            initialPlayer = 2 to 1,
            initialCrates = setOf(2 to 2),
        )
    }

    public fun encode(map: SokobanMap, state: SokobanState): String =
        "$CODEC_VERSION|${map.rows}x${map.cols}|${state.player.first},${state.player.second}|" +
            state.crates.sortedWith(compareBy({ it.first }, { it.second })).joinToString(";") { "${it.first},${it.second}" }
}

// ── G25 Route Planning (Dijkstra oracle, ties accepted) ──────────────────────

public data class RouteEdge(val from: Int, val to: Int, val weight: Int) {
    init {
        require(weight >= 0) { "Edge weights must be non-negative" }
    }
}

public data class RouteGraph(
    val nodeCount: Int,
    val edges: List<RouteEdge>,
    val start: Int,
    val goal: Int,
    val blockedNodes: Set<Int> = emptySet(),
) {
    init {
        require(nodeCount >= 2) { "nodeCount must be >= 2" }
        require(start in 0 until nodeCount && goal in 0 until nodeCount) { "Start/goal out of bounds" }
    }
}

public object RoutePlanningEngine {
    public val GAME_ID: GameId = GameId("route_planning")
    public const val CODEC_VERSION: Int = 1

    /** Returns shortest path cost via Dijkstra, or null if unreachable. */
    public fun shortestCost(graph: RouteGraph): Int? {
        if (graph.start in graph.blockedNodes || graph.goal in graph.blockedNodes) return null
        val adj = Array(graph.nodeCount) { mutableListOf<Pair<Int, Int>>() }
        for (e in graph.edges) {
            if (e.from in graph.blockedNodes || e.to in graph.blockedNodes) continue
            adj[e.from].add(e.to to e.weight)
        }
        val dist = IntArray(graph.nodeCount) { Int.MAX_VALUE }
        dist[graph.start] = 0
        val pq = PriorityQueue<Pair<Int, Int>>(compareBy { it.second })
        pq.add(graph.start to 0)
        while (pq.isNotEmpty()) {
            val (u, d) = pq.poll()
            if (d != dist[u]) continue
            if (u == graph.goal) return d
            for ((v, w) in adj[u]) {
                val nd = d + w
                if (nd < dist[v]) {
                    dist[v] = nd
                    pq.add(v to nd)
                }
            }
        }
        return null
    }

    /** Validates any candidate route against graph constraints and checks optimality (ties accepted). */
    public fun isOptimalRoute(graph: RouteGraph, path: List<Int>): Boolean {
        val optimal = shortestCost(graph) ?: return false
        if (path.isEmpty() || path.first() != graph.start || path.last() != graph.goal) return false
        if (path.any { it in graph.blockedNodes }) return false
        val edgeMap = graph.edges.groupBy({ it.from to it.to }, { it.weight })
        var cost = 0
        for (i in 0 until path.lastIndex) {
            val minW = edgeMap[path[i] to path[i + 1]]?.minOrNull() ?: return false
            cost += minW
        }
        return cost == optimal
    }

    public fun encode(graph: RouteGraph): String =
        "$CODEC_VERSION|${graph.nodeCount}|${graph.start}|${graph.goal}|" +
            graph.blockedNodes.sorted().joinToString(",") + "|" +
            graph.edges.joinToString(";") { "${it.from},${it.to},${it.weight}" }
}

// ── G26 Mental Rotation (asymmetric shapes, canonical rotation equivalence) ──

public data class GridPoint(val x: Int, val y: Int)

public object MentalRotationEngine {
    public val GAME_ID: GameId = GameId("mental_rotation")
    public const val CODEC_VERSION: Int = 1

    public fun normalize(points: Set<GridPoint>): Set<GridPoint> {
        val minX = points.minOf { it.x }
        val minY = points.minOf { it.y }
        return points.mapTo(mutableSetOf()) { GridPoint(it.x - minX, it.y - minY) }
    }

    public fun rotate90(points: Set<GridPoint>): Set<GridPoint> =
        normalize(points.mapTo(mutableSetOf()) { GridPoint(-it.y, it.x) })

    public fun mirrorX(points: Set<GridPoint>): Set<GridPoint> =
        normalize(points.mapTo(mutableSetOf()) { GridPoint(-it.x, it.y) })

    public fun allRotations(points: Set<GridPoint>): Set<Set<GridPoint>> {
        val r0 = normalize(points)
        val r1 = rotate90(r0)
        val r2 = rotate90(r1)
        val r3 = rotate90(r2)
        return setOf(r0, r1, r2, r3)
    }

    /** True iff [candidate] is a pure rotation (not a mirror) of [base]. */
    public fun isRotationEquivalent(base: Set<GridPoint>, candidate: Set<GridPoint>): Boolean =
        normalize(candidate) in allRotations(base)

    /** True iff mirroring produces a shape distinct from all pure rotations (unambiguous asymmetric shape). */
    public fun isAsymmetric(points: Set<GridPoint>): Boolean =
        mirrorX(points) !in allRotations(points)

    /** Canonical asymmetric L-like pentomino guaranteed non-ambiguous under mirror vs rotation. */
    public fun generateAsymmetricShape(seed: Long): Set<GridPoint> {
        val rng = SeededRandom(seed)
        val base = setOf(
            GridPoint(0, 0),
            GridPoint(1, 0),
            GridPoint(2, 0),
            GridPoint(2, 1),
            GridPoint(1, 2),
        )
        val steps = rng.nextInt(4)
        var shape = normalize(base)
        repeat(steps) { shape = rotate90(shape) }
        return shape
    }

    public fun encode(points: Set<GridPoint>): String =
        "$CODEC_VERSION|" + normalize(points)
            .sortedWith(compareBy({ it.y }, { it.x }))
            .joinToString(";") { "${it.x},${it.y}" }
}
