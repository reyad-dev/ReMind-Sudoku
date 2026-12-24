package com.reyad.remind

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SudokuNotesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun notesCanBeRedoneReplacedAfterUndoAndEditedAfterResume() {
        compose.onNodeWithContentDescription(text(R.string.difficulty_fast)).performClick()
        val start = text(R.string.home_start_level, text(R.string.difficulty_fast))
        compose.onNodeWithText(start).performScrollTo().performClick()
        if (compose.onAllNodes(hasText(text(R.string.home_replace_confirm))).fetchSemanticsNodes().isNotEmpty()) {
            action(R.string.home_replace_confirm).performClick()
        }

        val cells = (1..9).flatMap { row -> (1..9).map { column -> row to column } }
        fun emptyDescription(cell: Pair<Int, Int>) = text(R.string.game_cell_cd_empty, cell.first, cell.second)
        fun isEmpty(cell: Pair<Int, Int>) =
            compose.onAllNodes(hasContentDescription(emptyDescription(cell))).fetchSemanticsNodes().isNotEmpty()

        val emptyCells = cells.map { hasContentDescription(emptyDescription(it)) }.reduce { left, right -> left or right }
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(emptyCells).fetchSemanticsNodes().isNotEmpty()
        }
        val cell = cells.first(::isEmpty)
        fun assertNotes(notes: String) {
            val description = text(R.string.game_cell_cd_empty_notes, cell.first, cell.second, notes)
            compose.onNodeWithContentDescription(description).assertExists()
        }

        compose.onNodeWithContentDescription(emptyDescription(cell)).performClick()
        action(R.string.game_notes).performClick()
        digit(1).performClick()
        action(R.string.game_undo).performClick()
        action(R.string.game_redo).performClick()
        assertNotes("1")

        action(R.string.game_undo).performClick()
        digit(2).performClick()
        assertNotes("2")
        action(R.string.game_redo).assertIsNotEnabled()

        compose.onNodeWithContentDescription(text(R.string.game_back)).performClick()
        compose.activityRule.scenario.recreate()
        val resume = text(R.string.home_continue_action)
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(resume)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(resume).performClick()
        val restoredDescription = text(R.string.game_cell_cd_empty_notes, cell.first, cell.second, "2")
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasContentDescription(restoredDescription)).fetchSemanticsNodes().isNotEmpty()
        }
        action(R.string.game_undo).performClick()
        action(R.string.game_redo).performClick()
        action(R.string.game_notes).performClick()
        digit(3).performClick()
        assertNotes("2 3")
        compose.onNodeWithContentDescription(text(R.string.game_erase)).performScrollTo().performClick()
        compose.onNodeWithContentDescription(emptyDescription(cell)).assertExists()
        action(R.string.game_undo).performScrollTo().performClick()
        assertNotes("2 3")
    }

    private fun text(id: Int, vararg args: Any): String = compose.activity.getString(id, *args)

    private fun action(id: Int) = compose.onNodeWithText(text(id))

    private fun digit(digit: Int) = compose.onNodeWithContentDescription(text(R.string.game_digit_cd, digit))
}
