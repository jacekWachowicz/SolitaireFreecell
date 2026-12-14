package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.DealGenerator
import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.domain.engine.FreeCellSolver
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DealGeneratorTest {

    @Test
    fun allDifficultiesGenerateValidNatural52CardDealsWithExactDistribution() {
        val random = Random(42)
        for (difficulty in Difficulty.entries) {
            repeat(4) {
                val deal = DealGenerator.generateDeal(difficulty, random)
                assertEquals(difficulty, deal.difficulty)
                assertTrue(deal.dealNumber in 10_000..99_999)
                assertEquals(4, deal.freeCells.size)
                assertTrue(deal.freeCells.all { it == null })
                assertEquals(4, deal.foundations.size)
                assertTrue(deal.foundations.all { it.isEmpty() })
                assertEquals(8, deal.tableau.size)
                assertEquals(listOf(7, 7, 7, 7, 6, 6, 6, 6), deal.tableau.map { it.size })

                val allCards = deal.tableau.flatten()
                assertEquals(52, allCards.size)
                assertEquals(52, allCards.map { it.id }.toSet().size)

                // Easy deals must not be auto-completable from turn 0
                assertFalse("Deal for $difficulty must not be trivially auto-completable", FreeCellRules.canAutoComplete(deal))

                // No deal should put all 4 Aces on row 0 or all 4 Kings on the bottom
                val row0Aces = deal.tableau.count { it.first().rank == Rank.ACE }
                val bottomKings = deal.tableau.count { it.last().rank == Rank.KING }
                assertTrue("Deal for $difficulty looks degenerate (row0Aces=$row0Aces)", row0Aces < 4)
                assertTrue("Deal for $difficulty looks degenerate (bottomKings=$bottomKings)", bottomKings < 4)

                // Verify generated deal is solvable by FreeCellSolver
                val solveResult = FreeCellSolver.solve(deal, maxNodes = 3200)
                assertTrue("Deal for $difficulty should be solvable", solveResult.solvable)

                // Verify strict Ace-layer rules per difficulty
                val bottomAces = DealGenerator.acesInBottomTwoLayers(deal.tableau)
                when (difficulty) {
                    Difficulty.EASY -> assertTrue("Easy bottomAces=$bottomAces", bottomAces in 2..4)
                    Difficulty.MEDIUM -> assertTrue("Medium bottomAces=$bottomAces", bottomAces in 1..2)
                    Difficulty.HARD -> assertTrue("Hard bottomAces=$bottomAces", bottomAces in 0..1)
                    Difficulty.EXPERT -> assertEquals("Expert must have 0 bottom/second-layer Aces", 0, bottomAces)
                }
            }
        }
    }

    @Test
    fun difficultyBurialIncreasesFromEasyToExpert() {
        val random = Random(12345)
        val easyAvgBurial = (0 until 6).map {
            DealGenerator.computeMetrics(DealGenerator.generateDeal(Difficulty.EASY, random).tableau).burialScore
        }.average()

        val expertAvgBurial = (0 until 6).map {
            DealGenerator.computeMetrics(DealGenerator.generateDeal(Difficulty.EXPERT, random).tableau).burialScore
        }.average()

        assertTrue(
            "Expected Expert burial ($expertAvgBurial) > Easy burial ($easyAvgBurial)",
            expertAvgBurial > easyAvgBurial,
        )
    }

    @Test
    fun unshuffledPlaceholderHasOrdered52CardTableauAndZeroDealNumber() {
        val unshuffled = DealGenerator.unshuffledTableau()
        assertEquals(8, unshuffled.size)
        assertEquals(listOf(7, 7, 7, 7, 6, 6, 6, 6), unshuffled.map { it.size })

        val flattened = unshuffled.flatten()
        assertEquals(Card.fullDeck(), flattened)
        assertEquals(52, flattened.map { it.id }.toSet().size)
        assertEquals((Rank.ACE.value..Rank.SEVEN.value).map { Card(Suit.SPADES, Rank.fromValue(it)) }, unshuffled[0])
        assertEquals(Card(Suit.DIAMONDS, Rank.KING), unshuffled[7].last())

        val placeholder = DealGenerator.createUnshuffledPlaceholder(Difficulty.HARD)
        assertEquals(0, placeholder.dealNumber)
        assertEquals(Difficulty.HARD, placeholder.difficulty)
        assertTrue(placeholder.freeCells.all { it == null })
        assertTrue(placeholder.foundations.all { it.isEmpty() })
        assertEquals(unshuffled, placeholder.tableau)
        assertEquals(unshuffled, placeholder.initialTableau)
    }
}
