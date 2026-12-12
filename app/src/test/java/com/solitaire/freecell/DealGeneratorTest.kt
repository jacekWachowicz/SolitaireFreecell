package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.DealGenerator
import com.solitaire.freecell.domain.engine.FreeCellSolver
import com.solitaire.freecell.domain.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DealGeneratorTest {

    @Test
    fun allDifficultiesGenerateValid52CardDealsWithExactDistribution() {
        val random = Random(42)
        for (difficulty in Difficulty.entries) {
            repeat(5) {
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

                // Verify generated deal is solvable by FreeCellSolver
                val solveResult = FreeCellSolver.solve(deal, maxNodes = 3000)
                assertTrue("Deal for $difficulty should be solvable", solveResult.solvable)
            }
        }
    }

    @Test
    fun expertDealsHaveHigherBurialScoreThanEasyDealsOnAverage() {
        val random = Random(12345)
        val easyAvgBurial = (0 until 8).map {
            DealGenerator.computeMetrics(DealGenerator.generateDeal(Difficulty.EASY, random).tableau).burialScore
        }.average()

        val expertAvgBurial = (0 until 8).map {
            DealGenerator.computeMetrics(DealGenerator.generateDeal(Difficulty.EXPERT, random).tableau).burialScore
        }.average()

        assertTrue(
            "Expected Expert burial ($expertAvgBurial) > Easy burial ($easyAvgBurial)",
            expertAvgBurial > easyAvgBurial,
        )
    }
}
