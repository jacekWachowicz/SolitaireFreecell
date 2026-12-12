package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.HintEngine
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HintEngineTest {

    @Test
    fun hintPrioritizesSafeFoundationMoveOverTableauMove() {
        val aceHearts = Card(Suit.HEARTS, Rank.ACE)
        val sevenSpades = Card(Suit.SPADES, Rank.SEVEN)
        val eightDiamonds = Card(Suit.DIAMONDS, Rank.EIGHT)
        val state = GameState(
            dealNumber = 1,
            difficulty = Difficulty.MEDIUM,
            freeCells = listOf(sevenSpades, null, null, null),
            foundations = List(4) { emptyList() },
            tableau = listOf(
                listOf(aceHearts),
                listOf(eightDiamonds),
                emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), emptyList(),
            ),
            initialTableau = List(8) { emptyList() },
        )

        val hint = HintEngine.findBestHint(state)
        assertNotNull(hint)
        assertEquals(CardLocation.Tableau(0), hint!!.from)
        assertEquals(CardLocation.Foundation(0), hint.to)
        assertEquals(listOf(aceHearts), hint.cards)
    }

    @Test
    fun hintReturnsNullOnWonBoard() {
        val foundations = Suit.entries.map { suit ->
            Rank.entries.map { rank -> Card(suit, rank) }
        }
        val wonState = GameState(
            dealNumber = 1,
            difficulty = Difficulty.EASY,
            freeCells = List(4) { null },
            foundations = foundations,
            tableau = List(8) { emptyList() },
            initialTableau = List(8) { emptyList() },
        )

        assertNull(HintEngine.findBestHint(wonState))
    }
}
