package com.solitaire.freecell.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.theme.GoogleSansFontFamily
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette

const val CARD_ASPECT_RATIO = 5f / 7f
val CARD_CORNER_RADIUS: Dp = 6.5.dp

@DrawableRes
internal fun courtDrawableRes(rank: Rank, suit: Suit): Int? = when (rank) {
    Rank.KING -> when (suit) {
        Suit.HEARTS -> R.drawable.court_king_red
        Suit.DIAMONDS -> R.drawable.court_king_diamonds
        Suit.SPADES -> R.drawable.court_king_black
        Suit.CLUBS -> R.drawable.court_king_clubs
    }
    Rank.QUEEN -> when (suit) {
        Suit.HEARTS -> R.drawable.court_queen_red
        Suit.DIAMONDS -> R.drawable.court_queen_diamonds
        Suit.SPADES -> R.drawable.court_queen_black
        Suit.CLUBS -> R.drawable.court_queen_clubs
    }
    Rank.JACK -> when (suit) {
        Suit.HEARTS -> R.drawable.court_jack_red
        Suit.DIAMONDS -> R.drawable.court_jack_diamonds
        Suit.SPADES -> R.drawable.court_jack_black
        Suit.CLUBS -> R.drawable.court_jack_clubs
    }
    else -> null
}

private fun DrawScope.drawOutwardGoldenGlow(
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    glowColor: Color,
) {
    if (blurRadiusPx <= 0f || glowColor.alpha <= 0f) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = glowColor.toArgb()
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.OUTER)
    }
    drawContext.canvas.nativeCanvas.drawRoundRect(
        0f,
        0f,
        size.width,
        size.height,
        cornerRadiusPx,
        cornerRadiusPx,
        paint,
    )
}

