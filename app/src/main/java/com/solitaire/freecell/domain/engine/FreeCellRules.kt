package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardColor
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Move
import com.solitaire.freecell.domain.model.Suit

object FreeCellRules {

    const val FOUNDATION_POINTS = 10

    fun isValidTableauSequence(cards: List<Card>): Boolean {
        if (cards.isEmpty()) return false
        for (i in 0 until cards.lastIndex) {
            if (!cards[i + 1].canStackOnTableau(cards[i])) {
                return false
            }
        }
        return true
    }

    /**
     * Standard Microsoft FreeCell supermove capacity formula:
     * (1 + emptyFreeCells) * 2^(usableEmptyTableauColumns)
     * When moving into an empty tableau column, that destination column cannot be used as an
     * intermediate buffer, so we subtract 1 from the count of empty tableau columns.
     */
    fun maxMovableCards(
        emptyFreeCells: Int,
        emptyTableauColumns: Int,
        movingToEmptyTableau: Boolean,
    ): Int {
        val usableEmptyCols = if (movingToEmptyTableau) {
            (emptyTableauColumns - 1).coerceAtLeast(0)
        } else {
            emptyTableauColumns.coerceAtLeast(0)
        }
        val freeMultiplier = 1 + emptyFreeCells.coerceAtLeast(0)
        val colMultiplier = 1 shl usableEmptyCols.coerceAtMost(10)
        return freeMultiplier * colMultiplier
    }

    fun getMovableTailFromTableau(
        state: GameState,
        column: Int,
        startIndex: Int,
    ): List<Card>? {
        if (column !in state.tableau.indices) return null
        val colCards = state.tableau[column]
        if (startIndex !in colCards.indices) return null
        val tail = colCards.subList(startIndex, colCards.size)
        if (!isValidTableauSequence(tail)) return null
        val maxWithoutEmptyTarget = maxMovableCards(
            emptyFreeCells = state.emptyFreeCellCount,
            emptyTableauColumns = state.emptyTableauCount,
            movingToEmptyTableau = false,
        )
        return if (tail.size <= maxWithoutEmptyTarget) tail.toList() else null
    }

    fun getCardsForMove(
        state: GameState,
        from: CardLocation,
        cardIndex: Int? = null,
    ): List<Card>? = when (from) {
        is CardLocation.FreeCell -> {
            if (from.index !in state.freeCells.indices) {
                null
            } else {
                state.freeCells[from.index]?.let { listOf(it) }
            }
        }
        is CardLocation.Foundation -> {
            if (from.index !in state.foundations.indices) {
                null
            } else {
                state.foundations[from.index].lastOrNull()?.let { listOf(it) }
            }
        }
        is CardLocation.Tableau -> {
            if (from.column !in state.tableau.indices) {
                null
            } else {
                val colCards = state.tableau[from.column]
                if (colCards.isEmpty()) {
                    null
                } else {
                    val idx = cardIndex ?: colCards.lastIndex
                    if (idx !in colCards.indices) {
                        null
                    } else {
                        val tail = colCards.subList(idx, colCards.size)
                        if (isValidTableauSequence(tail)) tail.toList() else null
                    }
                }
            }
        }
    }

    fun canMove(
        state: GameState,
        from: CardLocation,
        cardIndex: Int? = null,
        to: CardLocation,
    ): Boolean {
        if (from == to) return false
        val movingCards = getCardsForMove(state, from, cardIndex) ?: return false
        if (movingCards.isEmpty()) return false

        return when (to) {
            is CardLocation.FreeCell -> {
                to.index in state.freeCells.indices &&
                    movingCards.size == 1 &&
                    state.freeCells[to.index] == null
            }
            is CardLocation.Foundation -> {
                if (to.index !in state.foundations.indices || movingCards.size != 1) {
                    false
                } else {
                    val top = state.foundations[to.index].lastOrNull()
                    movingCards.first().canStackOnFoundation(top)
                }
            }
            is CardLocation.Tableau -> {
                if (to.column !in state.tableau.indices) return false
                val targetCol = state.tableau[to.column]
                val movingToEmpty = targetCol.isEmpty()
                val capacity = maxMovableCards(
                    emptyFreeCells = state.emptyFreeCellCount,
                    emptyTableauColumns = state.emptyTableauCount,
                    movingToEmptyTableau = movingToEmpty,
                )
                if (movingCards.size > capacity) return false

                if (movingToEmpty) {
                    true
                } else {
                    movingCards.first().canStackOnTableau(targetCol.last())
                }
            }
        }
    }

