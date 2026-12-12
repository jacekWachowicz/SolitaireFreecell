package com.solitaire.freecell.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    isDragging: Boolean = false,
) {
    val palette = LocalSolitaireCardPalette.current
    val suitColor = if (card.color == CardColor.RED) palette.cardRed else palette.cardBlack
    val cornerRadius = 9.dp
    val shape = RoundedCornerShape(cornerRadius)

    val hintAlpha by if (isHinted) {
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

    val borderStroke = when {
        isSelected -> BorderStroke(2.4.dp, palette.selectionColor)
        isHinted -> BorderStroke(2.4.dp, palette.hintColor.copy(alpha = hintAlpha))
        else -> BorderStroke(1.dp, palette.cardBorder)
    }

    val elevation = when {
        isDragging -> 14.dp
        isSelected -> 6.dp
        else -> 2.dp
    }

    Surface(
        modifier = modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .shadow(elevation = elevation, shape = shape, clip = false),
        shape = shape,
        border = borderStroke,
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
            val centerFontSize = (widthPx * 0.46f / density.density).coerceIn(16f, 40f).sp
            val isCourt = card.rank.value >= Rank.JACK.value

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

            if (isCourt) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = maxHeight * 0.27f, bottom = 5.dp, start = 5.dp, end = 5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(suitColor.copy(alpha = 0.08f))
                        .border(0.75.dp, suitColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = card.rank.label,
                            color = suitColor,
                            fontSize = (centerFontSize.value * 0.72f).sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = (centerFontSize.value * 0.72f).sp,
                        )
                        Text(
                            text = card.suit.symbol,
                            color = suitColor,
                            fontSize = (centerFontSize.value * 0.68f).sp,
                            lineHeight = (centerFontSize.value * 0.68f).sp,
                        )
                    }
                }
            } else {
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

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.selectionColor.copy(alpha = 0.12f)),
                )
            } else if (isHinted) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.hintColor.copy(alpha = 0.14f * hintAlpha)),
                )
            }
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
    val fillColor = if (isFoundation) palette.foundationContainer else palette.slotContainer
    val baseBorder = if (isFoundation) palette.foundationBorder else palette.slotBorder
    val borderColor = when {
        isDropTarget -> palette.selectionColor
        isHinted -> palette.hintColor
        else -> baseBorder
    }
    val borderWidth = if (isDropTarget || isHinted) 2.2.dp else 1.dp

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
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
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
