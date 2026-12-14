package com.solitaire.freecell.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.solitaire.freecell.domain.engine.DealGenerator
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.ui.components.PlayingCardView
import com.solitaire.freecell.ui.components.rememberIsPowerSaveMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

internal fun computeTableauStepDp(
    columnSize: Int,
    cardHeight: Dp,
    availableTableauHeight: Dp,
    isLandscape: Boolean,
): Dp {
    val idealStep = if (isLandscape) {
        (cardHeight * 0.31f).coerceIn(16.dp, 26.dp)
    } else {
        (cardHeight * 0.30f).coerceIn(18.dp, 29.dp)
    }
    if (columnSize <= 1) return idealStep
    val minStep = if (isLandscape) 11.dp else 8.dp
    val maxStep = ((availableTableauHeight - cardHeight - 4.dp) / (columnSize - 1))
        .coerceAtLeast(minStep)
    return minOf(idealStep, maxStep)
}

internal fun computeCardSlotsPx(
    tableau: List<List<Card>>,
    boardWidthPx: Float,
    cardWidthPx: Float,
    cardHeight: Dp,
    availableTableauHeight: Dp,
    isLandscape: Boolean,
    density: Density,
): Map<Int, Pair<Offset, Float>> {
    val colGapPx = ((boardWidthPx - cardWidthPx * 8f) / 7f).coerceAtLeast(0f)
    val result = HashMap<Int, Pair<Offset, Float>>(52)
    tableau.forEachIndexed { colIdx, colCards ->
        val colX = colIdx * (cardWidthPx + colGapPx)
        val stepDp = computeTableauStepDp(
            columnSize = colCards.size,
            cardHeight = cardHeight,
            availableTableauHeight = availableTableauHeight,
            isLandscape = isLandscape,
        )
        val stepPx = with(density) { stepDp.toPx() }
        colCards.forEachIndexed { rowIdx, card ->
            val y = rowIdx * stepPx
            val z = rowIdx.toFloat() + colIdx * 0.01f
            result[card.id] = Offset(colX, y) to z
        }
    }
    return result
}

private fun cardLocalProgress(cardId: Int, progress: Float): Float {
    val stagger = ((cardId * 7) % 13) / 13f * 0.24f
    return ((progress.coerceIn(0f, 1f) - stagger) / (1f - stagger)).coerceIn(0f, 1f)
}

private fun interpolatedCardOffset(
    cardId: Int,
    progress: Float,
    start: Offset,
    end: Offset,
    cardWidthPx: Float,
): Offset {
    val localT = cardLocalProgress(cardId, progress)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy)
    val arcLift = if (dist > 1f) {
        sin(localT * PI.toFloat()) * (dist * 0.08f).coerceAtMost(cardWidthPx * 0.45f)
    } else {
        0f
    }
    return Offset(start.x + dx * localT, start.y + dy * localT - arcLift)
}

