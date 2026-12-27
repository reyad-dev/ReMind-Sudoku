package com.reyad.remind.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.reyad.remind.AppearanceUiState
import com.reyad.remind.R
import com.reyad.remind.core.model.AppLanguage
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import com.reyad.remind.ui.mindgames.MindGamesHubScreen
import com.reyad.remind.ui.mindgames.MindGamesViewModel
import com.reyad.remind.ui.mindgames.MiniGameId
import com.reyad.remind.ui.mindgames.TrainingHubScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object MindGamesRoute

@Serializable
data object TrainingRoute

@Serializable
data object GameRoute

@Serializable
data object SettingsRoute

/** Only destinations that work are listed; later milestones add theirs. */
private enum class TopLevel(val route: Any, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    PLAY(HomeRoute, R.string.nav_play, R.drawable.ic_grid),
    GAMES(MindGamesRoute, R.string.nav_games, R.drawable.ic_games),
    TRAINING(TrainingRoute, R.string.nav_training, R.drawable.ic_training),
    SETTINGS(SettingsRoute, R.string.nav_settings, R.drawable.ic_tune),
}

@Composable
fun ReMindApp(
    appearance: AppearanceUiState,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectDigitStyle: (DigitStyle) -> Unit = {},
    onSetSoundEffects: (Boolean) -> Unit = {},
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val gameViewModel: SudokuGameViewModel = viewModel()
    val mindGames: MindGamesViewModel = viewModel()
    val gameUiState by gameViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(gameUiState.navigateToGame) {
        if (gameUiState.navigateToGame) {
            gameViewModel.onGameNavigated()
            navController.navigate(GameRoute) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(gameUiState.navigateBackHome) {
        if (gameUiState.navigateBackHome) {
            gameViewModel.onBackHomeNavigated()
            navController.popBackStack(HomeRoute, inclusive = false)
        }
    }

    // Held here so Home and Training can open a game directly in the Games tab.
    var openGame by rememberSaveable { mutableStateOf<MiniGameId?>(null) }
    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openMiniGame: (MiniGameId) -> Unit = {
        openGame = it
        navigateToTab(MindGamesRoute)
    }

    val isGameScreen = entry?.destination?.hasRoute(GameRoute::class) == true

    CompositionLocalProvider(LocalDigitStyle provides appearance.digitStyle) {
        Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isGameScreen) {
                NavigationBar {
                    TopLevel.entries.forEach { item ->
                        NavigationBarItem(
                            selected = entry?.destination?.hasRoute(item.route::class) == true,
                            onClick = { navigateToTab(item.route) },
                            icon = { Icon(painterResource(item.icon), contentDescription = null) },
                            label = {
                                // Four tabs share the width: shrink the label to fit rather than clip it.
                                Text(
                                    stringResource(item.label),
                                    maxLines = 1,
                                    softWrap = false,
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 8.sp,
                                        maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                                        stepSize = 0.5.sp,
                                    ),
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = HomeRoute, modifier = Modifier.padding(padding)) {
            composable<HomeRoute> {
                HomeScreen(
                    uiState = gameUiState,
                    onContinue = gameViewModel::resumeActiveSession,
                    onSelectDifficulty = gameViewModel::requestNewGame,
                    onConfirmReplace = gameViewModel::confirmReplaceAndStart,
                    onDismissReplace = gameViewModel::dismissReplaceDialog,
                    onCancelGeneration = gameViewModel::cancelGeneration,
                    onDismissError = gameViewModel::dismissGenerationError,
                    onOpenGame = openMiniGame,
                )
            }
            composable<GameRoute> {
                val sounds = rememberSudokuSoundPlayer(appearance.soundEffectsEnabled)
                SudokuGameScreen(
                    uiState = gameUiState,
                    onSelectCell = gameViewModel::selectCell,
                    onEnterDigit = gameViewModel::enterDigit,
                    onErase = gameViewModel::eraseSelected,
                    onToggleNoteMode = gameViewModel::toggleNoteMode,
                    onUndo = gameViewModel::undo,
                    onRedo = gameViewModel::redo,
                    onHint = gameViewModel::requestHint,
                    onNextHint = gameViewModel::advanceHint,
                    onDismissHint = gameViewModel::dismissHint,
                    onApplyHint = gameViewModel::applyActiveHint,
                    onRevealCell = gameViewModel::revealSelectedCell,
                    onPause = gameViewModel::pauseGame,
                    onResume = gameViewModel::resumeGame,
                    onContinuePractice = gameViewModel::continuePractice,
                    onRequestRestart = gameViewModel::requestRestart,
                    onConfirmRestart = gameViewModel::confirmRestart,
                    onDismissRestart = gameViewModel::dismissRestart,
                    onToggleReview = gameViewModel::toggleReviewBoard,
                    onBackHome = gameViewModel::backToHome,
                    onGameVisible = gameViewModel::onGameVisible,
                    onGameBackgrounded = gameViewModel::onGameBackgrounded,
                    onCompletionFinished = gameViewModel::finishCompletion,
                    onPlayCompletionSound = { sounds?.play(it) },
                )
            }
            composable<MindGamesRoute> {
                MindGamesHubScreen(viewModel = mindGames, activeGame = openGame, onSelectGame = { openGame = it })
            }
            composable<TrainingRoute> {
                TrainingHubScreen(viewModel = mindGames, onOpenGame = openMiniGame)
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    appearance = appearance,
                    language = language,
                    onSelectLanguage = onSelectLanguage,
                    onSelectTheme = onSelectTheme,
                    onSelectDigitStyle = onSelectDigitStyle,
                    onSetSoundEffects = onSetSoundEffects,
                )
            }
        }
    }
    }
}
