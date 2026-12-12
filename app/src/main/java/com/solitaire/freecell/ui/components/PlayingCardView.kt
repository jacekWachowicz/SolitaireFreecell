package com.solitaire.freecell.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette

const val CARD_ASPECT_RATIO = 5f / 7f
val CARD_CORNER_RADIUS: Dp = 6.5.dp

@DrawableRes
private fun courtDrawableRes(rank: Rank, color: CardColor): Int? = when (rank) {
    Rank.KING -> if (color == CardColor.RED) R.drawable.court_king_red else R.drawable.court_king_black
    Rank.QUEEN -> if (color == CardColor.RED) R.drawable.court_queen_red else R.drawable.court_queen_black
    Rank.JACK -> if (color == CardColor.RED) R.drawable.court_jack_red else R.drawable.court_jack_black
    else -> null
}

internal fun DrawScope.drawSuitPath(
    suit: Suit,
    center: Offset,
    pipSize: Float,
    color: Color,
) {
    val half = pipSize * 0.5f
    val x = center.x
    val y = center.y

    when (suit) {
        Suit.HEARTS -> {
            val path = Path().apply {
                moveTo(x, y + half * 0.86f)
                cubicTo(
                    x - half * 1.12f, y + half * 0.24f,
                    x - half * 1.04f, y - half * 0.72f,
                    x - half * 0.48f, y - half * 0.78f,
                )
                cubicTo(
                    x - half * 0.14f, y - half * 0.82f,
                    x, y - half * 0.44f,
                    x, y - half * 0.34f,
                )
                cubicTo(
                    x, y - half * 0.44f,
                    x + half * 0.14f, y - half * 0.82f,
                    x + half * 0.48f, y - half * 0.78f,
                )
                cubicTo(
                    x + half * 1.04f, y - half * 0.72f,
                    x + half * 1.12f, y + half * 0.24f,
                    x, y + half * 0.86f,
                )
                close()
            }
            drawPath(path = path, color = color)
        }

        Suit.DIAMONDS -> {
            val path = Path().apply {
                moveTo(x, y - half * 0.92f)
                lineTo(x + half * 0.74f, y)
                lineTo(x, y + half * 0.92f)
                lineTo(x - half * 0.74f, y)
                close()
            }
            drawPath(path = path, color = color)
        }

        Suit.SPADES -> {
            val leaf = Path().apply {
                moveTo(x, y - half * 0.92f)
                cubicTo(
                    x - half * 1.08f, y - half * 0.14f,
                    x - half * 1.02f, y + half * 0.56f,
                    x - half * 0.44f, y + half * 0.56f,
                )
                cubicTo(
                    x - half * 0.18f, y + half * 0.56f,
                    x - half * 0.06f, y + half * 0.40f,
                    x, y + half * 0.24f,
                )
                cubicTo(
                    x + half * 0.06f, y + half * 0.40f,
                    x + half * 0.18f, y + half * 0.56f,
                    x + half * 0.44f, y + half * 0.56f,
                )
                cubicTo(
                    x + half * 1.02f, y + half * 0.56f,
                    x + half * 1.08f, y - half * 0.14f,
                    x, y - half * 0.92f,
                )
                close()
            }
            val stem = Path().apply {
                moveTo(x - half * 0.06f, y + half * 0.28f)
                lineTo(x - half * 0.26f, y + half * 0.90f)
                lineTo(x + half * 0.26f, y + half * 0.90f)
                lineTo(x + half * 0.06f, y + half * 0.28f)
                close()
            }
            drawPath(path = leaf, color = color)
            drawPath(path = stem, color = color)
        }

        Suit.CLUBS -> {
            val r = half * 0.36f
            drawCircle(color = color, radius = r, center = Offset(x, y - half * 0.44f))
            drawCircle(color = color, radius = r, center = Offset(x - half * 0.44f, y + half * 0.12f))
            drawCircle(color = color, radius = r, center = Offset(x + half * 0.44f, y + half * 0.12f))
            drawCircle(color = color, radius = r * 0.55f, center = Offset(x, y + half * 0.08f))
            val stem = Path().apply {
                moveTo(x - half * 0.07f, y + half * 0.16f)
                lineTo(x - half * 0.25f, y + half * 0.90f)
                lineTo(x + half * 0.25f, y + half * 0.90f)
                lineTo(x + half * 0.07f, y + half * 0.16f)
                close()
            }
            drawPath(path = stem, color = color)
        }
    }
}

