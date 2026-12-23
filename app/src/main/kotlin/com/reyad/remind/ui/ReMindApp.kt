package com.reyad.remind.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.reyad.remind.core.model.DigitStyle
import com.reyad.remind.core.model.ThemeMode
import com.reyad.remind.ui.mindgames.MindGamesHubScreen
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
    GAMES(MindGamesRoute, R.string.nav_games, R.drawable.ic_play),
    TRAINING(TrainingRoute, R.string.nav_training, R.drawable.ic_hint),
    SETTINGS(SettingsRoute, R.string.nav_settings, R.drawable.ic_tune),
}

@Composable
fun ReMindApp(
    appearance: AppearanceUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectDigitStyle: (DigitStyle) -> Unit = {},
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val gameViewModel: SudokuGameViewModel = viewModel()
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
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(item.icon), contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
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
                )
            }
            composable<GameRoute> {
                SudokuGameScreen(
                    uiState = gameUiState,
                    onSelectCell = gameViewModel::selectCell,
                    onEnterDigit = gameViewModel::enterDigit,
                    onErase = gameViewModel::eraseSelected,
                    onToggleNoteMode = gameViewModel::toggleNoteMode,
                    onUndo = gameViewModel::undo,
                    onRedo = gameViewModel::redo,
                    onHint = gameViewModel::requestOrAdvanceHint,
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
                )
            }
            composable<MindGamesRoute> {
                MindGamesHubScreen()
            }
            composable<TrainingRoute> {
                TrainingHubScreen()
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    appearance = appearance,
                    onSelectTheme = onSelectTheme,
                    onSelectDigitStyle = onSelectDigitStyle,
                )
            }
        }
    }
    }
}
