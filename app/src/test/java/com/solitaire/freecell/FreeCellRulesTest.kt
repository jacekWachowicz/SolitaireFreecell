package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import com.solitaire.freecell.ui.game.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeCellRulesTest {

    private fun emptyState(
        freeCells: List<Card?> = List(4) { null },
        foundations: List<List<Card>> = List(4) { emptyList() },
        tableau: List<List<Card>> = List(8) { emptyList() },
    ): GameState = GameState(
        dealNumber = 1,
        difficulty = Difficulty.MEDIUM,
        freeCells = freeCells,
        foundations = foundations,
        tableau = tableau,
        initialTableau = tableau,
    )

    @Test
    fun supermoveFormula_respectsNonEmptyAndEmptyDestinations() {
        // 4 empty free cells, 0 empty columns -> (1 + 4) * 2^0 = 5
        assertEquals(5, FreeCellRules.maxMovableCards(4, 0, movingToEmptyTableau = false))
        // 2 empty free cells, 1 empty column -> non-empty target = (1 + 2) * 2 = 6; empty target = (1 + 2) * 1 = 3
        assertEquals(6, FreeCellRules.maxMovableCards(2, 1, movingToEmptyTableau = false))
        assertEquals(3, FreeCellRules.maxMovableCards(2, 1, movingToEmptyTableau = true))
        // 4 empty free cells, 2 empty columns -> empty target = (1 + 4) * 2^(2-1) = 10
        assertEquals(10, FreeCellRules.maxMovableCards(4, 2, movingToEmptyTableau = true))
        // 0 empty free cells, 2 empty columns -> non-empty = 4, empty = 2
        assertEquals(4, FreeCellRules.maxMovableCards(0, 2, movingToEmptyTableau = false))
        assertEquals(2, FreeCellRules.maxMovableCards(0, 2, movingToEmptyTableau = true))
    }

    @Test
    fun supermoveToEmptyColumn_rejectsSequenceExceedingReducedCapacity() {
        // 1 empty free cell, 1 empty tableau column (col 2), 6 other non-empty columns
        // Capacity to empty column = (1 + 1) * 2^(1 - 1) = 2
        val seqOf3 = listOf(
            Card(Suit.SPADES, Rank.FIVE),
            Card(Suit.HEARTS, Rank.FOUR),
            Card(Suit.CLUBS, Rank.THREE),
        )
        val state = emptyState(
            freeCells = listOf(null, Card(Suit.DIAMONDS, Rank.KING), Card(Suit.SPADES, Rank.KING), Card(Suit.CLUBS, Rank.KING)),
            tableau = listOf(
                listOf(Card(Suit.DIAMONDS, Rank.TEN)) + seqOf3,
                listOf(Card(Suit.HEARTS, Rank.SIX)), // valid non-empty target for 5♠!
                emptyList(), // only empty column
                listOf(Card(Suit.CLUBS, Rank.NINE)),
                listOf(Card(Suit.SPADES, Rank.NINE)),
                listOf(Card(Suit.HEARTS, Rank.NINE)),
                listOf(Card(Suit.DIAMONDS, Rank.NINE)),
                listOf(Card(Suit.CLUBS, Rank.TEN)),
            ),
        )

        // Capacity to non-empty col 1 is (1 + 1) * 2^1 = 4 -> seqOf3 allowed!
        assertTrue(FreeCellRules.canMove(state, CardLocation.Tableau(0), 1, CardLocation.Tableau(1)))
        // Capacity to empty col 2 is (1 + 1) * 2^0 = 2 -> seqOf3 MUST be rejected!
        assertFalse(FreeCellRules.canMove(state, CardLocation.Tableau(0), 1, CardLocation.Tableau(2)))
        // Moving just 2 cards (4♥, 3♣) to empty col 2 IS allowed!
        assertTrue(FreeCellRules.canMove(state, CardLocation.Tableau(0), 2, CardLocation.Tableau(2)))
    }

    @Test
    fun foundationStacking_locksCardsOncePlacedOnFoundation() {
        val aceSpades = Card(Suit.SPADES, Rank.ACE)
        val twoSpades = Card(Suit.SPADES, Rank.TWO)
        val threeHearts = Card(Suit.HEARTS, Rank.THREE)
        val state = emptyState(
            freeCells = listOf(aceSpades, twoSpades, null, null),
            tableau = listOf(
                listOf(threeHearts),
                emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )

        // Ace goes to empty foundation 0
        val (s1, m1) = FreeCellRules.applyMove(state, CardLocation.FreeCell(0), null, CardLocation.Foundation(0))!!
        assertEquals(10, s1.score)
        assertEquals(1, s1.moveCount)
        assertFalse(m1.isAutoMove)

        // Two of spades cannot go to empty foundation 1, must go onto Ace of spades
        assertFalse(FreeCellRules.canMove(s1, CardLocation.FreeCell(1), null, CardLocation.Foundation(1)))
        val (s2, _) = FreeCellRules.applyMove(s1, CardLocation.FreeCell(1), null, CardLocation.Foundation(0))!!
        assertEquals(20, s2.score)

        // Cards placed on foundations are locked (cannot be moved back to Tableau or FreeCell; Undo only)
        assertFalse(FreeCellRules.canMove(s2, CardLocation.Foundation(0), null, CardLocation.Tableau(0)))
        assertFalse(FreeCellRules.canMove(s2, CardLocation.Foundation(0), null, CardLocation.FreeCell(2)))
        assertNull(FreeCellRules.resolveTapSelection(s2, CardLocation.Foundation(0), null))
    }

    @Test
    fun safeAutoFoundationRule_onlyMovesWhenOppositeColorFoundationsAreHighEnough() {
        val state = emptyState(
            freeCells = listOf(
                Card(Suit.SPADES, Rank.THREE),
                Card(Suit.HEARTS, Rank.TWO),
                null,
                null,
            ),
            foundations = listOf(
                listOf(Card(Suit.SPADES, Rank.ACE), Card(Suit.SPADES, Rank.TWO)),
                listOf(Card(Suit.HEARTS, Rank.ACE)),
                listOf(Card(Suit.DIAMONDS, Rank.ACE), Card(Suit.DIAMONDS, Rank.TWO)),
                emptyList(),
            ),
        )

        // 3♠ is NOT safe yet because 2♥ is not on foundation (only A♥ is), even though 2♦ is.
        assertFalse(FreeCellRules.isSafeToAutoMoveToFoundation(state, Card(Suit.SPADES, Rank.THREE)))
        // 2♥ IS always safe (rank <= 2)
        assertTrue(FreeCellRules.isSafeToAutoMoveToFoundation(state, Card(Suit.HEARTS, Rank.TWO)))

        val safeMove = FreeCellRules.findSafeAutoFoundationMove(state)
        assertNotNull(safeMove)
        assertEquals(Card(Suit.HEARTS, Rank.TWO), safeMove!!.cards.first())

        val (afterTwoHearts, _) = FreeCellRules.applyMove(state, safeMove.from, null, safeMove.to, isAutoMove = true)!!
        // Auto-move does not increment moveCount, does award +10 score
        assertEquals(0, afterTwoHearts.moveCount)
        assertEquals(10, afterTwoHearts.score)
        // Now both red foundations >= 2, so 3♠ IS safe!
        assertTrue(FreeCellRules.isSafeToAutoMoveToFoundation(afterTwoHearts, Card(Suit.SPADES, Rank.THREE)))
    }

    @Test
    fun canAutoComplete_detectsNonIncreasingColumnsAndDrivesToVictory() {
        val orderedState = emptyState(
            freeCells = listOf(Card(Suit.CLUBS, Rank.TWO), null, null, null),
            foundations = Suit.entries.map { suit ->
                Rank.entries.filter { it.value <= 11 && !(suit == Suit.CLUBS && it.value >= 2) && !(suit == Suit.HEARTS && it.value == 11) }
                    .map { Card(suit, it) }
            },
            tableau = listOf(
                listOf(Card(Suit.SPADES, Rank.KING), Card(Suit.SPADES, Rank.QUEEN)),
                listOf(Card(Suit.HEARTS, Rank.KING), Card(Suit.HEARTS, Rank.QUEEN), Card(Suit.HEARTS, Rank.JACK)),
                listOf(Card(Suit.DIAMONDS, Rank.KING), Card(Suit.DIAMONDS, Rank.QUEEN)),
                listOf(Card(Suit.CLUBS, Rank.KING), Card(Suit.CLUBS, Rank.QUEEN)),
                emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )

        // Complete the lower cards on CLUBS foundation so only 2♣+ remain... wait: put A♣ on clubs foundation and remaining 2..J in tableau
        val cleanTableauState = emptyState(
            foundations = Suit.entries.map { suit ->
                listOf(Card(suit, Rank.ACE))
            },
            tableau = listOf(
                Rank.entries.filter { it.value in 2..13 }.sortedByDescending { it.value }.map { Card(Suit.SPADES, it) },
                Rank.entries.filter { it.value in 2..13 }.sortedByDescending { it.value }.map { Card(Suit.HEARTS, it) },
                Rank.entries.filter { it.value in 2..13 }.sortedByDescending { it.value }.map { Card(Suit.CLUBS, it) },
                Rank.entries.filter { it.value in 2..13 }.sortedByDescending { it.value }.map { Card(Suit.DIAMONDS, it) },
                emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )

        assertTrue(FreeCellRules.canAutoComplete(cleanTableauState))

        var current = cleanTableauState
        var steps = 0
        while (!current.isWon) {
            val next = FreeCellRules.findNextAutoCompleteMove(current)
            assertNotNull("Expected auto-complete move at step $steps", next)
            current = FreeCellRules.applyMove(current, next!!.from, null, next.to, isAutoMove = true)!!.first
            steps++
        }
        assertTrue(current.isWon)
        assertEquals(48, steps)

        // Inversion in a column must return false for canAutoComplete
        val inverted = cleanTableauState.copy(
            tableau = listOf(
                listOf(Card(Suit.SPADES, Rank.THREE), Card(Suit.SPADES, Rank.FIVE)),
                emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        assertFalse(FreeCellRules.canAutoComplete(inverted))
        assertTrue(orderedState.tableau[0].size == 2)
    }

    @Test
    fun stalemateDetection_returnsFalseWhenNoProductiveMovesExist() {
        // All 4 FreeCells occupied, 4 Foundations empty with no Aces exposed,
        // 8 columns each ending in a King/Queen that cannot stack onto any other column and no empty slots
        val deadlock = emptyState(
            freeCells = listOf(
                Card(Suit.SPADES, Rank.KING),
                Card(Suit.HEARTS, Rank.KING),
                Card(Suit.CLUBS, Rank.KING),
                Card(Suit.DIAMONDS, Rank.KING),
            ),
            tableau = listOf(
                listOf(Card(Suit.SPADES, Rank.TEN)),
                listOf(Card(Suit.CLUBS, Rank.TEN)),
                listOf(Card(Suit.HEARTS, Rank.TEN)),
                listOf(Card(Suit.DIAMONDS, Rank.TEN)),
                listOf(Card(Suit.SPADES, Rank.QUEEN)),
                listOf(Card(Suit.CLUBS, Rank.QUEEN)),
                listOf(Card(Suit.HEARTS, Rank.QUEEN)),
                listOf(Card(Suit.DIAMONDS, Rank.QUEEN)),
            ),
        )

        assertFalse(FreeCellRules.hasAnyProductiveMoves(deadlock))
        assertNull(FreeCellRules.findSmartMoveTarget(deadlock, CardLocation.FreeCell(0)))
    }

    @Test
    fun resolveTapSelection_highlightsFullOrClampedMovableTail_andRejectsUnmovable() {
        val seq = listOf(
            Card(Suit.SPADES, Rank.SIX),
            Card(Suit.HEARTS, Rank.FIVE),
            Card(Suit.CLUBS, Rank.FOUR),
        )
        // 1 empty free cell, 0 empty columns -> max movable = 2 cards!
        // Even with NO tableau 7 on the board, tapping 6♠ clamps to 2 movable cards (5♥, 4♣),
        // tapping 5♥ selects (5♥, 4♣), tapping 4♣ selects (4♣), tapping above 6♠ returns null.
        val clampedState = emptyState(
            freeCells = listOf(null, Card(Suit.SPADES, Rank.KING), Card(Suit.HEARTS, Rank.KING), Card(Suit.DIAMONDS, Rank.KING)),
            tableau = listOf(
                listOf(Card(Suit.DIAMONDS, Rank.TEN)) + seq,
                listOf(Card(Suit.SPADES, Rank.TEN)),
                listOf(Card(Suit.CLUBS, Rank.NINE)),
                listOf(Card(Suit.HEARTS, Rank.NINE)),
                listOf(Card(Suit.SPADES, Rank.NINE)),
                listOf(Card(Suit.DIAMONDS, Rank.NINE)),
                listOf(Card(Suit.CLUBS, Rank.TEN)),
                listOf(Card(Suit.HEARTS, Rank.TEN)),
            ),
        )

        val clamped = FreeCellRules.resolveTapSelection(clampedState, CardLocation.Tableau(0), 1)
        assertNotNull(clamped)
        assertEquals(2, clamped!!.first)
        assertEquals(listOf(Card(Suit.HEARTS, Rank.FIVE), Card(Suit.CLUBS, Rank.FOUR)), clamped.second)

        // With 2 free cells -> capacity 3: tapping 6♠ selects all 3 EVEN with only FreeCells open!
        val fullCapacityState = clampedState.copy(
            freeCells = listOf(null, null, Card(Suit.HEARTS, Rank.KING), Card(Suit.DIAMONDS, Rank.KING)),
        )
        val full = FreeCellRules.resolveTapSelection(fullCapacityState, CardLocation.Tableau(0), 1)
        assertNotNull(full)
        assertEquals(1, full!!.first)
        assertEquals(seq, full.second)

        // Tapping 5♥ selects (5♥, 4♣); tapping 4♣ selects only (4♣)
        val mid = FreeCellRules.resolveTapSelection(fullCapacityState, CardLocation.Tableau(0), 2)
        assertNotNull(mid)
        assertEquals(2, mid!!.first)
        assertEquals(listOf(Card(Suit.HEARTS, Rank.FIVE), Card(Suit.CLUBS, Rank.FOUR)), mid.second)

        val tip = FreeCellRules.resolveTapSelection(fullCapacityState, CardLocation.Tableau(0), 3)
        assertNotNull(tip)
        assertEquals(3, tip!!.first)
        assertEquals(listOf(Card(Suit.CLUBS, Rank.FOUR)), tip.second)

        // Buried non-sequence card (10♦ at index 0) cannot be selected
        assertNull(FreeCellRules.resolveTapSelection(fullCapacityState, CardLocation.Tableau(0), 0))
    }

    @Test
    fun hintPenaltyConstant_isTwoMinutes() {
        assertEquals(120L, GameViewModel.HINT_TIME_PENALTY_SECONDS)
    }
}
