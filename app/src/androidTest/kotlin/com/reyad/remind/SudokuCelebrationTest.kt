package com.reyad.remind

import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.reyad.remind.core.designsystem.ReMindTheme
import com.reyad.remind.core.gameapi.ActionResult
import com.reyad.remind.core.gameapi.CheckPolicy
import com.reyad.remind.core.gameapi.SessionRules
import com.reyad.remind.engine.sudoku.BoardSpec
import com.reyad.remind.engine.sudoku.Difficulty
import com.reyad.remind.engine.sudoku.Grid
import com.reyad.remind.engine.sudoku.GridResult
import com.reyad.remind.engine.sudoku.SudokuAction
import com.reyad.remind.engine.sudoku.SudokuReducer
import com.reyad.remind.engine.sudoku.SudokuSessionState
import com.reyad.remind.ui.SudokuGameScreen
import com.reyad.remind.ui.SudokuSound
import com.reyad.remind.ui.SudokuUiState
import com.reyad.remind.ui.sudokuCompletion
import java.io.File
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class SudokuCelebrationTest(
    private val difficulty: Difficulty,
    private val dark: Boolean,
    private val reducedMotion: Boolean,
) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(
        effectContext = object : MotionDurationScale {
            override val scaleFactor = if (reducedMotion) 0f else 1f
        },
    )

    private lateinit var resources: Resources

    @Test
    fun winRespectsMotionScaleAndDoesNotReplay() {
        val spec = BoardSpec.CLASSIC_9
        val solution = (Grid.of(spec, List(spec.cellCount) { cell ->
            val row = cell / 9
            (row * 3 + row / 3 + cell % 9) % 9 + 1
        }) as GridResult.Valid).grid
        val givens = solution.with(0, 0)
        val rules = SessionRules("classic", CheckPolicy.SOLUTION, 3, true, true)
        val initial = SudokuSessionState(givens, solution, givens, rules, selectedCell = 0)
        val ui = mutableStateOf(SudokuUiState(currentDifficulty = difficulty, session = initial))
        val cues = mutableListOf<SudokuSound>()
        val locale = Locale.forLanguageTag(if (dark) "ar" else "en")
        val configuration = Configuration(compose.activity.resources.configuration).apply { setLocale(locale) }
        resources = compose.activity.createConfigurationContext(configuration).resources

        compose.setContent {
            CompositionLocalProvider(
                LocalResources provides resources,
                LocalLayoutDirection provides if (dark) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                ReMindTheme(darkTheme = dark) {
                    Surface(Modifier.fillMaxSize()) {
                        SudokuGameScreen(
                            uiState = ui.value,
                            onSelectCell = {},
                            onEnterDigit = { digit ->
                                val after = (SudokuReducer.reduce(initial, SudokuAction.Place(0, digit))
                                    as ActionResult.Accepted).state
                                ui.value = ui.value.copy(session = after, completion = sudokuCompletion(initial, after))
                            },
                            onErase = {},
                            onToggleNoteMode = {},
                            onUndo = {},
                            onRedo = {},
                            onHint = {},
                            onNextHint = {},
                            onDismissHint = {},
                            onApplyHint = {},
                            onRevealCell = {},
                            onPause = {},
                            onResume = {},
                            onContinuePractice = {},
                            onRequestRestart = {},
                            onConfirmRestart = {},
                            onDismissRestart = {},
                            onToggleReview = { ui.value = ui.value.copy(showReviewBoard = !ui.value.showReviewBoard) },
                            onBackHome = {},
                            onGameVisible = {},
                            onGameBackgrounded = {},
                            onCompletionFinished = { ui.value = ui.value.copy(completion = null) },
                            onPlayCompletionSound = { cues.add(it) },
                        )
                    }
                }
            }
        }

        val digit = compose.onNodeWithContentDescription(text(R.string.game_digit_cd, solution[0]))
        val title = compose.onNodeWithText(text(R.string.complete_title))
        compose.mainClock.autoAdvance = false
        digit.performClick()
        if (reducedMotion) {
            compose.mainClock.advanceTimeBy(96)
            title.assertExists()
            compose.runOnIdle {
                assertNull(ui.value.completion)
                assertEquals(listOf(SudokuSound.VICTORY), cues)
            }
            return
        }
        compose.mainClock.advanceTimeBy(180)
        title.assertDoesNotExist()
        compose.runOnIdle { assertTrue(cues.isEmpty()) }
        digit.assertIsNotEnabled()
        capture("${difficulty.id}-board")
        compose.mainClock.advanceTimeBy(560)
        title.assertExists()
        val early = capture("${difficulty.id}-in-motion")

        compose.mainClock.advanceTimeBy(1600)
        compose.runOnIdle { assertNull(ui.value.completion) }
        val settled = capture("${difficulty.id}-settled")
        assertFalse(early.sameAs(settled))
        compose.onNodeWithText(text(R.string.complete_review)).performClick()
        compose.mainClock.advanceTimeByFrame()
        title.assertDoesNotExist()
        compose.onNodeWithText(text(R.string.complete_hide_review)).performClick()
        compose.mainClock.advanceTimeByFrame()
        title.assertExists()
        assertTrue(settled.sameAs(compose.onRoot().captureToImage().asAndroidBitmap()))
        compose.runOnIdle { assertEquals(listOf(SudokuSound.VICTORY), cues) }
    }

    private fun text(id: Int, vararg args: Any): String = resources.getString(id, *args)

    private fun capture(name: String): Bitmap {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(compose.activity.cacheDir, "sudoku-celebration-$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return image
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}, dark={1}, reduced motion={2}")
        fun cases(): List<Array<Any>> = listOf(
            arrayOf(Difficulty.FAST, false, false),
            arrayOf(Difficulty.EASY, false, false),
            arrayOf(Difficulty.MEDIUM, false, false),
            arrayOf(Difficulty.HARD, true, false),
            arrayOf(Difficulty.EXPERT, true, false),
            arrayOf(Difficulty.EXPERT, true, true),
        )
    }
}
