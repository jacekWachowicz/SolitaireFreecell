package com.solitaire.freecell.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette

const val CARD_ASPECT_RATIO = 5f / 7f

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
    val suitColor = if (card.color == CardColor.RED) palette.cardRed else palette.cardBlack
    val cornerRadius = 9.dp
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
        isSelected || isDropTarget || isHinted -> 2.5.dp
        isOnFoundation -> 2.2.dp
        else -> 1.dp
    }
    val borderWidth by animateDpAsState(
        targetValue = targetBorderWidth,
        animationSpec = tween(durationMillis = 150),
        label = "cardBorderWidth",
    )

    val elevation by animateDpAsState(
        targetValue = when {
            isDragging -> 14.dp
            isSelected || isDropTarget -> 6.dp
            else -> 2.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "cardElevation",
    )

    Surface(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .shadow(elevation = elevation, shape = shape, clip = false),
        shape = shape,
        border = BorderStroke(borderWidth, borderColor),
        color = Color.Transparent,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.cardFace, palette.cardFaceBottom),
                    ),
                ),
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val rankFontSize = (widthPx * 0.24f / density.density).coerceIn(10f, 20f).sp
            val smallSuitFontSize = (widthPx * 0.22f / density.density).coerceIn(9f, 18f).sp
            val centerFontSize = (widthPx * 0.44f / density.density).coerceIn(15f, 38f).sp

            // Top high-legibility strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = card.rank.label,
                    color = suitColor,
                    fontSize = rankFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = rankFontSize,
                    maxLines = 1,
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = smallSuitFontSize,
                    fontWeight = FontWeight.Bold,
                    lineHeight = smallSuitFontSize,
                    maxLines = 1,
                )
            }

            // Center emblem (clean royal vector emblems for J/Q/K without any inner box)
            when (card.rank) {
                Rank.KING, Rank.QUEEN, Rank.JACK -> {
                    val emblemSize = maxWidth * 0.44f
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = maxHeight * 0.14f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RoyalEmblemCanvas(
                            rank = card.rank,
                            color = suitColor,
                            accentColor = palette.xpGold,
                            modifier = Modifier.size(emblemSize),
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = card.suit.symbol,
                            color = suitColor,
                            fontSize = (centerFontSize.value * 0.72f).sp,
                            lineHeight = (centerFontSize.value * 0.72f).sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Rank.ACE -> {
                    Text(
                        text = card.suit.symbol,
                        color = suitColor,
                        fontSize = (centerFontSize.value * 1.15f).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = maxHeight * 0.12f),
                    )
                }
                else -> {
                    Text(
                        text = card.suit.symbol,
                        color = suitColor,
                        fontSize = centerFontSize,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = maxHeight * 0.14f),
                    )
                }
            }

            // Smooth fade overlays for selection / drop target / hint
            if (selectionAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.selectionBlue.copy(alpha = 0.14f * selectionAlpha)),
                )
            }
            if (dropAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.dropTargetColor.copy(alpha = 0.16f * dropAlpha)),
                )
            }
            if (hintAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.hintColor.copy(alpha = 0.18f * hintAlpha)),
                )
            }
        }
    }
}

@Composable
private fun RoyalEmblemCanvas(
    rank: Rank,
    color: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (rank) {
            Rank.KING -> {
                // Classic 3-point royal crown
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.78f)
                    lineTo(w * 0.10f, h * 0.30f)
                    lineTo(w * 0.32f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.52f)
                    lineTo(w * 0.90f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.78f)
                    close()
                }
                drawPath(path = crown, color = accentColor.copy(alpha = 0.28f))
                drawPath(path = crown, color = color, style = stroke)
                drawLine(
                    color = color,
                    start = Offset(w * 0.14f, h * 0.88f),
                    end = Offset(w * 0.86f, h * 0.88f),
                    strokeWidth = w * 0.09f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = accentColor, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.15f))
            }

            Rank.QUEEN -> {
                // Elegant 5-point tiara
                val tiara = Path().apply {
                    moveTo(w * 0.15f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.42f)
                    lineTo(w * 0.31f, h * 0.56f)
                    lineTo(w * 0.38f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.28f)
                    lineTo(w * 0.69f, h * 0.56f)
                    lineTo(w * 0.88f, h * 0.42f)
                    lineTo(w * 0.85f, h * 0.80f)
                    close()
                }
                drawPath(path = tiara, color = accentColor.copy(alpha = 0.24f))
                drawPath(path = tiara, color = color, style = stroke)
                drawCircle(color = accentColor, radius = w * 0.055f, center = Offset(w * 0.38f, h * 0.22f))
                drawCircle(color = accentColor, radius = w * 0.055f, center = Offset(w * 0.62f, h * 0.22f))
            }

            Rank.JACK -> {
                // Sleek heraldic shield crest
                val shield = Path().apply {
                    moveTo(w * 0.22f, h * 0.20f)
                    lineTo(w * 0.78f, h * 0.20f)
                    lineTo(w * 0.78f, h * 0.56f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.56f)
                    close()
                }
                drawPath(path = shield, color = color.copy(alpha = 0.12f))
                drawPath(path = shield, color = color, style = stroke)
                drawLine(
                    color = accentColor,
                    start = Offset(w * 0.34f, h * 0.40f),
                    end = Offset(w * 0.66f, h * 0.40f),
                    strokeWidth = w * 0.08f,
                    cap = StrokeCap.Round,
                )
            }

            else -> Unit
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
    cornerRadius: Dp = 9.dp,
) {
    val palette = LocalSolitaireCardPalette.current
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
            isDropTarget || isHinted -> 2.4.dp
            isFoundation -> 2.dp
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
