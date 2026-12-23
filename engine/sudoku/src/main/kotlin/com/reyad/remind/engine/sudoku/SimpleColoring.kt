package com.reyad.remind.engine.sudoku

/**
 * Simple Coloring on conjugate pairs (strong links) of a single candidate value.
 * - Rule 1 (Color Wrap): if two cells with the same color see each other, eliminate that color.
 * - Rule 2 (Color Trap): if an uncolored cell sees both colors of a component, eliminate the value from it.
 *
 * [Step.units] holds the conjugate-pair units used to build the colored component (in order).
 * [Step.premises] holds the colored cells in ascending index order.
 * [Step.pattern] holds the colored cells paired with the target value.
 */
internal object SimpleColoring : TechniqueRule {
    override fun find(board: CandidateBoard): Step? {
        val spec = board.spec
        for (value in 1..spec.size) {
            val adj = buildConjugateGraph(board, value)
            if (adj.isEmpty()) continue
            val visited = mutableSetOf<Int>()
            for (start in adj.keys.sorted()) {
                if (!visited.add(start)) continue
                val color = mutableMapOf(start to 0)
                val queue = ArrayDeque<Int>().apply { add(start) }
                while (queue.isNotEmpty()) {
                    val u = queue.removeFirst()
                    val nextColor = 1 - color.getValue(u)
                    for (v in adj[u].orEmpty()) {
                        if (visited.add(v)) {
                            color[v] = nextColor
                            queue.add(v)
                        } else if (color[v] != nextColor) {
                            // Odd cycle contradiction — eliminate both? Handled cleanly via wrap check below.
                        }
                    }
                }
                if (color.size < 3) continue
                val coloredCells = color.keys.sorted()
                val color0 = coloredCells.filter { color[it] == 0 }
                val color1 = coloredCells.filter { color[it] == 1 }

                // Rule 1: Color Wrap (same color sees itself in a unit).
                val wrapElims = findWrapEliminations(spec, color0, color1, value)
                if (wrapElims.isNotEmpty()) {
                    return board.step(
                        technique = Technique.SIMPLE_COLORING,
                        units = emptyList(),
                        premiseCells = coloredCells,
                        pattern = coloredCells.map { Candidate(it, value) },
                        eliminations = wrapElims,
                    )
                }

                // Rule 2: Color Trap (uncolored cell sees both colors).
                val trapElims = findTrapEliminations(board, color0, color1, coloredCells.toSet(), value)
                if (trapElims.isNotEmpty()) {
                    return board.step(
                        technique = Technique.SIMPLE_COLORING,
                        units = emptyList(),
                        premiseCells = coloredCells,
                        pattern = coloredCells.map { Candidate(it, value) },
                        eliminations = trapElims,
                    )
                }
            }
        }
        return null
    }

    override fun proves(board: CandidateBoard, step: Step): Boolean {
        if (step.units.isNotEmpty() || step.placements.isNotEmpty() || step.eliminations.isEmpty()) return false
        val value = step.pattern.map { it.value }.distinct().singleOrNull() ?: return false
        if (value !in 1..board.spec.size) return false
        val cells = step.premises.map { it.cell }
        if (cells.size < 3 || cells != cells.sorted() || cells != cells.distinct()) return false
        if (step.pattern != cells.map { Candidate(it, value) }) return false

        val cellSet = cells.toSet()
        val adj = buildConjugateGraph(board, value)
        // Verify cells form a single connected component using conjugate links in the board.
        val color = mutableMapOf<Int, Int>()
        val start = cells.first()
        color[start] = 0
        val queue = ArrayDeque<Int>().apply { add(start) }
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            val nextColor = 1 - color.getValue(u)
            for (v in adj[u].orEmpty()) {
                if (v !in cellSet) continue
                if (v !in color) {
                    color[v] = nextColor
                    queue.add(v)
                }
            }
        }
        if (color.size != cells.size) return false

        val color0 = cells.filter { color[it] == 0 }
        val color1 = cells.filter { color[it] == 1 }
        val wrap = findWrapEliminations(board.spec, color0, color1, value)
        if (wrap.isNotEmpty() && step.eliminations == wrap) return true
        val trap = findTrapEliminations(board, color0, color1, cellSet, value)
        return trap.isNotEmpty() && step.eliminations == trap
    }

    private fun buildConjugateGraph(board: CandidateBoard, value: Int): Map<Int, Set<Int>> {
        val adj = mutableMapOf<Int, MutableSet<Int>>()
        for (unit in board.spec.units) {
            val places = unit.cells.filter { value in board.candidates(it) }
            if (places.size == 2) {
                val (a, b) = places
                adj.getOrPut(a) { sortedSetOf() }.add(b)
                adj.getOrPut(b) { sortedSetOf() }.add(a)
            }
        }
        return adj
    }

    private fun hasSameColorConflict(spec: BoardSpec, group: List<Int>): Boolean {
        for (i in group.indices) {
            val peers = spec.peers(group[i])
            for (j in i + 1 until group.size) {
                if (group[j] in peers) return true
            }
        }
        return false
    }

    private fun findWrapEliminations(
        spec: BoardSpec,
        color0: List<Int>,
        color1: List<Int>,
        value: Int,
    ): List<Candidate> {
        val c0Bad = hasSameColorConflict(spec, color0)
        val c1Bad = hasSameColorConflict(spec, color1)
        return when {
            c0Bad && c1Bad -> (color0 + color1).sorted().map { Candidate(it, value) }
            c0Bad -> color0.map { Candidate(it, value) }
            c1Bad -> color1.map { Candidate(it, value) }
            else -> emptyList()
        }
    }

    private fun findTrapEliminations(
        board: CandidateBoard,
        color0: List<Int>,
        color1: List<Int>,
        colored: Set<Int>,
        value: Int,
    ): List<Candidate> {
        val sees0 = color0.flatMap { board.spec.peers(it).toList() }.toSet()
        val sees1 = color1.flatMap { board.spec.peers(it).toList() }.toSet()
        val targets = (sees0 intersect sees1 - colored).sorted()
        return board.candidatesIn(targets, CandidateMask.of(value))
    }
}
