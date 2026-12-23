package com.reyad.remind.ui.mindgames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.LocalBrandColors
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.engine.mindgames.extended.ChessMove
import com.reyad.remind.engine.mindgames.extended.ChessPiece
import com.reyad.remind.engine.mindgames.extended.ChessSquare
import com.reyad.remind.engine.mindgames.extended.ChessTacticsEngine
import com.reyad.remind.engine.mindgames.extended.ConnectPathsEngine
import com.reyad.remind.engine.mindgames.extended.Direction
import com.reyad.remind.engine.mindgames.extended.GridPoint
import com.reyad.remind.engine.mindgames.extended.Orientation
import com.reyad.remind.engine.mindgames.extended.PieceColor
import com.reyad.remind.engine.mindgames.extended.PieceType
import com.reyad.remind.engine.mindgames.extended.RouteEdge
import com.reyad.remind.engine.mindgames.extended.RouteGraph
import com.reyad.remind.engine.mindgames.extended.RoutePlanningEngine
import com.reyad.remind.engine.mindgames.extended.SlidingCarsEngine
import com.reyad.remind.engine.mindgames.extended.SokobanEngine
import com.reyad.remind.engine.mindgames.extended.TangramEngine
import com.reyad.remind.engine.mindgames.extended.TangramPlacement
import com.reyad.remind.ui.MoveDirection
import com.reyad.remind.ui.MoveIcon
import com.reyad.remind.ui.MoveRow

// ── G22 Chess Tactics ────────────────────────────────────────────────────────

private fun ChessPiece.symbol(): String = when (color) {
    PieceColor.WHITE -> when (type) {
        PieceType.KING -> "♔"
        PieceType.QUEEN -> "♕"
        PieceType.ROOK -> "♖"
        PieceType.BISHOP -> "♗"
        PieceType.KNIGHT -> "♘"
        PieceType.PAWN -> "♙"
    }
    PieceColor.BLACK -> when (type) {
        PieceType.KING -> "♚"
        PieceType.QUEEN -> "♛"
        PieceType.ROOK -> "♜"
        PieceType.BISHOP -> "♝"
        PieceType.KNIGHT -> "♞"
        PieceType.PAWN -> "♟"
    }
}

// Fixed in both themes: outlined and solid pieces only read as white and black in dark ink on a light board.
private val LightSquare = Color(0xFFF1F6F4)
private val DarkSquare = Color(0xFFA9C7C0)
private val PieceInk = Color(0xFF10201E)

