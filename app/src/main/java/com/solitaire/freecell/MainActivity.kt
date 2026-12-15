package com.solitaire.freecell

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.RoundedCorner
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solitaire.freecell.data.LocalSolitaireSound
import com.solitaire.freecell.ui.components.ProvideSolitaireHaptics
import com.solitaire.freecell.ui.components.SettingsDialog
import com.solitaire.freecell.ui.components.TutorialDialog
import com.solitaire.freecell.ui.components.rememberIsPowerSaveMode
import com.solitaire.freecell.ui.game.AppScreen
import com.solitaire.freecell.ui.game.GameScreen
import com.solitaire.freecell.ui.game.GameViewModel
import com.solitaire.freecell.ui.game.NewGameDialog
import com.solitaire.freecell.ui.game.StreakResetConfirmDialog
import com.solitaire.freecell.ui.home.HomeScreen
import com.solitaire.freecell.ui.home.rememberHomeOrbitController
import com.solitaire.freecell.ui.i18n.ProvideAppLocale
import com.solitaire.freecell.ui.stats.StatsScreen
import com.solitaire.freecell.ui.theme.FreeCellSolitaireTheme
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private fun screenRank(screen: AppScreen): Int = when (screen) {
    AppScreen.HOME -> 0
    AppScreen.GAME -> 1
    AppScreen.STATS -> 2
}

