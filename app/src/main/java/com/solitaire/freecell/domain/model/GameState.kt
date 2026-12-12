package com.solitaire.freecell.domain.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface CardLocation {
    @Serializable
    data class FreeCell(val index: Int) : CardLocation

    @Serializable
    data class Foundation(val index: Int) : CardLocation

    @Serializable
    data class Tableau(val column: Int) : CardLocation
}

@Serializable
data class Move(
    val from: CardLocation,
    val to: CardLocation,
    val cards: List<Card>,
    val isAutoMove: Boolean = false,
)

@Serializable
data class GameState(
    val dealNumber: Int,
    val difficulty: Difficulty,
    val freeCells: List<Card?>,
    val foundations: List<List<Card>>,
    val tableau: List<List<Card>>,
    val initialTableau: List<List<Card>>,
    val moveCount: Int = 0,
    val score: Int = 0,
    val elapsedSeconds: Long = 0L,
    val undoCount: Int = 0,
) {
    val foundationCardCount: Int
        get() = foundations.sumOf { it.size }

    val isWon: Boolean
        get() = foundationCardCount == 52

    val hasStarted: Boolean
        get() = moveCount > 0 || undoCount > 0 || foundationCardCount > 0

    val emptyFreeCellCount: Int
        get() = freeCells.count { it == null }

    val emptyTableauCount: Int
        get() = tableau.count { it.isEmpty() }

    companion object {
        const val FREE_CELL_COUNT = 4
        const val FOUNDATION_COUNT = 4
        const val TABLEAU_COLUMN_COUNT = 8
    }
}
