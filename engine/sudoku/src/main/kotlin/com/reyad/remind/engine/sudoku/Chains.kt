package com.reyad.remind.engine.sudoku

/**
 * Bounded Alternating Inference Chain (AIC) over single candidates.
 *
 * A chain alternates strong links (at least one true) and weak links (at most one true),
 * starting and ending on strong links:
 *   n0 == n1 -- n2 == n3 ... == nK  (even number of nodes >= 4, odd number of links).
 * Since either `n0` or `nK` must be true, any candidate weakly linked to BOTH `n0` and `nK`
 * (outside the chain) can be eliminated.
 *
 * [Step.pattern] holds the exact ordered chain nodes `[n0, n1, ..., nK]`.
 * [Step.premises] holds the unique cells of those nodes in ascending index order.
 */
internal object BoundedAic : TechniqueRule {
    internal const val MAX_CHAIN_NODES: Int = 8

    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        val nodes = collectCandidateNodes(board)
        val strongAdj = buildStrongLinks(board)

        for (start in nodes) {
            val startStrong = strongAdj[start].orEmpty()
            if (startStrong.isEmpty()) continue
            val path = mutableListOf(start)
            val used = mutableSetOf(start)
            findFrom(board, spec, strongAdj, path, used, needStrong = true)?.let { return it }
        }
        return null
    }

    private fun findFrom(
        board: CandidateBoard,
        spec: BoardSpec,
        strongAdj: Map<Candidate, List<Candidate>>,
        path: MutableList<Candidate>,
        used: MutableSet<Candidate>,
        needStrong: Boolean,
    ): Step? {
        val current = path.last()
        val neighbors = if (needStrong) {
            strongAdj[current].orEmpty()
        } else {
            weakNeighbors(board, spec, current)
        }
        for (next in neighbors) {
            if (next in used) continue
            path.add(next)
            used.add(next)
            if (needStrong && path.size >= 4) {
                val elims = chainEliminations(board, spec, path.first(), path.last(), used)
                if (elims.isNotEmpty()) {
                    return board.step(
                        technique = Technique.AIC,
                        units = emptyList(),
                        premiseCells = path.map { it.cell }.distinct().sorted(),
                        pattern = path.toList(),
                        eliminations = elims,
                    )
                }
            }
            if (path.size < MAX_CHAIN_NODES) {
                findFrom(board, spec, strongAdj, path, used, needStrong = !needStrong)?.let { return it }
            }
            used.remove(next)
            path.removeAt(path.lastIndex)
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.isNotEmpty() || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        val chain = step.pattern
        if (chain.size < 4 || chain.size > MAX_CHAIN_NODES || chain.size % 2 != 0) return false
        if (chain.distinct().size != chain.size) return false
        if (chain.any { it.value !in board.candidates(it.cell) }) return false

        val spec = board.spec
        val strongAdj = buildStrongLinks(board)
        for (i in 0 until chain.lastIndex) {
            val a = chain[i]
            val b = chain[i + 1]
            if (i % 2 == 0) {
                if (b !in strongAdj[a].orEmpty()) return false
            } else {
                if (!areWeaklyLinked(spec, a, b)) return false
            }
        }
        val expectedPremises = chain.map { it.cell }.distinct().sorted()
        if (step.premises.map { it.cell } != expectedPremises) return false
        val expectedElims = chainEliminations(board, spec, chain.first(), chain.last(), chain.toSet())
        return expectedElims == step.eliminations
    }

    private fun collectCandidateNodes(board: CandidateBoard): List<Candidate> = buildList {
        for (cell in 0 until board.spec.cellCount) {
            for (v in board.candidates(cell).values()) {
                add(Candidate(cell, v))
            }
        }
    }

    private fun buildStrongLinks(board: CandidateBoard): Map<Candidate, List<Candidate>> {
        val adj = mutableMapOf<Candidate, MutableSet<Candidate>>()
        fun link(a: Candidate, b: Candidate) {
            adj.getOrPut(a) { linkedSetOf() }.add(b)
            adj.getOrPut(b) { linkedSetOf() }.add(a)
        }
        // Bivalue cell strong links.
        for (cell in 0 until board.spec.cellCount) {
            val m = board.candidates(cell)
            if (m.count == 2) {
                val (v1, v2) = m.values()
                link(Candidate(cell, v1), Candidate(cell, v2))
            }
        }
        // Bilocal unit strong links.
        for (unit in board.spec.units) {
            for (v in 1..board.spec.size) {
                val places = unit.cells.filter { v in board.candidates(it) }
                if (places.size == 2) {
                    link(Candidate(places[0], v), Candidate(places[1], v))
                }
            }
        }
        return adj.mapValues { (_, set) ->
            set.sortedWith(compareBy<Candidate> { it.cell }.thenBy { it.value })
        }
    }

    private fun weakNeighbors(board: CandidateBoard, spec: BoardSpec, node: Candidate): List<Candidate> =
        buildList {
            // Same cell, different value.
            for (v in board.candidates(node.cell).values()) {
                if (v != node.value) add(Candidate(node.cell, v))
            }
            // Peer cell, same value.
            for (peer in spec.peers(node.cell)) {
                if (node.value in board.candidates(peer)) add(Candidate(peer, node.value))
            }
        }

    private fun areWeaklyLinked(spec: BoardSpec, a: Candidate, b: Candidate): Boolean =
        (a.cell == b.cell && a.value != b.value) ||
            (a.value == b.value && b.cell in spec.peers(a.cell))

    private fun chainEliminations(
        board: CandidateBoard,
        spec: BoardSpec,
        start: Candidate,
        end: Candidate,
        excluded: Set<Candidate>,
    ): List<Candidate> {
        val candidates = if (start.value == end.value) {
            val common = (spec.peers(start.cell).toSet() intersect spec.peers(end.cell).toSet())
            common.sorted()
                .filter { start.value in board.candidates(it) }
                .map { Candidate(it, start.value) }
        } else {
            // Valid only when endpoints share a peer relationship (weakly linked across cells).
            if (end.cell !in spec.peers(start.cell)) return emptyList()
            buildList {
                if (end.value in board.candidates(start.cell)) add(Candidate(start.cell, end.value))
                if (start.value in board.candidates(end.cell)) add(Candidate(end.cell, start.value))
            }
        }
        return candidates
            .filter { it !in excluded }
            .sortedWith(compareBy<Candidate> { it.cell }.thenBy { it.value })
    }
}

