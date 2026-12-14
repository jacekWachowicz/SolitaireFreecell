package com.solitaire.freecell.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.MiniPlayingCardView
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme

@Composable
fun MiniSavedBoardPreview(
    gameState: GameState,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val cardWidth = 14.5.dp
    val cardHeight = cardWidth / CARD_ASPECT_RATIO
    val colGap = 2.5.dp
    val maxCardsPerColumn = 7
    val stepY = 11.dp
    val boardHeight = cardHeight + stepY * (maxCardsPerColumn - 1)
    val boardAlpha = if (isDark) 0.42f else 0.48f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.28f to Color.White,
                        1.0f to Color.White,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 24.dp, y = 14.dp)
                .height(boardHeight)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(1f, 0.5f)
                    rotationZ = 18f
                    scaleX = 1.5f
                    scaleY = 1.5f
                    alpha = boardAlpha
                },
            horizontalArrangement = Arrangement.spacedBy(colGap),
        ) {
            for (colIdx in 0 until GameState.TABLEAU_COLUMN_COUNT) {
                val colCards = gameState.tableau.getOrNull(colIdx).orEmpty().takeLast(maxCardsPerColumn)
                Box(modifier = Modifier.width(cardWidth)) {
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
