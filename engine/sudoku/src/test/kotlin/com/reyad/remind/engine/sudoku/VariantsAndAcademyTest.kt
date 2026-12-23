package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VariantsAndAcademyTest {
    private val spec9 = SudokuFormats.classic9()

    @Test
    fun `academy builds one localized lesson per technique with 3 required practices`() {
        val lessons = AcademyLesson.allLessons()
        assertEquals(Technique.entries.size, lessons.size)
        assertTrue(lessons.all { it.requiredPracticeCount == 3 && it.titleKey.startsWith("technique_") })
        val rec = AcademyPracticeRecord("naked_single", completedExamples = 3, lastPracticedAt = 1000L)
        assertTrue(rec.isMastered())
        assertFalse(rec.copy(completedExamples = 2).isMastered())
    }

    @Test
    fun `diagonal constraint rejects duplicate on either main diagonal`() {
        val diag = DiagonalConstraint(9)
        assertTrue(diag.isValidGeometry(spec9))
        val grid = (Grid.of(spec9, List(81) { if (it == 0) 5 else 0 }) as GridResult.Valid).grid
        assertFalse(diag.isPlacementAllowed(grid, 80, 5))
        assertTrue(diag.isPlacementAllowed(grid, 80, 6))
        val bad = grid.with(80, 5)
        assertEquals(setOf(0, 80), diag.conflicts(bad))
    }

    @Test
    fun `killer constraint enforces connectivity, distinctness, and sum bounds`() {
        // Simple 2-cell cages covering the 4x4 grid.
        val spec4 = SudokuFormats.mini4()
        val cages = (0 until 16 step 2).map { KillerCage(listOf(it, it + 1), targetSum = 5) }
        val killer = KillerConstraint(cages)
        assertTrue(killer.isValidGeometry(spec4))

        val grid = (Grid.of(spec4, List(16) { if (it == 0) 2 else 0 }) as GridResult.Valid).grid
        assertTrue(killer.isPlacementAllowed(grid, 1, 3))  // 2+3=5
        assertFalse(killer.isPlacementAllowed(grid, 1, 2)) // duplicate
        assertFalse(killer.isPlacementAllowed(grid, 1, 4)) // 2+4=6 != 5

        // Disconnected cage rejected by geometry validation.
        val badCages = listOf(KillerCage(listOf(0, 15), 5)) +
            cages.drop(1)
        assertFalse(KillerConstraint(badCages).isValidGeometry(spec4))
    }

    @Test
    fun `jigsaw validates connected regions and rejects disconnected topology`() {
        val spec4 = SudokuFormats.mini4()
        val validRegions = listOf(
            0, 0, 1, 1,
            0, 0, 1, 1,
            2, 2, 3, 3,
            2, 2, 3, 3,
        )
        assertTrue(JigsawRegions.isValid(4, validRegions))
        val disconnected = listOf(
            0, 1, 0, 1,
            0, 1, 0, 1,
            2, 3, 2, 3,
            2, 3, 2, 3,
        )
        assertFalse(JigsawRegions.isValid(4, disconnected))
        assertTrue(spec4.size == 4)
    }

    @Test
    fun `thermo constraint enforces strictly increasing values and position bounds`() {
        val path = listOf(0, 1, 2, 3)
        val thermo = ThermoConstraint(listOf(path))
        assertTrue(thermo.isValidGeometry(spec9))
        val empty = Grid.empty(spec9)
        // Cell 3 cannot be 1..3 because 3 predecessors must be strictly smaller.
        assertFalse(thermo.isPlacementAllowed(empty, 3, 3))
        assertTrue(thermo.isPlacementAllowed(empty, 3, 4))

        val g = empty.with(0, 5)
        assertFalse(thermo.isPlacementAllowed(g, 1, 5))
        assertTrue(thermo.isPlacementAllowed(g, 1, 6))
        assertEquals(setOf(0, 1), thermo.conflicts(g.with(1, 4)))
    }

    @Test
    fun `arrow constraint validates circle equals path sum`() {
        val arrow = ArrowConstraint(listOf(ArrowSpec(circleCell = 0, pathCells = listOf(1, 2))))
        assertTrue(arrow.isValidGeometry(spec9))
        val g = Grid.empty(spec9).with(1, 3).with(2, 4)
        assertTrue(arrow.isPlacementAllowed(g, 0, 7))
        assertFalse(arrow.isPlacementAllowed(g, 0, 8))
        assertEquals(setOf(0, 1, 2), arrow.conflicts(g.with(0, 6)))
    }

    @Test
    fun `samurai layout has 369 active cells and shares 3x3 overlaps`() {
        assertEquals(369, SamuraiLayout.activeCellCount())
        // Bottom-right box of top-left grid overlaps top-left box of center grid at (6, 6).
        val fromTopLeft = SamuraiLayout.globalCell(0, 6, 6)
        val fromCenter = SamuraiLayout.globalCell(2, 0, 0)
        assertEquals(fromTopLeft, fromCenter)

        val badMap = mapOf(fromTopLeft to 7, SamuraiLayout.globalCell(2, 0, 1) to 7)
        val conflicts = SamuraiLayout.conflicts(badMap)
        assertTrue(fromTopLeft in conflicts)
    }

    @Test
    fun `verified formats include 4x4, 6x6, 9x9, 12x12, and 16x16`() {
        assertEquals(listOf(4, 6, 9, 12, 16), SudokuFormats.ALL_CLASSIC.map { it.size })
        assertTrue(SudokuFormats.rect12().boxRows == 3 && SudokuFormats.rect12().boxCols == 4)
    }
}
