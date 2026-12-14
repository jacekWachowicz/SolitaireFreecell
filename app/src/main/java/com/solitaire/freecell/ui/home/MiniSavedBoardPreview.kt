package com.solitaire.freecell.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.MiniPlayingCardView
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette

@Composable
private fun MiniSlotOutline(
    cardWidth: Dp,
    cardHeight: Dp,
    isFoundation: Boolean,
) {
    val palette = LocalSolitaireCardPalette.current
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .clip(shape)
            .background(if (isFoundation) palette.foundationContainer else palette.slotContainer)
            .border(
                width = 0.6.dp,
                color = if (isFoundation) palette.foundationBorder else palette.slotBorder,
                shape = shape,
            ),
    )
}

@Composable
fun MiniSavedBoardPreview(
    gameState: GameState,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val cardWidth = 17.dp
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    val colGap = 2.dp
    val centerDividerGap = 4.dp
    val stepY = 4.5.dp
    val boardAlpha = if (isDark) 0.40f else 0.46f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.26f to Color.White,
                        1.0f to Color.White,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-10).dp, y = (-6).dp)
                .graphicsLayer {
                    rotationZ = -18f
                    scaleX = 1.04f
                    scaleY = 1.04f
                    alpha = boardAlpha
                },
        ) {
            // Top row: 4 FreeCells + 4 Foundations
            Row(
                horizontalArrangement = Arrangement.spacedBy(colGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until GameState.FREE_CELL_COUNT) {
                    val card = gameState.freeCells.getOrNull(i)
                    if (card != null) {
                        MiniPlayingCardView(card = card, cardWidth = cardWidth)
                    } else {
                        MiniSlotOutline(cardWidth = cardWidth, cardHeight = cardHeight, isFoundation = false)
                    }
                }
                Spacer(modifier = Modifier.width(centerDividerGap - colGap))
                for (i in 0 until GameState.FOUNDATION_COUNT) {
                    val topCard = gameState.foundations.getOrNull(i)?.lastOrNull()
                    if (topCard != null) {
                        MiniPlayingCardView(card = topCard, cardWidth = cardWidth)
                    } else {
                        MiniSlotOutline(cardWidth = cardWidth, cardHeight = cardHeight, isFoundation = true)
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Tableau: 8 columns showing real live cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(colGap),
            ) {
                for (colIdx in 0 until GameState.TABLEAU_COLUMN_COUNT) {
                    val colCards = gameState.tableau.getOrNull(colIdx).orEmpty().take(9)
                    Box(modifier = Modifier.width(cardWidth)) {
                        if (colCards.isEmpty()) {
                            MiniSlotOutline(cardWidth = cardWidth, cardHeight = cardHeight, isFoundation = false)
                        } else {
                            colCards.forEachIndexed { rowIdx, card ->
                                MiniPlayingCardView(
                                    card = card,
                                    cardWidth = cardWidth,
                                    modifier = Modifier.offset(y = stepY * rowIdx),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
