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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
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

            val backProgressAnim = remember { Animatable(0f) }
            val commitExitAnim = remember { Animatable(0f) }
            var isZenBackGesture by remember { mutableStateOf(false) }
            var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
            var wasFromPredictiveBack by remember { mutableStateOf(false) }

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

            LaunchedEffect(uiState.currentScreen) {
                if (wasFromPredictiveBack) {
                    withFrameNanos { }
                    wasFromPredictiveBack = false
                }
            }

            PredictiveBackHandler(enabled = uiState.currentScreen != AppScreen.HOME) { progress ->
                val zenActive = uiState.currentScreen == AppScreen.GAME && uiState.settings.zenMode
                isZenBackGesture = zenActive
                try {
                    progress.collect { event ->
                        backSwipeEdge = event.swipeEdge
                        backProgressAnim.snapTo(event.progress)
                    }
                    if (zenActive) {
                        backProgressAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        )
                        viewModel.setZenMode(false)
                        backProgressAnim.snapTo(0f)
                        isZenBackGesture = false
                    } else {
                        commitExitAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        )
                        wasFromPredictiveBack = true
                        viewModel.navigateToHome()
                        backProgressAnim.snapTo(0f)
                        commitExitAnim.snapTo(0f)
                        isZenBackGesture = false
                    }
                } catch (_: CancellationException) {
                    backProgressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    )
                    commitExitAnim.snapTo(0f)
                    isZenBackGesture = false
                }
            }

            ProvideAppLocale(language = uiState.settings.language) {
                FreeCellSolitaireTheme(
                    themeId = uiState.settings.selectedThemeId,
                    themeMode = uiState.settings.themeMode,
                    useDynamicColor = uiState.settings.useDynamicColor,
                ) {
                    val isDarkTheme = LocalIsDarkTheme.current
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
                    }

                    val p = backProgressAnim.value.coerceIn(0f, 1f)
                    val c = commitExitAnim.value.coerceIn(0f, 1f)
                    val isNavigatingBackOverlay =
                        !isZenBackGesture && (p > 0.001f || c > 0.001f) && uiState.currentScreen != AppScreen.HOME
                    val zenRevealProgress = if (isZenBackGesture) p else 0f

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isNavigatingBackOverlay) {
                            // Underlying Home screen settles back gently as active screen exits (Google Settings style)
                            val bgScale = 1.0f + 0.05f * (1f - p) * (1f - c)
                            val scrimAlpha = (1f - p) * 0.28f * (1f - c)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = bgScale
                                        scaleY = bgScale
                                    },
                            ) {
                                HomeScreen(
                                    profile = uiState.profile,
                                    levelProgress = uiState.levelProgress,
                                    savedGame = uiState.savedGamePreview,
                                    isGeneratingDeal = uiState.isGeneratingDeal,
                                    shufflingPreviewCards = uiState.shufflingPreviewCards,
                                    shuffleTick = uiState.shuffleTick,
                                    onContinueGame = viewModel::continueSavedGame,
                                    onStartGame = { diff -> viewModel.startNewGame(diff) },
                                    onOpenStats = viewModel::navigateToStats,
                                    onOpenSettings = viewModel::openSettings,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(ComposeColor.Black.copy(alpha = scrimAlpha)),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (isNavigatingBackOverlay) {
                                        val dir = if (backSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                                        val fgScale = (1f - 0.16f * p) * (1f - 0.10f * c)
                                        val shiftDp = p * 44f + c * 54f
                                        val cornerProgress = (p * 1.35f + c).coerceIn(0f, 1f)
                                        scaleX = fgScale
                                        scaleY = fgScale
                                        translationX = dir * with(density) { shiftDp.dp.toPx() }
                                        alpha = 1f - c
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
                                                animationSpec = tween(290, easing = FastOutSlowInEasing),
                                            ) { (it * 0.14f).roundToInt() } + fadeIn(tween(240))
                                            ) togetherWith (
                                            slideOutHorizontally(
                                                animationSpec = tween(250, easing = FastOutSlowInEasing),
                                            ) { -(it * 0.08f).roundToInt() } + fadeOut(tween(190))
                                            )
                                    } else {
                                        (
                                            slideInHorizontally(
                                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                                            ) { -(it * 0.10f).roundToInt() } + fadeIn(tween(230))
                                            ) togetherWith (
                                            slideOutHorizontally(
                                                animationSpec = tween(250, easing = FastOutSlowInEasing),
                                            ) { (it * 0.14f).roundToInt() } + fadeOut(tween(190))
                                            )
                                    }
                                },
                            ) { screen ->
                                when (screen) {
                                    AppScreen.HOME -> HomeScreen(
                                        profile = uiState.profile,
                                        levelProgress = uiState.levelProgress,
                                        savedGame = uiState.savedGamePreview,
                                        isGeneratingDeal = uiState.isGeneratingDeal,
                                        shufflingPreviewCards = uiState.shufflingPreviewCards,
                                        shuffleTick = uiState.shuffleTick,
                                        onContinueGame = viewModel::continueSavedGame,
                                        onStartGame = { diff -> viewModel.startNewGame(diff) },
                                        onOpenStats = viewModel::navigateToStats,
                                        onOpenSettings = viewModel::openSettings,
                                    )

                                    AppScreen.GAME -> GameScreen(
                                        uiState = uiState,
                                        zenRevealProgress = zenRevealProgress,
                                        onCardTapped = viewModel::onCardTapped,
                                        onEmptySlotTapped = viewModel::onEmptySlotTapped,
                                        onCardDropped = viewModel::onCardDropped,
                                        onClearSelection = viewModel::clearSelection,
                                        onUndo = viewModel::undo,
                                        onHint = viewModel::requestHint,
                                        onAutoComplete = viewModel::triggerAutoComplete,
                                        onToggleZenMode = viewModel::toggleZenMode,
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
                            onThemeSelected = viewModel::updateSelectedTheme,
                            onThemeModeSelected = viewModel::updateThemeMode,
                            onDynamicColorChanged = viewModel::updateUseDynamicColor,
                            onZenModeChanged = viewModel::setZenMode,
                            onAutoSafeMoveChanged = viewModel::updateAutoSafeMove,
                            onDoubleTapSmartMoveChanged = viewModel::updateDoubleTapSmartMove,
                            onShowAutoCompleteButtonChanged = viewModel::updateShowAutoCompleteButton,
                            onShowTimerAndScoreChanged = viewModel::updateShowTimerAndScore,
                            onDismiss = viewModel::closeSettings,
                        )
                    }
                }
            }
        }
    }
}