    fun applyMove(
        state: GameState,
        from: CardLocation,
        cardIndex: Int? = null,
        to: CardLocation,
        isAutoMove: Boolean = false,
    ): Pair<GameState, Move>? {
        if (!canMove(state, from, cardIndex, to)) return null
        val movingCards = getCardsForMove(state, from, cardIndex) ?: return null

        val newFreeCells = state.freeCells.toMutableList()
        val newFoundations = state.foundations.map { it.toMutableList() }.toMutableList()
        val newTableau = state.tableau.map { it.toMutableList() }.toMutableList()

        // Remove from source
        when (from) {
            is CardLocation.FreeCell -> newFreeCells[from.index] = null
            is CardLocation.Foundation -> newFoundations[from.index].removeAt(newFoundations[from.index].lastIndex)
            is CardLocation.Tableau -> {
                val col = newTableau[from.column]
                repeat(movingCards.size) {
                    col.removeAt(col.lastIndex)
                }
            }
        }

        // Place on target
        when (to) {
            is CardLocation.FreeCell -> newFreeCells[to.index] = movingCards.first()
            is CardLocation.Foundation -> newFoundations[to.index].add(movingCards.first())
            is CardLocation.Tableau -> newTableau[to.column].addAll(movingCards)
        }

        val scoreDelta = when {
            to is CardLocation.Foundation && from !is CardLocation.Foundation -> FOUNDATION_POINTS
            from is CardLocation.Foundation && to !is CardLocation.Foundation -> -FOUNDATION_POINTS
            else -> 0
        }

        val nextState = state.copy(
            freeCells = newFreeCells,
            foundations = newFoundations,
            tableau = newTableau,
            moveCount = if (isAutoMove) state.moveCount else state.moveCount + 1,
            score = (state.score + scoreDelta).coerceAtLeast(0),
        )
        return nextState to Move(from = from, to = to, cards = movingCards, isAutoMove = isAutoMove)
    }

    fun foundationTargetFor(state: GameState, card: Card): CardLocation.Foundation? {
        // First try matching suit pile
        state.foundations.forEachIndexed { idx, pile ->
            val top = pile.lastOrNull()
            if (top != null && card.canStackOnFoundation(top)) {
                return CardLocation.Foundation(idx)
            }
        }
        // Then try first empty pile for Ace
        state.foundations.forEachIndexed { idx, pile ->
            if (pile.isEmpty() && card.canStackOnFoundation(null)) {
                return CardLocation.Foundation(idx)
            }
        }
        return null
    }

    fun isSafeToAutoMoveToFoundation(state: GameState, card: Card): Boolean {
        if (foundationTargetFor(state, card) == null) return false
        if (card.rank.value <= 2) return true

        val oppositeColor = if (card.color == CardColor.RED) CardColor.BLACK else CardColor.RED
        val oppositeSuits = Suit.entries.filter { it.color == oppositeColor }

        val minOppositeRank = oppositeSuits.minOf { oppSuit ->
            val pile = state.foundations.firstOrNull { it.lastOrNull()?.suit == oppSuit }
            pile?.lastOrNull()?.rank?.value ?: 0
        }
        return minOppositeRank >= card.rank.value - 1
    }

    fun findSafeAutoFoundationMove(state: GameState): Move? {
        // Check FreeCells
        state.freeCells.forEachIndexed { index, card ->
            if (card != null && isSafeToAutoMoveToFoundation(state, card)) {
                val target = foundationTargetFor(state, card) ?: return@forEachIndexed
                return Move(
                    from = CardLocation.FreeCell(index),
                    to = target,
                    cards = listOf(card),
                    isAutoMove = true,
                )
            }
        }
        // Check Tableau tops
        state.tableau.forEachIndexed { colIdx, column ->
            val card = column.lastOrNull() ?: return@forEachIndexed
            if (isSafeToAutoMoveToFoundation(state, card)) {
                val target = foundationTargetFor(state, card) ?: return@forEachIndexed
                return Move(
                    from = CardLocation.Tableau(colIdx),
                    to = target,
                    cards = listOf(card),
                    isAutoMove = true,
                )
            }
        }
        return null
    }