@Composable
fun SuitIconCanvas(
    suit: Suit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawSuitPath(
            suit = suit,
            center = Offset(size.width / 2f, size.height / 2f),
            pipSize = minOf(size.width, size.height),
            color = color,
        )
    }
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

    val targetBorderColor = when {
        isSelected -> palette.selectionBlue
        isDropTarget -> palette.dropTargetColor
        isHinted -> palette.hintColor
        isOnFoundation -> palette.foundationBorder
        else -> palette.cardBorder
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 150),
        label = "cardBorderColor",
    )

    val targetBorderWidth = when {
        isSelected || isDropTarget || isHinted -> 1.8.dp
        isOnFoundation -> 1.8.dp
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
            else -> 3.5.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "cardElevation",
    )

    val courtRes = courtDrawableRes(card.rank, card.color)

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            // Soft neumorphic layered outer shadow + top-left subtle highlight
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val shadowShiftX = if (isDragging) 2.5.dp.toPx() else 1.4.dp.toPx()
                val shadowShiftY = if (isDragging) 4.5.dp.toPx() else 2.2.dp.toPx()
                val lightShift = 1.1.dp.toPx()

                if (!isDark) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.70f),
                        topLeft = Offset(-lightShift, -lightShift),
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                }
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f),
                    topLeft = Offset(shadowShiftX, shadowShiftY),
                    size = size,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.32f),
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.cardFace, palette.cardFaceBottom),
                ),
            )
            // Subtle inner neumorphic bevel
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(0f, stroke * 0.5f),
                    end = Offset(size.width, stroke * 0.5f),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.06f),
                    start = Offset(0f, size.height - stroke * 0.5f),
                    end = Offset(size.width, size.height - stroke * 0.5f),
                    strokeWidth = stroke,
                )
            }
            .border(width = borderWidth, color = borderColor, shape = shape),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val rankFontSize = (widthPx * 0.225f / density.density).coerceIn(9.5f, 17f).sp
        val headerSuitDp = ((widthPx * 0.185f) / density.density).coerceIn(8.5f, 15.5f).dp

        // Top high-legibility strip: tightly matched rank cap-height & vector suit icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.5.dp, vertical = 3.5.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = card.rank.label,
                color = suitColor,
                style = TextStyle(
                    fontSize = rankFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = rankFontSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
            )
            SuitIconCanvas(
                suit = card.suit,
                color = suitColor,
                modifier = Modifier.size(headerSuitDp),
            )
        }

        // Center / Lower-Half Card Face
        if (courtRes != null) {
            Image(
                painter = painterResource(id = courtRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = maxHeight * 0.25f,
                        bottom = 3.dp,
                        start = 3.dp,
                        end = 3.dp,
                    )
                    .align(Alignment.BottomCenter),
            )
        } else {
            val pipSize = if (card.rank == Rank.ACE) maxWidth * 0.62f else maxWidth * 0.54f
            SuitIconCanvas(
                suit = card.suit,
                color = suitColor,
                modifier = Modifier
                    .size(pipSize)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = maxHeight * 0.11f),
            )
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
    val baseBorder = if (isFoundation) palette.foundationBorder else palette.slotBorder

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
            isFoundation -> 1.8.dp
            else -> 1.dp
        },
        animationSpec = tween(durationMillis = 150),
        label = "slotBorderWidth",
    )

    Box(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .clip(shape)
            .background(fillColor)
            // Subtle recessed neumorphic inner bevel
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
                color = palette.foundationBorder.copy(alpha = 0.78f),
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
