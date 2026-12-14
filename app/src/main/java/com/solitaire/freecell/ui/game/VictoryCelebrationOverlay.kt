package com.solitaire.freecell.ui.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.CARD_CORNER_RADIUS
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val palette = LocalSolitaireCardPalette.current
    var frameTick by remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var trailBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var trailCanvas by remember { mutableStateOf<AndroidCanvas?>(null) }

    val latestOnCardLaunched by rememberUpdatedState(onCardLaunched)
    val latestOnAllCardsFinished by rememberUpdatedState(onAllCardsFinished)
    val latestOnSkip by rememberUpdatedState(onSkip)

    // Snapshot initial 4 piles at victory so each slot launches from King -> Ace
    val frozenPiles = remember(foundations) {
        foundations.map { it.toList() }
    }

    val courtBitmaps = remember(context) {
        mapOf(
            (Rank.KING to Suit.HEARTS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_king_red),
            (Rank.KING to Suit.DIAMONDS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_king_diamonds),
            (Rank.KING to Suit.SPADES) to BitmapFactory.decodeResource(context.resources, R.drawable.court_king_black),
            (Rank.KING to Suit.CLUBS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_king_clubs),
            (Rank.QUEEN to Suit.HEARTS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_queen_red),
            (Rank.QUEEN to Suit.DIAMONDS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_queen_diamonds),
            (Rank.QUEEN to Suit.SPADES) to BitmapFactory.decodeResource(context.resources, R.drawable.court_queen_black),
            (Rank.QUEEN to Suit.CLUBS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_queen_clubs),
            (Rank.JACK to Suit.HEARTS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_jack_red),
            (Rank.JACK to Suit.DIAMONDS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_jack_diamonds),
            (Rank.JACK to Suit.SPADES) to BitmapFactory.decodeResource(context.resources, R.drawable.court_jack_black),
            (Rank.JACK to Suit.CLUBS) to BitmapFactory.decodeResource(context.resources, R.drawable.court_jack_clubs),
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            trailBitmap?.recycle()
            trailBitmap = null
            trailCanvas = null
            courtBitmaps.values.forEach { it?.recycle() }
        }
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

    // Reusable Android paints & paths for high-speed offscreen card stamping
    val stampResources = remember { StampDrawResources() }
    val isDarkCardFace =
        (palette.cardFace.red * 0.299f + palette.cardFace.green * 0.587f + palette.cardFace.blue * 0.114f) < 0.35f
    stampResources.cardFillPaint.color = palette.cardFace.toArgb()
    stampResources.cardBorderPaint.color = if (isDarkCardFace) {
        palette.cardBorder.toArgb()
    } else {
        android.graphics.Color.rgb(38, 43, 50)
    }
    stampResources.redPaint.color = palette.cardRed.toArgb()
    stampResources.blackPaint.color = palette.cardBlack.toArgb()
    stampResources.useLightShadowOnBlackEmoji = isDarkCardFace

    LaunchedEffect(frozenPiles) {
        val random = Random(System.currentTimeMillis())
        val launchedFromSlot = IntArray(4) { 0 }
        var totalLaunched = 0
        val totalCards = frozenPiles.sumOf { it.size }
        var slotCursor = 0
        var lastNanos = 0L
        var elapsedSec = 0f
        var accumulatorSec = 0f
        var nextLaunchSec = 0.05f
        var fireworksLaunched = 0
        var allLaunchedAtSec: Float? = null
        var finishedReported = false
        val fixedStep = 1f / 60f

        while (!finishedReported) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                accumulatorSec += dt
                frameTick = nanos

                val w = canvasSize.width.toFloat().coerceAtLeast(1080f)
                val h = canvasSize.height.toFloat().coerceAtLeast(2000f)
                val cardW = cardWidthPx.coerceAtLeast(with(density) { 42.dp.toPx() })
                val cardH = (cardW / CARD_ASPECT_RATIO).coerceAtLeast(cardHeightPx)
                val cornerRadiusPx = with(density) { CARD_CORNER_RADIUS.toPx() }
                val borderStrokePx = with(density) { 1.1.dp.toPx() }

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
                            ?: Offset(w * 0.45f + pickedSlot * (cardW + 12f), 180f)

                        val dir = when {
                            pickedSlot == 0 -> -1f
                            pickedSlot == 1 -> if (random.nextFloat() < 0.78f) -1f else 1f
                            pickedSlot == 2 -> if (random.nextFloat() < 0.65f) -1f else 1f
                            else -> if (random.nextFloat() < 0.50f) -1f else 1f
                        }
                        val scaleX = w / 1080f
                        val scaleY = h / 2000f
                        bouncingCards += BouncingRealCard(
                            card = card,
                            x = slotOrigin.x,
                            y = slotOrigin.y,
                            vx = dir * (240f + random.nextFloat() * 320f) * scaleX,
                            vy = (-80f - random.nextFloat() * 340f) * scaleY,
                        )
                        nextLaunchSec = elapsedSec + 0.115f
                        if (totalLaunched == totalCards) {
                            allLaunchedAtSec = elapsedSec
                        }
                    }
                }

                // Periodic firework bursts during the cascade
                val burstTimes = floatArrayOf(0.05f, 0.90f, 1.85f, 2.90f, 4.10f, 5.40f)
                if (fireworksLaunched < burstTimes.size && elapsedSec >= burstTimes[fireworksLaunched]) {
                    val cx = 0.16f + random.nextFloat() * 0.68f
                    val cy = 0.16f + random.nextFloat() * 0.28f
                    val burstColor = confettiColors[fireworksLaunched % confettiColors.size]
                    repeat(24) { idx ->
                        val angle = (idx / 24f) * (2f * Math.PI.toFloat()) + random.nextFloat() * 0.2f
                        val speed = 0.18f + random.nextFloat() * 0.28f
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

                // Fixed-timestep 60Hz card physics + persistent offscreen stamping
                val gravity = 2300f * (h / 2000f)
                val maxCardY = (h - cardH).coerceAtLeast(320f)
                val stampTarget = trailCanvas

                while (accumulatorSec >= fixedStep) {
                    accumulatorSec -= fixedStep
                    bouncingCards.forEach { b ->
                        b.vy += gravity * fixedStep
                        b.x += b.vx * fixedStep
                        b.y += b.vy * fixedStep
                        if (b.y > maxCardY) {
                            b.y = maxCardY
                            b.vy = -abs(b.vy) * 0.82f
                        }
                        if (stampTarget != null) {
                            drawStampedCard(
                                canvas = stampTarget,
                                res = stampResources,
                                card = b.card,
                                left = b.x,
                                top = b.y,
                                cardW = cardW,
                                cardH = cardH,
                                cornerRadiusPx = cornerRadiusPx,
                                borderStrokePx = borderStrokePx,
                                courtBitmap = courtBitmaps[b.card.rank to b.card.suit],
                            )
                        }
                    }
                    bouncingCards.removeAll { it.x < -cardW * 1.4f || it.x > w + cardW * 1.4f }
                }

                // Update confetti/fireworks particles (normalized 0..1)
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
                    (bouncingCards.isEmpty() || elapsedSec - doneLaunchSec >= 2.5f)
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
            .onSizeChanged { newSize ->
                canvasSize = newSize
                if (newSize.width > 0 && newSize.height > 0 &&
                    (trailBitmap?.width != newSize.width || trailBitmap?.height != newSize.height)
                ) {
                    trailBitmap?.recycle()
                    val bmp = Bitmap.createBitmap(newSize.width, newSize.height, Bitmap.Config.ARGB_8888)
                    trailBitmap = bmp
                    trailCanvas = AndroidCanvas(bmp)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    latestOnSkip()
                }
            },
    ) {
        if (frameTick == -1L) return@Canvas

        // Draw persistent classic Solitaire card waterfall buffer
        val persistentBmp = trailBitmap
        if (persistentBmp != null && !persistentBmp.isRecycled) {
            drawContext.canvas.nativeCanvas.drawBitmap(persistentBmp, 0f, 0f, null)
        }

        // Fireworks & confetti particles layered cleanly on top
        val w = size.width
        val h = size.height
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

private class StampDrawResources {
    val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(255, 254, 250)
        style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(38, 43, 50)
        style = Paint.Style.STROKE
    }
    val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(220, 27, 36)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }
    val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(20, 24, 32)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }
    val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    var useLightShadowOnBlackEmoji: Boolean = false
    val cardRect = RectF()
    val clipPath = AndroidPath()
    val suitPath = AndroidPath()
    val srcRect = Rect()
    val dstRect = RectF()
}

