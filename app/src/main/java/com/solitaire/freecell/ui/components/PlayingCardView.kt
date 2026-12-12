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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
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
    glossy3d: Boolean = true,
) {
    val half = pipSize * 0.5f
    val x = center.x
    val y = center.y

    val unifiedPath = when (suit) {
        Suit.HEARTS -> Path().apply {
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

        Suit.DIAMONDS -> Path().apply {
            moveTo(x, y - half * 0.92f)
            lineTo(x + half * 0.74f, y)
            lineTo(x, y + half * 0.92f)
            lineTo(x - half * 0.74f, y)
            close()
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
                moveTo(x - half * 0.07f, y + half * 0.22f)
                lineTo(x - half * 0.27f, y + half * 0.90f)
                lineTo(x + half * 0.27f, y + half * 0.90f)
                lineTo(x + half * 0.07f, y + half * 0.22f)
                close()
            }
            Path().apply { op(leaf, stem, PathOperation.Union) }
        }

        Suit.CLUBS -> {
            val r = half * 0.36f
            val topLobe = Path().apply { addOval(Rect(center = Offset(x, y - half * 0.44f), radius = r)) }
            val leftLobe = Path().apply { addOval(Rect(center = Offset(x - half * 0.44f, y + half * 0.12f), radius = r)) }
            val rightLobe = Path().apply { addOval(Rect(center = Offset(x + half * 0.44f, y + half * 0.12f), radius = r)) }
            val centerBridge = Path().apply { addOval(Rect(center = Offset(x, y + half * 0.08f), radius = r * 0.60f)) }
            val stem = Path().apply {
                moveTo(x - half * 0.08f, y + half * 0.12f)
                lineTo(x - half * 0.26f, y + half * 0.90f)
                lineTo(x + half * 0.26f, y + half * 0.90f)
                lineTo(x + half * 0.08f, y + half * 0.12f)
                close()
            }
            Path().apply {
                op(topLobe, leftLobe, PathOperation.Union)
                op(this, rightLobe, PathOperation.Union)
                op(this, centerBridge, PathOperation.Union)
                op(this, stem, PathOperation.Union)
            }
        }
    }

    if (!glossy3d) {
        drawPath(path = unifiedPath, color = color)
        return
    }

    val isRed = color.red > color.blue + 0.22f
    val topLight = if (isRed) lerp(color, Color(0xFFFF7A7E), 0.55f) else lerp(color, Color(0xFF607088), 0.45f)
    val deepShade = if (isRed) lerp(color, Color(0xFF70040A), 0.55f) else lerp(color, Color(0xFF040609), 0.55f)

    // Soft tactile drop shadow behind suit emblem
    translate(left = pipSize * 0.024f, top = pipSize * 0.045f) {
        drawPath(
            path = unifiedPath,
            color = Color.Black.copy(alpha = 0.22f),
        )
    }

    // Main vivid 3D diagonal gradient fill
    drawPath(
        path = unifiedPath,
        brush = Brush.linearGradient(
            colors = listOf(topLight, color, deepShade),
            start = Offset(x - half * 0.75f, y - half * 0.85f),
            end = Offset(x + half * 0.80f, y + half * 0.88f),
        ),
    )

    // Subtle crisp inner highlight rim for raised 3D look
    drawPath(
        path = unifiedPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isRed) 0.34f else 0.26f),
                Color.Transparent,
            ),
            start = Offset(x - half * 0.8f, y - half * 0.8f),
            end = Offset(x + half * 0.4f, y + half * 0.4f),
        ),
        style = Stroke(width = (pipSize * 0.028f).coerceAtLeast(0.75f)),
    )

    // Subtle upper-left specular gleam for glossy relief
    when (suit) {
        Suit.HEARTS -> {
            rotate(degrees = -26f, pivot = Offset(x - half * 0.45f, y - half * 0.42f)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(x - half * 0.68f, y - half * 0.56f),
                    size = Size(half * 0.44f, half * 0.22f),
                )
            }
        }
        Suit.DIAMONDS -> {
            val facet = Path().apply {
                moveTo(x, y - half * 0.82f)
                lineTo(x, y)
                lineTo(x - half * 0.64f, y)
                close()
            }
            drawPath(
                path = facet,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.04f),
                    ),
                    start = Offset(x - half * 0.5f, y - half * 0.7f),
                    end = Offset(x, y),
                ),
            )
        }
        Suit.SPADES -> {
            rotate(degrees = 32f, pivot = Offset(x - half * 0.26f, y - half * 0.22f)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(x - half * 0.48f, y - half * 0.34f),
                    size = Size(half * 0.44f, half * 0.20f),
                )
            }
        }
        Suit.CLUBS -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = half * 0.14f,
                center = Offset(x - half * 0.08f, y - half * 0.54f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = half * 0.13f,
                center = Offset(x - half * 0.54f, y + half * 0.02f),
            )
        }
    }
}

