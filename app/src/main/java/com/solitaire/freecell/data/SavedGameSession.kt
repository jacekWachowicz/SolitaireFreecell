package com.solitaire.freecell.data

import com.solitaire.freecell.domain.model.GameState
import kotlinx.serialization.Serializable

@Serializable
data class SavedGameSession(
    val state: GameState,
    val undoStack: List<GameState> = emptyList(),
    val hasRecordedLossOnRestart: Boolean = false,
) {
    companion object {
        const val MAX_SAVED_UNDO_HISTORY = 300
    }
}
