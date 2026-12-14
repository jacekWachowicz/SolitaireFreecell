package com.solitaire.freecell.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.components.PlayingCardView
import com.solitaire.freecell.ui.theme.LocalIsDarkTheme

private val HeroShowcaseCards = listOf(
    Card(Suit.SPADES, Rank.ACE),
    Card(Suit.HEARTS, Rank.KING),
    Card(Suit.CLUBS, Rank.TEN),
    Card(Suit.DIAMONDS, Rank.QUEEN),
    Card(Suit.SPADES, Rank.JACK),
    Card(Suit.HEARTS, Rank.ACE),
    Card(Suit.CLUBS, Rank.KING),
    Card(Suit.DIAMONDS, Rank.SEVEN),
    Card(Suit.SPADES, Rank.QUEEN),
    Card(Suit.HEARTS, Rank.JACK),
    Card(Suit.CLUBS, Rank.ACE),
    Card(Suit.DIAMONDS, Rank.KING),
    Card(Suit.SPADES, Rank.NINE),
    Card(Suit.HEARTS, Rank.TEN),
    Card(Suit.CLUBS, Rank.QUEEN),
    Card(Suit.DIAMONDS, Rank.JACK),
    Card(Suit.SPADES, Rank.EIGHT),
    Card(Suit.DIAMONDS, Rank.ACE),
    Card(Suit.CLUBS, Rank.JACK),
    Card(Suit.HEARTS, Rank.SIX),
    Card(Suit.SPADES, Rank.KING),
    Card(Suit.DIAMONDS, Rank.NINE),
    Card(Suit.CLUBS, Rank.FIVE),
    Card(Suit.HEARTS, Rank.QUEEN),
    Card(Suit.SPADES, Rank.SEVEN),
    Card(Suit.DIAMONDS, Rank.FOUR),
    Card(Suit.CLUBS, Rank.THREE),
    Card(Suit.HEARTS, Rank.EIGHT),
)

@Composable
fun HomeHeroCardPattern(
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (isDark) 0.72f else 0.64f),
                        0.52f to Color.White.copy(alpha = if (isDark) 0.68f else 0.60f),
                        0.84f to Color.White.copy(alpha = 0.18f),
                        1.0f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        val cardWidth = if (isLandscape) 46.dp else 58.dp
        val cardHeight = cardWidth / CARD_ASPECT_RATIO
        val colPitch = cardWidth + 8.dp
        val rowStep = cardHeight * 0.44f
        val colCount = ((maxWidth + 160.dp) / colPitch).toInt().coerceIn(6, 15)
        val rowsPerCol = if (isLandscape) 3 else 4
        val startX = (maxWidth - colPitch * colCount) / 2f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = -12f
                    scaleX = 1.06f
                    scaleY = 1.06f
                },
        ) {
            for (col in 0 until colCount) {
                val x = startX + colPitch * col
                val staggerY = ((col % 3) * 14).dp - 18.dp
                for (row in 0 until rowsPerCol) {
                    val y = staggerY + rowStep * row
                    val cardIndex = (col * 5 + row * 3) % HeroShowcaseCards.size
                    val card = HeroShowcaseCards[cardIndex]
                    PlayingCardView(
                        card = card,
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .width(cardWidth)
                            .height(cardHeight),
                    )
                }
            }
        }
    }
}