private fun drawStampedCard(
    canvas: AndroidCanvas,
    res: StampDrawResources,
    card: Card,
    left: Float,
    top: Float,
    cardW: Float,
    cardH: Float,
    cornerRadiusPx: Float,
    borderStrokePx: Float,
    courtBitmap: Bitmap?,
) {
    res.cardRect.set(left, top, left + cardW, top + cardH)
    res.cardBorderPaint.strokeWidth = borderStrokePx

    // Opaque card face + sharp classic Solitaire dark outline for unmistakable accordion trails
    canvas.drawRoundRect(res.cardRect, cornerRadiusPx, cornerRadiusPx, res.cardFillPaint)

    val isRed = card.color == CardColor.RED
    val textPaint = (if (isRed) res.redPaint else res.blackPaint).apply {
        textSize = cardW * 0.25f
    }

    val padX = cardW * 0.095f
    val padY = cardW * 0.275f
    canvas.drawText(card.rank.label, left + padX, top + padY, textPaint)

    // Header suit emoji (top-right)
    res.emojiPaint.textSize = cardW * 0.21f
    if (!isRed && res.useLightShadowOnBlackEmoji) {
        res.emojiPaint.setShadowLayer(4f, 0f, 0f, android.graphics.Color.argb(145, 255, 255, 255))
    } else {
        res.emojiPaint.clearShadowLayer()
    }
    val headerEmojiY = top + padY - cardW * 0.01f
    canvas.drawText(card.suit.emoji, left + cardW - padX - cardW * 0.11f, headerEmojiY, res.emojiPaint)

    // Court artwork flush to bottom edge, or enlarged center suit emoji
    if (courtBitmap != null && !courtBitmap.isRecycled) {
        res.clipPath.reset()
        res.clipPath.addRoundRect(res.cardRect, cornerRadiusPx, cornerRadiusPx, AndroidPath.Direction.CW)
        val saveCount = canvas.save()
        canvas.clipPath(res.clipPath)

        val areaTop = top + cardH * 0.23f
        val areaBottom = top + cardH
        val areaLeft = left + cardW * 0.02f
        val areaRight = left + cardW * 0.98f
        val areaW = areaRight - areaLeft
        val areaH = areaBottom - areaTop
        val imgAspect = courtBitmap.width.toFloat() / courtBitmap.height.toFloat().coerceAtLeast(1f)
        val targetW: Float
        val targetH: Float
        if (areaW / areaH > imgAspect) {
            targetH = areaH
            targetW = targetH * imgAspect
        } else {
            targetW = areaW
            targetH = targetW / imgAspect
        }
        val dstLeft = areaLeft + (areaW - targetW) * 0.5f
        val dstTop = areaBottom - targetH
        res.srcRect.set(0, 0, courtBitmap.width, courtBitmap.height)
        res.dstRect.set(dstLeft, dstTop, dstLeft + targetW, areaBottom)
        canvas.drawBitmap(courtBitmap, res.srcRect, res.dstRect, res.bitmapPaint)
        canvas.restoreToCount(saveCount)
    } else {
        val centerSize = if (card.rank == Rank.ACE) cardW * 0.62f else cardW * 0.52f
        res.emojiPaint.textSize = centerSize
        val metrics = res.emojiPaint.fontMetrics
        val baselineOffset = -(metrics.ascent + metrics.descent) * 0.5f
        canvas.drawText(
            card.suit.emoji,
            left + cardW * 0.5f,
            top + cardH * 0.635f + baselineOffset,
            res.emojiPaint,
        )
    }

    canvas.drawRoundRect(res.cardRect, cornerRadiusPx, cornerRadiusPx, res.cardBorderPaint)
}
