package com.reyad.remind

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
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
class SudokuHintGuideTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun highlightsProgressAndOnlyTheFinalApplyChangesTheBoard() {
        startGame(R.string.difficulty_fast)
        action(R.string.game_hint).performScrollTo().performClick()

        action(R.string.game_hint_stage_focus).assertExists()
        compose.onAllNodes(mark(R.string.game_hint_cell_focus))[0].assertExists()
        action(R.string.game_hint_apply).assertDoesNotExist()
        action(R.string.game_undo).assertIsNotEnabled()
        action(R.string.game_hint_next).performScrollTo().performClick()

        action(R.string.game_hint_stage_rule).assertExists()
        compose.onAllNodes(mark(R.string.game_hint_cell_evidence))[0].assertExists()
        action(R.string.game_hint_apply).assertDoesNotExist()
        action(R.string.game_undo).assertIsNotEnabled()
        action(R.string.game_hint_next).performScrollTo().performClick()

        action(R.string.game_hint_stage_result).assertExists()
        compose.onAllNodes(mark(R.string.game_hint_cell_result))[0].assertExists()
        action(R.string.game_undo).assertIsNotEnabled()
        action(R.string.game_hint_apply).performScrollTo().performClick()

        action(R.string.game_hint_stage_result).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.game_undo)).performScrollTo().performClick()
        action(R.string.game_undo).assertIsNotEnabled()
    }

    /** Removing candidates changes no cell, so the same hint used to come back for ever. */
    @Test
    fun hintsMoveOnAfterRemovingCandidates() {
        startGame(R.string.difficulty_medium)
        var removed = false
        repeat(60) {
            action(R.string.game_hint).performScrollTo().performClick()
            repeat(2) { action(R.string.game_hint_next).performScrollTo().performClick() }
            val removes = shown(R.string.game_hint_notes_only) || shown(R.string.game_hint_more_eliminations)
            action(R.string.game_hint_apply).performScrollTo().performClick()
            if (removed && !removes) return
            removed = removed || removes
        }
        throw AssertionError("No digit was placed after a hint that removes candidates")
    }

    private fun shown(id: Int) = compose.onAllNodes(hasText(text(id))).fetchSemanticsNodes().isNotEmpty()

    private fun startGame(level: Int) {
        compose.onNodeWithContentDescription(text(level)).performClick()
        val start = compose.activity.getString(R.string.home_start_level, text(level))
        compose.onNodeWithText(start).performScrollTo().performClick()
        if (compose.onAllNodes(hasText(text(R.string.home_replace_confirm))).fetchSemanticsNodes().isNotEmpty()) {
            action(R.string.home_replace_confirm).performClick()
        }
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodes(hasText(text(R.string.game_hint))).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun text(id: Int): String = compose.activity.getString(id)

    private fun action(id: Int) = compose.onNodeWithText(text(id))

    private fun mark(id: Int) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text(id))
}
