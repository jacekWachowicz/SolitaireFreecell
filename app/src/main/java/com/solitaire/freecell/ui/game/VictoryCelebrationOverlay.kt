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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class VictoryAnimationStyle {
    CLASSIC_WATERFALL,
    FIREWORKS,
    BUTTERFLIES,
}

private data class BouncingRealCard(
    val card: Card,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
)

private data class FireworkCard(
    val card: Card,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    val highlightDur: Float,
    val flightDur: Float,
    val spinDegPerSec: Float,
    val glowColor: Color,
    var age: Float = 0f,
    var sparkEmitAccum: Float = 0f,
)

private data class ButterflyPair(
    val leftCard: Card,
    val rightCard: Card,
    val leftStart: Offset,
    val rightStart: Offset,
    val hoverTarget: Offset,
    val escapeTarget: Offset,
    val pairDur: Float,
    val flyInDur: Float,
    val hoverDur: Float,
    val escapeDur: Float,
    val flapFreq: Float,
    val swayAmp: Float,
    val swayPhase: Float,
    val glowColor: Color,
    var age: Float = 0f,
    var dustAccum: Float = 0f,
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
    val decayRate: Float = 0.70f,
    val isSpark: Boolean = true,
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

    // Snapshot initial 4 piles at victory and randomly pick one of 3 victory animations
    val frozenPiles = remember(foundations) {
        foundations.map { it.toList() }
    }
    val animationStyle = remember(frozenPiles) {
        VictoryAnimationStyle.entries.random()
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

    val celebrationColors = remember {
        listOf(
            Color(0xFFF5C542),
            Color(0xFF4CAF50),
            Color(0xFF29B6F6),
            Color(0xFFEF5350),
            Color(0xFFAB47BC),
            Color(0xFFFFA726),
        )
    }

    val bouncingCards = remember(frozenPiles) { mutableListOf<BouncingRealCard>() }
    val fireworkCards = remember(frozenPiles) { mutableListOf<FireworkCard>() }
    val butterflyPairs = remember(frozenPiles) { mutableListOf<ButterflyPair>() }
    val particles = remember(frozenPiles) { mutableListOf<ConfettiParticle>() }

    // Reusable Android paints & paths for high-speed offscreen / frame card drawing
    val stampResources = remember { StampDrawResources() }
    val glowPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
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

    LaunchedEffect(frozenPiles, animationStyle) {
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

        fun pickNextCardFromFoundations(): Pair<Int, Card>? {
            var pickedSlot = -1
            for (attempt in 0 until 4) {
                val candidate = (slotCursor + attempt) % 4
                if (launchedFromSlot[candidate] < frozenPiles.getOrElse(candidate) { emptyList() }.size) {
                    pickedSlot = candidate
                    break
                }
            }
            if (pickedSlot == -1) return null
            val pile = frozenPiles[pickedSlot]
            val cardIndex = pile.lastIndex - launchedFromSlot[pickedSlot]
            val card = pile[cardIndex]
            launchedFromSlot[pickedSlot]++
            totalLaunched++
            slotCursor = (pickedSlot + 1) % 4
            latestOnCardLaunched(pickedSlot)
            return pickedSlot to card
        }

        fun slotOriginFor(pickedSlot: Int, w: Float, cardW: Float): Offset =
            foundationTopLeftsInRoot.getOrNull(pickedSlot)
                ?.minus(overlayOriginInRoot)
                ?: Offset(w * 0.45f + pickedSlot * (cardW + 12f), 180f)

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

                when (animationStyle) {
                    VictoryAnimationStyle.CLASSIC_WATERFALL -> {
                        if (totalLaunched < totalCards && elapsedSec >= nextLaunchSec) {
                            pickNextCardFromFoundations()?.let { (pickedSlot, card) ->
                                val slotOrigin = slotOriginFor(pickedSlot, w, cardW)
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

                        val burstTimes = floatArrayOf(0.05f, 0.90f, 1.85f, 2.90f, 4.10f, 5.40f)
                        if (fireworksLaunched < burstTimes.size && elapsedSec >= burstTimes[fireworksLaunched]) {
                            val cx = 0.16f + random.nextFloat() * 0.68f
                            val cy = 0.16f + random.nextFloat() * 0.28f
                            val burstColor = celebrationColors[fireworksLaunched % celebrationColors.size]
                            repeat(24) { idx ->
                                val angle = (idx / 24f) * (2f * PI.toFloat()) + random.nextFloat() * 0.2f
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
                                    decayRate = 0.70f,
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
                                    color = celebrationColors[random.nextInt(celebrationColors.size)],
                                    life = 1f,
                                    decayRate = 0.22f,
                                    isSpark = false,
                                )
                            }
                            fireworksLaunched++
                        }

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
                    }

                    VictoryAnimationStyle.FIREWORKS -> {
                        if (totalLaunched < totalCards && elapsedSec >= nextLaunchSec) {
                            pickNextCardFromFoundations()?.let { (pickedSlot, card) ->
                                val slotOrigin = slotOriginFor(pickedSlot, w, cardW)
                                val targetX = w * (0.12f + random.nextFloat() * 0.76f)
                                val targetY = h * (0.16f + random.nextFloat() * 0.56f)
                                val spinSign = if (random.nextBoolean()) 1f else -1f
                                val glowColor = celebrationColors[totalLaunched % celebrationColors.size]
                                fireworkCards += FireworkCard(
                                    card = card,
                                    startX = slotOrigin.x + cardW * 0.5f,
                                    startY = slotOrigin.y + cardH * 0.5f,
                                    targetX = targetX,
                                    targetY = targetY,
                                    highlightDur = 0.14f,
                                    flightDur = 0.48f + random.nextFloat() * 0.16f,
                                    spinDegPerSec = spinSign * (540f + random.nextFloat() * 260f),
                                    glowColor = glowColor,
                                )
                                nextLaunchSec = elapsedSec + 0.125f
                                if (totalLaunched == totalCards) {
                                    allLaunchedAtSec = elapsedSec
                                }
                            }
                        }

                        val iterator = fireworkCards.iterator()
                        while (iterator.hasNext()) {
                            val fw = iterator.next()
                            fw.age += dt
                            val totalLife = fw.highlightDur + fw.flightDur
                            if (fw.age >= fw.highlightDur && fw.age < totalLife) {
                                fw.sparkEmitAccum += dt
                                if (fw.sparkEmitAccum >= 0.045f) {
                                    fw.sparkEmitAccum = 0f
                                    val t = ((fw.age - fw.highlightDur) / fw.flightDur).coerceIn(0f, 1f)
                                    val eased = 1f - (1f - t) * (1f - t)
                                    val cx = (fw.startX + (fw.targetX - fw.startX) * eased) / w
                                    val arcY = -sin(t * PI.toFloat()) * h * 0.10f
                                    val cy = (fw.startY + (fw.targetY - fw.startY) * eased + arcY) / h
                                    particles += ConfettiParticle(
                                        x = cx,
                                        y = cy,
                                        vx = (random.nextFloat() - 0.5f) * 0.08f,
                                        vy = 0.04f + random.nextFloat() * 0.06f,
                                        rotation = 0f,
                                        vRot = 0f,
                                        size = 4f + random.nextFloat() * 3f,
                                        color = fw.glowColor,
                                        life = 0.65f,
                                        decayRate = 1.4f,
                                        isSpark = true,
                                    )
                                }
                            } else if (fw.age >= totalLife) {
                                // Detonate into a vibrant firework burst
                                val cx = fw.targetX / w
                                val cy = fw.targetY / h
                                val secondaryColor = celebrationColors[random.nextInt(celebrationColors.size)]
                                val sparkCount = 28
                                repeat(sparkCount) { idx ->
                                    val angle = (idx / sparkCount.toFloat()) * (2f * PI.toFloat()) +
                                        (random.nextFloat() - 0.5f) * 0.25f
                                    val speed = 0.14f + random.nextFloat() * 0.30f
                                    particles += ConfettiParticle(
                                        x = cx,
                                        y = cy,
                                        vx = cos(angle) * speed,
                                        vy = sin(angle) * speed - 0.05f,
                                        rotation = random.nextFloat() * 360f,
                                        vRot = (random.nextFloat() - 0.5f) * 320f,
                                        size = 5.5f + random.nextFloat() * 5.5f,
                                        color = when {
                                            idx % 5 == 0 -> Color.White
                                            idx % 2 == 0 -> fw.glowColor
                                            else -> secondaryColor
                                        },
                                        life = 1f,
                                        decayRate = 0.85f,
                                        isSpark = true,
                                    )
                                }
                                iterator.remove()
                            }
                        }
                    }

                    VictoryAnimationStyle.BUTTERFLIES -> {
                        if (totalLaunched < totalCards && elapsedSec >= nextLaunchSec) {
                            val first = pickNextCardFromFoundations()
                            val second = if (totalLaunched < totalCards) pickNextCardFromFoundations() else null
                            if (first != null && second != null) {
                                val leftOrigin = slotOriginFor(first.first, w, cardW)
                                val rightOrigin = slotOriginFor(second.first, w, cardW)
                                val hoverX = w * (0.15f + random.nextFloat() * 0.70f)
                                val hoverY = h * (0.20f + random.nextFloat() * 0.54f)
                                val exitSideX = if (random.nextBoolean()) -w * 0.22f else w * 1.22f
                                val exitY = h * (-0.15f + random.nextFloat() * 0.75f)
                                val glowColor = celebrationColors[(totalLaunched / 2) % celebrationColors.size]
                                butterflyPairs += ButterflyPair(
                                    leftCard = first.second,
                                    rightCard = second.second,
                                    leftStart = Offset(leftOrigin.x + cardW * 0.5f, leftOrigin.y + cardH * 0.5f),
                                    rightStart = Offset(rightOrigin.x + cardW * 0.5f, rightOrigin.y + cardH * 0.5f),
                                    hoverTarget = Offset(hoverX, hoverY),
                                    escapeTarget = Offset(exitSideX, exitY),
                                    pairDur = 0.24f,
                                    flyInDur = 1.10f + random.nextFloat() * 0.25f,
                                    hoverDur = 0.45f + random.nextFloat() * 0.20f,
                                    escapeDur = 0.90f,
                                    flapFreq = 16f + random.nextFloat() * 5f,
                                    swayAmp = w * (0.04f + random.nextFloat() * 0.05f),
                                    swayPhase = random.nextFloat() * 2f * PI.toFloat(),
                                    glowColor = glowColor,
                                )
                                nextLaunchSec = elapsedSec + 0.22f
                                if (totalLaunched == totalCards) {
                                    allLaunchedAtSec = elapsedSec
                                }
                            } else if (first != null) {
                                // Fallback for odd foundation count
                                val slotOrigin = slotOriginFor(first.first, w, cardW)
                                fireworkCards += FireworkCard(
                                    card = first.second,
                                    startX = slotOrigin.x + cardW * 0.5f,
                                    startY = slotOrigin.y + cardH * 0.5f,
                                    targetX = w * 0.5f,
                                    targetY = h * 0.35f,
                                    highlightDur = 0.14f,
                                    flightDur = 0.45f,
                                    spinDegPerSec = 540f,
                                    glowColor = celebrationColors[0],
                                )
                                allLaunchedAtSec = elapsedSec
                            }
                        }

                        val iterator = butterflyPairs.iterator()
                        while (iterator.hasNext()) {
                            val bp = iterator.next()
                            bp.age += dt
                            val flyEnd = bp.pairDur + bp.flyInDur
                            val hoverEnd = flyEnd + bp.hoverDur
                            val totalLife = hoverEnd + bp.escapeDur

                            if (bp.age >= bp.pairDur && bp.age < totalLife) {
                                bp.dustAccum += dt
                                if (bp.dustAccum >= 0.065f) {
                                    bp.dustAccum = 0f
                                    val pos = evaluateButterflyPosition(bp, h)
                                    particles += ConfettiParticle(
                                        x = pos.first.x / w,
                                        y = pos.first.y / h,
                                        vx = (random.nextFloat() - 0.5f) * 0.05f,
                                        vy = 0.03f + random.nextFloat() * 0.05f,
                                        rotation = 0f,
                                        vRot = 0f,
                                        size = 3.8f + random.nextFloat() * 2.5f,
                                        color = bp.glowColor,
                                        life = 0.70f,
                                        decayRate = 1.2f,
                                        isSpark = true,
                                    )
                                }
                            }
                            if (bp.age >= totalLife) {
                                iterator.remove()
                            }
                        }
                    }
                }

                // Update particles (normalized 0..1)
                particles.forEach { p ->
                    p.vy += (if (p.isSpark) 0.48f else 0.14f) * dt
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.rotation += p.vRot * dt
                    p.life -= p.decayRate * dt
                }
                particles.removeAll { it.life <= 0f || it.y > 1.1f }

                val doneLaunchSec = allLaunchedAtSec
                val allEntitiesCleared = when (animationStyle) {
                    VictoryAnimationStyle.CLASSIC_WATERFALL -> bouncingCards.isEmpty()
                    VictoryAnimationStyle.FIREWORKS -> fireworkCards.isEmpty() && particles.isEmpty()
                    VictoryAnimationStyle.BUTTERFLIES -> butterflyPairs.isEmpty() && fireworkCards.isEmpty()
                }
                val maxTailWaitSec = when (animationStyle) {
                    VictoryAnimationStyle.CLASSIC_WATERFALL -> 2.5f
                    VictoryAnimationStyle.FIREWORKS -> 2.1f
                    VictoryAnimationStyle.BUTTERFLIES -> 3.0f
                }
                if (doneLaunchSec != null &&
                    (allEntitiesCleared || elapsedSec - doneLaunchSec >= maxTailWaitSec)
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
                if (animationStyle == VictoryAnimationStyle.CLASSIC_WATERFALL &&
                    newSize.width > 0 && newSize.height > 0 &&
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

        val w = size.width
        val h = size.height
        val cardW = cardWidthPx.coerceAtLeast(with(density) { 42.dp.toPx() })
        val cardH = (cardW / CARD_ASPECT_RATIO).coerceAtLeast(cardHeightPx)
        val cornerRadiusPx = with(density) { CARD_CORNER_RADIUS.toPx() }
        val borderStrokePx = with(density) { 1.1.dp.toPx() }
        val nativeCanvas = drawContext.canvas.nativeCanvas

        if (animationStyle == VictoryAnimationStyle.CLASSIC_WATERFALL) {
            val persistentBmp = trailBitmap
            if (persistentBmp != null && !persistentBmp.isRecycled) {
                nativeCanvas.drawBitmap(persistentBmp, 0f, 0f, null)
            }
        }

        // Render Fireworks active glowing spinning cards
        if (fireworkCards.isNotEmpty()) {
            fireworkCards.forEach { fw ->
                val cx: Float
                val cy: Float
                val scale: Float
                val rotDeg: Float
                val glowAlpha: Float
                if (fw.age < fw.highlightDur) {
                    val ht = (fw.age / fw.highlightDur).coerceIn(0f, 1f)
                    cx = fw.startX
                    cy = fw.startY
                    scale = 1f + 0.14f * ht
                    rotDeg = 10f * sin(ht * PI.toFloat())
                    glowAlpha = 0.72f * ht
                } else {
                    val ft = ((fw.age - fw.highlightDur) / fw.flightDur).coerceIn(0f, 1f)
                    val eased = 1f - (1f - ft) * (1f - ft)
                    cx = fw.startX + (fw.targetX - fw.startX) * eased
                    val arcY = -sin(ft * PI.toFloat()) * h * 0.10f
                    cy = fw.startY + (fw.targetY - fw.startY) * eased + arcY
                    scale = 1.12f - 0.34f * ft
                    rotDeg = fw.spinDegPerSec * (fw.age - fw.highlightDur)
                    glowAlpha = 0.78f * (1f - 0.35f * ft)
                }

                nativeCanvas.save()
                nativeCanvas.translate(cx, cy)
                nativeCanvas.rotate(rotDeg)
                nativeCanvas.scale(scale, scale)

                glowPaint.color = fw.glowColor.copy(alpha = glowAlpha).toArgb()
                glowPaint.setShadowLayer(22f, 0f, 0f, fw.glowColor.copy(alpha = glowAlpha).toArgb())
                stampResources.cardRect.set(
                    -cardW * 0.56f,
                    -cardH * 0.56f,
                    cardW * 0.56f,
                    cardH * 0.56f,
                )
                nativeCanvas.drawRoundRect(
                    stampResources.cardRect,
                    cornerRadiusPx * 1.4f,
                    cornerRadiusPx * 1.4f,
                    glowPaint,
                )

                drawStampedCard(
                    canvas = nativeCanvas,
                    res = stampResources,
                    card = fw.card,
                    left = -cardW * 0.5f,
                    top = -cardH * 0.5f,
                    cardW = cardW,
                    cardH = cardH,
                    cornerRadiusPx = cornerRadiusPx,
                    borderStrokePx = borderStrokePx,
                    courtBitmap = courtBitmaps[fw.card.rank to fw.card.suit],
                )
                nativeCanvas.restore()
            }
        }

        // Render Butterflies (paired cards highlighting, joining, fluttering, and escaping)
        if (butterflyPairs.isNotEmpty()) {
            butterflyPairs.forEach { bp ->
                if (bp.age < bp.pairDur) {
                    val joinT = (bp.age / bp.pairDur).coerceIn(0f, 1f)
                    val smoothT = joinT * joinT * (3f - 2f * joinT)
                    val meetCenter = Offset(
                        x = (bp.leftStart.x + bp.rightStart.x) * 0.5f,
                        y = (bp.leftStart.y + bp.rightStart.y) * 0.5f + h * 0.04f,
                    )
                    val leftPos = Offset(
                        x = bp.leftStart.x + ((meetCenter.x - cardW * 0.5f) - bp.leftStart.x) * smoothT,
                        y = bp.leftStart.y + (meetCenter.y - bp.leftStart.y) * smoothT,
                    )
                    val rightPos = Offset(
                        x = bp.rightStart.x + ((meetCenter.x + cardW * 0.5f) - bp.rightStart.x) * smoothT,
                        y = bp.rightStart.y + (meetCenter.y - bp.rightStart.y) * smoothT,
                    )
                    val glowAlpha = 0.72f * sin(joinT * PI.toFloat() * 0.5f + 0.3f).coerceIn(0f, 1f)
                    glowPaint.color = bp.glowColor.copy(alpha = glowAlpha).toArgb()
                    glowPaint.setShadowLayer(20f, 0f, 0f, bp.glowColor.copy(alpha = glowAlpha).toArgb())

                    listOf(leftPos to bp.leftCard, rightPos to bp.rightCard).forEach { (pos, card) ->
                        nativeCanvas.save()
                        nativeCanvas.translate(pos.x, pos.y)
                        nativeCanvas.scale(1.06f, 1.06f)
                        stampResources.cardRect.set(-cardW * 0.55f, -cardH * 0.55f, cardW * 0.55f, cardH * 0.55f)
                        nativeCanvas.drawRoundRect(
                            stampResources.cardRect,
                            cornerRadiusPx * 1.4f,
                            cornerRadiusPx * 1.4f,
                            glowPaint,
                        )
                        drawStampedCard(
                            canvas = nativeCanvas,
                            res = stampResources,
                            card = card,
                            left = -cardW * 0.5f,
                            top = -cardH * 0.5f,
                            cardW = cardW,
                            cardH = cardH,
                            cornerRadiusPx = cornerRadiusPx,
                            borderStrokePx = borderStrokePx,
                            courtBitmap = courtBitmaps[card.rank to card.suit],
                        )
                        nativeCanvas.restore()
                    }
                } else {
                    val (centerPos, headingDeg) = evaluateButterflyPosition(bp, h)
                    val isEscaping = bp.age >= bp.pairDur + bp.flyInDur + bp.hoverDur
                    val freq = if (isEscaping) bp.flapFreq * 1.45f else bp.flapFreq
                    val flapFactor = 0.22f + 0.78f * abs(cos((bp.age - bp.pairDur) * freq))
                    val bodyScale = 0.86f
                    val wingTilt = 14f

                    nativeCanvas.save()
                    nativeCanvas.translate(centerPos.x, centerPos.y)
                    nativeCanvas.rotate(headingDeg)
                    nativeCanvas.scale(bodyScale, bodyScale)

                    // Left wing card (pivoted on its inner/right edge)
                    nativeCanvas.save()
                    nativeCanvas.rotate(-wingTilt)
                    nativeCanvas.scale(flapFactor, 1f)
                    drawStampedCard(
                        canvas = nativeCanvas,
                        res = stampResources,
                        card = bp.leftCard,
                        left = -cardW,
                        top = -cardH * 0.5f,
                        cardW = cardW,
                        cardH = cardH,
                        cornerRadiusPx = cornerRadiusPx,
                        borderStrokePx = borderStrokePx,
                        courtBitmap = courtBitmaps[bp.leftCard.rank to bp.leftCard.suit],
                    )
                    nativeCanvas.restore()

                    // Right wing card (pivoted on its inner/left edge)
                    nativeCanvas.save()
                    nativeCanvas.rotate(wingTilt)
                    nativeCanvas.scale(flapFactor, 1f)
                    drawStampedCard(
                        canvas = nativeCanvas,
                        res = stampResources,
                        card = bp.rightCard,
                        left = 0f,
                        top = -cardH * 0.5f,
                        cardW = cardW,
                        cardH = cardH,
                        cornerRadiusPx = cornerRadiusPx,
                        borderStrokePx = borderStrokePx,
                        courtBitmap = courtBitmaps[bp.rightCard.rank to bp.rightCard.suit],
                    )
                    nativeCanvas.restore()

                    nativeCanvas.restore()
                }
            }
        }

        // Fireworks, sparkles & confetti layered cleanly on top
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

private fun evaluateButterflyPosition(
    bp: ButterflyPair,
    screenHeightPx: Float,
): Pair<Offset, Float> {
    val startCenter = Offset(
        x = (bp.leftStart.x + bp.rightStart.x) * 0.5f,
        y = (bp.leftStart.y + bp.rightStart.y) * 0.5f + screenHeightPx * 0.04f,
    )
    val tAfterPair = (bp.age - bp.pairDur).coerceAtLeast(0f)
    return when {
        tAfterPair < bp.flyInDur -> {
            val u = (tAfterPair / bp.flyInDur).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u)
            val bx = startCenter.x + (bp.hoverTarget.x - startCenter.x) * ease
            val by = startCenter.y + (bp.hoverTarget.y - startCenter.y) * ease
            val sway = sin(u * PI.toFloat() * 2.5f + bp.swayPhase) * bp.swayAmp * (1f - u * 0.5f)
            val bob = sin(u * PI.toFloat()) * (-screenHeightPx * 0.05f)
            val tilt = ((bp.hoverTarget.x - startCenter.x) / 600f).coerceIn(-1f, 1f) * 18f +
                cos(u * PI.toFloat() * 2.5f + bp.swayPhase) * 12f
            Offset(bx + sway, by + bob) to tilt
        }
        tAfterPair < bp.flyInDur + bp.hoverDur -> {
            val hu = (tAfterPair - bp.flyInDur) / bp.hoverDur.coerceAtLeast(0.01f)
            val bobX = sin(hu * PI.toFloat() * 2f) * bp.swayAmp * 0.25f
            val bobY = cos(hu * PI.toFloat() * 2f) * (screenHeightPx * 0.014f)
            val tilt = sin(hu * PI.toFloat() * 2f) * 10f
            Offset(bp.hoverTarget.x + bobX, bp.hoverTarget.y + bobY) to tilt
        }
        else -> {
            val eu = ((tAfterPair - bp.flyInDur - bp.hoverDur) / bp.escapeDur).coerceIn(0f, 1f)
            val accel = eu * eu
            val bx = bp.hoverTarget.x + (bp.escapeTarget.x - bp.hoverTarget.x) * accel
            val by = bp.hoverTarget.y + (bp.escapeTarget.y - bp.hoverTarget.y) * accel
            val dx = bp.escapeTarget.x - bp.hoverTarget.x
            val dy = bp.escapeTarget.y - bp.hoverTarget.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val bank = (dx / dist) * 26f
            Offset(bx, by) to bank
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
