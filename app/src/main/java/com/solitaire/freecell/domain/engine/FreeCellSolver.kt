package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.Move
import java.util.PriorityQueue

data class SolveResult(
    val solvable: Boolean,
    val nodesExpanded: Int,
)

object FreeCellSolver {

    private data class SearchNode(
        val state: GameState,
        val priority: Int,
    ) : Comparable<SearchNode> {
        override fun compareTo(other: SearchNode): Int = priority.compareTo(other.priority)
    }

    private data class PathNode(
        val state: GameState,
        val parent: PathNode?,
        val movesFromParent: List<Move>,
        val priority: Int,
    ) : Comparable<PathNode> {
        override fun compareTo(other: PathNode): Int = priority.compareTo(other.priority)
    }

    fun solve(
        initialState: GameState,
        maxNodes: Int = 2500,
    ): SolveResult {
        val start = settleSafeFoundationMoves(initialState)
        if (start.isWon || FreeCellRules.canAutoComplete(start)) {
            return SolveResult(solvable = true, nodesExpanded = 1)
        }

        val queue = PriorityQueue<SearchNode>()
        val visited = HashSet<String>(maxNodes.coerceAtMost(4096))

        queue.add(SearchNode(start, heuristic(start)))
        visited.add(canonicalKey(start))

        var expanded = 0
        while (queue.isNotEmpty() && expanded < maxNodes) {
            val current = queue.poll() ?: break
            expanded++

            if (current.state.isWon || FreeCellRules.canAutoComplete(current.state)) {
                return SolveResult(solvable = true, nodesExpanded = expanded)
            }

            val nextStates = generateSuccessorStates(current.state)
            for (rawNext in nextStates) {
                val settled = settleSafeFoundationMoves(rawNext)
                if (settled.isWon || FreeCellRules.canAutoComplete(settled)) {
                    return SolveResult(solvable = true, nodesExpanded = expanded)
                }
                val key = canonicalKey(settled)
                if (visited.add(key)) {
                    queue.add(SearchNode(settled, heuristic(settled)))
                }
            }
        }

        return SolveResult(solvable = false, nodesExpanded = expanded)
    }

    fun findSolutionMoves(
        initialState: GameState,
        maxNodes: Int = 35_000,
    ): List<Move>? {
        val (startState, startMoves) = settleSafeFoundationMovesWithTrace(initialState)
        if (startState.isWon || FreeCellRules.canAutoComplete(startState)) {
            return appendAutoCompleteMoves(startState, startMoves)
        }

        val queue = PriorityQueue<PathNode>()
        val visited = HashSet<String>(maxNodes.coerceAtMost(8192))

        val rootNode = PathNode(
            state = startState,
            parent = null,
            movesFromParent = startMoves,
            priority = heuristic(startState),
        )
        queue.add(rootNode)
        visited.add(canonicalKey(startState))

        var expanded = 0
        while (queue.isNotEmpty() && expanded < maxNodes) {
            val current = queue.poll() ?: break
            expanded++

            if (current.state.isWon || FreeCellRules.canAutoComplete(current.state)) {
                return reconstructSolution(current)
            }

            val transitions = generateSuccessorTransitions(current.state)
            for ((rawNext, move) in transitions) {
                val (settled, safeMoves) = settleSafeFoundationMovesWithTrace(rawNext)
                val combinedMoves = buildList(1 + safeMoves.size) {
                    add(move)
                    addAll(safeMoves)
                }
                if (settled.isWon || FreeCellRules.canAutoComplete(settled)) {
                    val terminal = PathNode(
                        state = settled,
                        parent = current,
                        movesFromParent = combinedMoves,
                        priority = 0,
                    )
                    return reconstructSolution(terminal)
                }
                val key = canonicalKey(settled)
                if (visited.add(key)) {
                    queue.add(
                        PathNode(
                            state = settled,
                            parent = current,
                            movesFromParent = combinedMoves,
                            priority = heuristic(settled),
                        ),
                    )
                }
            }
        }

        return null
    }

    private fun reconstructSolution(terminal: PathNode): List<Move> {
        val segments = mutableListOf<List<Move>>()
        var cursor: PathNode? = terminal
        while (cursor != null) {
            if (cursor.movesFromParent.isNotEmpty()) {
                segments.add(cursor.movesFromParent)
            }
            cursor = cursor.parent
        }
        val moves = mutableListOf<Move>()
        for (i in segments.lastIndex downTo 0) {
            moves.addAll(segments[i])
        }
        return appendAutoCompleteMoves(terminal.state, moves)
    }

    private fun appendAutoCompleteMoves(
        state: GameState,
        prefixMoves: List<Move>,
    ): List<Move> {
        val result = prefixMoves.toMutableList()
        var current = state
        var safety = 0
        while (!current.isWon && safety++ < 100) {
            val nextMove = FreeCellRules.findNextAutoCompleteMove(current) ?: break
            val applied = FreeCellRules.applyMove(
                state = current,
                from = nextMove.from,
                cardIndex = null,
                to = nextMove.to,
                isAutoMove = true,
            ) ?: break
            current = applied.first
            result += applied.second
        }
        return result
    }