@Composable
fun BoardShuffleLayer(
    shuffleGenerationId: Long,
    isGeneratingDeal: Boolean,
    candidateTableau: List<List<Card>>?,
    finalTableau: List<List<Card>>,
    boardWidthPx: Float,
    cardWidth: Dp,
    cardHeight: Dp,
    cardWidthPx: Float,
    availableTableauHeight: Dp,
    isLandscape: Boolean,
    onSettleFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val deck = remember { Card.fullDeck() }
    val unshuffledTableau = remember { DealGenerator.unshuffledTableau() }

    val latestCandidate by rememberUpdatedState(candidateTableau)
    val latestFinalTableau by rememberUpdatedState(finalTableau)
    val latestBoardWidthPx by rememberUpdatedState(boardWidthPx)
    val latestCardHeight by rememberUpdatedState(cardHeight)
    val latestCardWidthPx by rememberUpdatedState(cardWidthPx)
    val latestAvailHeight by rememberUpdatedState(availableTableauHeight)
    val latestIsLandscape by rememberUpdatedState(isLandscape)
    val latestOnSettleFinished by rememberUpdatedState(onSettleFinished)

    fun computeCurrentSlots(tableau: List<List<Card>>): Map<Int, Pair<Offset, Float>> = computeCardSlotsPx(
        tableau = tableau,
        boardWidthPx = latestBoardWidthPx,
        cardWidthPx = latestCardWidthPx,
        cardHeight = latestCardHeight,
        availableTableauHeight = latestAvailHeight,
        isLandscape = latestIsLandscape,
        density = density,
    )

    val unshuffledSlots = remember(
        shuffleGenerationId,
        boardWidthPx,
        cardWidthPx,
        cardHeight,
        availableTableauHeight,
        isLandscape,
    ) {
        computeCardSlotsPx(
            tableau = unshuffledTableau,
            boardWidthPx = boardWidthPx,
            cardWidthPx = cardWidthPx,
            cardHeight = cardHeight,
            availableTableauHeight = availableTableauHeight,
            isLandscape = isLandscape,
            density = density,
        )
    }

    val isPowerSave = rememberIsPowerSaveMode()
    val reducedMotion = remember(shuffleGenerationId) { isPowerSave }

    if (reducedMotion) {
        val crossfade = remember(shuffleGenerationId) { Animatable(0f) }

        LaunchedEffect(shuffleGenerationId, isGeneratingDeal) {
            if (shuffleGenerationId > 0L && !isGeneratingDeal) {
                crossfade.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = LinearEasing),
                )
                latestOnSettleFinished(shuffleGenerationId)
            }
        }

        val finalSlots = remember(
            finalTableau,
            isGeneratingDeal,
            boardWidthPx,
            cardWidthPx,
            cardHeight,
            availableTableauHeight,
            isLandscape,
        ) {
            if (isGeneratingDeal) {
                emptyMap()
            } else {
                computeCardSlotsPx(
                    tableau = finalTableau,
                    boardWidthPx = boardWidthPx,
                    cardWidthPx = cardWidthPx,
                    cardHeight = cardHeight,
                    availableTableauHeight = availableTableauHeight,
                    isLandscape = isLandscape,
                    density = density,
                )
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            for (card in deck) {
                val slot = unshuffledSlots[card.id]
                val pos = slot?.first ?: Offset.Zero
                PlayingCardView(
                    card = card,
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .zIndex(slot?.second ?: 0f)
                        .graphicsLayer {
                            translationX = pos.x
                            translationY = pos.y
                            alpha = 1f - crossfade.value
                        },
                )
            }

            if (!isGeneratingDeal) {
                for (card in deck) {
                    val slot = finalSlots[card.id]
                    val pos = slot?.first ?: Offset.Zero
                    PlayingCardView(
                        card = card,
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .zIndex(20f + (slot?.second ?: 0f))
                            .graphicsLayer {
                                translationX = pos.x
                                translationY = pos.y
                                alpha = crossfade.value
                            },
                    )
                }
            }
        }
        return
    }

    var fromSlots by remember(shuffleGenerationId) { mutableStateOf(unshuffledSlots) }
    var toSlots by remember(shuffleGenerationId) { mutableStateOf(unshuffledSlots) }
    val beatProgress = remember(shuffleGenerationId) { Animatable(0f) }

    fun snapshotLiveSlots(): Map<Int, Pair<Offset, Float>> {
        val p = beatProgress.value
        val widthPx = latestCardWidthPx
        val snapshot = HashMap<Int, Pair<Offset, Float>>(52)
        for (card in deck) {
            val fromEntry = fromSlots[card.id] ?: unshuffledSlots[card.id]
            val toEntry = toSlots[card.id] ?: fromEntry
            val start = fromEntry?.first ?: Offset.Zero
            val end = toEntry?.first ?: start
            val pos = interpolatedCardOffset(
                cardId = card.id,
                progress = p,
                start = start,
                end = end,
                cardWidthPx = widthPx,
            )
            snapshot[card.id] = pos to (toEntry?.second ?: 0f)
        }
        return snapshot
    }

    LaunchedEffect(shuffleGenerationId, isGeneratingDeal) {
        if (shuffleGenerationId <= 0L) return@LaunchedEffect

        if (isGeneratingDeal) {
            var lastUsedCandidate: List<List<Card>>? = null
            // Brief glimpse of the ordered unshuffled deck; cancelled immediately if deal finishes sooner
            delay(55L)
            while (isActive) {
                val cand = latestCandidate
                val nextTableau = if (cand != null && cand !== lastUsedCandidate) {
                    lastUsedCandidate = cand
                    cand
                } else {
                    DealGenerator.dealDeckIntoTableau(deck.shuffled())
                }

                fromSlots = snapshotLiveSlots()
                toSlots = computeCurrentSlots(nextTableau)
                beatProgress.snapTo(0f)
                beatProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                )
            }
        } else {
            fromSlots = snapshotLiveSlots()
            toSlots = computeCurrentSlots(latestFinalTableau)
            beatProgress.snapTo(0f)
            beatProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
            )
            latestOnSettleFinished(shuffleGenerationId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        for (card in deck) {
            val toEntry = toSlots[card.id]
            val cardZ = toEntry?.second ?: 0f

            PlayingCardView(
                card = card,
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .zIndex(cardZ)
                    .graphicsLayer {
                        val p = beatProgress.value
                        val start = fromSlots[card.id]?.first ?: Offset.Zero
                        val end = toSlots[card.id]?.first ?: start
                        val live = interpolatedCardOffset(
                            cardId = card.id,
                            progress = p,
                            start = start,
                            end = end,
                            cardWidthPx = cardWidthPx,
                        )
                        val dx = end.x - start.x
                        val dy = end.y - start.y
                        val dist = hypot(dx, dy)
                        val localT = cardLocalProgress(card.id, p)
                        val tiltDir = if (card.id % 2 == 0) 1f else -1f

                        translationX = live.x
                        translationY = live.y
                        rotationZ = if (dist > 1f) sin(localT * PI.toFloat()) * 7.5f * tiltDir else 0f
                    },
            )
        }
    }
}
