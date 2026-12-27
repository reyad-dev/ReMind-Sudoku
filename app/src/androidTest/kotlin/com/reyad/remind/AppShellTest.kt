package com.reyad.remind

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
    private fun text(id: Int) = compose.activity.getString(id)
    private fun tab(id: Int) = compose.onNode(hasRole(Role.Tab) and hasText(text(id)))
    private fun option(id: Int) = compose.onNode(hasRole(Role.RadioButton) and hasText(text(id)))

    private fun selectOption(id: Int) = option(id).performScrollTo().performClick()

    /** The selection follows the persisted value, and Compose idling does not track that disk write. */
    private fun awaitSelected(id: Int) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasRole(Role.RadioButton) and hasText(text(id)) and isSelected())
                .fetchSemanticsNodes().size == 1
        }
    }

    @Test
    fun everyTabOpensItsScreen() {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(text(R.string.app_tagline))).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(text(R.string.app_tagline)).assertIsDisplayed()
        tab(R.string.nav_settings).performClick()
        compose.onNodeWithText(text(R.string.settings_appearance)).assertIsDisplayed()
        tab(R.string.nav_play).performClick()
        compose.onNodeWithText(text(R.string.app_tagline)).assertIsDisplayed()
    }

    @Test
    fun themeChoiceSurvivesActivityRecreation() {
        tab(R.string.nav_settings).performClick()
        try {
            selectOption(R.string.theme_dark)
            awaitSelected(R.string.theme_dark)
            compose.activityRule.scenario.recreate()
            awaitSelected(R.string.theme_dark)
        } finally {
            selectOption(R.string.theme_light)
            awaitSelected(R.string.theme_light)
        }
    }

    @Test
    fun digitStyleChoiceSurvivesActivityRecreation() {
        tab(R.string.nav_settings).performClick()
        try {
            selectOption(R.string.digits_eastern_arabic)
            awaitSelected(R.string.digits_eastern_arabic)
            compose.activityRule.scenario.recreate()
            awaitSelected(R.string.digits_eastern_arabic)
        } finally {
            selectOption(R.string.digits_western)
            awaitSelected(R.string.digits_western)
        }
    }

    @Test
    fun soundChoiceSurvivesActivityRecreation() {
        tab(R.string.nav_settings).performClick()
        val soundSwitch = hasRole(Role.Switch) and hasText(text(R.string.settings_sound_effects))
        val control = compose.onNode(soundSwitch)
        val wasEnabled = compose.onAllNodes(soundSwitch and isOn()).fetchSemanticsNodes().isNotEmpty()
        val changed = soundSwitch and if (wasEnabled) isOff() else isOn()
        val original = soundSwitch and if (wasEnabled) isOn() else isOff()
        fun await(matcher: SemanticsMatcher) {
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodes(matcher).fetchSemanticsNodes().size == 1
            }
        }
        try {
            control.performScrollTo().performClick()
            await(changed)
            compose.activityRule.scenario.recreate()
            await(changed)
            control.performScrollTo().assertIsDisplayed()
        } finally {
            if (compose.onAllNodes(changed).fetchSemanticsNodes().isNotEmpty()) {
                control.performScrollTo().performClick()
                await(original)
            }
        }
    }

    @Test
    fun languageChoiceChangesTheInterfaceAndSurvivesRecreation() {
        assertEquals("ar", language())
        tab(R.string.nav_settings).performClick()
        try {
            selectOption(R.string.language_english)
            compose.waitUntil(timeoutMillis = 5_000) { language() == "en" }
            awaitSelected(R.string.language_english)
            compose.onNodeWithText("Appearance").assertIsDisplayed()
            compose.activityRule.scenario.recreate()
            awaitSelected(R.string.language_english)
        } finally {
            selectOption(R.string.language_arabic)
            compose.waitUntil(timeoutMillis = 5_000) { language() == "ar" }
            awaitSelected(R.string.language_arabic)
        }
    }

    private fun language() = compose.activity.resources.configuration.locales[0].language
}
