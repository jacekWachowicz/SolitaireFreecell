package com.solitaire.freecell

import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.game.TableauLayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableauLayoutCalculatorTest {

    private fun card(rank: Rank, suit: Suit) = Card(suit, rank)

    @Test
    fun uniformStepUsedWhenAmpleVerticalSpaceAvailable() {
        val col = listOf(
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.HEARTS),
            card(Rank.JACK, Suit.CLUBS),
            card(Rank.TEN, Suit.DIAMONDS),
        )
        val layout = TableauLayoutCalculator.computeColumnLayout(
            cards = col,
            cardHeightDp = 70f,
            availableHeightDp = 240f,
            isLandscape = true,
            isExpanded = false,
        )
        val idealStep = TableauLayoutCalculator.idealStepDp(70f, isLandscape = true)
        assertTrue(layout.compressedIndices.isEmpty())
        assertEquals(4, layout.offsetsDp.size)
        for (i in 0 until 3) {
            assertEquals(idealStep, layout.offsetsDp[i + 1] - layout.offsetsDp[i], 0.01f)
        }
    }

    @Test
    fun landscapeTightColumnCompressesInteriorSortedRunAndExpandsOnTap() {
        // 5-7-2-K-5-J + sorted alternating run 10-9-8-7-6
        val col = listOf(
            card(Rank.FIVE, Suit.SPADES),   // 0
            card(Rank.SEVEN, Suit.HEARTS),  // 1
            card(Rank.TWO, Suit.SPADES),    // 2
            card(Rank.KING, Suit.CLUBS),    // 3
            card(Rank.FIVE, Suit.DIAMONDS), // 4
            card(Rank.JACK, Suit.SPADES),   // 5 (top anchor of sorted run J-10-9-8-7-6)
            card(Rank.TEN, Suit.HEARTS),    // 6 (interior sorted)
            card(Rank.NINE, Suit.CLUBS),    // 7 (interior sorted)
            card(Rank.EIGHT, Suit.DIAMONDS),// 8 (interior sorted)
            card(Rank.SEVEN, Suit.SPADES),  // 9 (interior sorted)
            card(Rank.SIX, Suit.HEARTS),    // 10 (bottom playable card)
        )
        val cardHeight = 68f
        val availableHeight = 235f
        val idealStep = TableauLayoutCalculator.idealStepDp(cardHeight, isLandscape = true)

        val normal = TableauLayoutCalculator.computeColumnLayout(
            cards = col,
            cardHeightDp = cardHeight,
            availableHeightDp = availableHeight,
            isLandscape = true,
            isExpanded = false,
        )
        assertEquals(setOf(6, 7, 8, 9), normal.compressedIndices)
        // Unsorted cards + Jack remain readable while sorted interior compresses
        for (i in 0..5) {
            val step = normal.offsetsDp[i + 1] - normal.offsetsDp[i]
            assertEquals("Card $i should retain ideal step", idealStep, step, 0.01f)
        }
        val compressedStep = normal.offsetsDp[7] - normal.offsetsDp[6]
        assertTrue("Sorted interior cards should compress", compressedStep < idealStep - 1.5f)
        assertTrue(
            "Column must fit inside available height",
            normal.offsetsDp.last() + cardHeight <= availableHeight + 0.1f,
        )

        // Tap-to-expand: interior sorted cards expand to full readable step, cards above compress
        val expanded = TableauLayoutCalculator.computeColumnLayout(
            cards = col,
            cardHeightDp = cardHeight,
            availableHeightDp = availableHeight,
            isLandscape = true,
            isExpanded = true,
        )
        assertEquals(setOf(0, 1, 2, 3, 4, 5), expanded.compressedIndices)
        for (i in 6..9) {
            val step = expanded.offsetsDp[i + 1] - expanded.offsetsDp[i]
            assertEquals("Expanded card $i should have full readable step", idealStep, step, 0.01f)
        }
        assertTrue(
            "Expanded column must still fit inside available height",
            expanded.offsetsDp.last() + cardHeight <= availableHeight + 0.1f,
        )
    }
}
