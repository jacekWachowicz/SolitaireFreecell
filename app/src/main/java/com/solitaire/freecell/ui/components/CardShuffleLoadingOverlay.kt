package com.solitaire.freecell.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.i18n.appString
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val DefaultPreviewCards = listOf(
    Card(Suit.SPADES, Rank.ACE),
    Card(Suit.HEARTS, Rank.KING),
    Card(Suit.DIAMONDS, Rank.QUEEN),
    Card(Suit.CLUBS, Rank.JACK),
    Card(Suit.HEARTS, Rank.TEN),
    Card(Suit.SPADES, Rank.SEVEN),
    Card(Suit.DIAMONDS, Rank.FOUR),
    Card(Suit.CLUBS, Rank.ACE),
    Card(Suit.HEARTS, Rank.FIVE),
    Card(Suit.SPADES, Rank.NINE),
)

@Composable
fun CardShuffleLoadingOverlay(
    previewCards: List<Card>,
    shuffleTick: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cards = remember(previewCards) {
        if (previewCards.size >= 8) {
            previewCards.take(10)
        } else {
            (previewCards + DefaultPreviewCards).distinctBy { it.id }.take(10)
        }
    }

    val transition = rememberInfiniteTransition(label = "shuffleLoop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shufflePhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.scrim.copy(alpha = 0.48f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(112.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    cards.forEachIndexed { index, card ->
                        // Combine real candidate shuffle ticks with continuous orbital riffle motion
                        val slot = (index + shuffleTick * 3) % cards.size
                        val slotProgress = (slot.toFloat() / cards.size.toFloat())
                        val theta = phase + slotProgress * (2.0 * PI).toFloat()

                        val waveX = sin(theta)
                        val waveLift = cos(theta * 2f)
                        val hopShift = if ((shuffleTick + index) % 2 == 0) 10.dp else (-10).dp
                        val animatedHop by animateDpAsState(
                            targetValue = hopShift,
                            animationSpec = tween(durationMillis = 90),
                            label = "hop_$index",
                        )

                        val offsetX = (waveX * 68f).dp + animatedHop * 0.4f
                        val offsetY = (-abs(cos(theta)) * 18f + waveLift * 6f).dp
                        val rotationDeg = waveX * 16f
                        val scale = 0.88f + 0.14f * ((cos(theta) + 1f) * 0.5f)
                        val depth = cos(theta) + (index * 0.01f)

                        PlayingCardView(
                            card = card,
                            modifier = Modifier
                                .width(44.dp)
                                .zIndex(10f + depth)
                                .offset(x = offsetX, y = offsetY)
                                .graphicsLayer {
                                    rotationZ = rotationDeg
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = appString(R.string.preparing_deal),
                    color = colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
