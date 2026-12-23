package com.reyad.remind

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.reyad.remind.ui.mindgames.MiniGameId
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MindGamesTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int, vararg args: Any) = compose.activity.getString(id, *args)
    private fun button(label: String) = compose.onNode(hasText(label) and hasClickAction())
    private fun back() = compose.onNodeWithContentDescription(text(R.string.games_back_to_library)).performClick()

    private fun awaitText(value: String) = compose.waitUntil(timeoutMillis = 10_000) {
        compose.onAllNodes(hasText(value)).fetchSemanticsNodes().isNotEmpty()
    }

    @Before
    fun openLibrary() {
        awaitText(text(R.string.nav_games))
        compose.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(text(R.string.nav_games)),
        ).performClick()
    }

    @Test
    fun everyGameOpens() {
        MiniGameId.entries.forEach { game ->
            button(text(game.titleRes)).performScrollTo().performClick()
            awaitText(text(game.descRes))
            compose.waitUntil(timeoutMillis = 15_000) {
                compose.onAllNodes(hasText(text(R.string.games_loading))).fetchSemanticsNodes().isEmpty()
            }
            back()
        }
    }

    @Test
    fun solvedPuzzleIsStoredAndCountsInTheMixedChallenge() {
        button(text(MiniGameId.MIXED_LOGIC.titleRes)).performScrollTo().performClick()
        // Each connected run installs the app fresh, so nothing is done yet today.
        val play = hasText(text(R.string.nav_play)) and hasClickAction() and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        awaitText(text(R.string.ml_no_fake_iq))
        compose.onNodeWithText(text(R.string.ml_progress_format, 0, 5)).assertIsDisplayed()
        compose.onAllNodes(play).onLast().performClick()

        awaitText(text(MiniGameId.ROUTE_PLANNING.descRes))
        listOf("2", "4", "5").forEach { button(it).performScrollTo().performClick() }
        button(text(R.string.games_submit)).performScrollTo().performClick()
        awaitText(text(R.string.rp_optimal))

        back()
        awaitText(text(R.string.ml_progress_format, 1, 5))
    }
}