@Composable
fun ChessTacticsMiniScreen() {
    val startPos = remember { ChessTacticsEngine.builtInMateInOne() }
    val winningMoves = remember { ChessTacticsEngine.findMateInOne(startPos).toSet() }
    var selectedSquare by remember { mutableStateOf<ChessSquare?>(null) }
    var solved by remember { mutableStateOf(false) }
    var wrongAttempt by remember { mutableStateOf(false) }

    var round by remember { mutableIntStateOf(0) }
    var wrongTries by remember(round) { mutableIntStateOf(0) }
    ReportRound(round = round, outcome = if (solved) RoundOutcome.solved(wrongTries) else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.chess_prompt), style = MaterialTheme.typography.bodyLarge)
        selectedSquare?.let { sq ->
            Text(stringResource(R.string.chess_selected_format, sq.toAlgebraic()), style = MaterialTheme.typography.labelLarge)
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                for (rank in 7 downTo 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (file in 0..7) {
                            val sq = ChessSquare(file, rank)
                            val piece = startPos.board[sq]
                            val isLight = (file + rank) % 2 == 1
                            val isSel = selectedSquare == sq
                            val bg = when {
                                isSel -> LocalBrandColors.current.highlight
                                isLight -> LightSquare
                                else -> DarkSquare
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .semantics { contentDescription = sq.toAlgebraic() }
                                    .clickable(enabled = !solved) {
                                        val from = selectedSquare
                                        if (from == null) {
                                            if (piece?.color == startPos.sideToMove) {
                                                selectedSquare = sq
                                                wrongAttempt = false
                                            }
                                        } else if (from == sq) {
                                            selectedSquare = null
                                        } else {
                                            val move = ChessMove(from, sq)
                                            if (move in winningMoves) {
                                                solved = true
                                                wrongAttempt = false
                                            } else {
                                                wrongAttempt = true
                                                wrongTries++
                                            }
                                            selectedSquare = null
                                        }
                                    },
                                color = bg,
                                border = if (isSel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(piece?.symbol() ?: "", style = MaterialTheme.typography.headlineLarge, color = PieceInk)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(stringResource(R.string.chess_solved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        } else if (wrongAttempt) {
            Text(stringResource(R.string.chess_not_mate), color = MaterialTheme.colorScheme.error)
        }

        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            onClick = { selectedSquare = null; solved = false; wrongAttempt = false; round++ },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_reset)) }
    }
}

// ── G23 Sliding Cars ─────────────────────────────────────────────────────────

@Composable
fun SlidingCarsMiniScreen() {
    val initial = remember { SlidingCarsEngine.builtInPuzzle() }
    val optimal = remember { SlidingCarsEngine.minMoves(initial) ?: 0 }
    var board by remember { mutableStateOf(initial) }
    var moves by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableStateOf("X") }

    val occupied = remember(board) {
        buildMap {
            board.vehicles.forEach { v -> v.cells().forEach { put(it, v) } }
        }
    }
    val solved = board.isSolved()

    fun slideSelected(delta: Int) {
        if (solved) return
        val idx = board.vehicles.indexOfFirst { it.id == selectedId }
        if (idx < 0) return
        val v = board.vehicles[idx]
        val moved = if (v.orientation == Orientation.HORIZONTAL) v.copy(col = v.col + delta)
        else v.copy(row = v.row + delta)
        val valid = moved.cells().all { (r, c) ->
            r in 0 until board.size && c in 0 until board.size &&
                (occupied[r to c] == null || occupied[r to c]?.id == v.id)
        }
        if (valid) {
            val nextVehicles = board.vehicles.toMutableList().apply { this[idx] = moved }
            board = board.copy(vehicles = nextVehicles)
            moves++
        }
    }

    var round by remember { mutableIntStateOf(0) }
    ReportRound(round = round, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.sc_moves_format, moves, optimal))
        Text(stringResource(R.string.sc_selected_format, selectedId), style = MaterialTheme.typography.labelLarge)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until board.size) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0 until board.size) {
                            val v = occupied[r to c]
                            val isExit = r == board.exitRow && c == board.size - 1
                            val bg = when {
                                v?.isTarget == true -> MaterialTheme.colorScheme.primary
                                v?.id == selectedId -> MaterialTheme.colorScheme.primaryContainer
                                v != null -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clickable(enabled = v != null) { v?.let { selectedId = it.id } },
                                shape = RoundedCornerShape(4.dp),
                                color = bg,
                                border = BorderStroke(
                                    if (isExit) 2.dp else 1.dp,
                                    if (isExit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        v?.id ?: if (isExit) "→" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (v?.isTarget == true) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(stringResource(R.string.sc_solved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }

        val selVehicle = board.vehicles.firstOrNull { it.id == selectedId }
        MoveRow {
            if (selVehicle?.orientation == Orientation.HORIZONTAL) {
                OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { slideSelected(-1) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.LEFT) }
                OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { slideSelected(1) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.RIGHT) }
            } else {
                OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { slideSelected(-1) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.UP) }
                OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { slideSelected(1) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.DOWN) }
            }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { board = initial; moves = 0; selectedId = "X"; round++ },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_reset)) }
        }
    }
}

// ── G24 Sokoban ──────────────────────────────────────────────────────────────

@Composable
fun SokobanMiniScreen() {
    val map = remember { SokobanEngine.builtInMap() }
    val best = remember { SokobanEngine.solveMinMoves(map) ?: 0 }
    var state by remember { mutableStateOf(SokobanEngine.initialState(map)) }
    var moves by remember { mutableIntStateOf(0) }
    val solved = SokobanEngine.isSolved(map, state)
    val deadlocked = state.crates.any { SokobanEngine.isCornerDeadlock(map, it) }

    fun move(dir: Direction) {
        if (solved) return
        val next = SokobanEngine.step(map, state, dir) ?: return
        state = next
        moves++
    }

    var round by remember { mutableIntStateOf(0) }
    ReportRound(round = round, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.soko_moves_format, moves, best))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                for (r in 0 until map.rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0 until map.cols) {
                            val cell = r to c
                            SokobanTile(
                                wall = cell in map.walls,
                                player = cell == state.player,
                                crate = cell in state.crates,
                                goal = cell in map.goals,
                                modifier = Modifier.weight(1f).aspectRatio(1f),
                            )
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(stringResource(R.string.soko_solved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        } else if (deadlocked) {
            Text(stringResource(R.string.soko_deadlock), color = MaterialTheme.colorScheme.error)
        }

        MoveRow {
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { move(Direction.LEFT) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.LEFT) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { move(Direction.UP) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.UP) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { move(Direction.DOWN) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.DOWN) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { move(Direction.RIGHT) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.RIGHT) }
        }

        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            onClick = { state = SokobanEngine.initialState(map); moves = 0; round++ },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_reset)) }
    }
}

