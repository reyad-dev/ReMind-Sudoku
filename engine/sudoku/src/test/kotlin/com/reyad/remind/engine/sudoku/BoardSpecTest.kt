package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BoardSpecTest {
    private fun rejects(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }

    @Test
    fun `classic 9 has nine 3 by 3 regions`() {
        val spec = BoardSpec.CLASSIC_9
        assertEquals(27, spec.units.size)
        val center = spec.units.single { it.kind == UnitKind.REGION && it.index == 4 }
        assertEquals(listOf(30, 31, 32, 39, 40, 41, 48, 49, 50), center.cells)
        assertEquals(4, spec.rowOf(40))
        assertEquals(4, spec.colOf(40))
    }

    @Test
    fun `every supported box shape partitions the board and gives symmetric peers`() {
        listOf(2 to 2, 2 to 3, 3 to 2, 3 to 3, 3 to 4, 4 to 3, 4 to 4).forEach { (rows, cols) ->
            val spec = BoardSpec.classic(rows, cols)
            UnitKind.entries.forEach { kind ->
                val cells = spec.units.filter { it.kind == kind }.flatMap { it.cells }
                assertEquals((0 until spec.cellCount).toList(), cells.sorted())
            }
            spec.units.filter { it.kind == UnitKind.REGION }.forEach { region ->
                assertEquals(rows, region.cells.map(spec::rowOf).distinct().size)
                assertEquals(cols, region.cells.map(spec::colOf).distinct().size)
            }
            val expectedPeers = 2 * (spec.size - 1) + (rows - 1) * (cols - 1)
            (0 until spec.cellCount).forEach { cell ->
                val peers = spec.peers(cell)
                assertEquals(expectedPeers, peers.size)
                peers.forEach { assertEquals(true, cell in spec.peers(it)) }
            }
        }
    }

    @Test
    fun `rejects unsupported sizes and mismatched boxes`() {
        listOf(1 to 1, 2 to 4, 5 to 5, 0 to 9, -3 to -3, 65536 to 65536).forEach { (rows, cols) ->
            rejects { BoardSpec.classic(rows, cols) }
        }
        rejects { BoardSpec(9, 2, 3, BoardSpec.CLASSIC_9.regions) }
    }

    @Test
    fun `rejects malformed region maps`() {
        val regions = BoardSpec.CLASSIC_9.regions
        rejects { BoardSpec(9, 3, 3, regions.dropLast(1)) }
        rejects { BoardSpec(9, 3, 3, listOf(9) + regions.drop(1)) }
        rejects { BoardSpec(9, 3, 3, listOf(1) + regions.drop(1)) }
    }

    @Test
    fun `is isolated from caller changes and compares by content`() {
        val source = BoardSpec.CLASSIC_9.regions.toMutableList()
        val spec = BoardSpec(9, 3, 3, source)
        source[0] = 8
        assertEquals(BoardSpec.CLASSIC_9, spec)
        assertEquals(BoardSpec.CLASSIC_9.hashCode(), spec.hashCode())
        assertNotEquals(BoardSpec.classic(2, 3), BoardSpec.classic(3, 2))
    }
}