/**
 * Bounded Grouped AIC (box-line interaction contradiction):
 * In a `line`, `v` occurs only in `{a} ∪ G` (where `G ⊆ line ∩ box`, `|G| ≥ 2`).
 * In `box`, `v` occurs only in `G ∪ {b}`.
 * If `a` and `b` are peers, then `a` being true forces `G` false which forces `b` true
 * (contradiction), and symmetrically `b` being true forces `a` true (contradiction).
 * Therefore both `a` and `b` are eliminated!
 *
 * [Step.units] holds `[lineUnit, boxUnit]`.
 * [Step.pattern] holds `[Candidate(a, v), ...groupCandidates, Candidate(b, v)]`.
 */
internal object GroupedAic : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        val boxes = spec.units.filter { it.kind == UnitKind.REGION }
        val lines = spec.units.filter { it.kind == UnitKind.ROW || it.kind == UnitKind.COLUMN }

        for (v in 1..spec.size) {
            for (line in lines) {
                val linePlaces = line.cells.filter { v in board.candidates(it) }
                if (linePlaces.size !in 3..4) continue
                for (box in boxes) {
                    val inBox = linePlaces.filter { it in box.cells }
                    val outBox = linePlaces.filter { it !in box.cells }
                    if (inBox.size < 2 || outBox.size != 1) continue
                    val a = outBox.single()
                    val boxPlaces = box.cells.filter { v in board.candidates(it) }
                    val exitInBox = boxPlaces.filter { it !in inBox }
                    if (exitInBox.size != 1) continue
                    val b = exitInBox.single()
                    if (b == a || b !in spec.peers(a)) continue
                    val elims = listOf(a, b).sorted().map { Candidate(it, v) }
                    val pattern = (listOf(a) + inBox + listOf(b)).map { Candidate(it, v) }
                    return board.step(
                        technique = Technique.GROUPED_AIC,
                        units = listOf(line, box),
                        premiseCells = pattern.map { it.cell }.distinct().sorted(),
                        pattern = pattern,
                        eliminations = elims,
                    )
                }
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.size != 2 || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        val (line, box) = step.units
        if (line !in board.spec.units || box !in board.spec.units) return false
        if ((line.kind != UnitKind.ROW && line.kind != UnitKind.COLUMN) || box.kind != UnitKind.REGION) return false
        val v = step.pattern.map { it.value }.distinct().singleOrNull() ?: return false
        if (step.pattern.size < 4) return false
        val a = step.pattern.first().cell
        val b = step.pattern.last().cell
        val group = step.pattern.subList(1, step.pattern.lastIndex).map { it.cell }
        if (a !in line.cells || a in box.cells || b !in box.cells || b in group) return false
        if (b !in board.spec.peers(a)) return false
        val linePlaces = line.cells.filter { v in board.candidates(it) }
        if (linePlaces.filter { it in box.cells } != group || linePlaces.filter { it !in box.cells } != listOf(a)) {
            return false
        }
        val boxPlaces = box.cells.filter { v in board.candidates(it) }
        if (boxPlaces.filter { it !in group } != listOf(b)) return false
        return listOf(a, b).sorted().map { Candidate(it, v) } == step.eliminations
    }
}
