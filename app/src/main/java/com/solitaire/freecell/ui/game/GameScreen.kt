package com.solitaire.freecell.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Move
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.EmptySlotView
import com.solitaire.freecell.ui.components.LevelBadge
import com.solitaire.freecell.ui.components.PlayingCardView
import com.solitaire.freecell.ui.components.StreakPill
import com.solitaire.freecell.ui.home.difficultyName
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.stats.formatElapsedTime
import com.solitaire.freecell.ui.theme.LocalSolitaireTheme
import kotlin.math.roundToInt

private data class ActiveDragState(
    val from: CardLocation,
    val cardIndex: Int?,
    val cards: List<Card>,
    val grabOffset: Offset,
    val pointerInRoot: Offset,
    val cardWidthPx: Float,
    val cardHeightPx: Float,
    val overlapStepPx: Float,
    val hoveredTarget: CardLocation?,
)

@Composable
fun GameScreen(
    uiState: MainUiState,
    onCardTapped: (CardLocation, Int?) -> Unit,
    onEmptySlotTapped: (CardLocation) -> Unit,
    onCardDropped: (CardLocation, Int?, CardLocation) -> Boolean,
    onClearSelection: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAutoComplete: () -> Unit,
    onOpenNewGameDialog: () -> Unit,
    onStartNextDeal: () -> Unit,
    onRestartDeal: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val game = uiState.gameState ?: return
    val theme = LocalSolitaireTheme.current
    val density = LocalDensity.current

    val slotBounds = remember { mutableStateMapOf<CardLocation, Rect>() }
    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var menuExpanded by remember { mutableStateOf(false) }

    val currentGameState by rememberUpdatedState(game)
    val currentOnCardTapped by rememberUpdatedState(onCardTapped)
    val currentOnCardDropped by rememberUpdatedState(onCardDropped)
    val currentIsBusy by rememberUpdatedState(uiState.isAutoCompleting || uiState.isGeneratingDeal)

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.feltBrush())
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.boundsInRoot().topLeft
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClearSelection,
            )
            .safeDrawingPadding(),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isLandscape = maxWidth > maxHeight
            val tableMaxWidth = if (isLandscape) (maxHeight * 1.95f).coerceAtMost(980.dp) else 680.dp
            val horizontalPad = if (isLandscape) 8.dp else 6.dp

            Column(
                modifier = Modifier
                    .widthIn(max = tableMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top HUD
                if (isLandscape) {
                    LandscapeTopHud(
                        uiState = uiState,
                        game = game,
                        menuExpanded = menuExpanded,
                        onMenuToggle = { menuExpanded = it },
                        onNavigateHome = onNavigateHome,
                        onNavigateStats = onNavigateStats,
                        onOpenSettings = onOpenSettings,
                        onUndo = onUndo,
                        onHint = onHint,
                        onOpenNewGameDialog = onOpenNewGameDialog,
                    )
                } else {
                    PortraitTopHud(
                        uiState = uiState,
                        game = game,
                        onNavigateHome = onNavigateHome,
                    )
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 6.dp))

                // Playfield (Top cells + Tableau)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    val colGap = if (isLandscape) 6.dp else 4.dp
                    val cardWidth = ((maxWidth - colGap * 7) / 8f).coerceAtLeast(24.dp)
                    val cardHeight = cardWidth / CARD_ASPECT_RATIO
                    val topRowBottomGap = if (isLandscape) 6.dp else 10.dp
                    val availableTableauHeight = (maxHeight - cardHeight - topRowBottomGap).coerceAtLeast(cardHeight * 1.5f)
                    val cardWidthPx = with(density) { cardWidth.toPx() }
                    val cardHeightPx = with(density) { cardHeight.toPx() }

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Row: 4 FreeCells + 4 Foundations
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(colGap),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (fcIdx in 0 until GameState.FREE_CELL_COUNT) {
                                val loc = CardLocation.FreeCell(fcIdx)
                                val card = game.freeCells[fcIdx]
                                val isHiddenByDrag = activeDrag?.from == loc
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
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onEmptySlotTapped(loc) },
                                            ),
                                    )
                                    if (card != null && !isHiddenByDrag) {
                                        DraggableCardContainer(
                                            location = loc,
                                            cardIndex = null,
                                            card = card,
                                            cardsProvider = { listOf(card) },
                                            canDragProvider = { !currentIsBusy && !currentGameState.isWon },
                                            cardWidthPx = cardWidthPx,
                                            cardHeightPx = cardHeightPx,
                                            overlapStepPx = 0f,
                                            onTap = { currentOnCardTapped(loc, null) },
                                            onDragStart = { start -> activeDrag = start },
                                            onDragUpdate = { pointer ->
                                                activeDrag?.let { current ->
                                                    val topLeft = pointer - current.grabOffset
                                                    val dragRect = Rect(
                                                        left = topLeft.x,
                                                        top = topLeft.y,
                                                        right = topLeft.x + current.cardWidthPx,
                                                        bottom = topLeft.y + current.cardHeightPx,
                                                    )
                                                    val target = findBestDropTarget(dragRect, current.from, current.cardIndex)
                                                    activeDrag = current.copy(
                                                        pointerInRoot = pointer,
                                                        hoveredTarget = target,
                                                    )
                                                }
                                            },
                                            onDragEnd = {
                                                activeDrag?.let { finished ->
                                                    finished.hoveredTarget?.let { target ->
                                                        currentOnCardDropped(finished.from, finished.cardIndex, target)
                                                    }
                                                }
                                                activeDrag = null
                                            },
                                            onDragCancel = { activeDrag = null },
                                        ) {
                                            PlayingCardView(
                                                card = card,
                                                isSelected = isSelected,
                                                isHinted = isHintSource,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }

                            for (fIdx in 0 until GameState.FOUNDATION_COUNT) {
                                val loc = CardLocation.Foundation(fIdx)
                                val pile = game.foundations[fIdx]
                                val topCard = pile.lastOrNull()
                                val secondCard = if (pile.size >= 2) pile[pile.lastIndex - 1] else null
                                val isHiddenByDrag = activeDrag?.from == loc
                                val visibleTop = if (isHiddenByDrag) secondCard else topCard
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
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onEmptySlotTapped(loc) },
                                            ),
                                    )
                                    if (visibleTop != null) {
                                        DraggableCardContainer(
                                            location = loc,
                                            cardIndex = null,
                                            card = visibleTop,
                                            cardsProvider = { listOf(visibleTop) },
                                            canDragProvider = {
                                                !currentIsBusy && !currentGameState.isWon && !isHiddenByDrag
                                            },
                                            cardWidthPx = cardWidthPx,
                                            cardHeightPx = cardHeightPx,
                                            overlapStepPx = 0f,
                                            onTap = { currentOnCardTapped(loc, null) },
                                            onDragStart = { start -> activeDrag = start },
                                            onDragUpdate = { pointer ->
                                                activeDrag?.let { current ->
                                                    val topLeft = pointer - current.grabOffset
                                                    val dragRect = Rect(
                                                        left = topLeft.x,
                                                        top = topLeft.y,
                                                        right = topLeft.x + current.cardWidthPx,
                                                        bottom = topLeft.y + current.cardHeightPx,
                                                    )
                                                    val target = findBestDropTarget(dragRect, current.from, current.cardIndex)
                                                    activeDrag = current.copy(
                                                        pointerInRoot = pointer,
                                                        hoveredTarget = target,
                                                    )
                                                }
                                            },
                                            onDragEnd = {
                                                activeDrag?.let { finished ->
                                                    finished.hoveredTarget?.let { target ->
                                                        currentOnCardDropped(finished.from, finished.cardIndex, target)
                                                    }
                                                }
                                                activeDrag = null
                                            },
                                            onDragCancel = { activeDrag = null },
                                        ) {
                                            PlayingCardView(
                                                card = visibleTop,
                                                isSelected = isSelected && !isHiddenByDrag,
                                                isHinted = (isHintSource || isHintTarget) && !isHiddenByDrag,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(topRowBottomGap))

                        // Tableau: 8 Columns
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(colGap),
                        ) {
                            for (colIdx in 0 until GameState.TABLEAU_COLUMN_COUNT) {
                                val loc = CardLocation.Tableau(colIdx)
                                val columnCards = game.tableau[colIdx]
                                val dragForThisColumn = activeDrag?.takeIf { it.from == loc }
                                val dragStartIndex = dragForThisColumn?.cardIndex ?: Int.MAX_VALUE

                                val idealStep = if (isLandscape) {
                                    (cardHeight * 0.27f).coerceIn(14.dp, 24.dp)
                                } else {
                                    (cardHeight * 0.30f).coerceIn(18.dp, 29.dp)
                                }
                                val step = if (columnCards.size <= 1) {
                                    idealStep
                                } else {
                                    val maxStep = ((availableTableauHeight - cardHeight - 4.dp) / (columnCards.size - 1))
                                        .coerceAtLeast(8.dp)
                                    minOf(idealStep, maxStep)
                                }
                                val stepPx = with(density) { step.toPx() }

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
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onEmptySlotTapped(loc) },
                                        ),
                                ) {
                                    // Subtle column placeholder at top
                                    EmptySlotView(
                                        isFoundation = false,
                                        isDropTarget = isColumnDropTarget && columnCards.isEmpty(),
                                        isHinted = isColumnHintTarget && columnCards.isEmpty(),
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .height(cardHeight),
                                    )

                                    columnCards.forEachIndexed { idx, card ->
                                        if (idx >= dragStartIndex) return@forEachIndexed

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
                                                cardWidthPx = cardWidthPx,
                                                cardHeightPx = cardHeightPx,
                                                overlapStepPx = stepPx,
                                                onTap = { currentOnCardTapped(loc, idx) },
                                                onDragStart = { start -> activeDrag = start },
                                                onDragUpdate = { pointer ->
                                                    activeDrag?.let { current ->
                                                        val topLeft = pointer - current.grabOffset
                                                        val totalHeight = current.cardHeightPx +
                                                            (current.cards.size - 1) * current.overlapStepPx
                                                        val dragRect = Rect(
                                                            left = topLeft.x,
                                                            top = topLeft.y,
                                                            right = topLeft.x + current.cardWidthPx,
                                                            bottom = topLeft.y + totalHeight,
                                                        )
                                                        val target = findBestDropTarget(dragRect, current.from, current.cardIndex)
                                                        activeDrag = current.copy(
                                                            pointerInRoot = pointer,
                                                            hoveredTarget = target,
                                                        )
                                                    }
                                                },
                                                onDragEnd = {
                                                    activeDrag?.let { finished ->
                                                        finished.hoveredTarget?.let { target ->
                                                            currentOnCardDropped(finished.from, finished.cardIndex, target)
                                                        }
                                                    }
                                                    activeDrag = null
                                                },
                                                onDragCancel = { activeDrag = null },
                                            ) {
                                                PlayingCardView(
                                                    card = card,
                                                    isSelected = isSelected || isDropGlowOnBottom,
                                                    isHinted = isHintedCard,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Auto-Complete Pill
                    if (uiState.canAutoComplete && !uiState.isAutoCompleting && !game.isWon) {
                        Button(
                            onClick = onAutoComplete,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.goldAccent,
                                contentColor = Color(0xFF0E2416),
                            ),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.auto_complete),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }

                // Bottom Action Bar in Portrait
                if (!isLandscape) {
                    PortraitBottomBar(
                        canUndo = uiState.undoStack.isNotEmpty() && !uiState.isAutoCompleting,
                        menuExpanded = menuExpanded,
                        onMenuToggle = { menuExpanded = it },
                        onNewGame = onOpenNewGameDialog,
                        onHint = onHint,
                        onUndo = onUndo,
                        onNavigateHome = onNavigateHome,
                        onNavigateStats = onNavigateStats,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }

        // Dragging Card Stack Overlay
        activeDrag?.let { drag ->
            val topLeftLocal = drag.pointerInRoot - drag.grabOffset - rootOriginInRoot
            val cardWidthDp = with(density) { drag.cardWidthPx.toDp() }
            val cardHeightDp = with(density) { drag.cardHeightPx.toDp() }
            val stepDp = with(density) { drag.overlapStepPx.toDp() }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = topLeftLocal.x.roundToInt(),
                            y = topLeftLocal.y.roundToInt(),
                        )
                    }
                    .zIndex(100f),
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

        if (uiState.isGeneratingDeal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = theme.goldAccent)
            }
        }
    }

    // Dialogs
    uiState.victoryAward?.let { award ->
        VictoryDialog(
            gameState = game,
            award = award,
            finalLevelProgress = uiState.levelProgress,
            onNextDeal = onStartNextDeal,
            onChangeDifficulty = onOpenNewGameDialog,
            onOpenStats = onNavigateStats,
        )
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

@Composable
private fun DraggableCardContainer(
    location: CardLocation,
    cardIndex: Int?,
    card: Card,
    cardsProvider: () -> List<Card>?,
    canDragProvider: () -> Boolean,
    cardWidthPx: Float,
    cardHeightPx: Float,
    overlapStepPx: Float,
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
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragUpdate by rememberUpdatedState(onDragUpdate)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords = it }
            .pointerInput(location, cardIndex, card.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var startedDrag = false
                    val slopResult = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                        startedDrag = true
                    }

                    if (!startedDrag || slopResult == null) {
                        if (slopResult == null) {
                            latestOnTap()
                        }
                        return@awaitEachGesture
                    }

                    val layoutCoords = coords ?: return@awaitEachGesture
                    if (!latestCanDrag()) {
                        latestOnTap()
                        return@awaitEachGesture
                    }
                    val movingCards = latestCardsProvider()
                    if (movingCards.isNullOrEmpty()) {
                        latestOnTap()
                        return@awaitEachGesture
                    }

                    val pointerInRoot = layoutCoords.localToRoot(slopResult.position)
                    val cardTopLeftInRoot = layoutCoords.boundsInRoot().topLeft
                    latestOnDragStart(
                        ActiveDragState(
                            from = location,
                            cardIndex = cardIndex,
                            cards = movingCards,
                            grabOffset = pointerInRoot - cardTopLeftInRoot,
                            pointerInRoot = pointerInRoot,
                            cardWidthPx = cardWidthPx,
                            cardHeightPx = cardHeightPx,
                            overlapStepPx = overlapStepPx,
                            hoveredTarget = null,
                        ),
                    )

                    val completed = drag(slopResult.id) { change ->
                        change.consume()
                        val updatedPointer = layoutCoords.localToRoot(change.position)
                        latestOnDragUpdate(updatedPointer)
                    }
                    if (completed) {
                        latestOnDragEnd()
                    } else {
                        latestOnDragCancel()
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
    onNavigateHome: () -> Unit,
) {
    val theme = LocalSolitaireTheme.current
    val multiplier = XpCalculator.streakMultiplier(uiState.profile.globalCurrentStreak)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.hudSurface,
        border = BorderStroke(1.dp, theme.hudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = appString(R.string.home),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${difficultyName(game.difficulty)} · #${game.dealNumber}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LevelBadge(
                        level = uiState.levelProgress.level,
                        tier = uiState.levelProgress.tier,
                        compact = true,
                    )
                    StreakPill(
                        streak = uiState.profile.globalCurrentStreak,
                        multiplier = multiplier,
                    )
                }
            }

            if (uiState.settings.showTimerAndScore) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    HudMetric(label = appString(R.string.score_label), value = game.score.toString())
                    HudMetric(label = appString(R.string.moves_label), value = game.moveCount.toString())
                    HudMetric(label = appString(R.string.time_label), value = formatElapsedTime(game.elapsedSeconds))
                }
            }
        }
    }
}

