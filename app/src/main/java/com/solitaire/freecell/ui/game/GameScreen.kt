package com.solitaire.freecell.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.ui.components.LocalSolitaireHaptics
import com.solitaire.freecell.ui.components.expressivePress
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.ui.components.CARD_ACCESSIBLE_ASPECT_RATIO
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.EmptySlotView
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.LocalAccessibleCards
import com.solitaire.freecell.ui.components.PlayingCardView
import com.solitaire.freecell.ui.components.StreakPill
import com.solitaire.freecell.ui.home.difficultyName
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.stats.formatElapsedTime
import com.solitaire.freecell.ui.theme.TablePatternBackground
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class ActiveDragState(
    val dragId: Long,
    val from: CardLocation,
    val cardIndex: Int?,
    val cards: List<Card>,
    val sourceTopLeftInRoot: Offset,
    val grabOffset: Offset,
    val pointerInRoot: Offset,
    val cardWidthPx: Float,
    val cardHeightPx: Float,
    val overlapStepPx: Float,
    val hoveredTarget: CardLocation?,
)

private data class CardFlightAnimation(
    val id: Long,
    val cards: List<Card>,
    val startTopLeftInRoot: Offset,
    val targetTopLeftInRoot: Offset,
    val cardWidthPx: Float,
    val cardHeightPx: Float,
    val overlapStepPx: Float,
    val durationMs: Int,
    val isFoundationTarget: Boolean,
)

private fun Modifier.animatedHudCollapse(
    fractionProvider: () -> Float,
    slideFromTop: Boolean,
): Modifier = this.layout { measurable, constraints ->
    val f = fractionProvider().coerceIn(0f, 1f)
    if (f <= 0.001f) {
        layout(0, 0) {}
    } else {
        val placeable = measurable.measure(constraints)
        val visibleHeight = (placeable.height * f).roundToInt()
        val yOffset = if (slideFromTop) visibleHeight - placeable.height else 0
        layout(placeable.width, visibleHeight) {
            placeable.placeRelativeWithLayer(0, yOffset) {
                alpha = f
            }
        }
    }
}