private fun foundationGoldBrush(isDark: Boolean): Brush = Brush.linearGradient(
    colors = if (isDark) {
        listOf(
            Color(0xFFFFF4B8),
            Color(0xFFF6C644),
            Color(0xFFC98B0A),
            Color(0xFFFFE58A),
            Color(0xFFB87904),
        )
    } else {
        listOf(
            Color(0xFFFFE57F),
            Color(0xFFE0A81E),
            Color(0xFFB07800),
            Color(0xFFF7C948),
            Color(0xFF9C6600),
        )
    },
)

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
            isSelected || isDropTarget -> 8.dp
            else -> 4.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "cardElevation",
    )

    val courtRes = courtDrawableRes(card.rank, card.color)
    val useGoldFoundationBorder = isOnFoundation && !isSelected && !isDropTarget && !isHinted
    val goldBrush = remember(isDark) { foundationGoldBrush(isDark) }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            // Soft outer golden glow only on foundation stacks
            .drawBehind {
                if (useGoldFoundationBorder) {
                    val radiusPx = cornerRadius.toPx()
                    drawRoundRect(
                        brush = goldBrush,
                        alpha = if (isDark) 0.20f else 0.16f,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 4.dp.toPx()),
                    )
                    drawRoundRect(
                        brush = goldBrush,
                        alpha = if (isDark) 0.36f else 0.28f,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.24f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.28f),
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.cardFace, palette.cardFaceBottom),
                ),
            )
            // Subtle inner top-edge sheen
            .drawBehind {
                val stroke = 0.75.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(0f, stroke * 0.5f),
                    end = Offset(size.width, stroke * 0.5f),
                    strokeWidth = stroke,
                )
            }
            .let { baseModifier ->
                if (useGoldFoundationBorder) {
                    baseModifier.border(width = borderWidth, brush = goldBrush, shape = shape)
                } else {
                    baseModifier.border(width = borderWidth, color = borderColor, shape = shape)
                }
            },
    ) {
        val density = LocalDensity.current
        val cardWidth = maxWidth
        val cardHeight = maxHeight
        val widthPx = with(density) { cardWidth.toPx() }
        val rankFontSize = (widthPx * 0.265f / density.density).coerceIn(11f, 21f).sp
        val headerSuitDp = ((widthPx * 0.23f) / density.density).coerceIn(10.5f, 19f).dp

        // Top high-legibility strip: tightly matched rank cap-height & vector suit icon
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
                    fontSize = rankFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = rankFontSize,
                    letterSpacing = if (card.rank == Rank.TEN) (-0.8).sp else 0.sp,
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.73f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = cardHeight * 0.03f),
                contentAlignment = Alignment.Center,
            ) {
                val pipSize = if (card.rank == Rank.ACE) cardWidth * 0.84f else cardWidth * 0.76f
                SuitIconCanvas(
                    suit = card.suit,
                    color = suitColor,
                    modifier = Modifier.size(pipSize),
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
            isFoundation -> 2.dp
            else -> 1.dp
        },
        animationSpec = tween(durationMillis = 150),
        label = "slotBorderWidth",
    )

    val useGoldFoundationBorder = isFoundation && !isDropTarget && !isHinted
    val goldBrush = remember(isDark) { foundationGoldBrush(isDark) }

    Box(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .drawBehind {
                if (useGoldFoundationBorder) {
                    val radiusPx = cornerRadius.toPx()
                    drawRoundRect(
                        brush = goldBrush,
                        alpha = if (isDark) 0.18f else 0.15f,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 4.dp.toPx()),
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
            .let { baseModifier ->
                if (useGoldFoundationBorder) {
                    baseModifier.border(width = borderWidth, brush = goldBrush, shape = shape)
                } else {
                    baseModifier.border(width = borderWidth, color = borderColor, shape = shape)
                }
            },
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
