package com.solitaire.freecell.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.CARD_CORNER_RADIUS
import com.solitaire.freecell.ui.components.drawSuitPath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BouncingRealCard(
    val card: Card,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val trail: MutableList<Offset> = mutableListOf(),
)

private data class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    var vRot: Float,
    val size: Float,
    val color: Color,
    var life: Float = 1f,
    val isSpark: Boolean,
)

@Composable
fun VictoryCelebrationOverlay(
    foundations: List<List<Card>>,
    foundationTopLeftsInRoot: List<Offset>,
    overlayOriginInRoot: Offset,
    cardWidthPx: Float,
    cardHeightPx: Float,
    onCardLaunched: (foundationIndex: Int) -> Unit,
    onAllCardsFinished: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var frameTick by remember { mutableLongStateOf(0L) }
    val latestOnCardLaunched by rememberUpdatedState(onCardLaunched)
    val latestOnAllCardsFinished by rememberUpdatedState(onAllCardsFinished)
    val latestOnSkip by rememberUpdatedState(onSkip)

    // Snapshot initial 4 piles at victory so each slot launches from King -> Ace
    val frozenPiles = remember(foundations) {
        foundations.map { it.toList() }
    }

    val confettiColors = remember {
        listOf(
            Color(0xFFF5C542),
            Color(0xFF4CAF50),
            Color(0xFF29B6F6),
            Color(0xFFEF5350),
            Color(0xFFAB47BC),
            Color(0xFFFFA726),
        )
    }

    val bouncingCards = remember { mutableListOf<BouncingRealCard>() }
    val particles = remember { mutableListOf<ConfettiParticle>() }

    val redPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFC62828).toArgb()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
    }
    val blackPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF1A1E24).toArgb()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
    }

    LaunchedEffect(frozenPiles) {
        val random = Random(System.currentTimeMillis())
        val launchedFromSlot = IntArray(4) { 0 }
        var totalLaunched = 0
        val totalCards = frozenPiles.sumOf { it.size }
        var slotCursor = 0
        var lastNanos = 0L
        var elapsedSec = 0f
        var nextLaunchSec = 0.05f
        var fireworksLaunched = 0
        var allLaunchedAtSec: Float? = null
        var finishedReported = false

        while (!finishedReported) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                elapsedSec += dt
                frameTick = nanos

                // Launch real cards sequentially from King down to Ace across the 4 foundations
                if (totalLaunched < totalCards && elapsedSec >= nextLaunchSec) {
                    var pickedSlot = -1
                    for (attempt in 0 until 4) {
                        val candidate = (slotCursor + attempt) % 4
                        if (launchedFromSlot[candidate] < frozenPiles.getOrElse(candidate) { emptyList() }.size) {
                            pickedSlot = candidate
                            break
                        }
                    }
                    if (pickedSlot != -1) {
                        val pile = frozenPiles[pickedSlot]
                        val cardIndex = pile.lastIndex - launchedFromSlot[pickedSlot]
                        val card = pile[cardIndex]
                        launchedFromSlot[pickedSlot]++
                        totalLaunched++
                        slotCursor = (pickedSlot + 1) % 4
                        latestOnCardLaunched(pickedSlot)

                        val slotOrigin = foundationTopLeftsInRoot.getOrNull(pickedSlot)
                            ?.minus(overlayOriginInRoot)
                            ?: Offset(400f + pickedSlot * 120f, 180f)

                        val dir = if (pickedSlot <= 1) -1f else if (random.nextFloat() < 0.72f) -1f else 1f
                        bouncingCards += BouncingRealCard(
                            card = card,
                            x = slotOrigin.x,
                            y = slotOrigin.y,
                            vx = dir * (220f + random.nextFloat() * 340f),
                            vy = -120f - random.nextFloat() * 240f,
                        )
                        nextLaunchSec = elapsedSec + 0.068f
                        if (totalLaunched == totalCards) {
                            allLaunchedAtSec = elapsedSec
                        }
                    }
                }

                // Periodic firework bursts during the cascade
                val burstTimes = floatArrayOf(0.05f, 0.70f, 1.50f, 2.35f, 3.20f)
                if (fireworksLaunched < burstTimes.size && elapsedSec >= burstTimes[fireworksLaunched]) {
                    val cx = 0.16f + random.nextFloat() * 0.68f
                    val cy = 0.18f + random.nextFloat() * 0.30f
                    val burstColor = confettiColors[fireworksLaunched % confettiColors.size]
                    repeat(26) { idx ->
                        val angle = (idx / 26f) * (2f * Math.PI.toFloat()) + random.nextFloat() * 0.2f
                        val speed = 0.18f + random.nextFloat() * 0.30f
                        particles += ConfettiParticle(
                            x = cx,
                            y = cy,
                            vx = cos(angle) * speed,
                            vy = sin(angle) * speed - 0.08f,
                            rotation = random.nextFloat() * 360f,
                            vRot = (random.nextFloat() - 0.5f) * 320f,
                            size = 6f + random.nextFloat() * 5f,
                            color = if (idx % 3 == 0) Color.White else burstColor,
                            life = 1f,
                            isSpark = true,
                        )
                    }
                    repeat(20) {
                        particles += ConfettiParticle(
                            x = random.nextFloat(),
                            y = -0.02f,
                            vx = (random.nextFloat() - 0.5f) * 0.12f,
                            vy = 0.16f + random.nextFloat() * 0.22f,
                            rotation = random.nextFloat() * 360f,
                            vRot = (random.nextFloat() - 0.5f) * 260f,
                            size = 8f + random.nextFloat() * 6f,
                            color = confettiColors[random.nextInt(confettiColors.size)],
                            life = 1f,
                            isSpark = false,
                        )
                    }
                    fireworksLaunched++
                }

                // Update bouncing card physics (pixel space)
                val gravity = 2400f
                val floorY = 2200f // clamped dynamically in draw, or use estimated floor
                bouncingCards.forEach { b ->
                    b.trail.add(Offset(b.x, b.y))
                    if (b.trail.size > 10) {
                        b.trail.removeAt(0)
                    }
                    b.vy += gravity * dt
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                    val maxCardY = (lastCanvasHeightPx - cardHeightPx * 1.05f).coerceAtLeast(400f)
                    if (b.y > maxCardY) {
                        b.y = maxCardY
                        b.vy = -abs(b.vy) * 0.78f
                    }
                }
                val maxW = lastCanvasWidthPx.coerceAtLeast(1080f)
                bouncingCards.removeAll { it.x < -cardWidthPx * 1.5f || it.x > maxW + cardWidthPx * 1.5f }

                // Update confetti/fireworks (normalized 0..1)
                particles.forEach { p ->
                    p.vy += (if (p.isSpark) 0.55f else 0.14f) * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.rotation += p.vRot * dt
                    p.life -= (if (p.isSpark) 0.70f else 0.22f) * dt
                }
                particles.removeAll { it.life <= 0f || it.y > 1.1f }

                val doneLaunchSec = allLaunchedAtSec
                if (doneLaunchSec != null &&
                    (bouncingCards.isEmpty() || elapsedSec - doneLaunchSec >= 2.2f)
                ) {
                    finishedReported = true
                    latestOnAllCardsFinished()
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    latestOnSkip()
                }
            },
    ) {
        if (frameTick == -1L) return@Canvas
        lastCanvasWidthPx = size.width
        lastCanvasHeightPx = size.height

        val w = size.width
        val h = size.height
        val cardW = cardWidthPx.coerceAtLeast(with(density) { 40.dp.toPx() })
        val cardH = (cardW / CARD_ASPECT_RATIO).coerceAtLeast(cardHeightPx)
        val radius = with(density) { CARD_CORNER_RADIUS.toPx() }
        val borderColor = Color(0xFFC8D0CA)
        val strokeW = with(density) { 0.9.dp.toPx() }

        redPaint.textSize = cardW * 0.23f
        blackPaint.textSize = cardW * 0.23f
        val padX = cardW * 0.10f
        val padY = cardW * 0.26f

        bouncingCards.forEach { b ->
            b.trail.forEachIndexed { idx, pos ->
                val alpha = ((idx + 1).toFloat() / (b.trail.size + 1)) * 0.35f
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = pos,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }

            val topLeft = Offset(b.x, b.y)
            drawRoundRect(
                color = Color(0xFFFFFEFA),
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(radius, radius),
            )
            drawRoundRect(
                color = borderColor,
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = strokeW),
            )

            val suitColor = if (b.card.color == CardColor.RED) Color(0xFFC62828) else Color(0xFF1A1E24)
            val paint = if (b.card.color == CardColor.RED) redPaint else blackPaint
            drawContext.canvas.nativeCanvas.drawText(
                b.card.rank.label,
                topLeft.x + padX,
                topLeft.y + padY,
                paint,
            )

            // Header suit icon
            drawSuitPath(
                suit = b.card.suit,
                center = Offset(topLeft.x + cardW - padX - cardW * 0.09f, topLeft.y + padY - cardW * 0.075f),
                pipSize = cardW * 0.18f,
                color = suitColor,
            )

            // Lower-half center suit emblem
            val centerPipSize = if (b.card.rank.value >= Rank.JACK.value) cardW * 0.44f else cardW * 0.52f
            drawSuitPath(
                suit = b.card.suit,
                center = Offset(topLeft.x + cardW * 0.5f, topLeft.y + cardH * 0.62f),
                pipSize = centerPipSize,
                color = suitColor,
            )
        }

        // Fireworks & confetti particles
        particles.forEach { p ->
            val px = p.x * w
            val py = p.y * h
            val alpha = p.life.coerceIn(0f, 1f)
            if (p.isSpark) {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * 0.65f,
                    center = Offset(px, py),
                )
            } else {
                rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - p.size * 0.6f, py - p.size * 0.35f),
                        size = Size(p.size * 1.2f, p.size * 0.7f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
        }
    }
}

private var lastCanvasWidthPx: Float = 1080f
private var lastCanvasHeightPx: Float = 2200f
