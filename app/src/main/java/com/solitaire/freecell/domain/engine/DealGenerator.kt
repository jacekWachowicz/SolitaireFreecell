package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Rank
import com.solitaire.freecell.domain.model.Suit
import kotlin.math.abs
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
        onCandidateEvaluated: ((candidateTableau: List<List<Card>>, attempt: Int) -> Unit)? = null,
    ): GameState {
        val dealNumber = random.nextInt(10_000, 100_000)
        val tableau = when (difficulty) {
            Difficulty.EASY -> generateEasyTableau(random, onCandidateEvaluated)
            Difficulty.MEDIUM -> generateMediumTableau(random, onCandidateEvaluated)
            Difficulty.HARD -> generateHardTableau(random, onCandidateEvaluated)
            Difficulty.EXPERT -> generateExpertTableau(random, onCandidateEvaluated)
        }
        return createGameState(dealNumber = dealNumber, difficulty = difficulty, tableau = tableau)
    }

    fun unshuffledTableau(): List<List<Card>> {
        val deck = Card.fullDeck()
        val columnSizes = listOf(7, 7, 7, 7, 6, 6, 6, 6)
        val columns = ArrayList<List<Card>>(GameState.TABLEAU_COLUMN_COUNT)
        var offset = 0
        for (size in columnSizes) {
            columns.add(deck.subList(offset, offset + size).toList())
            offset += size
        }
        return columns
    }

    fun createUnshuffledPlaceholder(difficulty: Difficulty): GameState = createGameState(
        dealNumber = 0,
        difficulty = difficulty,
        tableau = unshuffledTableau(),
    )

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

    private fun exposedAcesCount(tableau: List<List<Card>>): Int =
        tableau.count { col -> col.lastOrNull()?.rank == Rank.ACE }

    private fun exposedTwosCount(tableau: List<List<Card>>): Int =
        tableau.count { col -> col.lastOrNull()?.rank == Rank.TWO }

    fun acesInBottomTwoLayers(tableau: List<List<Card>>): Int =
        tableau.sumOf { col ->
            val bottom = if (col.lastOrNull()?.rank == Rank.ACE) 1 else 0
            val secondFromBottom = if (col.size >= 2 && col[col.lastIndex - 1].rank == Rank.ACE) 1 else 0
            bottom + secondFromBottom
        }

    private fun buildFriendlyEasyTableau(random: Random): List<List<Card>> {
        val columns = dealDeckIntoTableau(Card.fullDeck().shuffled(random)).map { it.toMutableList() }

        // Ensure 2-4 Aces sit in the bottom two layers while burying some mid/high cards cleanly
        val desiredBottomAces = 2 + random.nextInt(2) // 2 or 3 Aces
        val acePositions = mutableListOf<Pair<Int, Int>>()
        for (c in columns.indices) {
            for (r in columns[c].indices) {
                if (columns[c][r].rank == Rank.ACE) {
                    acePositions.add(c to r)
                }
            }
        }
        var currentBottomAces = acesInBottomTwoLayers(columns)
        if (currentBottomAces < desiredBottomAces) {
            val buriedAces = acePositions.filter { (c, r) -> r < columns[c].size - 2 }.shuffled(random)
            for ((ac, ar) in buriedAces) {
                if (currentBottomAces >= desiredBottomAces) break
                val targetCols = columns.indices.shuffled(random)
                swap@ for (tc in targetCols) {
                    val tCol = columns[tc]
                    for (tr in listOf(tCol.lastIndex, tCol.lastIndex - 1)) {
                        if (tr >= 0 && tCol[tr].rank != Rank.ACE && tCol[tr].rank.value >= 5) {
                            val tmp = columns[ac][ar]
                            columns[ac][ar] = tCol[tr]
                            tCol[tr] = tmp
                            currentBottomAces++
                            break@swap
                        }
                    }
                }
            }
        }

        // Lightly lift deeply buried 2s/3s to make Easy flow smoothly without trivial auto-complete
        var swaps = 0
        for (colIdx in columns.indices) {
            val col = columns[colIdx]
            for (row in 0..1) {
                if (swaps >= 2) break
                val card = col[row]
                if (card.rank.value in 2..3) {
                    val targetCols = columns.indices.shuffled(random)
                    outer@ for (tc in targetCols) {
                        val tCol = columns[tc]
                        val maxRow = (tCol.lastIndex - 2).coerceAtMost(4)
                        if (maxRow < 3) continue
                        for (tr in 3..maxRow) {
                            if (tCol[tr].rank.value >= 8) {
                                val tmp = col[row]
                                col[row] = tCol[tr]
                                tCol[tr] = tmp
                                swaps++
                                break@outer
                            }
                        }
                    }
                }
            }
        }
        return columns.map { it.toList() }
    }

    private fun isDegenerate(tableau: List<List<Card>>): Boolean {
        val row0Aces = tableau.count { it.firstOrNull()?.rank == Rank.ACE }
        val bottomKings = tableau.count { it.lastOrNull()?.rank == Rank.KING }
        return row0Aces >= 4 || bottomKings >= 4
    }

    private fun generateEasyTableau(
        random: Random,
        onCandidateEvaluated: ((List<List<Card>>, Int) -> Unit)?,
    ): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestDistance = Int.MAX_VALUE

        repeat(80) { attempt ->
            val tableau = if (attempt % 2 == 0) {
                buildFriendlyEasyTableau(random)
            } else {
                dealDeckIntoTableau(Card.fullDeck().shuffled(random))
            }
            onCandidateEvaluated?.invoke(tableau, attempt)

            val bottomAces = acesInBottomTwoLayers(tableau)
            if (bottomAces !in 2..4 || isDegenerate(tableau)) return@repeat

            val state = createGameState(1, Difficulty.EASY, tableau)
            if (FreeCellRules.canAutoComplete(state)) return@repeat

            val solveResult = FreeCellSolver.solve(state, maxNodes = 400)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if (metrics.burialScore in 20..52 && solveResult.nodesExpanded in 4..60) {
                    return tableau
                }
                val distance = abs(metrics.burialScore - 36) +
                    if (solveResult.nodesExpanded < 4) 40 else 0
                if (distance < bestDistance) {
                    bestDistance = distance
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.EASY, random)
    }

    private fun generateMediumTableau(
        random: Random,
        onCandidateEvaluated: ((List<List<Card>>, Int) -> Unit)?,
    ): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestDistance = Int.MAX_VALUE

        repeat(70) { attempt ->
            val tableau = dealDeckIntoTableau(Card.fullDeck().shuffled(random))
            onCandidateEvaluated?.invoke(tableau, attempt)

            val bottomAces = acesInBottomTwoLayers(tableau)
            if (bottomAces !in 1..2 || exposedAcesCount(tableau) > 1 || isDegenerate(tableau)) return@repeat

            val state = createGameState(1, Difficulty.MEDIUM, tableau)
            if (FreeCellRules.canAutoComplete(state)) return@repeat

            val solveResult = FreeCellSolver.solve(state, maxNodes = 1800)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if (metrics.burialScore in 60..102 && solveResult.nodesExpanded in 20..400) {
                    return tableau
                }
                val dist = abs(metrics.burialScore - 82)
                if (dist < bestDistance) {
                    bestDistance = dist
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.MEDIUM, random)
    }

    private fun generateHardTableau(
        random: Random,
        onCandidateEvaluated: ((List<List<Card>>, Int) -> Unit)?,
    ): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestDistance = Int.MAX_VALUE

        repeat(90) { attempt ->
            val tableau = dealDeckIntoTableau(Card.fullDeck().shuffled(random))
            onCandidateEvaluated?.invoke(tableau, attempt)

            val bottomAces = acesInBottomTwoLayers(tableau)
            if (bottomAces !in 0..1 || exposedAcesCount(tableau) != 0 || isDegenerate(tableau)) return@repeat

            val state = createGameState(1, Difficulty.HARD, tableau)
            if (FreeCellRules.canAutoComplete(state)) return@repeat

            val solveResult = FreeCellSolver.solve(state, maxNodes = 2400)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if ((metrics.burialScore in 92..130 && solveResult.nodesExpanded >= 50) ||
                    solveResult.nodesExpanded >= 140
                ) {
                    return tableau
                }
                val dist = abs(metrics.burialScore - 110) - (solveResult.nodesExpanded / 10).coerceAtMost(35)
                if (dist < bestDistance) {
                    bestDistance = dist
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.HARD, random)
    }

    private fun generateExpertTableau(
        random: Random,
        onCandidateEvaluated: ((List<List<Card>>, Int) -> Unit)?,
    ): List<List<Card>> {
        var bestCandidate: List<List<Card>>? = null
        var bestHardness = -1

        repeat(120) { attempt ->
            val tableau = dealDeckIntoTableau(Card.fullDeck().shuffled(random))
            onCandidateEvaluated?.invoke(tableau, attempt)

            // Strictly NO Aces in bottom two layers & at most one exposed Two
            if (acesInBottomTwoLayers(tableau) != 0 || exposedTwosCount(tableau) > 1 || isDegenerate(tableau)) return@repeat

            val state = createGameState(1, Difficulty.EXPERT, tableau)
            if (FreeCellRules.canAutoComplete(state)) return@repeat

            val solveResult = FreeCellSolver.solve(state, maxNodes = 3000)
            if (solveResult.solvable) {
                val metrics = computeMetrics(tableau)
                if (metrics.burialScore >= 105 && solveResult.nodesExpanded >= 160) {
                    return tableau
                }
                val hardness = solveResult.nodesExpanded * 2 + metrics.burialScore * 2 + metrics.inversions
                if (hardness > bestHardness) {
                    bestHardness = hardness
                    bestCandidate = tableau
                }
            }
        }
        return bestCandidate ?: fallbackSolvableTableau(Difficulty.EXPERT, random)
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
     * Generates a guaranteed-solvable fallback deal using a natural Microsoft FreeCell deal
     * combined with a color-preserving/swapping suit isomorphism and valid column permutation
     * so every fallback deal remains 100% mathematically solvable and naturally varied.
     */
    private fun fallbackSolvableTableau(
        difficulty: Difficulty,
        random: Random,
    ): List<List<Card>> {
        val seed = when (difficulty) {
            Difficulty.EASY -> listOf(2, 5, 11, 14, 35).random(random)
            Difficulty.MEDIUM -> listOf(2, 3, 4, 7, 19).random(random)
            Difficulty.HARD -> listOf(1, 9, 13, 21, 617).random(random)
            Difficulty.EXPERT -> listOf(1, 9, 13, 21, 22, 27, 617).random(random)
        }
        val base = dealDeckIntoTableau(microsoftDealDeck(seed))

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
