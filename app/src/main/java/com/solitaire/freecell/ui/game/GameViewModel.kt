package com.solitaire.freecell.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.solitaire.freecell.data.AppSettings
import com.solitaire.freecell.data.SavedGameSession
import com.solitaire.freecell.data.SolitaireStorage
import com.solitaire.freecell.data.SoundManager
import com.solitaire.freecell.data.ThemeMode
import com.solitaire.freecell.domain.engine.DealGenerator
import com.solitaire.freecell.domain.engine.FreeCellRules
import com.solitaire.freecell.domain.engine.HintEngine
import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Card
import com.solitaire.freecell.domain.model.CardLocation
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.GameState
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.Move
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.domain.model.XpAward
import com.solitaire.freecell.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HOME,
    GAME,
    STATS,
}

data class SelectedCards(
    val from: CardLocation,
    val cardIndex: Int?,
    val cards: List<Card>,
)

data class MoveAnimationEvent(
    val id: Long,
    val from: CardLocation,
    val to: CardLocation,
    val cards: List<Card>,
    val fromCardIndex: Int?,
    val destStartIndex: Int,
    val isFastCascade: Boolean = false,
)

data class MainUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val profile: PlayerProfile = PlayerProfile(),
    val levelProgress: LevelProgress = XpCalculator.calculateLevelProgress(0L),
    val settings: AppSettings = AppSettings(),
    val savedGamePreview: SavedGameSession? = null,
    val gameState: GameState? = null,
    val undoStack: List<GameState> = emptyList(),
    val hasRecordedLossForCurrentGame: Boolean = false,
    val selected: SelectedCards? = null,
    val activeHint: Move? = null,
    val isGeneratingDeal: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val canAutoComplete: Boolean = false,
    val noMoreMoves: Boolean = false,
    val victoryAward: XpAward? = null,
    val showNewGameDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val pendingStreakResetWarning: Boolean = false,
    val lastMoveAnimation: MoveAnimationEvent? = null,
    val hintPenaltyPulseId: Long = 0L,
)