@Composable
private fun rememberDeviceCornerRadiusDp(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    return remember(view, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val topLeft = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius
            val bottomLeft = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius
            val px = topLeft?.takeIf { it > 0 } ?: bottomLeft?.takeIf { it > 0 }
            if (px != null) {
                with(density) { px.toDp() }
            } else {
                32.dp
            }
        } else {
            28.dp
        }
    }
}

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
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current
            val coroutineScope = rememberCoroutineScope()

            val emphasizedEasing = remember { CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f) }
            val releaseEasing = remember { CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f) }
            val backProgressAnim = remember { Animatable(0f) }
            val commitExitAnim = remember { Animatable(0f) }
            var isZenBackGesture by remember { mutableStateOf(false) }
            var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
            var wasFromPredictiveBack by remember { mutableStateOf(false) }

            val isVictoryActive =
                uiState.currentScreen == AppScreen.GAME &&
                    (uiState.victoryAward != null || uiState.gameState?.isWon == true)
            val isZenActiveOnGame =
                uiState.currentScreen == AppScreen.GAME && uiState.settings.zenMode && !isVictoryActive

            fun applyStatusBarVisibility(hidden: Boolean) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (hidden) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            LaunchedEffect(isZenActiveOnGame) {
                applyStatusBarVisibility(hidden = isZenActiveOnGame)
            }

            DisposableEffect(lifecycleOwner, isZenActiveOnGame) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> viewModel.onForegroundChanged(true)
                        Lifecycle.Event.ON_RESUME -> applyStatusBarVisibility(hidden = isZenActiveOnGame)
                        Lifecycle.Event.ON_STOP -> viewModel.onForegroundChanged(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(uiState.currentScreen) {
                if (uiState.currentScreen == AppScreen.HOME && wasFromPredictiveBack) {
                    withFrameNanos { }
                    backProgressAnim.snapTo(0f)
                    commitExitAnim.snapTo(0f)
                    wasFromPredictiveBack = false
                }
            }

            PredictiveBackHandler(enabled = uiState.currentScreen != AppScreen.HOME) { progress ->
                val isVictory = uiState.currentScreen == AppScreen.GAME &&
                    (uiState.victoryAward != null || uiState.gameState?.isWon == true)
                val zenActive = uiState.currentScreen == AppScreen.GAME && uiState.settings.zenMode && !isVictory
                isZenBackGesture = zenActive
                try {
                    progress.collect { event ->
                        backSwipeEdge = event.swipeEdge
                        backProgressAnim.snapTo(event.progress)
                    }
                    if (zenActive) {
                        applyStatusBarVisibility(hidden = false)
                        backProgressAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 320, easing = emphasizedEasing),
                        )
                        viewModel.setZenMode(false)
                    } else {
                        commitExitAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 250, easing = releaseEasing),
                        )
                        wasFromPredictiveBack = true
                        viewModel.navigateToHome()
                        // Do NOT reset backProgressAnim/commitExitAnim synchronously here;
                        // wait until AnimatedContent actually switches to AppScreen.HOME!
                    }
                } catch (_: CancellationException) {
                    backProgressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180, easing = emphasizedEasing),
                    )
                    commitExitAnim.snapTo(0f)
                    isZenBackGesture = false
                }
            }

            ProvideAppLocale(language = uiState.settings.language) {
                FreeCellSolitaireTheme(
                    themeId = uiState.settings.selectedThemeId,
                    themeMode = uiState.settings.themeMode,
                    cardThemeMode = uiState.settings.cardThemeMode,
                    useDynamicColor = uiState.settings.useDynamicColor,
                ) {
                    val isDarkTheme = LocalIsDarkTheme.current
                    val palette = LocalSolitaireCardPalette.current
                    val density = LocalDensity.current
                    val deviceCornerRadius = rememberDeviceCornerRadiusDp()

                    SideEffect {
                        val barStyle = if (isDarkTheme) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                        enableEdgeToEdge(
                            statusBarStyle = barStyle,
                            navigationBarStyle = barStyle,
                        )
                        window.decorView.setBackgroundColor(palette.tableCenter.toArgb())
                    }

                    // Derived boolean avoids recomposing trees on every drag pixel!
                    val showPredictiveOverlay by remember(uiState.currentScreen, isZenBackGesture) {
                        derivedStateOf {
                            !isZenBackGesture &&
                                uiState.currentScreen != AppScreen.HOME &&
                                (backProgressAnim.value > 0.001f || commitExitAnim.value > 0.001f)
                        }
                    }

                    val isPowerSave = rememberIsPowerSaveMode()
                    val isHomeVisible = uiState.currentScreen == AppScreen.HOME || showPredictiveOverlay
                    val homeOrbitController = rememberHomeOrbitController(
                        isAnimating = isHomeVisible && !isPowerSave && uiState.settings.homeAnimationsEnabled,
                    )

                    ProvideSolitaireHaptics(
                        hapticsEnabled = uiState.settings.hapticsEnabled,
                        isPowerSave = isPowerSave,
                    ) {
                        CompositionLocalProvider(
                            LocalSolitaireSound provides (application as FreeCellApplication).container.soundManager,
                        ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.tableCenter),
                        ) {
                        if (showPredictiveOverlay) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val p = backProgressAnim.value.coerceIn(0f, 1f)
                                        val c = commitExitAnim.value.coerceIn(0f, 1f)
                                        val bgScale = 1.0f + 0.05f * (1f - p) * (1f - c)
                                        scaleX = bgScale
                                        scaleY = bgScale
                                    },
                            ) {
                                HomeScreen(
                                    profile = uiState.profile,
                                    levelProgress = uiState.levelProgress,
                                    savedGame = uiState.savedGamePreview,
                                    orbitController = homeOrbitController,
                                    isGeneratingDeal = uiState.isGeneratingDeal,
                                    onContinueGame = viewModel::continueSavedGame,
                                    onStartGame = { diff -> viewModel.startNewGame(diff) },
                                    onOpenStats = viewModel::navigateToStats,
                                    onOpenSettings = viewModel::openSettings,
                                )
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawBehind {
                                            val p = backProgressAnim.value.coerceIn(0f, 1f)
                                            val c = commitExitAnim.value.coerceIn(0f, 1f)
                                            val scrimAlpha = (1f - p) * 0.24f * (1f - c)
                                            if (scrimAlpha > 0.001f) {
                                                drawRect(ComposeColor.Black.copy(alpha = scrimAlpha))
                                            }
                                        },
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (showPredictiveOverlay) {
                                        val p = backProgressAnim.value.coerceIn(0f, 1f)
                                        val c = commitExitAnim.value.coerceIn(0f, 1f)
                                        val dir = if (backSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                                        val fgScale = (1f - 0.16f * p) - 0.08f * c
                                        val shiftDp = p * 44f + c * 96f
                                        val cornerProgress = (p * 1.35f + c).coerceIn(0f, 1f)
                                        val exitAlpha = 1f - ((c - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                        scaleX = fgScale
                                        scaleY = fgScale
                                        translationX = dir * with(density) { shiftDp.dp.toPx() }
                                        alpha = exitAlpha
                                        shape = RoundedCornerShape(deviceCornerRadius * cornerProgress)
                                        clip = true
                                        shadowElevation = with(density) { (16f * (1f - c)).dp.toPx() }
                                    }
                                },
                        ) {
                            AnimatedContent(
                                targetState = uiState.currentScreen,
                                label = "screenTransition",
                                transitionSpec = {
                                    if (wasFromPredictiveBack) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else if (screenRank(targetState) >= screenRank(initialState)) {
                                        (
                                            slideInHorizontally(
                                                animationSpec = tween(280, easing = emphasizedEasing),
                                            ) { (it * 0.12f).roundToInt() } + fadeIn(tween(220))
                                            ) togetherWith (
                                            slideOutHorizontally(
                                                animationSpec = tween(240, easing = emphasizedEasing),
                                            ) { -(it * 0.06f).roundToInt() } + fadeOut(tween(170))
                                            )
                                    } else {
                                        (
                                            slideInHorizontally(
                                                animationSpec = tween(260, easing = emphasizedEasing),
                                            ) { -(it * 0.08f).roundToInt() } + fadeIn(tween(220))
                                            ) togetherWith (
                                            slideOutHorizontally(
                                                animationSpec = tween(240, easing = emphasizedEasing),
                                            ) { (it * 0.12f).roundToInt() } + fadeOut(tween(170))
                                            )
                                    }
                                },
                            ) { screen ->
                                when (screen) {
                                    AppScreen.HOME -> HomeScreen(
                                        profile = uiState.profile,
                                        levelProgress = uiState.levelProgress,
                                        savedGame = uiState.savedGamePreview,
                                        orbitController = homeOrbitController,
                                        isGeneratingDeal = uiState.isGeneratingDeal,
                                        onContinueGame = viewModel::continueSavedGame,
                                        onStartGame = { diff -> viewModel.startNewGame(diff) },
                                        onOpenStats = viewModel::navigateToStats,
                                        onOpenSettings = viewModel::openSettings,
                                    )

                                    AppScreen.GAME -> GameScreen(
                                        uiState = uiState,
                                        isZenBackActive = isZenBackGesture,
                                        zenRevealProgressProvider = {
                                            if (isZenBackGesture) backProgressAnim.value.coerceIn(0f, 1f) else 0f
                                        },
                                        onZenBackRevealConsumed = {
                                            coroutineScope.launch {
                                                backProgressAnim.snapTo(0f)
                                                isZenBackGesture = false
                                            }
                                        },
                                        onCardTapped = viewModel::onCardTapped,
                                        onEmptySlotTapped = viewModel::onEmptySlotTapped,
                                        onCardDropped = viewModel::onCardDropped,
                                        onClearSelection = viewModel::clearSelection,
                                        onUndo = viewModel::undo,
                                        onHint = viewModel::requestHint,
                                        onToggleZenMode = viewModel::toggleZenMode,
                                        onDealShuffleFinished = viewModel::onDealShuffleFinished,
                                        onOpenNewGameDialog = viewModel::openNewGameDialog,
                                        onStartNextDeal = {
                                            val diff = uiState.gameState?.difficulty ?: return@GameScreen
                                            viewModel.startNewGame(diff)
                                        },
                                        onRestartDeal = { viewModel.restartCurrentDeal() },
                                        onNavigateHome = viewModel::navigateToHome,
                                        onNavigateStats = viewModel::navigateToStats,
                                        onOpenSettings = viewModel::openSettings,
                                        onOpenTutorial = viewModel::openTutorial,
                                        onRunDebugSolver = viewModel::solveCurrentGameWithDebugSolver,
                                    )

                                    AppScreen.STATS -> StatsScreen(
                                        profile = uiState.profile,
                                        levelProgress = uiState.levelProgress,
                                        onBack = viewModel::navigateToHome,
                                        onResetStats = viewModel::resetStats,
                                    )
                                }
                            }
                        }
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
                        val abandoningDifficulty = uiState.gameState?.difficulty ?: uiState.savedGamePreview?.state?.difficulty
                        StreakResetConfirmDialog(
                            currentStreak = abandoningDifficulty?.let { uiState.profile.statsFor(it).currentStreak } ?: 0,
                            onConfirm = viewModel::confirmStreakResetAction,
                            onDismiss = viewModel::dismissStreakResetWarning,
                        )
                    }

                    if (uiState.showSettingsDialog) {
                        SettingsDialog(
                            settings = uiState.settings,
                            debugXpDelta = uiState.debugXpDelta,
                            onLanguageSelected = viewModel::updateLanguage,
                            onThemeSelected = viewModel::updateSelectedTheme,
                            onThemeModeSelected = viewModel::updateThemeMode,
                            onCardThemeModeSelected = viewModel::updateCardThemeMode,
                            onDynamicColorChanged = viewModel::updateUseDynamicColor,
                            onHomeAnimationsChanged = viewModel::updateHomeAnimationsEnabled,
                            onShuffleAnimationsChanged = viewModel::updateShuffleAnimationsEnabled,
                            onAccessibleCardsChanged = viewModel::updateAccessibleCards,
                            onZenModeChanged = viewModel::setZenMode,
                            onAutoSafeMoveChanged = viewModel::updateAutoSafeMove,
                            onDoubleTapSmartMoveChanged = viewModel::updateDoubleTapSmartMove,
                            onShowTimerAndScoreChanged = viewModel::updateShowTimerAndScore,
                            onHapticsChanged = viewModel::updateHapticsEnabled,
                            onSoundEnabledChanged = viewModel::updateSoundEnabled,
                            onDebugOptionsChanged = viewModel::updateDebugOptionsEnabled,
                            onAdjustDebugXp = viewModel::adjustDebugXp,
                            onResetDebugXp = viewModel::resetDebugXp,
                            onOpenTutorial = viewModel::openTutorial,
                            onDismiss = viewModel::closeSettings,
                        )
                    }

                    if (uiState.showTutorialDialog) {
                        TutorialDialog(onDismiss = viewModel::closeTutorial)
                    }
                        }
                    }
                }
            }
        }
    }
}