@Composable
private fun LandscapeTopHud(
    uiState: MainUiState,
    game: GameState,
    menuExpanded: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onOpenNewGameDialog: () -> Unit,
) {
    val theme = LocalSolitaireTheme.current
    val multiplier = XpCalculator.streakMultiplier(uiState.profile.globalCurrentStreak)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.hudSurface,
        border = BorderStroke(1.dp, theme.hudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onNavigateHome, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Home, contentDescription = appString(R.string.home), tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${difficultyName(game.difficulty)} #${game.dealNumber}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                LevelBadge(
                    level = uiState.levelProgress.level,
                    tier = uiState.levelProgress.tier,
                    compact = true,
                )
                StreakPill(
                    streak = uiState.profile.globalCurrentStreak,
                    multiplier = multiplier,
                )
            }

            if (uiState.settings.showTimerAndScore) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudMetric(appString(R.string.score_label), game.score.toString())
                    HudMetric(appString(R.string.moves_label), game.moveCount.toString())
                    HudMetric(appString(R.string.time_label), formatElapsedTime(game.elapsedSeconds))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = uiState.undoStack.isNotEmpty() && !uiState.isAutoCompleting,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = appString(R.string.undo),
                        tint = if (uiState.undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onHint, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = appString(R.string.hint),
                        tint = theme.goldAccent,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onOpenNewGameDialog, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = appString(R.string.new_game),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box {
                    IconButton(onClick = { onMenuToggle(true) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = appString(R.string.menu),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    GameOverflowMenu(
                        expanded = menuExpanded,
                        onDismiss = { onMenuToggle(false) },
                        onNavigateHome = onNavigateHome,
                        onNavigateStats = onNavigateStats,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitBottomBar(
    canUndo: Boolean,
    menuExpanded: Boolean,
    onMenuToggle: (Boolean) -> Unit,
    onNewGame: () -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val theme = LocalSolitaireTheme.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = theme.hudSurface,
        border = BorderStroke(1.dp, theme.hudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomActionButton(
                icon = Icons.Rounded.AddCircleOutline,
                label = appString(R.string.new_game),
                onClick = onNewGame,
            )
            BottomActionButton(
                icon = Icons.Rounded.Lightbulb,
                label = appString(R.string.hint),
                tint = theme.goldAccent,
                onClick = onHint,
            )
            BottomActionButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = appString(R.string.undo),
                enabled = canUndo,
                onClick = onUndo,
            )
            Box {
                BottomActionButton(
                    icon = Icons.Rounded.Menu,
                    label = appString(R.string.menu),
                    onClick = { onMenuToggle(true) },
                )
                GameOverflowMenu(
                    expanded = menuExpanded,
                    onDismiss = { onMenuToggle(false) },
                    onNavigateHome = onNavigateHome,
                    onNavigateStats = onNavigateStats,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun BottomActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    val effectiveTint = if (enabled) tint else Color.White.copy(alpha = 0.35f)
    Column(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = effectiveTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = effectiveTint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun GameOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E3920),
    ) {
        DropdownMenuItem(
            text = { Text(appString(R.string.stats), color = Color.White) },
            leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, tint = Color.White) },
            onClick = {
                onDismiss()
                onNavigateStats()
            },
        )
        DropdownMenuItem(
            text = { Text(appString(R.string.settings), color = Color.White) },
            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White) },
            onClick = {
                onDismiss()
                onOpenSettings()
            },
        )
        DropdownMenuItem(
            text = { Text(appString(R.string.home), color = Color.White) },
            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null, tint = Color.White) },
            onClick = {
                onDismiss()
                onNavigateHome()
            },
        )
    }
}

@Composable
private fun HudMetric(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label: ",
            color = Color(0xFFCFE8D7),
            fontSize = 11.sp,
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
