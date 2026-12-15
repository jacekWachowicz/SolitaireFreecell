package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.DealGenerator
import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.domain.engine.FreeCellSolver
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.Difficulty
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FreeCellSolverTest {

    @Test
    fun findSolutionMovesReachesExactWonStateAcrossDifficulties() {
        val random = Random(99)
        for (difficulty in listOf(Difficulty.EASY, Difficulty.MEDIUM)) {
            val deal = DealGenerator.generateDeal(difficulty, random)
            val solution = FreeCellSolver.findSolutionMoves(deal)
            assertNotNull("Expected legal move trace for $difficulty deal", solution)
            val moves = solution!!
            assertTrue(moves.isNotEmpty())

            var state = deal
            for (move in moves) {
                val fromIndex = when (val from = move.from) {
                    is CardLocation.Tableau -> state.tableau[from.column].size - move.cards.size
                    else -> null
                }
                val applied = FreeCellRules.applyMove(
                    state = state,
                    from = move.from,
                    cardIndex = fromIndex,
                    to = move.to,
                    isAutoMove = true,
                )
                assertNotNull("Move $move in trace must be legal", applied)
                state = applied!!.first
            }
            assertTrue("Applying solution trace must win the game for $difficulty", state.isWon)
        }
    }
}
