package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import kotlin.random.Random

data class DealMetrics(
    val burialScore: Int,
    val inversions: Int,
    val orderedPairs: Int,
)

object DealGenerator {

    fun computeMetrics(tableau: List<List<Card>>): DealMetrics {
        var burialScore = 0
        var inversions = 0
        var orderedPairs = 0

        for (col in tableau) {
            val size = col.size
            for (i in col.indices) {
                val card = col[i]
                val cardsAbove = size - 1 - i
                if (card.rank.value <= 5) {
                    burialScore += (6 - card.rank.value) * cardsAbove
                }
                if (i < col.lastIndex && col[i + 1].canStackOnTableau(card)) {
                    orderedPairs++
                }
                for (j in (i + 1) until col.size) {
                    if (col[i].rank.value < col[j].rank.value) {
                        inversions++
                    }
                }
            }
        }
        return DealMetrics(
            burialScore = burialScore,
            inversions = inversions,
            orderedPairs = orderedPairs,
        )
    }

    fun generateDeal(
        difficulty: Difficulty,
        random: Random = Random.Default,
    ): GameState {
        val dealNumber = random.nextInt(10_000, 100_000)
        val tableau = when (difficulty) {
            Difficulty.EASY -> generateEasyTableau(random)
            Difficulty.MEDIUM -> generateMediumTableau(random)
            Difficulty.HARD -> generateHardTableau(random)
            Difficulty.EXPERT -> generateExpertTableau(random)
        }
        return createGameState(dealNumber = dealNumber, difficulty = difficulty, tableau = tableau)
    }

    private fun createGameState(
        dealNumber: Int,
        difficulty: Difficulty,
        tableau: List<List<Card>>,
    ): GameState = GameState(
        dealNumber = dealNumber,
        difficulty = difficulty,
        freeCells = List(GameState.FREE_CELL_COUNT) { null },
        foundations = List(GameState.FOUNDATION_COUNT) { emptyList() },
        tableau = tableau.map { it.toList() },
        initialTableau = tableau.map { it.toList() },
    )

    private fun generateEasyTableau(random: Random): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestScore = Int.MAX_VALUE

        repeat(15) {
            val tableau = buildBiasedTableau(lowCardsToBottom = true, random = random)
            val state = createGameState(1, Difficulty.EASY, tableau)
            val solveResult = FreeCellSolver.solve(state, maxNodes = 350)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if (solveResult.nodesExpanded <= 180 && metrics.burialScore <= 55) {
                    return tableau
                }
                val score = metrics.burialScore + solveResult.nodesExpanded
                if (score < bestScore) {
                    bestScore = score
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.EASY, random)
    }

    private fun generateMediumTableau(random: Random): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestDistance = Int.MAX_VALUE

        repeat(18) {
            val deck = Card.fullDeck().shuffled(random)
            val tableau = dealDeckIntoTableau(deck)
            val state = createGameState(1, Difficulty.MEDIUM, tableau)
            val solveResult = FreeCellSolver.solve(state, maxNodes = 1800)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if (metrics.burialScore in 50..120) {
                    return tableau
                }
                val dist = kotlin.math.abs(metrics.burialScore - 85)
                if (dist < bestDistance) {
                    bestDistance = dist
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.MEDIUM, random)
    }

    private fun generateHardTableau(random: Random): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestHardness = -1

        repeat(24) {
            val deck = if (it % 2 == 0) {
                buildBiasedDeck(lowCardsToTop = true, biasStrength = 0.65, random = random)
            } else {
                Card.fullDeck().shuffled(random)
            }
            val tableau = dealDeckIntoTableau(deck)
            val state = createGameState(1, Difficulty.HARD, tableau)
            val solveResult = FreeCellSolver.solve(state, maxNodes = 2200)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                val hardness = metrics.burialScore + metrics.inversions * 2 + solveResult.nodesExpanded / 5
                if (metrics.burialScore >= 90 && solveResult.nodesExpanded >= 25) {
                    return tableau
                }
                if (hardness > bestHardness) {
                    bestHardness = hardness
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.HARD, random)
    }

    private fun generateExpertTableau(random: Random): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestHardness = -1

        repeat(30) {
            val deck = buildBiasedDeck(lowCardsToTop = true, biasStrength = 0.85, random = random)
            val tableau = dealDeckIntoTableau(deck)
            val state = createGameState(1, Difficulty.EXPERT, tableau)
            val solveResult = FreeCellSolver.solve(state, maxNodes = 2500)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                val hardness = metrics.burialScore * 2 + metrics.inversions * 3 + solveResult.nodesExpanded / 3
                if (metrics.burialScore >= 120 && metrics.inversions >= 48) {
                    return tableau
                }
                if (hardness > bestHardness) {
                    bestHardness = hardness
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.EXPERT, random)
    }

    /**
     * Builds a 52-card tableau biasing low cards (A..4) toward exposed bottom rows
     * and high cards (J..K) toward top rows for smooth, accessible Easy deals.
     */
    private fun buildBiasedTableau(
        lowCardsToBottom: Boolean,
        random: Random,
    ): List<List<Card>> {
        val deck = buildBiasedDeck(lowCardsToTop = !lowCardsToBottom, biasStrength = 0.80, random = random)
        return dealDeckIntoTableau(deck)
    }

