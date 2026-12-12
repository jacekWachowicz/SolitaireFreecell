package com.solitaire.freecell.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BouncingCard(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val isRed: Boolean,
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
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var frameTick by remember { mutableLongStateOf(0L) }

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

    val bouncingCards = remember { mutableListOf<BouncingCard>() }
    val particles = remember { mutableListOf<ConfettiParticle>() }

    LaunchedEffect(Unit) {
        val random = Random(System.currentTimeMillis())
        var lastNanos = 0L
        var elapsedSec = 0f
        var cardsLaunched = 0
        var nextCardLaunchSec = 0f
        var fireworksLaunched = 0
        var initialized = false

        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                elapsedSec += dt
                frameTick = nanos

                if (!initialized) {
                    initialized = true
                }

                // Launch bouncing cascade cards from the 4 foundations
                if (cardsLaunched < 20 && elapsedSec >= nextCardLaunchSec) {
                    val slot = cardsLaunched % 4
                    bouncingCards += BouncingCard(
                        x = 0.54f + slot * 0.11f,
                        y = 0.14f,
                        vx = (if (slot % 2 == 0) -1f else 1f) * (0.28f + random.nextFloat() * 0.25f) *
                            (if (random.nextBoolean()) 1f else -1f),
                        vy = -0.18f - random.nextFloat() * 0.15f,
                        isRed = slot % 2 == 1,
                    )
                    cardsLaunched++
                    nextCardLaunchSec += 0.11f
                }

                // Launch 4 firework bursts in upper playfield
                val burstTimes = floatArrayOf(0.02f, 0.35f, 0.72f, 1.15f)
                if (fireworksLaunched < burstTimes.size && elapsedSec >= burstTimes[fireworksLaunched]) {
                    val cx = 0.18f + random.nextFloat() * 0.64f
                    val cy = 0.18f + random.nextFloat() * 0.26f
                    val burstColor = confettiColors[fireworksLaunched % confettiColors.size]
                    repeat(28) { idx ->
                        val angle = (idx / 28f) * (2f * Math.PI.toFloat()) + random.nextFloat() * 0.2f
                        val speed = 0.18f + random.nextFloat() * 0.32f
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
                    repeat(18) {
                        particles += ConfettiParticle(
                            x = random.nextFloat(),
                            y = -0.02f,
                            vx = (random.nextFloat() - 0.5f) * 0.12f,
                            vy = 0.18f + random.nextFloat() * 0.22f,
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

                // Update bouncing cards (normalized coordinates 0..1)
                val gravity = 1.45f
                bouncingCards.forEach { card ->
                    card.trail.add(Offset(card.x, card.y))
                    if (card.trail.size > 14) {
                        card.trail.removeAt(0)
                    }
                    card.vy += gravity * dt
                    card.x += card.vx * dt
                    card.y += card.vy * dt
                    if (card.y > 0.88f) {
                        card.y = 0.88f
                        card.vy = -kotlin.math.abs(card.vy) * 0.78f
                    }
                }
                bouncingCards.removeAll { it.x < -0.25f || it.x > 1.25f }

                // Update particles
                particles.forEach { p ->
                    p.vy += (if (p.isSpark) 0.55f else 0.12f) * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.rotation += p.vRot * dt
                    p.life -= (if (p.isSpark) 0.72f else 0.24f) * dt
                }
                particles.removeAll { it.life <= 0f || it.y > 1.1f }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Canvas invalidates each animation frame
        if (frameTick == -1L) return@Canvas

        val w = size.width
        val h = size.height
        val cardW = (w / 9.2f).coerceIn(with(density) { 38.dp.toPx() }, with(density) { 74.dp.toPx() })
        val cardH = cardW / CARD_ASPECT_RATIO
        val radius = with(density) { 7.dp.toPx() }
        val borderColor = Color(0xFFCAD2CC)

        // Draw bouncing card trails & heads
        bouncingCards.forEach { card ->
            card.trail.forEachIndexed { idx, pos ->
                val alpha = ((idx + 1).toFloat() / (card.trail.size + 1)) * 0.45f
                val tl = Offset(pos.x * w, pos.y * h)
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = tl,
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }

            val topLeft = Offset(card.x * w, card.y * h)
            drawRoundRect(
                color = Color.White,
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(radius, radius),
            )
            drawRoundRect(
                color = borderColor,
                topLeft = topLeft,
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 2f),
            )
            drawCircle(
                color = if (card.isRed) Color(0xFFC62828) else Color(0xFF1A1E24),
                radius = cardW * 0.16f,
                center = Offset(topLeft.x + cardW * 0.5f, topLeft.y + cardH * 0.5f),
            )
        }

        // Draw fireworks & confetti particles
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
