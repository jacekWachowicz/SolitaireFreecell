package com.solitaire.freecell.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.MiniPlayingCardView
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val OrbitInitialCards = listOf(
    Card(Suit.SPADES, Rank.ACE),
    Card(Suit.HEARTS, Rank.KING),
    Card(Suit.CLUBS, Rank.QUEEN),
    Card(Suit.DIAMONDS, Rank.JACK),
    Card(Suit.SPADES, Rank.TEN),
    Card(Suit.HEARTS, Rank.ACE),
    Card(Suit.CLUBS, Rank.KING),
    Card(Suit.DIAMONDS, Rank.QUEEN),
    Card(Suit.SPADES, Rank.JACK),
    Card(Suit.HEARTS, Rank.NINE),
    Card(Suit.CLUBS, Rank.ACE),
    Card(Suit.DIAMONDS, Rank.KING),
    Card(Suit.SPADES, Rank.QUEEN),
    Card(Suit.HEARTS, Rank.JACK),
    Card(Suit.CLUBS, Rank.EIGHT),
    Card(Suit.DIAMONDS, Rank.ACE),
    Card(Suit.SPADES, Rank.KING),
    Card(Suit.HEARTS, Rank.QUEEN),
    Card(Suit.CLUBS, Rank.JACK),
    Card(Suit.DIAMONDS, Rank.SEVEN),
    Card(Suit.SPADES, Rank.SIX),
    Card(Suit.HEARTS, Rank.TEN),
    Card(Suit.CLUBS, Rank.FIVE),
    Card(Suit.DIAMONDS, Rank.NINE),
)

data class FallingOrbitCard(
    val id: Long,
    val card: Card,
    val cardWidth: Dp,
    val startPos: Offset,
    val startRotationDeg: Float,
    val vxPxPerSec: Float,
    val vyPxPerSec: Float,
    val angularVelDegPerSec: Float,
    val startTimeNanos: Long,
)

@Stable
class HomeOrbitController {
    var orbitPhase by mutableFloatStateOf(0f)
    val slotCards = mutableStateListOf<Card>().apply { addAll(OrbitInitialCards) }
    val fallenSlotIndices = mutableStateListOf<Int>()
    val flipProgressMap = mutableStateMapOf<Int, Float>()
    val fallingCards = mutableStateListOf<FallingOrbitCard>()
    private var nextFallId = 1L

    fun dropCard(
        slotIndex: Int,
        cardWidth: Dp,
        startPosInHome: Offset,
        startRotationDeg: Float,
        density: Density,
        nowNanos: Long,
    ) {
        if (slotIndex in fallenSlotIndices || slotIndex !in slotCards.indices) return
        val card = slotCards[slotIndex]
        fallenSlotIndices.add(slotIndex)
        flipProgressMap.remove(slotIndex)

        val vyPxPerSec = -with(density) { 290.dp.toPx() }
        val vxPxPerSec = with(density) { Random.nextInt(-75, 76).dp.toPx() }
        val spinSign = if (vxPxPerSec >= 0f) 1f else -1f
        val angularVel = spinSign * Random.nextInt(150, 260).toFloat()

        fallingCards.add(
            FallingOrbitCard(
                id = nextFallId++,
                card = card,
                cardWidth = cardWidth,
                startPos = startPosInHome,
                startRotationDeg = startRotationDeg,
                vxPxPerSec = vxPxPerSec,
                vyPxPerSec = vyPxPerSec,
                angularVelDegPerSec = angularVel,
                startTimeNanos = nowNanos,
            ),
        )
    }

    fun pickReplacementCard(slotIndex: Int): Card {
        val targetColor = if (slotIndex % 2 == 0) CardColor.BLACK else CardColor.RED
        val size = slotCards.size
        val current = slotCards.getOrNull(slotIndex)
        val prev = slotCards.getOrNull((slotIndex - 1 + size) % size)
        val next = slotCards.getOrNull((slotIndex + 1) % size)
        val candidates = Card.fullDeck().filter { card ->
            card.color == targetColor && card != current && card != prev && card != next
        }
        val preferred = candidates.filter { it.rank == Rank.ACE || it.rank.value >= Rank.JACK.value }
        return if (preferred.isNotEmpty() && Random.nextFloat() < 0.5f) {
            preferred.random()
        } else {
            candidates.random()
        }
    }
}

