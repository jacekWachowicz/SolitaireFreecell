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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.solitaire.freecell.ui.components.LocalSolitaireHaptics
import com.solitaire.freecell.ui.components.PlayingCardView
import com.solitaire.freecell.ui.components.rememberIsPowerSaveMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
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

private fun computeCardGridCoords(tableau: List<List<Card>>): Map<Int, Pair<Int, Int>> {
    val result = HashMap<Int, Pair<Int, Int>>(52)
    tableau.forEachIndexed { colIdx, colCards ->
        colCards.forEachIndexed { rowIdx, card ->
            result[card.id] = colIdx to rowIdx
        }
    }
    return result
}

private fun riffleSlotForCard(cardId: Int): Int {
    val isLeftHalf = cardId < 26
    val packetIdx = if (isLeftHalf) cardId else cardId - 26
    return packetIdx * 2 + if (isLeftHalf) 0 else 1
}

private data class CardPose(
    val x: Float,
    val y: Float,
    val rotationDeg: Float,
)

private fun computeGatherRifflePose(
    cardId: Int,
    animTimeSec: Float,
    startPos: Offset,
    centerX: Float,
    centerY: Float,
    wideOffsetPx: Float,
    riffleArcHeightPx: Float,
    splitArcHeightPx: Float,
    centerStackStepPx: Float,
    packetFanPx: Float,
): CardPose {
    val isLeftHalf = cardId < 26
    val packetIdx = if (isLeftHalf) cardId else cardId - 26
    val riffleSlot = riffleSlotForCard(cardId)
    val halfSign = if (isLeftHalf) -1f else 1f

    val fanOffset = (packetIdx - 12.5f) * packetFanPx
    val splitX = centerX + halfSign * wideOffsetPx + fanOffset
    val splitY = centerY + (12.5f - packetIdx) * (centerStackStepPx * 1.4f)
    val splitRot = halfSign * 14f

    val gatherDuration = 0.22f
    if (animTimeSec < gatherDuration) {
        val gatherT = FastOutSlowInEasing.transform((animTimeSec / gatherDuration).coerceIn(0f, 1f))
        return CardPose(
            x = startPos.x + (splitX - startPos.x) * gatherT,
            y = startPos.y + (splitY - startPos.y) * gatherT,
            rotationDeg = splitRot * gatherT,
        )
    }

    val cycleDuration = 0.96f
    val cycleT = ((animTimeSec - gatherDuration) % cycleDuration) / cycleDuration
    val mergedX = centerX
    val mergedY = centerY - riffleSlot * centerStackStepPx

    return if (cycleT < 0.64f) {
        // Beat 1: Sequential interleaved riffle from wide left/right halves into center
        val cardStart = (riffleSlot / 51f) * 0.42f
        val cardDur = 0.22f
        val cardT = FastOutSlowInEasing.transform(((cycleT - cardStart) / cardDur).coerceIn(0f, 1f))
        val arcLift = sin(cardT * PI.toFloat()) * riffleArcHeightPx
        CardPose(
            x = splitX + (mergedX - splitX) * cardT,
            y = splitY + (mergedY - splitY) * cardT - arcLift,
            rotationDeg = splitRot * (1f - cardT),
        )
    } else {
        // Beat 2: Split back out cleanly from center to wide left/right packets
        val splitT = FastOutSlowInEasing.transform(((cycleT - 0.64f) / 0.36f).coerceIn(0f, 1f))
        val arcLift = sin(splitT * PI.toFloat()) * splitArcHeightPx
        CardPose(
            x = mergedX + (splitX - mergedX) * splitT,
            y = mergedY + (splitY - mergedY) * splitT - arcLift,
            rotationDeg = splitRot * splitT,
        )
    }
}