@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isHinted: Boolean = false,
    isDropTarget: Boolean = false,
    isOnFoundation: Boolean = false,
    isDragging: Boolean = false,
) {
    val palette = LocalSolitaireCardPalette.current
    val isDark = LocalIsDarkTheme.current
    val suitColor = if (card.color == CardColor.RED) palette.cardRed else palette.cardBlack
    val cornerRadius = CARD_CORNER_RADIUS
    val shape = RoundedCornerShape(cornerRadius)

    val hintPulse by if (isHinted) {
        val transition = rememberInfiniteTransition(label = "hintPulse")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hintAlpha",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val selectionAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "selectionAlpha",
    )
    val dropAlpha by animateFloatAsState(
        targetValue = if (isDropTarget) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "dropAlpha",
    )
    val hintAlpha by animateFloatAsState(
        targetValue = if (isHinted) hintPulse else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "hintFade",
    )

    val useGoldFoundationGlow = isOnFoundation && !isSelected && !isDropTarget && !isHinted
    val foundationEdgeColor = if (isDark) Color(0xFFE0B23A) else Color(0xFFC9961A)

    val targetBorderColor = when {
        isSelected -> palette.selectionBlue
        isDropTarget -> palette.dropTargetColor
        isHinted -> palette.hintColor
        isOnFoundation -> foundationEdgeColor
        else -> palette.cardBorder
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 150),
        label = "cardBorderColor",
    )

    val targetBorderWidth = when {
        isSelected || isDropTarget || isHinted -> 1.8.dp
        isOnFoundation -> 0.9.dp
        else -> 0.75.dp
    }
    val borderWidth by animateDpAsState(
        targetValue = targetBorderWidth,
        animationSpec = tween(durationMillis = 150),
        label = "cardBorderWidth",
    )

    val elevation by animateDpAsState(
        targetValue = when {
            isDragging -> 14.dp
            isSelected || isDropTarget -> 7.dp
            else -> 3.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "cardElevation",
    )

    val courtRes = courtDrawableRes(card.rank, card.suit)
    val isDarkCardFace =
        (palette.cardFace.red * 0.299f + palette.cardFace.green * 0.587f + palette.cardFace.blue * 0.114f) < 0.35f
    val emojiRimShadow = if (isDarkCardFace && card.color == CardColor.BLACK) {
        Shadow(color = Color.White.copy(alpha = 0.55f), offset = Offset.Zero, blurRadius = 6f)
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            // Single outward golden glow for foundation stacks (never a double stroke)
            .drawBehind {
                if (useGoldFoundationGlow) {
                    drawOutwardGoldenGlow(
                        cornerRadiusPx = cornerRadius.toPx(),
                        blurRadiusPx = 7.dp.toPx(),
                        glowColor = Color(0xFFF5C542).copy(alpha = if (isDark) 0.60f else 0.52f),
                    )
                }
            }
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.cardFace, palette.cardFaceBottom),
                ),
            )
            .border(width = borderWidth, color = borderColor, shape = shape),
    ) {
        val density = LocalDensity.current
        val cardWidth = maxWidth
        val cardHeight = maxHeight
        val widthPx = with(density) { cardWidth.toPx() }
        val rankFontSize = (widthPx * 0.255f / density.density).coerceIn(10.5f, 20f).sp
        val headerEmojiSize = (rankFontSize.value * 0.88f).sp

        // Top high-legibility strip: rank label & crisp system suit emoji
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.5.dp, vertical = 3.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = card.rank.label,
                color = suitColor,
                style = TextStyle(
                    fontFamily = GoogleSansFontFamily,
                    fontSize = rankFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = rankFontSize,
                    letterSpacing = if (card.rank == Rank.TEN) (-0.8).sp else 0.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
            )
            Text(
                text = card.suit.emoji,
                style = TextStyle(
                    fontSize = headerEmojiSize,
                    lineHeight = headerEmojiSize,
                    shadow = emojiRimShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
            )
        }

        // Center / Lower-Half Card Face
        if (courtRes != null) {
            Image(
                painter = painterResource(id = courtRes),
                contentDescription = null,
                alignment = Alignment.BottomCenter,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = cardHeight * 0.23f,
                        bottom = 0.dp,
                        start = 1.dp,
                        end = 1.dp,
                    )
                    .align(Alignment.BottomCenter),
            )
        } else {
            val centerEmojiSize = if (card.rank == Rank.ACE) {
                (widthPx * 0.68f / density.density).coerceIn(22f, 58f).sp
            } else {
                (widthPx * 0.58f / density.density).coerceIn(19f, 50f).sp
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.73f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = cardHeight * 0.03f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = card.suit.emoji,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = centerEmojiSize,
                        lineHeight = centerEmojiSize,
                        shadow = emojiRimShadow,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                )
            }
        }

        // Smooth fade overlays for selection / drop target / hint
        if (selectionAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.selectionBlue.copy(alpha = 0.12f * selectionAlpha)),
            )
        }
        if (dropAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.dropTargetColor.copy(alpha = 0.14f * dropAlpha)),
            )
        }
        if (hintAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.hintColor.copy(alpha = 0.16f * hintAlpha)),
            )
        }
    }
}