@Composable
fun rememberHomeOrbitController(isHomeVisible: Boolean): HomeOrbitController {
    val controller = remember { HomeOrbitController() }

    LaunchedEffect(isHomeVisible) {
        if (!isHomeVisible) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    controller.orbitPhase = (controller.orbitPhase + dtSec / 18f) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    LaunchedEffect(isHomeVisible) {
        if (!isHomeVisible) return@LaunchedEffect
        val flipAnim = Animatable(0f)
        while (isActive) {
            delay(2100L)
            val availableSlots = controller.slotCards.indices.filter { it !in controller.fallenSlotIndices }
            if (availableSlots.isEmpty()) continue
            val targetSlot = availableSlots.random()
            try {
                flipAnim.snapTo(0f)
                flipAnim.animateTo(
                    targetValue = 0.5f,
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                ) {
                    controller.flipProgressMap[targetSlot] = value
                }
                if (targetSlot !in controller.fallenSlotIndices) {
                    controller.slotCards[targetSlot] = controller.pickReplacementCard(targetSlot)
                }
                flipAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                ) {
                    controller.flipProgressMap[targetSlot] = value
                }
            } finally {
                controller.flipProgressMap.remove(targetSlot)
            }
        }
    }

    return controller
}

private fun samplePillPoint(
    distancePx: Float,
    straightPx: Float,
    radiusPx: Float,
): Triple<Float, Float, Float> {
    val semiArc = (PI * radiusPx).toFloat()
    val total = 2f * straightPx + 2f * semiArc
    val d = ((distancePx % total) + total) % total
    val halfS = straightPx * 0.5f

    return when {
        d < straightPx -> {
            Triple(-halfS + d, -radiusPx, 0f)
        }
        d < straightPx + semiArc -> {
            val u = d - straightPx
            val angle = (-PI / 2.0 + u / radiusPx).toFloat()
            val tangentDeg = ((angle + PI / 2.0) * 180.0 / PI).toFloat()
            Triple(halfS + radiusPx * cos(angle), radiusPx * sin(angle), tangentDeg)
        }
        d < 2f * straightPx + semiArc -> {
            val u = d - (straightPx + semiArc)
            Triple(halfS - u, radiusPx, 180f)
        }
        else -> {
            val u = d - (2f * straightPx + semiArc)
            val angle = (PI / 2.0 + u / radiusPx).toFloat()
            val tangentDeg = ((angle + PI / 2.0) * 180.0 / PI).toFloat()
            Triple(-halfS + radiusPx * cos(angle), radiusPx * sin(angle), tangentDeg)
        }
    }
}

