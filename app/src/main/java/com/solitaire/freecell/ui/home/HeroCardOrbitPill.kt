package com.solitaire.freecell.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.theme.GoogleSansFontFamily
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val OrbitShowcaseCards = listOf(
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
    Card(Suit.SPADES, Rank.FOUR),
    Card(Suit.HEARTS, Rank.EIGHT),
)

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
private fun MiniOrbitCard(
    card: Card,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSolitaireCardPalette.current
    val suitColor = if (card.color == CardColor.RED) palette.cardRed else palette.cardBlack
    val shape = RoundedCornerShape(4.dp)
    val isDarkCardFace =
        (palette.cardFace.red * 0.299f + palette.cardFace.green * 0.587f + palette.cardFace.blue * 0.114f) < 0.35f
    val emojiRimShadow = if (isDarkCardFace && card.color == CardColor.BLACK) {
        Shadow(color = Color.White.copy(alpha = 0.55f), offset = Offset.Zero, blurRadius = 4f)
    } else {
        null
    }

    val rankFontSize = if (isLandscape) 7.5.sp else 8.5.sp
    val suitFontSize = if (isLandscape) 9.5.sp else 11.sp

    Box(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .shadow(elevation = 2.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.cardFace, palette.cardFaceBottom),
                ),
            )
            .border(width = 0.65.dp, color = palette.cardBorder, shape = shape),
    ) {
        Text(
            text = card.rank.label,
            color = suitColor,
            style = TextStyle(
                fontFamily = GoogleSansFontFamily,
                fontSize = rankFontSize,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = rankFontSize,
                letterSpacing = if (card.rank == Rank.TEN) (-0.6).sp else 0.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 2.dp, top = 2.dp),
        )

        Text(
            text = card.suit.emoji,
            style = TextStyle(
                fontSize = suitFontSize,
                lineHeight = suitFontSize,
                shadow = emojiRimShadow,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.5.dp),
        )
    }
}

@Composable
fun HeroCardOrbitPill(
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current

    val infiniteTransition = rememberInfiniteTransition(label = "heroCardOrbit")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "heroOrbitPhase",
    )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val cardWidth = if (isLandscape) 17.dp else 21.dp
        val cardHeight = cardWidth / CARD_ASPECT_RATIO
        val pillWidth = if (isLandscape) {
            (maxWidth * 0.64f).coerceIn(228.dp, 300.dp)
        } else {
            (maxWidth - 28.dp).coerceIn(264.dp, 344.dp)
        }
        val pillHeight = if (isLandscape) 82.dp else 118.dp
        val radiusDp = pillHeight * 0.5f
        val straightDp = (pillWidth - pillHeight).coerceAtLeast(0.dp)
        val perimeterDp = straightDp * 2f + (PI.toFloat() * pillHeight.value).dp

        val rawCount = (perimeterDp / (cardHeight + 9.dp)).toInt().coerceIn(12, 24)
        val cardCount = if (rawCount % 2 != 0) rawCount - 1 else rawCount

        val pillWidthPx = with(density) { pillWidth.toPx() }
        val pillHeightPx = with(density) { pillHeight.toPx() }
        val radiusPx = pillHeightPx * 0.5f
        val straightPx = (pillWidthPx - pillHeightPx).coerceAtLeast(0f)
        val perimeterPx = 2f * straightPx + (2.0 * PI * radiusPx).toFloat()

        Box(
            modifier = Modifier
                .size(width = pillWidth + cardHeight, height = pillHeight + cardHeight)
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
                val card = OrbitShowcaseCards[index % OrbitShowcaseCards.size]
                val baseDistancePx = (index.toFloat() / cardCount.toFloat()) * perimeterPx

                MiniOrbitCard(
                    card = card,
                    isLandscape = isLandscape,
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            val distPx = baseDistancePx + phase * perimeterPx
                            val (xPx, yPx, tangentDeg) = samplePillPoint(
                                distancePx = distPx,
                                straightPx = straightPx,
                                radiusPx = radiusPx,
                            )
                            translationX = xPx
                            translationY = yPx
                            rotationZ = tangentDeg + 90f
                        },
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(
                        horizontal = radiusDp * 0.55f,
                        vertical = if (isLandscape) 10.dp else 14.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}