    /**
     * A game is guaranteed auto-completable when no tableau column has a higher-rank card
     * buried beneath a lower-rank card (every column is monotonically non-increasing in rank).
     */
    fun canAutoComplete(state: GameState): Boolean {
        if (state.isWon) return false
        return state.tableau.all { col ->
            (0 until col.lastIndex).all { i ->
                col[i].rank.value >= col[i + 1].rank.value
            }
        }
    }

    fun findNextAutoCompleteMove(state: GameState): Move? {
        val candidates = mutableListOf<Pair<Card, Move>>()

        state.freeCells.forEachIndexed { idx, card ->
            if (card != null) {
                val target = foundationTargetFor(state, card)
                if (target != null) {
                    candidates += card to Move(
                        from = CardLocation.FreeCell(idx),
                        to = target,
                        cards = listOf(card),
                        isAutoMove = true,
                    )
                }
            }
        }

        state.tableau.forEachIndexed { colIdx, col ->
            val card = col.lastOrNull() ?: return@forEachIndexed
            val target = foundationTargetFor(state, card)
            if (target != null) {
                candidates += card to Move(
                    from = CardLocation.Tableau(colIdx),
                    to = target,
                    cards = listOf(card),
                    isAutoMove = true,
                )
            }
        }

        return candidates.minByOrNull { it.first.rank.value }?.second
    }

    fun findSmartMoveTarget(
        state: GameState,
        from: CardLocation,
        cardIndex: Int? = null,
    ): CardLocation? {
        val movingCards = getCardsForMove(state, from, cardIndex) ?: return null

        // 1. Foundation (single card)
        if (movingCards.size == 1 && from !is CardLocation.Foundation) {
            val foundationTarget = foundationTargetFor(state, movingCards.first())
            if (foundationTarget != null && canMove(state, from, cardIndex, foundationTarget)) {
                return foundationTarget
            }
        }

        // 2. Non-empty Tableau column (prefer continuing/higher rank target)
        val nonEmptyTableauTargets = state.tableau.indices
            .filter { colIdx ->
                state.tableau[colIdx].isNotEmpty() &&
                    canMove(state, from, cardIndex, CardLocation.Tableau(colIdx))
            }
            .sortedByDescending { colIdx -> state.tableau[colIdx].size }
        if (nonEmptyTableauTargets.isNotEmpty()) {
            return CardLocation.Tableau(nonEmptyTableauTargets.first())
        }

        // 3. Empty Tableau column (avoid pointless bounce of entire single-sequence column into empty column)
        val isRedundantEmptyColumnMove = from is CardLocation.Tableau &&
            (cardIndex == null && state.tableau[from.column].size == 1 ||
                cardIndex == 0)
        if (!isRedundantEmptyColumnMove) {
            val emptyTableau = state.tableau.indices.firstOrNull { colIdx ->
                state.tableau[colIdx].isEmpty() &&
                    canMove(state, from, cardIndex, CardLocation.Tableau(colIdx))
            }
            if (emptyTableau != null) {
                return CardLocation.Tableau(emptyTableau)
            }
        }

        // 4. Empty FreeCell (only for single card not already in a FreeCell)
        if (movingCards.size == 1 && from !is CardLocation.FreeCell) {
            val emptyFreeCell = state.freeCells.indices.firstOrNull { idx ->
                state.freeCells[idx] == null &&
                    canMove(state, from, cardIndex, CardLocation.FreeCell(idx))
            }
            if (emptyFreeCell != null) {
                return CardLocation.FreeCell(emptyFreeCell)
            }
        }

        return null
    }