@Composable
fun BoardShuffleLayer(
    shuffleGenerationId: Long,
    isGeneratingDeal: Boolean,
    shuffleAnimationsEnabled: Boolean,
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

    val latestFinalTableau by rememberUpdatedState(finalTableau)
    val latestBoardWidthPx by rememberUpdatedState(boardWidthPx)
    val latestCardHeight by rememberUpdatedState(cardHeight)
    val latestCardWidthPx by rememberUpdatedState(cardWidthPx)
    val latestAvailHeight by rememberUpdatedState(availableTableauHeight)
    val latestIsLandscape by rememberUpdatedState(isLandscape)
    val latestOnSettleFinished by rememberUpdatedState(onSettleFinished)
    val latestHaptics by rememberUpdatedState(LocalSolitaireHaptics.current)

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
    val reducedMotion = remember(shuffleGenerationId) { isPowerSave || !shuffleAnimationsEnabled }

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

    val cardHeightPx = with(density) { cardHeight.toPx() }
    val availHeightPx = with(density) { availableTableauHeight.toPx() }
    val wideOffsetPx = (boardWidthPx * 0.27f).coerceAtLeast(cardWidthPx * 1.45f)
    val riffleArcHeightPx = with(density) { 46.dp.toPx() }
    val splitArcHeightPx = with(density) { 14.dp.toPx() }
    val centerStackStepPx = with(density) { 0.28.dp.toPx() }
    val packetFanPx = with(density) { 0.6.dp.toPx() }
    val centerX = (boardWidthPx - cardWidthPx) * 0.5f
    val centerY = (availHeightPx * 0.36f - cardHeightPx * 0.5f).coerceAtLeast(cardHeightPx * 0.20f)

    var animTimeSec by remember(shuffleGenerationId) { mutableFloatStateOf(0f) }
    var isDealingOut by remember(shuffleGenerationId) { mutableStateOf(false) }
    var dealStartPoses by remember(shuffleGenerationId) { mutableStateOf<Map<Int, CardPose>>(emptyMap()) }
    var finalSlots by remember(shuffleGenerationId) { mutableStateOf<Map<Int, Pair<Offset, Float>>>(emptyMap()) }
    var finalGridCoords by remember(shuffleGenerationId) { mutableStateOf<Map<Int, Pair<Int, Int>>>(emptyMap()) }
    val dealProgress = remember(shuffleGenerationId) { Animatable(0f) }

    LaunchedEffect(shuffleGenerationId, isGeneratingDeal) {
        if (shuffleGenerationId <= 0L) return@LaunchedEffect

        if (isGeneratingDeal) {
            isDealingOut = false
            var lastNanos = 0L
            var lastRiffleStep = -1
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        animTimeSec += dtSec
                        if (animTimeSec >= 0.22f) {
                            val elapsed = animTimeSec - 0.22f
                            val cycleDuration = 0.96f
                            val cycleIdx = (elapsed / cycleDuration).toInt()
                            val cycleT = (elapsed % cycleDuration) / cycleDuration
                            if (cycleT in 0.02f..0.56f) {
                                val tickInCycle = ((cycleT - 0.02f) / 0.06f).toInt().coerceIn(0, 8)
                                val step = cycleIdx * 10 + tickInCycle
                                if (step != lastRiffleStep) {
                                    lastRiffleStep = step
                                    latestHaptics?.shuffleTick()
                                }
                            }
                        }
                    }
                    lastNanos = frameNanos
                }
            }
        } else {
            val curTime = animTimeSec
            val curBoardW = latestBoardWidthPx
            val curWidthPx = latestCardWidthPx
            val curWideOffsetPx = (curBoardW * 0.27f).coerceAtLeast(curWidthPx * 1.45f)
            val curCenterX = (curBoardW - curWidthPx) * 0.5f
            val curCardHeightPx = with(density) { latestCardHeight.toPx() }
            val curAvailHeightPx = with(density) { latestAvailHeight.toPx() }
            val curCenterY = (curAvailHeightPx * 0.36f - curCardHeightPx * 0.5f).coerceAtLeast(curCardHeightPx * 0.20f)

            val snapshots = HashMap<Int, CardPose>(52)
            for (card in deck) {
                val startPos = unshuffledSlots[card.id]?.first ?: Offset.Zero
                snapshots[card.id] = computeGatherRifflePose(
                    cardId = card.id,
                    animTimeSec = curTime,
                    startPos = startPos,
                    centerX = curCenterX,
                    centerY = curCenterY,
                    wideOffsetPx = curWideOffsetPx,
                    riffleArcHeightPx = riffleArcHeightPx,
                    splitArcHeightPx = splitArcHeightPx,
                    centerStackStepPx = centerStackStepPx,
                    packetFanPx = packetFanPx,
                )
            }
            dealStartPoses = snapshots
            val resolvedFinal = latestFinalTableau
            finalSlots = computeCardSlotsPx(
                tableau = resolvedFinal,
                boardWidthPx = curBoardW,
                cardWidthPx = curWidthPx,
                cardHeight = latestCardHeight,
                availableTableauHeight = latestAvailHeight,
                isLandscape = latestIsLandscape,
                density = density,
            )
            finalGridCoords = computeCardGridCoords(resolvedFinal)
            isDealingOut = true

            dealProgress.snapTo(0f)
            val dealTicksJob = launch {
                repeat(4) {
                    latestHaptics?.shuffleTick()
                    delay(60L)
                }
            }
            dealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
            dealTicksJob.cancel()
            latestOnSettleFinished(shuffleGenerationId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        for (card in deck) {
            val fixedZ = if (isDealingOut) {
                finalSlots[card.id]?.second ?: 0f
            } else {
                riffleSlotForCard(card.id).toFloat()
            }

            PlayingCardView(
                card = card,
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .zIndex(fixedZ)
                    .graphicsLayer {
                        if (!isDealingOut) {
                            val startPos = unshuffledSlots[card.id]?.first ?: Offset.Zero
                            val pose = computeGatherRifflePose(
                                cardId = card.id,
                                animTimeSec = animTimeSec,
                                startPos = startPos,
                                centerX = centerX,
                                centerY = centerY,
                                wideOffsetPx = wideOffsetPx,
                                riffleArcHeightPx = riffleArcHeightPx,
                                splitArcHeightPx = splitArcHeightPx,
                                centerStackStepPx = centerStackStepPx,
                                packetFanPx = packetFanPx,
                            )
                            translationX = pose.x
                            translationY = pose.y
                            rotationZ = pose.rotationDeg
                        } else {
                            val p = dealProgress.value.coerceIn(0f, 1f)
                            val (colIdx, rowIdx) = finalGridCoords[card.id] ?: (0 to 0)
                            val stagger = (rowIdx * 0.055f + colIdx * 0.012f).coerceAtMost(0.42f)
                            val localT = ((p - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                            val startPose = dealStartPoses[card.id]
                            val endPos = finalSlots[card.id]?.first ?: Offset.Zero
                            val sx = startPose?.x ?: endPos.x
                            val sy = startPose?.y ?: endPos.y
                            val sRot = startPose?.rotationDeg ?: 0f

                            translationX = sx + (endPos.x - sx) * localT
                            translationY = sy + (endPos.y - sy) * localT
                            rotationZ = sRot * (1f - localT)
                        }
                    },
            )
        }
    }
}