class GameViewModel(
    private val storage: SolitaireStorage,
    private val soundManager: SoundManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var autoMoveJob: Job? = null
    private var hintClearJob: Job? = null
    private var pendingAbandonAction: (() -> Unit)? = null
    private var isForeground: Boolean = true
    private var animationCounter: Long = 0L

    init {
        observeStorage()
        startTimerLoop()
    }

    private fun observeStorage() {
        viewModelScope.launch {
            storage.profileFlow.collect { profile ->
                _uiState.update { state ->
                    state.copy(
                        profile = profile,
                        levelProgress = XpCalculator.calculateLevelProgress(profile.totalXp),
                    )
                }
            }
        }
        viewModelScope.launch {
            storage.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            storage.savedGameFlow.collect { saved ->
                _uiState.update { it.copy(savedGamePreview = saved) }
            }
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _uiState.value
                val game = s.gameState
                val shouldTick = isForeground &&
                    s.currentScreen == AppScreen.GAME &&
                    game != null &&
                    !game.isWon &&
                    game.hasStarted &&
                    !s.isAutoCompleting &&
                    s.victoryAward == null &&
                    !s.noMoreMoves &&
                    !s.showNewGameDialog &&
                    !s.showSettingsDialog &&
                    !s.pendingStreakResetWarning

                if (shouldTick) {
                    val updatedGame = game!!.copy(elapsedSeconds = game.elapsedSeconds + 1L)
                    _uiState.update { it.copy(gameState = updatedGame) }
                }
            }
        }
    }

    fun onForegroundChanged(foreground: Boolean) {
        isForeground = foreground
        if (!foreground) {
            persistCurrentSession()
        }
    }

    fun navigateToHome() {
        persistCurrentSession()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                selected = null,
                activeHint = null,
                showNewGameDialog = false,
                victoryAward = null,
                noMoreMoves = false,
                lastMoveAnimation = null,
            )
        }
    }

    fun navigateToStats() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.STATS,
                selected = null,
                activeHint = null,
                showNewGameDialog = false,
            )
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openNewGameDialog() {
        _uiState.update {
            it.copy(
                showNewGameDialog = true,
                victoryAward = null,
                selected = null,
                activeHint = null,
            )
        }
    }

    fun closeNewGameDialog() {
        _uiState.update { it.copy(showNewGameDialog = false) }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(language = language) }
        }
    }

    fun updateAutoSafeMove(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(autoSafeMove = enabled) }
        }
    }

    fun updateDoubleTapSmartMove(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(doubleTapSmartMove = enabled) }
        }
    }

    fun updateSelectedTheme(themeId: String) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(selectedThemeId = themeId) }
        }
    }

    fun updateShowTimerAndScore(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(showTimerAndScore = enabled) }
        }
    }

    fun updateShowAutoCompleteButton(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(showAutoCompleteButton = enabled) }
        }
    }

    fun toggleZenMode() {
        val next = !_uiState.value.settings.zenMode
        setZenMode(next)
    }

    fun setZenMode(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(zenMode = enabled) }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun updateUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(useDynamicColor = enabled) }
        }
    }

    fun resetStats() {
        viewModelScope.launch {
            storage.resetStats()
        }
    }

    fun continueSavedGame() {
        val saved = _uiState.value.savedGamePreview ?: return
        autoMoveJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                gameState = saved.state,
                undoStack = saved.undoStack,
                hasRecordedLossForCurrentGame = saved.hasRecordedLossOnRestart,
                selected = null,
                activeHint = null,
                isAutoCompleting = false,
                canAutoComplete = FreeCellRules.canAutoComplete(saved.state),
                noMoreMoves = !FreeCellRules.hasAnyProductiveMoves(saved.state) && !saved.state.isWon,
                victoryAward = null,
                showNewGameDialog = false,
            )
        }
    }

    fun startNewGame(difficulty: Difficulty, confirmedAbandon: Boolean = false) {
        val currentState = _uiState.value
        val activeGame = currentState.gameState
        val isAbandoningActiveStartedGame = activeGame != null &&
            activeGame.hasStarted &&
            !activeGame.isWon &&
            !currentState.hasRecordedLossForCurrentGame
        val preview = currentState.savedGamePreview
        val isAbandoningSavedStartedGame = activeGame == null &&
            preview != null &&
            preview.state.hasStarted &&
            !preview.state.isWon &&
            !preview.hasRecordedLossOnRestart

        if (!confirmedAbandon && (isAbandoningActiveStartedGame || isAbandoningSavedStartedGame)) {
            pendingAbandonAction = { startNewGame(difficulty, confirmedAbandon = true) }
            _uiState.update {
                it.copy(
                    showNewGameDialog = false,
                    pendingStreakResetWarning = true,
                )
            }
            return
        }

        autoMoveJob?.cancel()
        hintClearJob?.cancel()

        viewModelScope.launch {
            if (isAbandoningActiveStartedGame) {
                storage.updateProfile { profile ->
                    XpCalculator.recordLossOrAbandon(profile, activeGame!!.difficulty)
                }
            } else if (activeGame == null && currentState.savedGamePreview != null) {
                val preview = currentState.savedGamePreview
                if (preview.state.hasStarted && !preview.state.isWon && !preview.hasRecordedLossOnRestart) {
                    storage.updateProfile { profile ->
                        XpCalculator.recordLossOrAbandon(profile, preview.state.difficulty)
                    }
                }
            }

            _uiState.update {
                it.copy(
                    isGeneratingDeal = true,
                    showNewGameDialog = false,
                    victoryAward = null,
                    noMoreMoves = false,
                    selected = null,
                    activeHint = null,
                    pendingStreakResetWarning = false,
                )
            }

            val newDeal = withContext(Dispatchers.Default) {
                DealGenerator.generateDeal(difficulty)
            }

            val session = SavedGameSession(
                state = newDeal,
                undoStack = emptyList(),
                hasRecordedLossOnRestart = false,
            )
            storage.saveGame(session)

            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.GAME,
                    gameState = newDeal,
                    undoStack = emptyList(),
                    hasRecordedLossForCurrentGame = false,
                    selected = null,
                    activeHint = null,
                    isGeneratingDeal = false,
                    isAutoCompleting = false,
                    canAutoComplete = FreeCellRules.canAutoComplete(newDeal),
                    noMoreMoves = false,
                    victoryAward = null,
                )
            }
        }
    }

    fun restartCurrentDeal(confirmedAbandon: Boolean = false) {
        val currentState = _uiState.value
        val activeGame = currentState.gameState ?: return
        val needsWarning = activeGame.hasStarted &&
            !activeGame.isWon &&
            !currentState.hasRecordedLossForCurrentGame

        if (!confirmedAbandon && needsWarning) {
            pendingAbandonAction = { restartCurrentDeal(confirmedAbandon = true) }
            _uiState.update {
                it.copy(
                    showNewGameDialog = false,
                    pendingStreakResetWarning = true,
                )
            }
            return
        }

        autoMoveJob?.cancel()
        hintClearJob?.cancel()

        viewModelScope.launch {
            var recordedLoss = currentState.hasRecordedLossForCurrentGame
            if (activeGame.hasStarted && !activeGame.isWon && !recordedLoss) {
                storage.updateProfile { profile ->
                    XpCalculator.recordLossOrAbandon(profile, activeGame.difficulty)
                }
                recordedLoss = true
            }

            val resetGame = FreeCellRules.restartDeal(activeGame)
            storage.saveGame(
                SavedGameSession(
                    state = resetGame,
                    undoStack = emptyList(),
                    hasRecordedLossOnRestart = recordedLoss,
                ),
            )

            _uiState.update {
                it.copy(
                    gameState = resetGame,
                    undoStack = emptyList(),
                    hasRecordedLossForCurrentGame = recordedLoss,
                    selected = null,
                    activeHint = null,
                    isAutoCompleting = false,
                    canAutoComplete = FreeCellRules.canAutoComplete(resetGame),
                    noMoreMoves = false,
                    victoryAward = null,
                    showNewGameDialog = false,
                    pendingStreakResetWarning = false,
                )
            }
        }
    }

    fun confirmStreakResetAction() {
        val action = pendingAbandonAction
        pendingAbandonAction = null
        _uiState.update { it.copy(pendingStreakResetWarning = false) }
        action?.invoke()
    }

    fun dismissStreakResetWarning() {
        pendingAbandonAction = null
        _uiState.update { it.copy(pendingStreakResetWarning = false) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selected = null) }
    }

    fun onCardTapped(location: CardLocation, cardIndex: Int? = null) {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.isAutoCompleting || game.isWon || current.isGeneratingDeal) return

        clearHint()

        val selected = current.selected
        if (selected != null) {
            val tappedInsideSelection = selected.from == location && (
                location !is CardLocation.Tableau ||
                    (cardIndex ?: Int.MAX_VALUE) >= (selected.cardIndex ?: 0)
                )
            if (tappedInsideSelection) {
                if (current.settings.doubleTapSmartMove) {
                    val smartTarget = FreeCellRules.findSmartMoveTarget(game, selected.from, selected.cardIndex)
                    if (smartTarget != null) {
                        commitPlayerMove(selected.from, selected.cardIndex, smartTarget, emitAnimation = true)
                        return
                    }
                }
                _uiState.update { it.copy(selected = null) }
                return
            }

            // Try moving currently selected cards onto tapped destination
            if (FreeCellRules.canMove(game, selected.from, selected.cardIndex, location)) {
                commitPlayerMove(selected.from, selected.cardIndex, location, emitAnimation = true)
                return
            }
        }

        // First tap: highlight the movable card(s) in blue if they have at least one legal target
        val resolved = FreeCellRules.resolveTapSelection(game, location, cardIndex)
        if (resolved == null) {
            _uiState.update { it.copy(selected = null) }
            return
        }

        _uiState.update {
            it.copy(
                selected = SelectedCards(
                    from = location,
                    cardIndex = resolved.first,
                    cards = resolved.second,
                ),
            )
        }
    }

    fun onEmptySlotTapped(target: CardLocation) {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.isAutoCompleting || game.isWon) return

        clearHint()
        val selected = current.selected ?: return
        if (FreeCellRules.canMove(game, selected.from, selected.cardIndex, target)) {
            commitPlayerMove(selected.from, selected.cardIndex, target, emitAnimation = true)
        } else {
            soundManager.playInvalid()
            _uiState.update { it.copy(selected = null) }
        }
    }

    fun onCardDropped(
        from: CardLocation,
        cardIndex: Int?,
        to: CardLocation,
    ): Boolean {
        val current = _uiState.value
        val game = current.gameState ?: return false
        if (current.isAutoCompleting || game.isWon) return false

        clearHint()
        if (FreeCellRules.canMove(game, from, cardIndex, to)) {
            commitPlayerMove(from, cardIndex, to, emitAnimation = false)
            return true
        }
        soundManager.playInvalid()
        _uiState.update { it.copy(selected = null) }
        return false
    }

    private fun destinationStartIndex(state: GameState, to: CardLocation): Int = when (to) {
        is CardLocation.FreeCell -> 0
        is CardLocation.Foundation -> state.foundations[to.index].size
        is CardLocation.Tableau -> state.tableau[to.column].size
    }

    private fun commitPlayerMove(
        from: CardLocation,
        cardIndex: Int?,
        to: CardLocation,
        emitAnimation: Boolean,
    ) {
        val current = _uiState.value
        val prevGame = current.gameState ?: return
        val destStartIdx = destinationStartIndex(prevGame, to)
        val applied = FreeCellRules.applyMove(prevGame, from, cardIndex, to, isAutoMove = false) ?: return
        val nextGame = applied.first
        val move = applied.second

        if (to is CardLocation.Foundation) {
            soundManager.playFoundation()
        } else {
            soundManager.playCardMove()
        }

        val updatedUndoStack = (current.undoStack + prevGame)
            .takeLast(SavedGameSession.MAX_SAVED_UNDO_HISTORY)

        val resolvedFromIndex = cardIndex
            ?: (from as? CardLocation.Tableau)?.let { prevGame.tableau[it.column].lastIndex }
        val animationEvent = if (emitAnimation) {
            MoveAnimationEvent(
                id = ++animationCounter,
                from = from,
                to = to,
                cards = move.cards,
                fromCardIndex = resolvedFromIndex,
                destStartIndex = destStartIdx,
                isFastCascade = false,
            )
        } else {
            null
        }

        _uiState.update {
            it.copy(
                gameState = nextGame,
                undoStack = updatedUndoStack,
                selected = null,
                activeHint = null,
                noMoreMoves = false,
                canAutoComplete = FreeCellRules.canAutoComplete(nextGame),
                lastMoveAnimation = animationEvent ?: it.lastMoveAnimation,
            )
        }

        if (nextGame.isWon) {
            handleVictory(nextGame)
            return
        }

        persistCurrentSession()

        if (current.settings.autoSafeMove) {
            launchSafeAutoMoveLoop()
        } else {
            checkStalemate(nextGame)
        }
    }

    private fun launchSafeAutoMoveLoop() {
        autoMoveJob?.cancel()
        autoMoveJob = viewModelScope.launch {
            while (true) {
                delay(150L)
                val s = _uiState.value
                val game = s.gameState ?: break
                if (game.isWon || s.isAutoCompleting) break

                val safeMove = FreeCellRules.findSafeAutoFoundationMove(game) ?: break
                val destStartIdx = destinationStartIndex(game, safeMove.to)
                val applied = FreeCellRules.applyMove(
                    state = game,
                    from = safeMove.from,
                    cardIndex = null,
                    to = safeMove.to,
                    isAutoMove = true,
                ) ?: break

                val nextGame = applied.first
                soundManager.playFoundation()

                val animEvent = MoveAnimationEvent(
                    id = ++animationCounter,
                    from = safeMove.from,
                    to = safeMove.to,
                    cards = safeMove.cards,
                    fromCardIndex = (safeMove.from as? CardLocation.Tableau)?.let { game.tableau[it.column].lastIndex },
                    destStartIndex = destStartIdx,
                    isFastCascade = false,
                )

                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        canAutoComplete = FreeCellRules.canAutoComplete(nextGame),
                        lastMoveAnimation = animEvent,
                    )
                }

                if (nextGame.isWon) {
                    handleVictory(nextGame)
                    return@launch
                }
            }

            val settled = _uiState.value.gameState
            if (settled != null && !settled.isWon) {
                persistCurrentSession()
                checkStalemate(settled)
            }
        }
    }

    fun triggerAutoComplete() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.isAutoCompleting || game.isWon || !FreeCellRules.canAutoComplete(game)) return

        autoMoveJob?.cancel()
        _uiState.update { it.copy(isAutoCompleting = true, selected = null, activeHint = null) }

        autoMoveJob = viewModelScope.launch {
            while (true) {
                delay(85L)
                val latest = _uiState.value.gameState ?: break
                if (latest.isWon) {
                    handleVictory(latest)
                    break
                }
                val nextMove = FreeCellRules.findNextAutoCompleteMove(latest) ?: break
                val destStartIdx = destinationStartIndex(latest, nextMove.to)
                val applied = FreeCellRules.applyMove(
                    state = latest,
                    from = nextMove.from,
                    cardIndex = null,
                    to = nextMove.to,
                    isAutoMove = true,
                ) ?: break

                val nextGame = applied.first
                soundManager.playFoundation()
                val animEvent = MoveAnimationEvent(
                    id = ++animationCounter,
                    from = nextMove.from,
                    to = nextMove.to,
                    cards = nextMove.cards,
                    fromCardIndex = (nextMove.from as? CardLocation.Tableau)?.let { latest.tableau[it.column].lastIndex },
                    destStartIndex = destStartIdx,
                    isFastCascade = true,
                )
                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        lastMoveAnimation = animEvent,
                    )
                }

                if (nextGame.isWon) {
                    handleVictory(nextGame)
                    break
                }
            }
            _uiState.update { it.copy(isAutoCompleting = false) }
        }
    }

    fun undo() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.undoStack.isEmpty() || current.isAutoCompleting || game.isWon) return

        autoMoveJob?.cancel()
        clearHint()

        val previousSnapshot = current.undoStack.last()
        val restored = previousSnapshot.copy(
            elapsedSeconds = game.elapsedSeconds,
            undoCount = game.undoCount + 1,
        )
        val remainingStack = current.undoStack.dropLast(1)
        soundManager.playUndo()

        _uiState.update {
            it.copy(
                gameState = restored,
                undoStack = remainingStack,
                selected = null,
                noMoreMoves = false,
                canAutoComplete = FreeCellRules.canAutoComplete(restored),
            )
        }
        persistCurrentSession()
    }

    fun requestHint() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.isAutoCompleting || game.isWon || current.activeHint != null) return

        val hint = HintEngine.findBestHint(game)
        if (hint == null) {
            _uiState.update { it.copy(noMoreMoves = true, activeHint = null, selected = null) }
            return
        }

        val penalizedGame = game.copy(elapsedSeconds = game.elapsedSeconds + HINT_TIME_PENALTY_SECONDS)
        hintClearJob?.cancel()
        _uiState.update {
            it.copy(
                gameState = penalizedGame,
                activeHint = hint,
                selected = null,
                hintPenaltyPulseId = it.hintPenaltyPulseId + 1L,
            )
        }
        persistCurrentSession()
        hintClearJob = viewModelScope.launch {
            delay(3500L)
            _uiState.update { it.copy(activeHint = null) }
        }
    }

    private fun clearHint() {
        hintClearJob?.cancel()
        if (_uiState.value.activeHint != null) {
            _uiState.update { it.copy(activeHint = null) }
        }
    }

    private fun checkStalemate(state: GameState) {
        if (!state.isWon && !FreeCellRules.hasAnyProductiveMoves(state)) {
            _uiState.update { it.copy(noMoreMoves = true) }
        }
    }

    private fun handleVictory(wonState: GameState) {
        autoMoveJob?.cancel()
        soundManager.playWin()

        viewModelScope.launch {
            var awardResult: XpAward? = null
            storage.updateProfile { profile ->
                val (updated, award) = XpCalculator.recordWin(
                    profile = profile,
                    difficulty = wonState.difficulty,
                    elapsedSeconds = wonState.elapsedSeconds,
                    moves = wonState.moveCount,
                    score = wonState.score,
                )
                awardResult = award
                updated
            }
            storage.clearSavedGame()

            _uiState.update {
                it.copy(
                    gameState = wonState,
                    isAutoCompleting = false,
                    canAutoComplete = false,
                    noMoreMoves = false,
                    selected = null,
                    activeHint = null,
                    victoryAward = awardResult,
                )
            }
        }
    }

    private fun persistCurrentSession() {
        val s = _uiState.value
        val game = s.gameState ?: return
        if (game.isWon) return

        viewModelScope.launch {
            storage.saveGame(
                SavedGameSession(
                    state = game,
                    undoStack = s.undoStack,
                    hasRecordedLossOnRestart = s.hasRecordedLossForCurrentGame,
                ),
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        autoMoveJob?.cancel()
        hintClearJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val HINT_TIME_PENALTY_SECONDS = 120L
    }

    class Factory(
        private val storage: SolitaireStorage,
        private val soundManager: SoundManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(storage = storage, soundManager = soundManager) as T
        }
    }
}
