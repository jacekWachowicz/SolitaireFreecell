package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Move

object HintEngine {

    private data class ScoredMove(
        val move: Move,
        val priority: Int,
    )

    fun findBestHint(state: GameState): Move? {
        if (state.isWon) return null
        val candidates = mutableListOf<ScoredMove>()

        // 1. Safe auto-foundation move is always top priority
        FreeCellRules.findSafeAutoFoundationMove(state)?.let { safeMove ->
            candidates += ScoredMove(safeMove, priority = 1000)
        }

        // 2. Evaluate FreeCell moves
        state.freeCells.forEachIndexed { fcIdx, card ->
            if (card == null) return@forEachIndexed
            val from = CardLocation.FreeCell(fcIdx)

            // FreeCell -> Foundation
            FreeCellRules.foundationTargetFor(state, card)?.let { target ->
                if (FreeCellRules.canMove(state, from, null, target)) {
                    candidates += ScoredMove(
                        move = Move(from, target, listOf(card)),
                        priority = 740 - card.rank.value,
                    )
                }
            }

            // FreeCell -> Tableau
            state.tableau.forEachIndexed { colIdx, targetCol ->
                val to = CardLocation.Tableau(colIdx)
                if (FreeCellRules.canMove(state, from, null, to)) {
                    val priority = if (targetCol.isNotEmpty()) {
                        380 + targetCol.size * 5
                    } else {
                        110
                    }
                    candidates += ScoredMove(
                        move = Move(from, to, listOf(card)),
                        priority = priority,
                    )
                }
            }
        }

        // 3. Evaluate Tableau moves
        state.tableau.forEachIndexed { colIdx, col ->
            if (col.isEmpty()) return@forEachIndexed
            val from = CardLocation.Tableau(colIdx)
            val topCard = col.last()

            // Tableau top -> Foundation
            FreeCellRules.foundationTargetFor(state, topCard)?.let { target ->
                if (FreeCellRules.canMove(state, from, col.lastIndex, target)) {
                    candidates += ScoredMove(
                        move = Move(from, target, listOf(topCard)),
                        priority = 750 - topCard.rank.value,
                    )
                }
            }

            // Find maximal valid sequence start in this column
            var maxSeqStart = col.lastIndex
            while (maxSeqStart > 0 && col[maxSeqStart].canStackOnTableau(col[maxSeqStart - 1])) {
                maxSeqStart--
            }

            // Tableau tail -> Tableau
            for (startIdx in col.indices) {
                val tail = col.subList(startIdx, col.size)
                if (!FreeCellRules.isValidTableauSequence(tail)) continue

                val isSplittingSequence = startIdx > maxSeqStart
                val exposedCard = if (startIdx > 0) col[startIdx - 1] else null
                val exposesFoundationCard = exposedCard != null &&
                    FreeCellRules.foundationTargetFor(state, exposedCard) != null
                val exposesLowCard = exposedCard != null && exposedCard.rank.value <= 4
                val clearsColumn = startIdx == 0

                state.tableau.forEachIndexed { targetColIdx, targetCol ->
                    if (targetColIdx == colIdx) return@forEachIndexed
                    val to = CardLocation.Tableau(targetColIdx)
                    if (!FreeCellRules.canMove(state, from, startIdx, to)) return@forEachIndexed

                    if (targetCol.isEmpty()) {
                        // Never recommend moving a whole single-sequence column into an empty column
                        if (clearsColumn) return@forEachIndexed
                        val priority = when {
                            exposesFoundationCard -> 260
                            exposesLowCard -> 190
                            !isSplittingSequence -> 150
                            else -> 60
                        }
                        candidates += ScoredMove(
                            move = Move(from, to, tail.toList()),
                            priority = priority,
                        )
                    } else {
                        val priority = when {
                            isSplittingSequence && !exposesFoundationCard -> -400
                            exposesFoundationCard -> 440 + tail.size * 10
                            clearsColumn -> 380 + tail.size * 10
                            exposesLowCard -> 340 + tail.size * 10
                            else -> 250 + tail.size * 10 + targetCol.size * 4
                        }
                        candidates += ScoredMove(
                            move = Move(from, to, tail.toList()),
                            priority = priority,
                        )
                    }
                }
            }

            // Tableau top -> Empty FreeCell
            val emptyFcIndex = state.freeCells.indexOfFirst { it == null }
            if (emptyFcIndex != -1) {
                val to = CardLocation.FreeCell(emptyFcIndex)
                val belowCard = if (col.size >= 2) col[col.lastIndex - 1] else null
                val exposesFoundation = belowCard != null &&
                    FreeCellRules.foundationTargetFor(state, belowCard) != null
                val priority = when {
                    exposesFoundation -> 210
                    belowCard != null && belowCard.rank.value <= 4 -> 130
                    col.size == 1 -> -100 // moving a lone card to a FreeCell without purpose is low value
                    else -> 40
                }
                candidates += ScoredMove(
                    move = Move(from, to, listOf(topCard)),
                    priority = priority,
                )
            }
        }

        return candidates
            .filter { it.priority > 0 }
            .maxByOrNull { it.priority }
            ?.move
            ?: candidates.maxByOrNull { it.priority }?.move
    }
}