/** Every tile differs by shape as well as color: solid wall, round player, braced crate, ringed goal. */
@Composable
private fun SokobanTile(wall: Boolean, player: Boolean, crate: Boolean, goal: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val brand = LocalBrandColors.current
    val label = when {
        wall -> R.string.soko_cd_wall
        player -> R.string.soko_cd_player
        crate && goal -> R.string.soko_cd_crate_done
        crate -> R.string.soko_cd_crate
        goal -> R.string.soko_cd_goal
        else -> null
    }?.let { stringResource(it) }
    Canvas(modifier.then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        val w = size.minDimension
        val line = Stroke(w * 0.06f)
        val corner = CornerRadius(w * 0.1f)
        drawRoundRect(if (wall) scheme.onSurfaceVariant else scheme.surface, cornerRadius = corner)
        if (goal) {
            drawCircle(brand.attention, w * 0.34f, style = line)
            if (!crate && !player) drawCircle(brand.attention, w * 0.1f)
        }
        if (player) {
            drawCircle(scheme.primary, w * 0.25f)
        } else if (crate) {
            val a = w * 0.22f
            val b = w - a
            drawRoundRect(if (goal) scheme.primary else brand.highlight, Offset(a, a), Size(b - a, b - a), corner)
            val ink = if (goal) scheme.onPrimary else brand.onHighlight
            if (goal) {
                drawLine(ink, Offset(w * 0.36f, w * 0.51f), Offset(w * 0.46f, w * 0.61f), line.width, StrokeCap.Round)
                drawLine(ink, Offset(w * 0.46f, w * 0.61f), Offset(w * 0.65f, w * 0.4f), line.width, StrokeCap.Round)
            } else {
                val m = w * 0.32f
                drawLine(ink, Offset(m, m), Offset(w - m, w - m), line.width, StrokeCap.Round)
                drawLine(ink, Offset(w - m, m), Offset(m, w - m), line.width, StrokeCap.Round)
            }
        }
    }
}

// ── G25 Route Planning ───────────────────────────────────────────────────────

@Composable
fun RoutePlanningMiniScreen() {
    val graph = remember {
        RouteGraph(
            nodeCount = 5,
            edges = listOf(
                RouteEdge(0, 1, 2),
                RouteEdge(0, 2, 5),
                RouteEdge(1, 3, 2),
                RouteEdge(2, 4, 1),
                RouteEdge(3, 4, 1),
                RouteEdge(1, 2, 1),
            ),
            start = 0,
            goal = 4,
            blockedNodes = setOf(2),
        )
    }
    val bestCost = remember { RoutePlanningEngine.shortestCost(graph) ?: -1 }
    var path by remember { mutableStateOf(listOf(graph.start)) }
    var checked by remember { mutableStateOf<Boolean?>(null) }

    var round by remember { mutableIntStateOf(0) }
    var wrongTries by remember(round) { mutableIntStateOf(0) }
    ReportRound(round = round, outcome = if (checked == true) RoundOutcome.solved(wrongTries) else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.rp_prompt_format, graph.start + 1, graph.goal + 1, bestCost))
        Text(stringResource(R.string.rp_blocked_format, graph.blockedNodes.joinToString(", ") { "${it + 1}" }), color = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.rp_path_format, "\u2066" + path.joinToString(" → ") { "${it + 1}" } + "\u2069"), style = MaterialTheme.typography.titleMedium)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                graph.edges.forEach { e ->
                    Text(
                        stringResource(R.string.rp_edge_format, e.from + 1, e.to + 1, e.weight),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            (0 until graph.nodeCount).forEach { node ->
                OutlinedButton(
                    shape = MaterialTheme.shapes.medium,
                    enabled = node !in graph.blockedNodes && node != path.last() && checked != true,
                    onClick = { path = path + node; checked = null },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("${node + 1}") }
            }
        }

        checked?.let { ok ->
            Text(
                stringResource(if (ok) R.string.rp_optimal else R.string.rp_not_optimal),
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Button(
                shape = MaterialTheme.shapes.medium,
                enabled = checked != true,
                onClick = {
                    val optimal = RoutePlanningEngine.isOptimalRoute(graph, path)
                    checked = optimal
                    if (!optimal) wrongTries++
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_submit)) }
            OutlinedButton(
                shape = MaterialTheme.shapes.medium,
                onClick = { path = listOf(graph.start); checked = null; round++ },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.games_reset)) }
        }
    }
}

// ── G27 Tangram ──────────────────────────────────────────────────────────────

