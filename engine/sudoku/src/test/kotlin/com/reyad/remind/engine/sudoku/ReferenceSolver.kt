package com.reyad.remind.engine.sudoku

/**
 * Test oracle: Knuth's Algorithm X on the exact-cover form of Sudoku. It works on raw lists and shares
 * no code or search strategy with [ExactSolver].
 */
internal class ReferenceSolver(private val boxRows: Int, private val boxCols: Int) {
    private val n = boxRows * boxCols

    /** Up to [limit] solutions as raw cell values. */
    fun solve(values: List<Int>, limit: Int): List<List<Int>> {
        val rows = HashMap<Int, IntArray>()
        val columns = HashMap<Int, MutableSet<Int>>()
        for (constraint in 0 until 4 * n * n) columns[constraint] = LinkedHashSet()
        for (cell in 0 until n * n) for (v in 0 until n) {
            val r = cell / n
            val c = cell % n
            val box = r / boxRows * boxRows + c / boxCols
            val covers = intArrayOf(cell, n * n + r * n + v, 2 * n * n + c * n + v, 3 * n * n + box * n + v)
            rows[cell * n + v] = covers
            covers.forEach { columns.getValue(it) += cell * n + v }
        }
        val chosen = ArrayList<Int>()
        values.forEachIndexed { cell, value ->
            if (value != 0) {
                val row = cell * n + value - 1
                if (rows.getValue(row).any { columns[it]?.contains(row) != true }) return emptyList()
                cover(rows, columns, row)
                chosen += row
            }
        }
        val found = ArrayList<List<Int>>()
        search(rows, columns, chosen, found, limit)
        return found
    }

    private fun search(
        rows: Map<Int, IntArray>,
        columns: HashMap<Int, MutableSet<Int>>,
        chosen: ArrayList<Int>,
        found: ArrayList<List<Int>>,
        limit: Int,
    ) {
        if (columns.isEmpty()) {
            found += chosen.sorted().map { it % n + 1 }
            return
        }
        for (row in columns.values.minBy { it.size }.toList()) {
            val removed = cover(rows, columns, row)
            chosen += row
            search(rows, columns, chosen, found, limit)
            chosen.removeLast()
            uncover(rows, columns, row, removed)
            if (found.size >= limit) return
        }
    }

    private fun cover(rows: Map<Int, IntArray>, columns: HashMap<Int, MutableSet<Int>>, row: Int) =
        rows.getValue(row).map { constraint ->
            for (other in columns.getValue(constraint)) for (k in rows.getValue(other)) {
                if (k != constraint) columns[k]?.remove(other)
            }
            columns.remove(constraint)!!
        }

    private fun uncover(
        rows: Map<Int, IntArray>,
        columns: HashMap<Int, MutableSet<Int>>,
        row: Int,
        removed: List<MutableSet<Int>>,
    ) {
        val covers = rows.getValue(row)
        for (i in covers.indices.reversed()) {
            columns[covers[i]] = removed[i]
            for (other in removed[i]) for (k in rows.getValue(other)) {
                if (k != covers[i]) columns[k]?.add(other)
            }
        }
    }
}