@Composable
fun HeroCardOrbitPill(
    controller: HomeOrbitController,
    isLandscape: Boolean,
    homeRootOriginProvider: () -> Offset,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    var pillCenterInRoot by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val cardWidth = if (isLandscape) 20.dp else 27.dp
        val cardHeight = cardWidth / CARD_ASPECT_RATIO
        val pillWidth = if (isLandscape) {
            (maxWidth * 0.56f).coerceIn(248.dp, 324.dp)
        } else {
            (maxWidth - 16.dp).coerceIn(292.dp, 368.dp)
        }
        val pillHeight = if (isLandscape) 96.dp else 136.dp
        val radiusDp = pillHeight * 0.5f
        val straightDp = (pillWidth - pillHeight).coerceAtLeast(0.dp)
        val perimeterDp = straightDp * 2f + (PI.toFloat() * pillHeight.value).dp

        val rawCount = (perimeterDp / (cardWidth + 11.dp)).toInt().coerceIn(14, 24)
        val evenCount = if (rawCount % 2 != 0) rawCount - 1 else rawCount
        val cardCount = evenCount.coerceAtMost(controller.slotCards.size)

        val pillWidthPx = with(density) { pillWidth.toPx() }
        val pillHeightPx = with(density) { pillHeight.toPx() }
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val cardHeightPx = with(density) { cardHeight.toPx() }
        val radiusPx = pillHeightPx * 0.5f
        val straightPx = (pillWidthPx - pillHeightPx).coerceAtLeast(0f)
        val perimeterPx = 2f * straightPx + (2.0 * PI * radiusPx).toFloat()

        val outerWidthDp = pillWidth + cardHeight
        val outerHeightDp = pillHeight + cardHeight
        val outerWidthPx = pillWidthPx + cardHeightPx
        val outerHeightPx = pillHeightPx + cardHeightPx

        Box(
            modifier = Modifier
                .size(width = outerWidthDp, height = outerHeightDp)
                .onGloballyPositioned { coords ->
                    pillCenterInRoot = coords.boundsInRoot().center
                }
                .pointerInput(cardCount, pillWidthPx, pillHeightPx, isLandscape) {
                    detectTapGestures { tapOffset ->
                        val relTap = Offset(
                            x = tapOffset.x - outerWidthPx * 0.5f,
                            y = tapOffset.y - outerHeightPx * 0.5f,
                        )
                        val maxHitDist = maxOf(cardWidthPx, cardHeightPx) * 0.72f
                        var bestIndex = -1
                        var bestDist = maxHitDist
                        var bestPoint = Triple(0f, 0f, 0f)
                        val currentPhase = controller.orbitPhase

                        for (index in 0 until cardCount) {
                            if (index in controller.fallenSlotIndices) continue
                            val baseDistancePx = (index.toFloat() / cardCount.toFloat()) * perimeterPx
                            val pt = samplePillPoint(
                                distancePx = baseDistancePx + currentPhase * perimeterPx,
                                straightPx = straightPx,
                                radiusPx = radiusPx,
                            )
                            val d = hypot(relTap.x - pt.first, relTap.y - pt.second)
                            if (d < bestDist) {
                                bestDist = d
                                bestIndex = index
                                bestPoint = pt
                            }
                        }

                        if (bestIndex >= 0) {
                            val startPosInHome =
                                (pillCenterInRoot + Offset(bestPoint.first, bestPoint.second)) -
                                    homeRootOriginProvider()
                            controller.dropCard(
                                slotIndex = bestIndex,
                                cardWidth = cardWidth,
                                startPosInHome = startPosInHome,
                                startRotationDeg = bestPoint.third,
                                density = density,
                                nowNanos = System.nanoTime(),
                            )
                        }
                    }
                }
                .drawBehind {
                    drawRoundRect(
                        color = colors.onBackground.copy(alpha = if (isDark) 0.10f else 0.08f),
                        topLeft = Offset(
                            x = (size.width - pillWidthPx) * 0.5f,
                            y = (size.height - pillHeightPx) * 0.5f,
                        ),
                        size = Size(pillWidthPx, pillHeightPx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            for (index in 0 until cardCount) {
                if (index in controller.fallenSlotIndices) continue
                val card = controller.slotCards[index]
                val baseDistancePx = (index.toFloat() / cardCount.toFloat()) * perimeterPx

                MiniPlayingCardView(
                    card = card,
                    cardWidth = cardWidth,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            val distPx = baseDistancePx + controller.orbitPhase * perimeterPx
                            val (xPx, yPx, tangentDeg) = samplePillPoint(
                                distancePx = distPx,
                                straightPx = straightPx,
                                radiusPx = radiusPx,
                            )
                            val flip = controller.flipProgressMap[index]
                            val flipScaleX = if (flip != null) abs(1f - 2f * flip) else 1f
                            val flipAlpha = if (flip != null) 0.25f + 0.75f * flipScaleX else 1f

                            translationX = xPx
                            translationY = yPx
                            rotationZ = tangentDeg
                            scaleX = flipScaleX.coerceAtLeast(0.02f)
                            alpha = flipAlpha
                        },
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(
                        horizontal = radiusDp * 0.62f,
                        vertical = if (isLandscape) 14.dp else 18.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
fun FallingOrbitCardsOverlay(
    controller: HomeOrbitController,
    screenHeightPx: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val gravityPx = with(density) { 2100.dp.toPx() }
    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }
    val hasFallingCards = controller.fallingCards.isNotEmpty()

    LaunchedEffect(hasFallingCards) {
        if (!hasFallingCards) return@LaunchedEffect
        while (isActive && controller.fallingCards.isNotEmpty()) {
            withFrameNanos { now ->
                frameNanos = now
                controller.fallingCards.removeAll { falling ->
                    val t = ((now - falling.startTimeNanos) / 1_000_000_000f).coerceAtLeast(0f)
                    val cardHeightPx = with(density) { (falling.cardWidth / CARD_ASPECT_RATIO).toPx() }
                    val centerY = falling.startPos.y + falling.vyPxPerSec * t + 0.5f * gravityPx * t * t
                    centerY > screenHeightPx + cardHeightPx * 2f
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        for (falling in controller.fallingCards) {
            key(falling.id) {
                val cardWidthPx = with(density) { falling.cardWidth.toPx() }
                val cardHeightPx = cardWidthPx / CARD_ASPECT_RATIO
                MiniPlayingCardView(
                    card = falling.card,
                    cardWidth = falling.cardWidth,
                    modifier = Modifier.graphicsLayer {
                        val t = ((frameNanos - falling.startTimeNanos) / 1_000_000_000f).coerceAtLeast(0f)
                        val centerX = falling.startPos.x + falling.vxPxPerSec * t
                        val centerY = falling.startPos.y + falling.vyPxPerSec * t + 0.5f * gravityPx * t * t
                        translationX = centerX - cardWidthPx * 0.5f
                        translationY = centerY - cardHeightPx * 0.5f
                        rotationZ = falling.startRotationDeg + falling.angularVelDegPerSec * t
                    },
                )
            }
        }
    }
}