@Composable
fun EmptySlotView(
    isFoundation: Boolean,
    modifier: Modifier = Modifier,
    isDropTarget: Boolean = false,
    isHinted: Boolean = false,
    label: String? = null,
    cornerRadius: Dp = CARD_CORNER_RADIUS,
) {
    val palette = LocalSolitaireCardPalette.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (isFoundation) palette.foundationContainer else palette.slotContainer
    val foundationEdgeColor = if (isDark) Color(0xFFE5BA44) else Color(0xFFC08C14)
    val baseBorder = if (isFoundation) foundationEdgeColor else palette.slotBorder

    val borderColor by animateColorAsState(
        targetValue = when {
            isDropTarget -> palette.selectionBlue
            isHinted -> palette.hintColor
            else -> baseBorder
        },
        animationSpec = tween(durationMillis = 150),
        label = "slotBorderColor",
    )
    val fillColor by animateColorAsState(
        targetValue = when {
            isDropTarget -> palette.selectionBlue.copy(alpha = 0.22f)
            isHinted -> palette.hintColor.copy(alpha = 0.20f)
            else -> baseFill
        },
        animationSpec = tween(durationMillis = 150),
        label = "slotFillColor",
    )
    val borderWidth by animateDpAsState(
        targetValue = when {
            isDropTarget || isHinted -> 2.dp
            isFoundation -> 1.2.dp
            else -> 1.dp
        },
        animationSpec = tween(durationMillis = 150),
        label = "slotBorderWidth",
    )

    val useGoldFoundationGlow = isFoundation && !isDropTarget && !isHinted

    Box(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .drawBehind {
                if (useGoldFoundationGlow) {
                    drawOutwardGoldenGlow(
                        cornerRadiusPx = cornerRadius.toPx(),
                        blurRadiusPx = 6.dp.toPx(),
                        glowColor = Color(0xFFF5C542).copy(alpha = if (isDark) 0.45f else 0.38f),
                    )
                }
            }
            .clip(shape)
            .background(fillColor)
            // Subtle recessed inner bevel
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.08f),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                    style = Stroke(width = stroke),
                )
            }
            .border(width = borderWidth, color = borderColor, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        if (isFoundation) {
            Text(
                text = label ?: "A",
                color = if (isDark) {
                    Color(0xFFF6C644).copy(alpha = 0.86f)
                } else {
                    Color(0xFFB88000).copy(alpha = 0.86f)
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        } else if (label != null) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun MiniPlayingCardView(
    card: Card,
    cardWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSolitaireCardPalette.current
    val suitColor = if (card.color == CardColor.RED) palette.cardRed else palette.cardBlack
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    val cornerRadius = (cardWidth * 0.14f).coerceIn(2.5.dp, 5.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val courtRes = courtDrawableRes(card.rank, card.suit)

    val isDarkCardFace =
        (palette.cardFace.red * 0.299f + palette.cardFace.green * 0.587f + palette.cardFace.blue * 0.114f) < 0.35f
    val emojiRimShadow = if (isDarkCardFace && card.color == CardColor.BLACK) {
        Shadow(color = Color.White.copy(alpha = 0.55f), offset = Offset.Zero, blurRadius = 4f)
    } else {
        null
    }

    val rankSp = (cardWidth.value * 0.275f).coerceIn(5.2f, 16f).sp
    val headerEmojiSp = (rankSp.value * 0.84f).sp
    val centerEmojiSp = (cardWidth.value * if (card.rank == Rank.ACE) 0.62f else 0.54f).coerceIn(8.5f, 36f).sp

    Box(
        modifier = modifier
            .size(width = cardWidth, height = cardHeight)
            .shadow(
                elevation = (cardWidth * 0.08f).coerceIn(1.dp, 2.5.dp),
                shape = shape,
                clip = false,
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.cardFace, palette.cardFaceBottom),
                ),
            )
            .border(width = 0.65.dp, color = palette.cardBorder, shape = shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = (cardWidth * 0.09f).coerceAtLeast(1.5.dp),
                    vertical = (cardHeight * 0.045f).coerceAtLeast(1.dp),
                )
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = card.rank.label,
                color = suitColor,
                style = TextStyle(
                    fontFamily = GoogleSansFontFamily,
                    fontSize = rankSp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = rankSp,
                    letterSpacing = if (card.rank == Rank.TEN) (-0.6).sp else 0.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
            )
            Text(
                text = card.suit.emoji,
                style = TextStyle(
                    fontSize = headerEmojiSp,
                    lineHeight = headerEmojiSp,
                    shadow = emojiRimShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
            )
        }

        if (courtRes != null) {
            Image(
                painter = painterResource(id = courtRes),
                contentDescription = null,
                alignment = Alignment.BottomCenter,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = cardHeight * 0.24f,
                        bottom = 0.dp,
                        start = 0.5.dp,
                        end = 0.5.dp,
                    )
                    .align(Alignment.BottomCenter),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.73f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = cardHeight * 0.03f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = card.suit.emoji,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        fontSize = centerEmojiSp,
                        lineHeight = centerEmojiSp,
                        shadow = emojiRimShadow,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
