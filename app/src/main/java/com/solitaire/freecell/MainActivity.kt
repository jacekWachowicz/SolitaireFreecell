package com.solitaire.freecell

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solitaire.freecell.ui.components.SettingsDialog
import com.solitaire.freecell.ui.game.AppScreen
import com.solitaire.freecell.ui.game.GameScreen
import com.solitaire.freecell.ui.game.GameViewModel
import com.solitaire.freecell.ui.game.NewGameDialog
import com.solitaire.freecell.ui.game.StreakResetConfirmDialog
import com.solitaire.freecell.ui.home.HomeScreen
import com.solitaire.freecell.ui.i18n.ProvideAppLocale
import com.solitaire.freecell.ui.stats.StatsScreen
import com.solitaire.freecell.ui.theme.FreeCellSolitaireTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels {
        val container = (application as FreeCellApplication).container
        GameViewModel.Factory(
            storage = container.storage,
            soundManager = container.soundManager,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> viewModel.onForegroundChanged(true)
                        Lifecycle.Event.ON_STOP -> viewModel.onForegroundChanged(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            BackHandler(enabled = uiState.currentScreen != AppScreen.HOME) {
                viewModel.navigateToHome()
            }

            ProvideAppLocale(language = uiState.settings.language) {
                FreeCellSolitaireTheme(themeId = uiState.settings.selectedThemeId) {
                    when (uiState.currentScreen) {
                        AppScreen.HOME -> HomeScreen(
                            profile = uiState.profile,
                            levelProgress = uiState.levelProgress,
                            savedGame = uiState.savedGamePreview,
                            isGeneratingDeal = uiState.isGeneratingDeal,
                            onContinueGame = viewModel::continueSavedGame,
                            onStartGame = { diff -> viewModel.startNewGame(diff) },
                            onOpenStats = viewModel::navigateToStats,
                            onOpenSettings = viewModel::openSettings,
                        )

                        AppScreen.GAME -> GameScreen(
                            uiState = uiState,
                            onCardTapped = viewModel::onCardTapped,
                            onEmptySlotTapped = viewModel::onEmptySlotTapped,
                            onCardDropped = viewModel::onCardDropped,
                            onClearSelection = viewModel::clearSelection,
                            onUndo = viewModel::undo,
                            onHint = viewModel::requestHint,
                            onAutoComplete = viewModel::triggerAutoComplete,
                            onOpenNewGameDialog = viewModel::openNewGameDialog,
                            onStartNextDeal = {
                                val diff = uiState.gameState?.difficulty ?: return@GameScreen
                                viewModel.startNewGame(diff)
                            },
                            onRestartDeal = { viewModel.restartCurrentDeal() },
                            onNavigateHome = viewModel::navigateToHome,
                            onNavigateStats = viewModel::navigateToStats,
                            onOpenSettings = viewModel::openSettings,
                        )

                        AppScreen.STATS -> StatsScreen(
                            profile = uiState.profile,
                            levelProgress = uiState.levelProgress,
                            onBack = viewModel::navigateToHome,
                            onResetStats = viewModel::resetStats,
                        )
                    }

                    if (uiState.showNewGameDialog) {
                        NewGameDialog(
                            profile = uiState.profile,
                            hasActiveGame = uiState.gameState != null && uiState.currentScreen == AppScreen.GAME,
                            onSelectDifficulty = { diff -> viewModel.startNewGame(diff) },
                            onRestartCurrentDeal = { viewModel.restartCurrentDeal() },
                            onDismiss = viewModel::closeNewGameDialog,
                        )
                    }

                    if (uiState.pendingStreakResetWarning) {
                        StreakResetConfirmDialog(
                            currentStreak = uiState.profile.globalCurrentStreak,
                            onConfirm = viewModel::confirmStreakResetAction,
                            onDismiss = viewModel::dismissStreakResetWarning,
                        )
                    }

                    if (uiState.showSettingsDialog) {
                        SettingsDialog(
                            settings = uiState.settings,
                            onLanguageSelected = viewModel::updateLanguage,
                            onAutoSafeMoveChanged = viewModel::updateAutoSafeMove,
                            onSingleTapMoveChanged = viewModel::updateSingleTapMove,
                            onShowTimerAndScoreChanged = viewModel::updateShowTimerAndScore,
                            onDismiss = viewModel::closeSettings,
                        )
                    }
                }
            }
        }
    }
}