    fun hasAnyProductiveMoves(state: GameState): Boolean {
        if (state.isWon) return true

        // FreeCells -> Foundation or non-empty Tableau or empty Tableau
        state.freeCells.forEachIndexed { idx, card ->
            if (card != null) {
                val from = CardLocation.FreeCell(idx)
                if (foundationTargetFor(state, card) != null) return true
                for (colIdx in state.tableau.indices) {
                    if (canMove(state, from, null, CardLocation.Tableau(colIdx))) return true
                }
            }
        }

        // Tableau -> Foundation, FreeCell, or Tableau
        state.tableau.forEachIndexed { colIdx, col ->
            if (col.isEmpty()) return@forEachIndexed
            val topIdx = col.lastIndex
            val topFrom = CardLocation.Tableau(colIdx)

            // Top card to Foundation or FreeCell
            if (foundationTargetFor(state, col.last()) != null) return true
            if (state.emptyFreeCellCount > 0) return true

            // Any valid movable tail to another Tableau column
            for (startIdx in col.indices) {
                val tail = col.subList(startIdx, col.size)
                if (!isValidTableauSequence(tail)) continue

                for (targetColIdx in state.tableau.indices) {
                    if (targetColIdx == colIdx) continue
                    val targetEmpty = state.tableau[targetColIdx].isEmpty()
                    // Moving an entire column (startIdx == 0) into an empty column accomplishes nothing
                    if (targetEmpty && startIdx == 0) continue
                    if (canMove(state, topFrom, startIdx, CardLocation.Tableau(targetColIdx))) {
                        return true
                    }
                }
            }
        }

        return false
    }

    fun hasAnyLegalTarget(
        state: GameState,
        from: CardLocation,
        cardIndex: Int? = null,
    ): Boolean {
        for (fcIdx in state.freeCells.indices) {
            if (canMove(state, from, cardIndex, CardLocation.FreeCell(fcIdx))) return true
        }
        for (fIdx in state.foundations.indices) {
            if (canMove(state, from, cardIndex, CardLocation.Foundation(fIdx))) return true
        }
        for (colIdx in state.tableau.indices) {
            if (canMove(state, from, cardIndex, CardLocation.Tableau(colIdx))) return true
        }
        return false
    }

    /**
     * Resolves what cards should be highlighted when the user taps [location] at [cardIndex].
     * - For Tableau sequences (e.g. 6->5->4), highlights the tapped tail if movable; if supermove
     *   capacity is smaller than the tapped tail, clamps to the largest movable movable sub-tail
     *   that has at least one legal target.
     * - Returns null if no card in the tapped tail can legally move anywhere.
     */
    fun resolveTapSelection(
        state: GameState,
        location: CardLocation,
        cardIndex: Int? = null,
    ): Pair<Int?, List<Card>>? {
        if (location !is CardLocation.Tableau) {
            val cards = getCardsForMove(state, location, null) ?: return null
            return if (hasAnyLegalTarget(state, location, null)) null to cards else null
        }

        if (location.column !in state.tableau.indices) return null
        val colCards = state.tableau[location.column]
        if (colCards.isEmpty()) return null

        val tappedIdx = cardIndex ?: colCards.lastIndex
        if (tappedIdx !in colCards.indices) return null

        var maxSeqStart = colCards.lastIndex
        while (maxSeqStart > 0 && colCards[maxSeqStart].canStackOnTableau(colCards[maxSeqStart - 1])) {
            maxSeqStart--
        }
        if (tappedIdx < maxSeqStart) return null

        val desiredLen = colCards.size - tappedIdx
        val maxNonEmpty = maxMovableCards(
            emptyFreeCells = state.emptyFreeCellCount,
            emptyTableauColumns = state.emptyTableauCount,
            movingToEmptyTableau = false,
        )
        val startLen = minOf(desiredLen, maxNonEmpty)

        for (len in startLen downTo 1) {
            val candidateStart = colCards.size - len
            if (hasAnyLegalTarget(state, location, candidateStart)) {
                return candidateStart to colCards.subList(candidateStart, colCards.size).toList()
            }
        }
        return null
    }

    fun restartDeal(state: GameState): GameState =
        state.copy(
            freeCells = List(GameState.FREE_CELL_COUNT) { null },
            foundations = List(GameState.FOUNDATION_COUNT) { emptyList() },
            tableau = state.initialTableau.map { it.toList() },
            moveCount = 0,
            score = 0,
            elapsedSeconds = 0L,
            undoCount = 0,
        )
}