@Composable
fun TangramMiniScreen() {
    val puzzle = remember { TangramEngine.builtInPuzzle() }
    var placements by remember {
        mutableStateOf(
            listOf(
                // Both pieces start turned and stacked, so the player has to rotate and move them.
                TangramPlacement("L", offsetX = 0, offsetY = 0, rotationSteps = 1),
                TangramPlacement("I", offsetX = 0, offsetY = 0, rotationSteps = 2),
            ),
        )
    }
    var activeIdx by remember { mutableIntStateOf(0) }
    val solved = TangramEngine.isExactCover(puzzle, placements)

    val cellOwners = remember(placements) {
        buildMap<GridPoint, MutableList<String>> {
            puzzle.pieces.forEachIndexed { i, piece ->
                TangramEngine.placedCells(piece, placements[i]).forEach { pt ->
                    getOrPut(pt) { mutableListOf() }.add(piece.id)
                }
            }
        }
    }

    fun updateActive(transform: (TangramPlacement) -> TangramPlacement) {
        placements = placements.mapIndexed { i, p -> if (i == activeIdx) transform(p) else p }
    }

    ReportRound(round = Unit, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            puzzle.pieces.forEachIndexed { i, piece ->
                FilterChip(
                    selected = activeIdx == i,
                    onClick = { activeIdx = i },
                    label = { Text(piece.id) },
                )
            }
        }
        val active = placements[activeIdx]
        Text(stringResource(R.string.tan_piece_format, active.pieceId, active.offsetX, active.offsetY, active.rotationSteps * 90))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (y in 0..1) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (x in 0..2) {
                            val pt = GridPoint(x, y)
                            val owners = cellOwners[pt].orEmpty()
                            val bg = when {
                                owners.size > 1 -> MaterialTheme.colorScheme.errorContainer
                                owners.size == 1 -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            Surface(
                                modifier = Modifier.weight(1f).aspectRatio(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(owners.joinToString("+"), style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(stringResource(R.string.tan_solved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }

        MoveRow {
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { updateActive { it.copy(offsetX = (it.offsetX - 1).coerceAtLeast(0)) } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.LEFT) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { updateActive { it.copy(offsetX = (it.offsetX + 1).coerceAtMost(2)) } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.RIGHT) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { updateActive { it.copy(offsetY = (it.offsetY - 1).coerceAtLeast(0)) } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.UP) }
            OutlinedButton(shape = MaterialTheme.shapes.medium, onClick = { updateActive { it.copy(offsetY = (it.offsetY + 1).coerceAtMost(1)) } }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { MoveIcon(MoveDirection.DOWN) }
        }
        Button(
            shape = MaterialTheme.shapes.medium,
            onClick = { updateActive { it.copy(rotationSteps = (it.rotationSteps + 1) % 4) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.tan_rotate)) }
    }
}

// ── G28 Connect Paths ────────────────────────────────────────────────────────

@Composable
fun ConnectPathsMiniScreen() {
    val puzzle = remember { ConnectPathsEngine.builtInPuzzle() }
    var activeColor by remember { mutableIntStateOf(1) }
    var paths by remember {
        mutableStateOf(
            puzzle.endpoints.associate { it.colorId to listOf(it.a) },
        )
    }
    val solved = ConnectPathsEngine.isValidSolution(puzzle, paths)

    var round by remember { mutableIntStateOf(0) }
    ReportRound(round = round, outcome = if (solved) RoundOutcome.solved() else null)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.cp_active_color_format, activeColor))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            puzzle.endpoints.forEach { ep ->
                FilterChip(
                    selected = activeColor == ep.colorId,
                    onClick = { activeColor = ep.colorId },
                    label = { Text(stringResource(R.string.cp_path_format, ep.colorId)) },
                )
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (y in 0 until puzzle.rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (x in 0 until puzzle.cols) {
                            val pt = GridPoint(x, y)
                            val ep = puzzle.endpoints.firstOrNull { it.a == pt || it.b == pt }
                            val owner = paths.entries.firstOrNull { pt in it.value }?.key
                            val bg = when (owner) {
                                1 -> MaterialTheme.colorScheme.primaryContainer
                                2 -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clickable(enabled = !solved) {
                                        val cur = paths[activeColor].orEmpty()
                                        if (pt in cur) {
                                            paths = paths + (activeColor to cur.take(cur.indexOf(pt) + 1))
                                        } else {
                                            paths = paths + (activeColor to (cur + pt))
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = bg,
                                border = BorderStroke(
                                    if (ep != null) 2.dp else 1.dp,
                                    if (ep != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        when {
                                            ep != null -> "${ep.colorId}●"
                                            owner != null -> "$owner"
                                            else -> ""
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (solved) {
            Text(stringResource(R.string.cp_solved), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(
            shape = MaterialTheme.shapes.medium,
            onClick = { paths = puzzle.endpoints.associate { it.colorId to listOf(it.a) }; round++ },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.games_reset)) }
    }
}