    private fun buildBiasedDeck(
        lowCardsToTop: Boolean,
        biasStrength: Double,
        random: Random,
    ): List<Card> {
        val deck = Card.fullDeck().shuffled(random)
        val sorted = if (lowCardsToTop) {
            deck.sortedBy { it.rank.value }
        } else {
            deck.sortedByDescending { it.rank.value }
        }

        // Row-major dealing deals index 0..7 to row 0 (deepest/top), 44..51 to bottom (exposed).
        // Partially perturb sorted order to preserve natural randomness while keeping difficulty bias.
        val result = sorted.toMutableList()
        val swaps = ((1.0 - biasStrength) * 80).toInt().coerceAtLeast(8)
        repeat(swaps) {
            val a = random.nextInt(result.size)
            val b = (a + random.nextInt(-10, 11)).coerceIn(0, result.lastIndex)
            val tmp = result[a]
            result[a] = result[b]
            result[b] = tmp
        }
        return result
    }

    fun dealDeckIntoTableau(deck: List<Card>): List<List<Card>> {
        require(deck.size == 52) { "Deck must contain exactly 52 cards" }
        val columns = List(GameState.TABLEAU_COLUMN_COUNT) { mutableListOf<Card>() }
        deck.forEachIndexed { index, card ->
            columns[index % GameState.TABLEAU_COLUMN_COUNT].add(card)
        }
        return columns.map { it.toList() }
    }

    /**
     * Generates a guaranteed-solvable fallback deal using a known solvable base deal
     * combined with a color-preserving/swapping suit isomorphism and valid column permutation
     * so every fallback deal remains 100% mathematically solvable and visually distinct.
     */
    private fun fallbackSolvableTableau(
        difficulty: Difficulty,
        random: Random,
    ): List<List<Card>> {
        val base = when (difficulty) {
            Difficulty.EASY -> easySeedTableau()
            Difficulty.MEDIUM -> msDeal1Tableau()
            Difficulty.HARD, Difficulty.EXPERT -> expertSeedTableau()
        }

        val swapRedBlack = random.nextBoolean()
        val swapBlacks = random.nextBoolean()
        val swapReds = random.nextBoolean()

        fun mapSuit(suit: Suit): Suit {
            val blackA = if (swapBlacks) Suit.CLUBS else Suit.SPADES
            val blackB = if (swapBlacks) Suit.SPADES else Suit.CLUBS
            val redA = if (swapReds) Suit.DIAMONDS else Suit.HEARTS
            val redB = if (swapReds) Suit.HEARTS else Suit.DIAMONDS

            return if (!swapRedBlack) {
                when (suit) {
                    Suit.SPADES -> blackA
                    Suit.CLUBS -> blackB
                    Suit.HEARTS -> redA
                    Suit.DIAMONDS -> redB
                }
            } else {
                when (suit) {
                    Suit.SPADES -> redA
                    Suit.CLUBS -> redB
                    Suit.HEARTS -> blackA
                    Suit.DIAMONDS -> blackB
                }
            }
        }

        val isomorphic = base.map { col ->
            col.map { card -> Card(mapSuit(card.suit), card.rank) }
        }

        val leftCols = isomorphic.subList(0, 4).shuffled(random)
        val rightCols = isomorphic.subList(4, 8).shuffled(random)
        return leftCols + rightCols
    }

    private fun easySeedTableau(): List<List<Card>> {
        // Descending ranks per suit distributed cleanly into [7,7,7,7,6,6,6,6]
        val ordered = Rank.entries.sortedByDescending { it.value }.flatMap { rank ->
            Suit.entries.map { suit -> Card(suit, rank) }
        }
        return dealDeckIntoTableau(ordered)
    }

    /**
     * Microsoft FreeCell Deal #1 (famous verified solvable classic deal).
     */
    private fun msDeal1Tableau(): List<List<Card>> {
        val msDeck = microsoftDealDeck(seed = 1)
        return dealDeckIntoTableau(msDeck)
    }

    private fun expertSeedTableau(): List<List<Card>> {
        // Microsoft FreeCell Deal #617 (verified solvable classic challenging deal)
        val msDeck = microsoftDealDeck(seed = 617)
        return dealDeckIntoTableau(msDeck)
    }

    /**
     * Standard Microsoft FreeCell linear congruential generator deal algorithm.
     */
    private fun microsoftDealDeck(seed: Int): List<Card> {
        val suitsInMsOrder = listOf(Suit.CLUBS, Suit.DIAMONDS, Suit.HEARTS, Suit.SPADES)
        val deck = MutableList(52) { idx ->
            val rank = Rank.fromValue(idx / 4 + 1)
            val suit = suitsInMsOrder[idx % 4]
            Card(suit, rank)
        }

        var state = seed.toLong()
        val dealt = ArrayList<Card>(52)
        while (deck.isNotEmpty()) {
            state = (state * 214013L + 2531011L) and 0x7FFFFFFFL
            val rand = ((state ushr 16) and 0x7FFFL).toInt()
            val pick = rand % deck.size
            dealt.add(deck[pick])
            deck[pick] = deck.last()
            deck.removeAt(deck.lastIndex)
        }
        return dealt
    }
}