@Composable
fun GameScreen(
    uiState: MainUiState,
    isZenBackActive: Boolean = false,
    zenRevealProgressProvider: () -> Float = { 0f },
    onZenBackRevealConsumed: () -> Unit = {},
    onCardTapped: (CardLocation, Int?) -> Unit,
    onEmptySlotTapped: (CardLocation) -> Unit,
    onCardDropped: (CardLocation, Int?, CardLocation) -> Boolean,
    onClearSelection: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onToggleZenMode: () -> Unit,
    onDealShuffleFinished: (Long) -> Unit,
    onOpenNewGameDialog: () -> Unit,
    onStartNextDeal: () -> Unit,
    onRestartDeal: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRunDebugSolver: () -> Unit = {},
) {
    val game = uiState.gameState ?: return
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isZenMode = uiState.settings.zenMode

    val slotBounds = remember { mutableStateMapOf<CardLocation, Rect>() }
    val cardPositionsInRoot = remember { mutableStateMapOf<Int, Offset>() }
    val tableauColumnStepsPx = remember { mutableStateMapOf<Int, Float>() }
    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    val activeFlights = remember { mutableStateListOf<CardFlightAnimation>() }
    var nextFlightId by remember { mutableLongStateOf(1L) }
    var nextDragId by remember { mutableLongStateOf(1L) }
    var processedBatchId by remember { mutableLongStateOf(0L) }
    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var lastCardWidthPx by remember { mutableStateOf(120f) }
    var lastCardHeightPx by remember { mutableStateOf(168f) }
    var lastOverlapStepPx by remember { mutableStateOf(36f) }
    var useAccessibleCards by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    var showHintPenaltyBadge by remember { mutableStateOf(false) }
    val victoryLaunchedCounts = remember(uiState.victoryAward) { mutableStateListOf(0, 0, 0, 0) }
    var showVictoryDialog by remember(uiState.victoryAward) { mutableStateOf(false) }
    var victoryCascadeSkipped by remember(uiState.victoryAward) { mutableStateOf(false) }

    val isShuffleActive = uiState.isGeneratingDeal || uiState.shuffleGenerationId > 0L

    val currentGameState by rememberUpdatedState(game)
    val currentOnCardTapped by rememberUpdatedState(onCardTapped)
    val currentOnCardDropped by rememberUpdatedState(onCardDropped)
    val currentIsBusy by rememberUpdatedState(uiState.isAutoCompleting || isShuffleActive)
    val currentHaptics by rememberUpdatedState(LocalSolitaireHaptics.current)

    LaunchedEffect(uiState.shuffleGenerationId) {
        if (uiState.shuffleGenerationId > 0L) {
            activeFlights.clear()
            activeDrag = null
        }
    }

    // Unified HUD reveal fraction [0f = Zen, 1f = Full HUD] shared between toggle and predictive back
    val hudAnim = remember { Animatable(if (isZenMode) 0f else 1f) }
    LaunchedEffect(isZenMode, isZenBackActive) {
        if (!isZenMode && isZenBackActive) {
            hudAnim.snapTo(1f)
            onZenBackRevealConsumed()
        } else if (!isZenBackActive) {
            hudAnim.animateTo(
                targetValue = if (isZenMode) 0f else 1f,
                animationSpec = tween(
                    durationMillis = if (isZenMode) 400 else 280,
                    easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f),
                ),
            )
        }
    }
    val hudFractionProvider: () -> Float = {
        if (isZenBackActive) {
            maxOf(hudAnim.value, zenRevealProgressProvider())
        } else {
            hudAnim.value
        }
    }

    val pendingAnimationCards = uiState.lastMoveBatch
        ?.takeIf { it.id != processedBatchId }
        ?.events
        ?.flatMap { event -> event.cards.map { it.id } }
        ?.toSet()
        ?: emptySet()

    val hiddenFlightCardIds = remember(activeFlights.size, activeFlights.toList(), pendingAnimationCards) {
        activeFlights.flatMap { flight -> flight.cards.map { it.id } }.toSet() + pendingAnimationCards
    }

    // Hint +2:00 indicator pulse
    LaunchedEffect(uiState.hintPenaltyPulseId) {
        if (uiState.hintPenaltyPulseId > 0L) {
            showHintPenaltyBadge = true
            delay(2200L)
            showHintPenaltyBadge = false
        }
    }

    fun sourceTopLeftInRoot(from: CardLocation, fromCardIndex: Int?): Offset? {
        val base = slotBounds[from]?.topLeft ?: return null
        return when (from) {
            is CardLocation.FreeCell, is CardLocation.Foundation -> base
            is CardLocation.Tableau -> {
                val idx = fromCardIndex ?: 0
                val stepPx = tableauColumnStepsPx[from.column] ?: lastOverlapStepPx
                base + Offset(0f, stepPx * idx)
            }
        }
    }

    fun destinationTopLeftInRoot(state: GameState, to: CardLocation, customIndex: Int? = null): Offset? {
        val base = slotBounds[to]?.topLeft ?: return null
        return when (to) {
            is CardLocation.FreeCell, is CardLocation.Foundation -> base
            is CardLocation.Tableau -> {
                val idx = customIndex ?: state.tableau[to.column].size
                val stepPx = tableauColumnStepsPx[to.column] ?: lastOverlapStepPx
                base + Offset(0f, stepPx * idx)
            }
        }
    }

    // Trigger smooth flight animations for Undo, smart-moves, tap-to-place, safe-moves, auto-complete
    LaunchedEffect(uiState.lastMoveBatch?.id) {
        val batch = uiState.lastMoveBatch ?: return@LaunchedEffect
        if (batch.id == processedBatchId) return@LaunchedEffect
        processedBatchId = batch.id

        when (batch.hapticEffect) {
            MoveHapticEffect.DOUBLE_TAP_MOVE -> currentHaptics?.doubleTapMove()
            MoveHapticEffect.AUTO_MOVE -> currentHaptics?.autoMoveTick()
            MoveHapticEffect.NONE -> Unit
        }

        batch.events.forEach { event ->
            val startTopLeft = sourceTopLeftInRoot(event.from, event.fromCardIndex)
                ?: event.cards.firstOrNull()?.let { cardPositionsInRoot[it.id] }
                ?: return@forEach
            val destTopLeft = destinationTopLeftInRoot(game, event.to, event.destStartIndex)
                ?: return@forEach
            val stepPx = if (event.from is CardLocation.Tableau) {
                tableauColumnStepsPx[event.from.column] ?: lastOverlapStepPx
            } else if (event.to is CardLocation.Tableau) {
                tableauColumnStepsPx[event.to.column] ?: lastOverlapStepPx
            } else {
                lastOverlapStepPx
            }

            activeFlights += CardFlightAnimation(
                id = nextFlightId++,
                cards = event.cards,
                startTopLeftInRoot = startTopLeft,
                targetTopLeftInRoot = destTopLeft,
                cardWidthPx = lastCardWidthPx,
                cardHeightPx = lastCardHeightPx,
                overlapStepPx = stepPx,
                durationMs = if (event.isFastCascade) 130 else 210,
                isFoundationTarget = event.to is CardLocation.Foundation,
            )
        }
    }

    fun findBestDropTarget(
        dragRect: Rect,
        from: CardLocation,
        cardIndex: Int?,
    ): CardLocation? {
        var bestTarget: CardLocation? = null
        var bestArea = 0f

        for ((loc, rect) in slotBounds) {
            if (loc == from) continue
            if (!FreeCellRules.canMove(currentGameState, from, cardIndex, loc)) continue
            val intersection = dragRect.intersect(rect)
            if (intersection.width > 0f && intersection.height > 0f) {
                val area = intersection.width * intersection.height
                if (area > bestArea) {
                    bestArea = area
                    bestTarget = loc
                }
            }
        }
        return bestTarget
    }

    fun startActiveDrag(start: ActiveDragState) {
        onClearSelection()
        activeDrag = start.copy(dragId = nextDragId++)
    }

    fun updateActiveDrag(pointer: Offset) {
        activeDrag?.let { current ->
            val topLeft = pointer - current.grabOffset
            val dragRect = Rect(
                left = topLeft.x,
                top = topLeft.y,
                right = topLeft.x + current.cardWidthPx,
                bottom = topLeft.y + current.cardHeightPx,
            )
            val target = findBestDropTarget(dragRect, current.from, current.cardIndex)
            if (target != null && target != current.hoveredTarget) {
                currentHaptics?.dropTargetTick()
            }
            activeDrag = current.copy(
                pointerInRoot = pointer,
                hoveredTarget = target,
            )
        }
    }

    fun handleDragFinished(finished: ActiveDragState) {
        val releaseTopLeft = finished.pointerInRoot - finished.grabOffset
        val target = finished.hoveredTarget
        if (target != null && FreeCellRules.canMove(currentGameState, finished.from, finished.cardIndex, target)) {
            val destTopLeft = destinationTopLeftInRoot(currentGameState, target)
            if (destTopLeft != null) {
                activeFlights += CardFlightAnimation(
                    id = nextFlightId++,
                    cards = finished.cards,
                    startTopLeftInRoot = releaseTopLeft,
                    targetTopLeftInRoot = destTopLeft,
                    cardWidthPx = finished.cardWidthPx,
                    cardHeightPx = finished.cardHeightPx,
                    overlapStepPx = finished.overlapStepPx,
                    durationMs = 165,
                    isFoundationTarget = target is CardLocation.Foundation,
                )
            }
            currentOnCardDropped(finished.from, finished.cardIndex, target)
        } else {
            // Invalid drop: smoothly fly back to original position
            activeFlights += CardFlightAnimation(
                id = nextFlightId++,
                cards = finished.cards,
                startTopLeftInRoot = releaseTopLeft,
                targetTopLeftInRoot = finished.sourceTopLeftInRoot,
                cardWidthPx = finished.cardWidthPx,
                cardHeightPx = finished.cardHeightPx,
                overlapStepPx = finished.overlapStepPx,
                durationMs = 195,
                isFoundationTarget = finished.from is CardLocation.Foundation,
            )
        }
    }

    CompositionLocalProvider(LocalAccessibleCards provides useAccessibleCards) {
    TablePatternBackground(
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    overlayOriginInRoot = coords.boundsInRoot().topLeft
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClearSelection,
                ),
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
                val isCompactHeight = !isLandscape && maxHeight < 520.dp
                val tableMaxWidth = if (isLandscape) (maxHeight * 1.95f).coerceAtMost(980.dp) else 680.dp
                val horizontalPad = if (isLandscape) 10.dp else 6.dp
                val hudWrapperModifier = if (isLandscape) {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                } else {
                    Modifier
                        .widthIn(max = tableMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Unified Top HUD (single smooth motion for both Zen button & Predictive Back)
                    Box(
                        modifier = hudWrapperModifier.animatedHudCollapse(
                            fractionProvider = hudFractionProvider,
                            slideFromTop = true,
                        ),
                    ) {
                        if (isLandscape) {
                            LandscapeTopHud(
                                uiState = uiState,
                                game = game,
                                isPreparingBoard = isShuffleActive,
                                showHintPenalty = showHintPenaltyBadge,
                                menuExpanded = menuExpanded,
                                onMenuToggle = { menuExpanded = it },
                                onNavigateHome = onNavigateHome,
                                onNavigateStats = onNavigateStats,
                                onOpenSettings = onOpenSettings,
                                onOpenTutorial = onOpenTutorial,
                                onRunDebugSolver = onRunDebugSolver,
                                onUndo = onUndo,
                                onHint = onHint,
                                onOpenNewGameDialog = onOpenNewGameDialog,
                            )
                        } else {
                            PortraitTopHud(
                                uiState = uiState,
                                game = game,
                                isPreparingBoard = isShuffleActive,
                                compact = isCompactHeight,
                                showHintPenalty = showHintPenaltyBadge,
                                onNavigateHome = onNavigateHome,
                                onToggleZenMode = onToggleZenMode,
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(
                            when {
                                isZenMode -> 8.dp
                                isLandscape -> 4.dp
                                isCompactHeight -> 4.dp
                                else -> 8.dp
                            },
                        ),
                    )

                    // Playfield (Top cells + Tableau)
                    BoxWithConstraints(
                        modifier = Modifier
                            .widthIn(max = tableMaxWidth)
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val accessibleActive = uiState.settings.accessibleCards && !isLandscape
                        useAccessibleCards = accessibleActive
                        val cardAspectRatio = if (accessibleActive) {
                            CARD_ACCESSIBLE_ASPECT_RATIO
                        } else {
                            CARD_ASPECT_RATIO
                        }
                        val maxLandscapeColumnCards = if (isShuffleActive) {
                            7
                        } else {
                            (game.tableau.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                        }
                        val targetLandscapeCardWidth = TableauLayoutCalculator.computeLandscapeCardWidthDp(
                            maxWidthDp = maxWidth.value,
                            maxHeightDp = maxHeight.value,
                            maxColumnCards = maxLandscapeColumnCards,
                            aspectRatio = CARD_ASPECT_RATIO,
                            topDividerSpaceDp = 9f,
                        ).dp
                        val animatedLandscapeCardWidth by animateDpAsState(
                            targetValue = targetLandscapeCardWidth,
                            animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                            label = "landscapeBoardScale",
                        )
                        val cardWidth = when {
                            isLandscape -> animatedLandscapeCardWidth
                            isCompactHeight -> {
                                val widthBased = ((maxWidth - 4.dp * 6 - 10.dp) / 8f).coerceAtLeast(24.dp)
                                val maxSplitCardH = (maxHeight * 0.28f).coerceIn(50.dp, 120.dp)
                                minOf(widthBased, maxSplitCardH * cardAspectRatio)
                            }
                            else -> ((maxWidth - 4.dp * 6 - 10.dp) / 8f).coerceAtLeast(24.dp)
                        }
                        val colGap = if (isLandscape) (cardWidth * 0.10f).coerceIn(3.dp, 6.dp) else 4.dp
                        val centerDividerGap = if (isLandscape) (cardWidth * 0.20f).coerceIn(6.dp, 12.dp) else 10.dp
                        val cardHeight = cardWidth / cardAspectRatio
                        val boardWidth = cardWidth * 8 + colGap * 6 + centerDividerGap
                        val topDividerSpace = if (isLandscape || isCompactHeight) 8.dp else 14.dp
                        val availableTableauHeight = (maxHeight - cardHeight - topDividerSpace)
                            .coerceAtLeast(cardHeight * 1.5f)
                        val cardWidthPx = with(density) { cardWidth.toPx() }
                        val cardHeightPx = with(density) { cardHeight.toPx() }
                        lastCardWidthPx = cardWidthPx
                        lastCardHeightPx = cardHeightPx

                        Column(
                            modifier = Modifier
                                .width(boardWidth)
                                .fillMaxHeight(),
                        ) {
                            // Top Row: 4 FreeCells | divider | 4 Foundations
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Left Group: 4 FreeCells
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(colGap),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    for (fcIdx in 0 until GameState.FREE_CELL_COUNT) {
                                        val loc = CardLocation.FreeCell(fcIdx)
                                        val card = game.freeCells[fcIdx]
                                        val isHiddenByDrag = activeDrag?.from == loc
                                        val isHiddenByFlight = card != null && card.id in hiddenFlightCardIds
                                        val isHidden = isHiddenByDrag || isHiddenByFlight
                                        val isSelected = uiState.selected?.from == loc
                                        val isHintSource = uiState.activeHint?.from == loc
                                        val isHintTarget = uiState.activeHint?.to == loc
                                        val isDropTarget = activeDrag?.hoveredTarget == loc

                                        Box(
                                            modifier = Modifier
                                                .width(cardWidth)
                                                .height(cardHeight)
                                                .onGloballyPositioned { coords ->
                                                    slotBounds[loc] = coords.boundsInRoot()
                                                },
                                        ) {
                                            EmptySlotView(
                                                isFoundation = false,
                                                isDropTarget = isDropTarget,
                                                isHinted = isHintTarget,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable(
                                                        enabled = !isShuffleActive,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = { onEmptySlotTapped(loc) },
                                                    ),
                                            )
                                            if (card != null) {
                                                DraggableCardContainer(
                                                    location = loc,
                                                    cardIndex = null,
                                                    card = card,
                                                    cardsProvider = { listOf(card) },
                                                    canDragProvider = { !currentIsBusy && !currentGameState.isWon },
                                                    overlapStepPx = 0f,
                                                    onPositioned = { topLeft ->
                                                        cardPositionsInRoot[card.id] = topLeft
                                                    },
                                                    onTap = { currentOnCardTapped(loc, null) },
                                                    onDragStart = ::startActiveDrag,
                                                    onDragUpdate = ::updateActiveDrag,
                                                    onDragEnd = {
                                                        activeDrag?.let(::handleDragFinished)
                                                        activeDrag = null
                                                    },
                                                    onDragCancel = {
                                                        activeDrag?.let { cancelled ->
                                                            handleDragFinished(cancelled.copy(hoveredTarget = null))
                                                        }
                                                        activeDrag = null
                                                    },
                                                ) {
                                                    PlayingCardView(
                                                        card = card,
                                                        isSelected = isSelected && !isHidden,
                                                        isHinted = isHintSource && !isHidden,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer {
                                                                alpha = if (isHidden) 0f else 1f
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Vertical Hairline Divider between FreeCells & Foundations
                                Box(
                                    modifier = Modifier
                                        .width(centerDividerGap)
                                        .height(cardHeight),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(cardHeight * 0.68f)
                                            .background(colors.outlineVariant.copy(alpha = 0.65f)),
                                    )
                                }

                                // Right Group: 4 Foundations
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(colGap),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    for (fIdx in 0 until GameState.FOUNDATION_COUNT) {
                                        val loc = CardLocation.Foundation(fIdx)
                                        val fullPile = game.foundations[fIdx]
                                        val launchedCount = if (uiState.victoryAward != null) {
                                            victoryLaunchedCounts[fIdx].coerceAtMost(fullPile.size)
                                        } else {
                                            0
                                        }
                                        val pile = if (launchedCount > 0) fullPile.dropLast(launchedCount) else fullPile
                                        val topCard = pile.lastOrNull()
                                        val secondCard = if (pile.size >= 2) pile[pile.lastIndex - 1] else null
                                        val isHiddenByDrag = activeDrag?.from == loc
                                        val isHiddenByFlight = topCard != null && topCard.id in hiddenFlightCardIds
                                        val isHidden = isHiddenByDrag || isHiddenByFlight
                                        val isSelected = uiState.selected?.from == loc
                                        val isHintSource = uiState.activeHint?.from == loc
                                        val isHintTarget = uiState.activeHint?.to == loc
                                        val isDropTarget = activeDrag?.hoveredTarget == loc

                                        Box(
                                            modifier = Modifier
                                                .width(cardWidth)
                                                .height(cardHeight)
                                                .onGloballyPositioned { coords ->
                                                    slotBounds[loc] = coords.boundsInRoot()
                                                },
                                        ) {
                                            EmptySlotView(
                                                isFoundation = true,
                                                isDropTarget = isDropTarget,
                                                isHinted = isHintTarget,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable(
                                                        enabled = !isShuffleActive,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = { onEmptySlotTapped(loc) },
                                                    ),
                                            )
                                            if (isHidden && secondCard != null) {
                                                PlayingCardView(
                                                    card = secondCard,
                                                    isOnFoundation = true,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            if (topCard != null) {
                                                DraggableCardContainer(
                                                    location = loc,
                                                    cardIndex = null,
                                                    card = topCard,
                                                    cardsProvider = { listOf(topCard) },
                                                    canDragProvider = { false },
                                                    overlapStepPx = 0f,
                                                    onPositioned = { topLeft ->
                                                        cardPositionsInRoot[topCard.id] = topLeft
                                                    },
                                                    onTap = { currentOnCardTapped(loc, null) },
                                                    onDragStart = ::startActiveDrag,
                                                    onDragUpdate = ::updateActiveDrag,
                                                    onDragEnd = {
                                                        activeDrag?.let(::handleDragFinished)
                                                        activeDrag = null
                                                    },
                                                    onDragCancel = {
                                                        activeDrag?.let { cancelled ->
                                                            handleDragFinished(cancelled.copy(hoveredTarget = null))
                                                        }
                                                        activeDrag = null
                                                    },
                                                ) {
                                                    PlayingCardView(
                                                        card = topCard,
                                                        isSelected = isSelected && !isHidden,
                                                        isHinted = (isHintSource || isHintTarget) && !isHidden,
                                                        isDropTarget = isDropTarget && !isHidden,
                                                        isOnFoundation = true,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer {
                                                                alpha = if (isHidden) 0f else 1f
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Crisp Horizontal Separator between Top Row and Tableau
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = if (isLandscape) 4.dp else 6.dp),
                                thickness = 1.dp,
                                color = colors.outlineVariant.copy(alpha = 0.55f),
                            )

                            // Tableau: 8 Columns (+ live on-board shuffle layer during deal prep)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    for (colIdx in 0 until GameState.TABLEAU_COLUMN_COUNT) {
                                        val loc = CardLocation.Tableau(colIdx)
                                        val columnCards = game.tableau[colIdx]
                                        val dragForThisColumn = activeDrag?.takeIf { it.from == loc }
                                        val dragStartIndex = dragForThisColumn?.cardIndex ?: Int.MAX_VALUE

                                        val step = TableauLayoutCalculator.computeTableauStepDp(
                                            columnSize = columnCards.size,
                                            cardHeightDp = cardHeight.value,
                                            availableHeightDp = availableTableauHeight.value,
                                            isLandscape = isLandscape,
                                        ).dp
                                        val stepPx = with(density) { step.toPx() }
                                        tableauColumnStepsPx[colIdx] = stepPx
                                        if (colIdx == 0) lastOverlapStepPx = stepPx

                                        val isColumnDropTarget = activeDrag?.hoveredTarget == loc
                                        val isColumnHintTarget = uiState.activeHint?.to == loc

                                        Box(
                                            modifier = Modifier
                                                .width(cardWidth)
                                                .fillMaxHeight()
                                                .onGloballyPositioned { coords ->
                                                    slotBounds[loc] = coords.boundsInRoot()
                                                }
                                                .clickable(
                                                    enabled = !isShuffleActive,
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { onEmptySlotTapped(loc) },
                                                ),
                                        ) {
                                            EmptySlotView(
                                                isFoundation = false,
                                                isDropTarget = isColumnDropTarget && columnCards.isEmpty(),
                                                isHinted = isColumnHintTarget && columnCards.isEmpty(),
                                                modifier = Modifier
                                                    .width(cardWidth)
                                                    .height(cardHeight),
                                            )

                                            columnCards.forEachIndexed { idx, card ->
                                                val isCardHiddenByDrag = idx >= dragStartIndex
                                                val isCardHiddenByFlight = card.id in hiddenFlightCardIds
                                                val isHidden = isCardHiddenByDrag || isCardHiddenByFlight || isShuffleActive

                                            val isSelected = uiState.selected?.let { sel ->
                                                sel.from == loc && (sel.cardIndex ?: columnCards.lastIndex) <= idx
                                            } == true

                                            val isHintedCard = uiState.activeHint?.let { hint ->
                                                val sourceMatch = hint.from == loc &&
                                                    idx >= (columnCards.size - hint.cards.size)
                                                val targetMatch = hint.to == loc && idx == columnCards.lastIndex
                                                sourceMatch || targetMatch
                                            } == true

                                            val isDropGlowOnBottom = isColumnDropTarget && idx == columnCards.lastIndex

                                            Box(
                                                modifier = Modifier
                                                    .offset(y = step * idx)
                                                    .width(cardWidth)
                                                    .height(cardHeight)
                                                    .zIndex(idx.toFloat()),
                                            ) {
                                                DraggableCardContainer(
                                                    location = loc,
                                                    cardIndex = idx,
                                                    card = card,
                                                    cardsProvider = {
                                                        val latestCol = currentGameState.tableau.getOrNull(colIdx)
                                                            ?: return@DraggableCardContainer null
                                                        if (idx !in latestCol.indices) return@DraggableCardContainer null
                                                        FreeCellRules.getMovableTailFromTableau(currentGameState, colIdx, idx)
                                                    },
                                                    canDragProvider = {
                                                        if (currentIsBusy || currentGameState.isWon) {
                                                            false
                                                        } else {
                                                            FreeCellRules.getMovableTailFromTableau(currentGameState, colIdx, idx) != null
                                                        }
                                                    },
                                                    overlapStepPx = stepPx,
                                                    onPositioned = { topLeft ->
                                                        cardPositionsInRoot[card.id] = topLeft
                                                    },
                                                    onTap = { currentOnCardTapped(loc, idx) },
                                                    onDragStart = ::startActiveDrag,
                                                    onDragUpdate = ::updateActiveDrag,
                                                    onDragEnd = {
                                                        activeDrag?.let(::handleDragFinished)
                                                        activeDrag = null
                                                    },
                                                    onDragCancel = {
                                                        activeDrag?.let { cancelled ->
                                                            handleDragFinished(cancelled.copy(hoveredTarget = null))
                                                        }
                                                        activeDrag = null
                                                    },
                                                ) {
                                                    PlayingCardView(
                                                        card = card,
                                                        isSelected = isSelected && !isHidden,
                                                        isHinted = isHintedCard && !isHidden,
                                                        isDropTarget = isDropGlowOnBottom && !isHidden,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .graphicsLayer {
                                                                alpha = if (isHidden) 0f else 1f
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                }

                                if (isShuffleActive) {
                                    BoardShuffleLayer(
                                        shuffleGenerationId = uiState.shuffleGenerationId,
                                        isGeneratingDeal = uiState.isGeneratingDeal,
                                        shuffleAnimationsEnabled = uiState.settings.shuffleAnimationsEnabled,
                                        finalTableau = game.tableau,
                                        boardWidthPx = with(density) { boardWidth.toPx() },
                                        cardWidth = cardWidth,
                                        cardHeight = cardHeight,
                                        cardWidthPx = cardWidthPx,
                                        availableTableauHeight = availableTableauHeight,
                                        isLandscape = isLandscape,
                                        onSettleFinished = onDealShuffleFinished,
                                    )
                                }
                            }
                        }

                        // Non-modal Preparing Board status pill centered over the board while deal solver searches
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isGeneratingDeal,
                            enter = scaleIn(
                                initialScale = 0.86f,
                                animationSpec = spring(dampingRatio = 0.60f, stiffness = 450f),
                            ) + fadeIn(tween(durationMillis = 150)),
                            exit = scaleOut(
                                targetScale = 0.90f,
                                animationSpec = tween(durationMillis = 150),
                            ) + fadeOut(tween(durationMillis = 160)),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .zIndex(90f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceContainerHigh.copy(alpha = 0.96f),
                                tonalElevation = 6.dp,
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colors.primary,
                                    )
                                    Text(
                                        text = appString(R.string.preparing_board),
                                        color = colors.onSurface,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action Bar in Portrait (single unified motion for Zen & Predictive Back)
                    if (!isLandscape) {
                        Box(
                            modifier = hudWrapperModifier.animatedHudCollapse(
                                fractionProvider = hudFractionProvider,
                                slideFromTop = false,
                            ),
                        ) {
                            PortraitBottomBar(
                                isPreparingBoard = isShuffleActive,
                                canHint = !isShuffleActive && !uiState.isAutoCompleting && !game.isWon,
                                canUndo = uiState.undoStack.isNotEmpty() && !uiState.isAutoCompleting && !isShuffleActive,
                                showLabels = !isCompactHeight,
                                showDebugSolver = uiState.settings.debugOptionsEnabled &&
                                    !isShuffleActive &&
                                    !uiState.isAutoCompleting &&
                                    !game.isWon,
                                menuExpanded = menuExpanded,
                                onMenuToggle = { menuExpanded = it },
                                onNewGame = onOpenNewGameDialog,
                                onHint = onHint,
                                onUndo = onUndo,
                                onNavigateHome = onNavigateHome,
                                onNavigateStats = onNavigateStats,
                                onOpenSettings = onOpenSettings,
                                onOpenTutorial = onOpenTutorial,
                                onRunDebugSolver = onRunDebugSolver,
                            )
                        }
                    }
                }

                // Landscape Enter Zen Mode button (bottom-right) or Discreet Exit Zen Mode button
                if (isZenMode) {
                    val exitZenInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = {
                            currentHaptics?.selectionTick()
                            onToggleZenMode()
                        },
                        interactionSource = exitZenInteraction,
                        enabled = !isShuffleActive,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .expressivePress(exitZenInteraction, pressedScale = 0.88f)
                            .graphicsLayer {
                                alpha = (if (isShuffleActive) 0.28f else 0.55f) * (1f - hudFractionProvider())
                            },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = appString(R.string.exit_zen_mode),
                        )
                    }
                } else if (isLandscape) {
                    val enterZenInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = {
                            currentHaptics?.selectionTick()
                            onToggleZenMode()
                        },
                        interactionSource = enterZenInteraction,
                        enabled = !isShuffleActive,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .expressivePress(enterZenInteraction, pressedScale = 0.88f)
                            .graphicsLayer {
                                alpha = (if (isShuffleActive) 0.35f else 0.75f) * hudFractionProvider()
                            },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = appString(R.string.zen_mode),
                        )
                    }
                }
            }
        }

        // Flying Card Animations (drop settlement, snap-back, double-tap smart move, auto-complete)
        activeFlights.forEach { flight ->
            key(flight.id) {
                FlyingCardStack(
                    flight = flight,
                    overlayOriginInRoot = overlayOriginInRoot,
                    onFinished = { finishedId ->
                        activeFlights.removeAll { it.id == finishedId }
                    },
                )
            }
        }

        // Active Dragging Card Stack Overlay: 1:1 pointer tracking without scaling or shifting
        activeDrag?.let { drag ->
            val localTopLeft = (drag.pointerInRoot - drag.grabOffset) - overlayOriginInRoot
            val cardWidthDp = with(density) { drag.cardWidthPx.toDp() }
            val cardHeightDp = with(density) { drag.cardHeightPx.toDp() }
            val stepDp = with(density) { drag.overlapStepPx.toDp() }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = localTopLeft.x.roundToInt(),
                            y = localTopLeft.y.roundToInt(),
                        )
                    }
                    .zIndex(120f),
            ) {
                drag.cards.forEachIndexed { index, card ->
                    PlayingCardView(
                        card = card,
                        isSelected = true,
                        isDragging = true,
                        modifier = Modifier
                            .offset(y = stepDp * index)
                            .width(cardWidthDp)
                            .height(cardHeightDp),
                    )
                }
            }
        }

        // Real-Card Victory Cascade (King -> Ace) + Confetti & Tap-to-Skip
        if (uiState.victoryAward != null && !victoryCascadeSkipped && !showVictoryDialog) {
            val foundationTopLefts = List(GameState.FOUNDATION_COUNT) { fIdx ->
                slotBounds[CardLocation.Foundation(fIdx)]?.topLeft ?: Offset.Zero
            }
            VictoryCelebrationOverlay(
                foundations = game.foundations,
                foundationTopLeftsInRoot = foundationTopLefts,
                overlayOriginInRoot = overlayOriginInRoot,
                cardWidthPx = lastCardWidthPx,
                cardHeightPx = lastCardHeightPx,
                onCardLaunched = { fIdx ->
                    victoryLaunchedCounts[fIdx] = (victoryLaunchedCounts[fIdx] + 1).coerceAtMost(13)
                },
                onAllCardsFinished = {
                    showVictoryDialog = true
                },
                onSkip = {
                    for (i in 0 until GameState.FOUNDATION_COUNT) {
                        victoryLaunchedCounts[i] = 13
                    }
                    victoryCascadeSkipped = true
                    showVictoryDialog = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(150f),
            )
        }

        // Dialogs rendered in-window so Predictive Back & scrims cover the full edge-to-edge screen
        if (showVictoryDialog) {
            uiState.victoryAward?.let { award ->
                VictoryDialog(
                    gameState = game,
                    award = award,
                    finalLevelProgress = uiState.levelProgress,
                    onNextDeal = onStartNextDeal,
                    onChangeDifficulty = onOpenNewGameDialog,
                    onOpenStats = onNavigateStats,
                    onNavigateHome = onNavigateHome,
                )
            }
        }

        if (uiState.noMoreMoves && uiState.victoryAward == null) {
            NoMoreMovesDialog(
                canUndo = uiState.undoStack.isNotEmpty(),
                onUndo = onUndo,
                onRestart = onRestartDeal,
                onNewGame = onOpenNewGameDialog,
            )
        }
        }
    }
    }
}

@Composable
private fun FlyingCardStack(
    flight: CardFlightAnimation,
    overlayOriginInRoot: Offset,
    onFinished: (Long) -> Unit,
) {
    val density = LocalDensity.current
    val progress = remember(flight.id) { Animatable(0f) }

    LaunchedEffect(flight.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = flight.durationMs, easing = FastOutSlowInEasing),
        )
        onFinished(flight.id)
    }

    val currentTopLeft = lerp(
        start = flight.startTopLeftInRoot,
        stop = flight.targetTopLeftInRoot,
        fraction = progress.value,
    ) - overlayOriginInRoot

    val cardWidthDp = with(density) { flight.cardWidthPx.toDp() }
    val cardHeightDp = with(density) { flight.cardHeightPx.toDp() }
    val stepDp = with(density) { flight.overlapStepPx.toDp() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = currentTopLeft.x.roundToInt(),
                    y = currentTopLeft.y.roundToInt(),
                )
            }
            .zIndex(110f),
    ) {
        flight.cards.forEachIndexed { index, card ->
            PlayingCardView(
                card = card,
                isDragging = true,
                isOnFoundation = flight.isFoundationTarget,
                modifier = Modifier
                    .offset(y = stepDp * index)
                    .width(cardWidthDp)
                    .height(cardHeightDp),
            )
        }
    }
}

@Composable
private fun DraggableCardContainer(
    location: CardLocation,
    cardIndex: Int?,
    card: Card,
    cardsProvider: () -> List<Card>?,
    canDragProvider: () -> Boolean,
    overlapStepPx: Float,
    onPositioned: (Offset) -> Unit,
    onTap: () -> Unit,
    onDragStart: (ActiveDragState) -> Unit,
    onDragUpdate: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    content: @Composable () -> Unit,
) {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestCardsProvider by rememberUpdatedState(cardsProvider)
    val latestCanDrag by rememberUpdatedState(canDragProvider)
    val latestOverlapStepPx by rememberUpdatedState(overlapStepPx)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragUpdate by rememberUpdatedState(onDragUpdate)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { layoutCoords ->
                coords = layoutCoords
                onPositioned(layoutCoords.boundsInRoot().topLeft)
            }
            .pointerInput(location, cardIndex, card.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val initialCoords = coords?.takeIf { it.isAttached }
                    val downPointerInRoot = initialCoords?.localToRoot(down.position)
                    val dragThreshold = viewConfiguration.touchSlop * 0.55f

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (!change.pressed) {
                            change.consume()
                            latestOnTap()
                            return@awaitEachGesture
                        }

                        val distance = (change.position - down.position).getDistance()
                        if (distance > dragThreshold) {
                            val layoutCoords = coords?.takeIf { it.isAttached }
                            val canDragNow = layoutCoords != null && latestCanDrag()
                            val movingCards = if (canDragNow) latestCardsProvider() else null

                            if (canDragNow && !movingCards.isNullOrEmpty()) {
                                change.consume()
                                val liveBounds = layoutCoords!!.boundsInRoot()
                                val cardTopLeftInRoot = liveBounds.topLeft
                                val liveWidthPx = layoutCoords.size.width.toFloat()
                                val liveHeightPx = layoutCoords.size.height.toFloat()
                                val pointerInRoot = layoutCoords.localToRoot(change.position)
                                val anchorDownPointer = downPointerInRoot ?: pointerInRoot
                                val grabOffset = anchorDownPointer - cardTopLeftInRoot

                                latestOnDragStart(
                                    ActiveDragState(
                                        dragId = 0L,
                                        from = location,
                                        cardIndex = cardIndex,
                                        cards = movingCards,
                                        sourceTopLeftInRoot = cardTopLeftInRoot,
                                        grabOffset = grabOffset,
                                        pointerInRoot = pointerInRoot,
                                        cardWidthPx = liveWidthPx,
                                        cardHeightPx = liveHeightPx,
                                        overlapStepPx = latestOverlapStepPx,
                                        hoveredTarget = null,
                                    ),
                                )

                                val completed = drag(down.id) { dragChange ->
                                    dragChange.consume()
                                    val attachedCoords = coords?.takeIf { it.isAttached } ?: return@drag
                                    val updatedPointer = attachedCoords.localToRoot(dragChange.position)
                                    latestOnDragUpdate(updatedPointer)
                                }
                                if (completed) {
                                    latestOnDragEnd()
                                } else {
                                    latestOnDragCancel()
                                }
                                return@awaitEachGesture
                            } else {
                                change.consume()
                                while (true) {
                                    val upEvent = awaitPointerEvent()
                                    val upChange = upEvent.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                                    upChange.consume()
                                    if (!upChange.pressed) {
                                        if ((upChange.position - down.position).getDistance() <= viewConfiguration.touchSlop * 2f) {
                                            latestOnTap()
                                        }
                                        return@awaitEachGesture
                                    }
                                }
                            }
                        }
                    }
                }
            },
    ) {
        content()
    }
}

@Composable
private fun PortraitTopHud(
    uiState: MainUiState,
    game: GameState,
    isPreparingBoard: Boolean,
    compact: Boolean,
    showHintPenalty: Boolean,
    onNavigateHome: () -> Unit,
    onToggleZenMode: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val diffStreak = uiState.profile.statsFor(game.difficulty).currentStreak
    val multiplier = XpCalculator.streakMultiplier(diffStreak)

    Surface(
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 3.dp else 6.dp),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = if (compact) 4.dp else 8.dp,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    val homeInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics?.selectionTick()
                            onNavigateHome()
                        },
                        interactionSource = homeInteraction,
                        modifier = Modifier
                            .size(32.dp)
                            .expressivePress(homeInteraction, pressedScale = 0.88f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = appString(R.string.home),
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = difficultyName(game.difficulty),
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (uiState.isGeneratingDeal || game.dealNumber == 0) "#…" else "#${game.dealNumber}",
                            color = colors.onSurfaceVariant,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            maxLines = 1,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelBadge(
                        level = uiState.levelProgress.level,
                        tier = uiState.levelProgress.tier,
                        compact = true,
                    )
                    StreakPill(
                        streak = diffStreak,
                        multiplier = multiplier,
                    )
                    val zenInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics?.selectionTick()
                            onToggleZenMode()
                        },
                        interactionSource = zenInteraction,
                        enabled = !isPreparingBoard,
                        modifier = Modifier
                            .size(30.dp)
                            .expressivePress(zenInteraction, pressedScale = 0.88f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = appString(R.string.zen_mode),
                            tint = if (isPreparingBoard) {
                                colors.onSurfaceVariant.copy(alpha = 0.35f)
                            } else {
                                colors.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            if (uiState.settings.showTimerAndScore) {
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric(label = appString(R.string.score_label), value = game.score.toString())
                    HudMetric(label = appString(R.string.moves_label), value = game.moveCount.toString())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HudMetric(label = appString(R.string.time_label), value = formatElapsedTime(game.elapsedSeconds))
                        AnimatedVisibility(
                            visible = showHintPenalty,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Text(
                                text = " ${appString(R.string.hint_penalty_badge)}",
                                color = colors.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeTopHud(
    uiState: MainUiState,
    game: GameState,
    isPreparingBoard: Boolean,
    showHintPenalty: Boolean,
    menuExpanded: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRunDebugSolver: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onOpenNewGameDialog: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val diffStreak = uiState.profile.statsFor(game.difficulty).currentStreak
    val multiplier = XpCalculator.streakMultiplier(diffStreak)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val homeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics?.selectionTick()
                        onNavigateHome()
                    },
                    interactionSource = homeInteraction,
                    modifier = Modifier
                        .size(30.dp)
                        .expressivePress(homeInteraction, pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = appString(R.string.home),
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = if (uiState.isGeneratingDeal || game.dealNumber == 0) {
                        "${difficultyName(game.difficulty)} #…"
                    } else {
                        "${difficultyName(game.difficulty)} #${game.dealNumber}"
                    },
                    color = colors.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
                LevelBadge(
                    level = uiState.levelProgress.level,
                    tier = uiState.levelProgress.tier,
                    compact = true,
                )
                StreakPill(
                    streak = diffStreak,
                    multiplier = multiplier,
                )
            }

            if (uiState.settings.showTimerAndScore) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric(appString(R.string.score_label), game.score.toString())
                    HudMetric(appString(R.string.moves_label), game.moveCount.toString())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HudMetric(appString(R.string.time_label), formatElapsedTime(game.elapsedSeconds))
                        AnimatedVisibility(
                            visible = showHintPenalty,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Text(
                                text = " ${appString(R.string.hint_penalty_badge)}",
                                color = colors.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val canUndo = uiState.undoStack.isNotEmpty() && !uiState.isAutoCompleting && !isPreparingBoard
                val canHint = !isPreparingBoard && !uiState.isAutoCompleting && !game.isWon
                val canNewGame = !isPreparingBoard
                val undoInteraction = remember { MutableInteractionSource() }
                val hintInteraction = remember { MutableInteractionSource() }
                val newGameInteraction = remember { MutableInteractionSource() }
                val menuInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics?.selectionTick()
                        onUndo()
                    },
                    interactionSource = undoInteraction,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(32.dp)
                        .expressivePress(undoInteraction, pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = appString(R.string.undo),
                        tint = if (canUndo) colors.onSurface else colors.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = {
                        haptics?.selectionTick()
                        onHint()
                    },
                    interactionSource = hintInteraction,
                    enabled = canHint,
                    modifier = Modifier
                        .size(32.dp)
                        .expressivePress(hintInteraction, pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = appString(R.string.hint),
                        tint = if (canHint) colors.primary else colors.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = {
                        haptics?.selectionTick()
                        onOpenNewGameDialog()
                    },
                    interactionSource = newGameInteraction,
                    enabled = canNewGame,
                    modifier = Modifier
                        .size(32.dp)
                        .expressivePress(newGameInteraction, pressedScale = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = appString(R.string.new_game),
                        tint = if (canNewGame) colors.onSurface else colors.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box {
                    IconButton(
                        onClick = {
                            haptics?.selectionTick()
                            onMenuToggle(true)
                        },
                        interactionSource = menuInteraction,
                        modifier = Modifier
                            .size(32.dp)
                            .expressivePress(menuInteraction, pressedScale = 0.88f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = appString(R.string.menu),
                            tint = colors.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    GameOverflowMenu(
                        expanded = menuExpanded,
                        showDebugSolver = uiState.settings.debugOptionsEnabled &&
                            !isPreparingBoard &&
                            !uiState.isAutoCompleting &&
                            !game.isWon,
                        onDismiss = { onMenuToggle(false) },
                        onNavigateHome = onNavigateHome,
                        onNavigateStats = onNavigateStats,
                        onOpenSettings = onOpenSettings,
                        onOpenTutorial = onOpenTutorial,
                        onRunDebugSolver = onRunDebugSolver,
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitBottomBar(
    isPreparingBoard: Boolean,
    canHint: Boolean,
    canUndo: Boolean,
    showLabels: Boolean,
    showDebugSolver: Boolean,
    menuExpanded: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onNewGame: () -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRunDebugSolver: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(if (showLabels) 22.dp else 18.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (showLabels) 6.dp else 3.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (showLabels) 4.dp else 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomActionButton(
                icon = Icons.Rounded.AddCircleOutline,
                label = appString(R.string.new_game),
                enabled = !isPreparingBoard,
                showLabel = showLabels,
                onClick = onNewGame,
                modifier = Modifier.weight(1f),
            )
            BottomActionButton(
                icon = Icons.Rounded.Lightbulb,
                label = appString(R.string.hint),
                enabled = canHint,
                tint = colors.primary,
                showLabel = showLabels,
                onClick = onHint,
                modifier = Modifier.weight(1f),
            )
            BottomActionButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = appString(R.string.undo),
                enabled = canUndo,
                showLabel = showLabels,
                onClick = onUndo,
                modifier = Modifier.weight(1f),
            )
            Box(modifier = Modifier.weight(1f)) {
                BottomActionButton(
                    icon = Icons.Rounded.Menu,
                    label = appString(R.string.menu),
                    showLabel = showLabels,
                    onClick = { onMenuToggle(true) },
                    modifier = Modifier.fillMaxWidth(),
                )
                GameOverflowMenu(
                    expanded = menuExpanded,
                    showDebugSolver = showDebugSolver,
                    onDismiss = { onMenuToggle(false) },
                    onNavigateHome = onNavigateHome,
                    onNavigateStats = onNavigateStats,
                    onOpenSettings = onOpenSettings,
                    onOpenTutorial = onOpenTutorial,
                    onRunDebugSolver = onRunDebugSolver,
                )
            }
        }
    }
}

@Composable
private fun BottomActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 540f),
        label = "bottomActionScale",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 22.dp else 14.dp,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
        label = "bottomActionCorner",
    )
    val highlightBg by animateColorAsState(
        targetValue = if (isPressed) colors.primaryContainer.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "bottomActionBg",
    )
    val effectiveTint = if (enabled) tint else tint.copy(alpha = 0.35f)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(highlightBg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics?.selectionTick()
                    onClick()
                },
            )
            .padding(horizontal = 4.dp, vertical = if (showLabel) 6.dp else 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = effectiveTint,
            modifier = Modifier.size(if (showLabel) 22.dp else 20.dp),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = effectiveTint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GameOverflowMenu(
    expanded: Boolean,
    showDebugSolver: Boolean,
    onDismiss: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onRunDebugSolver: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(0.dp, (-6).dp),
        shape = RoundedCornerShape(18.dp),
        containerColor = colors.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f)),
    ) {
        DropdownMenuItem(
            text = { Text(appString(R.string.stats), fontWeight = FontWeight.Medium) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = colors.primary,
                )
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            onClick = {
                haptics?.selectionTick()
                onDismiss()
                onNavigateStats()
            },
        )
        DropdownMenuItem(
            text = { Text(appString(R.string.tutorial_title), fontWeight = FontWeight.Medium) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = colors.primary,
                )
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            onClick = {
                haptics?.selectionTick()
                onDismiss()
                onOpenTutorial()
            },
        )
        DropdownMenuItem(
            text = { Text(appString(R.string.settings), fontWeight = FontWeight.Medium) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = colors.primary,
                )
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            onClick = {
                haptics?.selectionTick()
                onDismiss()
                onOpenSettings()
            },
        )
        DropdownMenuItem(
            text = { Text(appString(R.string.home), fontWeight = FontWeight.Medium) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = colors.primary,
                )
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            onClick = {
                haptics?.selectionTick()
                onDismiss()
                onNavigateHome()
            },
        )
        if (showDebugSolver) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = colors.outlineVariant)
            DropdownMenuItem(
                text = { Text(appString(R.string.menu_debug_solver), fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = colors.tertiary,
                    )
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                onClick = {
                    haptics?.selectionTick()
                    onDismiss()
                    onRunDebugSolver()
                },
            )
        }
    }
}

@Composable
private fun HudMetric(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label: ",
            color = colors.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