    private fun settleSafeFoundationMovesWithTrace(state: GameState): Pair<GameState, List<Move>> {
        var current = state
        val moves = mutableListOf<Move>()
        while (true) {
            val safe = FreeCellRules.findSafeAutoFoundationMove(current) ?: break
            val applied = FreeCellRules.applyMove(current, safe.from, null, safe.to, isAutoMove = true)
                ?: break
            current = applied.first
            moves += applied.second
        }
        return current to moves
    }

    private fun settleSafeFoundationMoves(state: GameState): GameState =
        settleSafeFoundationMovesWithTrace(state).first

    private fun generateSuccessorStates(state: GameState): List<GameState> =
        generateSuccessorTransitions(state).map { it.first }

    private fun generateSuccessorTransitions(state: GameState): List<Pair<GameState, Move>> {
        val results = ArrayList<Pair<GameState, Move>>(16)

        // 1. FreeCells -> Foundation or Tableau
        var usedEmptyColumnForFreeCell = false
        state.freeCells.forEachIndexed { fcIdx, card ->
            if (card == null) return@forEachIndexed
            val from = CardLocation.FreeCell(fcIdx)

            FreeCellRules.foundationTargetFor(state, card)?.let { fTarget ->
                FreeCellRules.applyMove(state, from, null, fTarget)?.let { results += it }
            }

            for (colIdx in state.tableau.indices) {
                val targetEmpty = state.tableau[colIdx].isEmpty()
                if (targetEmpty && usedEmptyColumnForFreeCell) continue
                FreeCellRules.applyMove(state, from, null, CardLocation.Tableau(colIdx))?.let {
                    results += it
                    if (targetEmpty) usedEmptyColumnForFreeCell = true
                }
            }
        }

        // 2. Tableau -> Foundation, Tableau, Empty FreeCell
        val firstEmptyFc = state.freeCells.indexOfFirst { it == null }
        val firstEmptyCol = state.tableau.indexOfFirst { it.isEmpty() }

        state.tableau.forEachIndexed { colIdx, col ->
            if (col.isEmpty()) return@forEachIndexed
            val from = CardLocation.Tableau(colIdx)
            val topCard = col.last()

            // Foundation
            FreeCellRules.foundationTargetFor(state, topCard)?.let { fTarget ->
                FreeCellRules.applyMove(state, from, col.lastIndex, fTarget)?.let { results += it }
            }

            // Find maximal ordered sequence tail in this column
            var seqStart = col.lastIndex
            while (seqStart > 0 && col[seqStart].canStackOnTableau(col[seqStart - 1])) {
                seqStart--
            }

            // Move maximal movable sub-tail to non-empty or first empty column
            for (startIdx in seqStart..col.lastIndex) {
                val tailLen = col.size - startIdx
                val maxNonEmpty = FreeCellRules.maxMovableCards(
                    state.emptyFreeCellCount,
                    state.emptyTableauCount,
                    movingToEmptyTableau = false,
                )
                if (tailLen > maxNonEmpty) continue

                for (targetColIdx in state.tableau.indices) {
                    if (targetColIdx == colIdx) continue
                    val targetEmpty = state.tableau[targetColIdx].isEmpty()
                    if (targetEmpty) {
                        if (targetColIdx != firstEmptyCol) continue
                        if (startIdx == 0) continue // avoid pointless full-column shift
                    }
                    FreeCellRules.applyMove(state, from, startIdx, CardLocation.Tableau(targetColIdx))?.let {
                        results += it
                    }
                }
            }

            // Move top card to first empty FreeCell (skip if column has size 1 unless already helpful)
            if (firstEmptyFc != -1 && col.size > 1) {
                FreeCellRules.applyMove(state, from, col.lastIndex, CardLocation.FreeCell(firstEmptyFc))?.let {
                    results += it
                }
            }
        }

        return results
    }

    private fun heuristic(state: GameState): Int {
        val remaining = 52 - state.foundationCardCount
        var buriedPenalty = 0
        state.tableau.forEach { col ->
            val size = col.size
            col.forEachIndexed { idx, card ->
                val cardsAbove = size - 1 - idx
                if (card.rank.value <= 5 && cardsAbove > 0) {
                    buriedPenalty += (6 - card.rank.value) * cardsAbove
                }
            }
        }
        return remaining * 14 +
            buriedPenalty -
            state.emptyFreeCellCount * 5 -
            state.emptyTableauCount * 9
    }

    private fun canonicalKey(state: GameState): String {
        val fcIds = state.freeCells.map { it?.id ?: -1 }.sorted()
        val fTopIds = state.foundations.map { it.lastOrNull()?.id ?: -1 }.sorted()
        val tabKeys = state.tableau.map { col ->
            if (col.isEmpty()) "" else col.joinToString(",") { it.id.toString() }
        }.sorted()
        return buildString(128) {
            append(fcIds.joinToString(","))
            append('|')
            append(fTopIds.joinToString(","))
            append('|')
            append(tabKeys.joinToString(";"))
        }
    }
}
