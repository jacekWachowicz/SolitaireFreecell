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
import com.solitaire.freecell.domain.engine.FreeCellSolver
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

enum class MoveHapticEffect {
    NONE,
    DOUBLE_TAP_MOVE,
    AUTO_MOVE,
}

data class MoveAnimationEvent(
    val id: Long,
    val from: CardLocation,
    val to: CardLocation,
    val cards: List<Card>,
    val fromCardIndex: Int?,
    val destStartIndex: Int,
    val isFastCascade: Boolean = false,
)

data class MoveAnimationBatch(
    val id: Long,
    val events: List<MoveAnimationEvent>,
    val hapticEffect: MoveHapticEffect = MoveHapticEffect.NONE,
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
    val shuffleGenerationId: Long = 0L,
    val isAutoCompleting: Boolean = false,
    val isDebugSolving: Boolean = false,
    val canAutoComplete: Boolean = false,
    val noMoreMoves: Boolean = false,
    val victoryAward: XpAward? = null,
    val showNewGameDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showTutorialDialog: Boolean = false,
    val pendingStreakResetWarning: Boolean = false,
    val lastMoveBatch: MoveAnimationBatch? = null,
    val hintPenaltyPulseId: Long = 0L,
    val debugXpDelta: Long = 0L,
)

class GameViewModel(
    private val storage: SolitaireStorage,
    private val soundManager: SoundManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var dealGenerationJob: Job? = null
    private var autoMoveJob: Job? = null
    private var hintClearJob: Job? = null
    private var pendingAbandonAction: (() -> Unit)? = null
    private var isForeground: Boolean = true
    private var animationCounter: Long = 0L
    private var dealGenerationCounter: Long = 0L
    private var persistedProfile: PlayerProfile = PlayerProfile()
    private var debugXpDeltaValue: Long = 0L

    init {
        observeStorage()
        startTimerLoop()
    }

    private fun observeStorage() {
        viewModelScope.launch {
            storage.profileFlow.collect { profile ->
                persistedProfile = profile
                publishProfile()
            }
        }
        viewModelScope.launch {
            storage.settingsFlow.collect { settings ->
                soundManager.enabled = settings.soundEnabled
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
                    !s.isGeneratingDeal &&
                    s.shuffleGenerationId == 0L &&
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
        val wasGenerating = _uiState.value.isGeneratingDeal
        dealGenerationJob?.cancel()
        dealGenerationJob = null
        autoMoveJob?.cancel()
        if (!wasGenerating) {
            persistCurrentSession()
        }
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                gameState = if (wasGenerating) null else it.gameState,
                isGeneratingDeal = false,
                shuffleGenerationId = 0L,
                isAutoCompleting = false,
                isDebugSolving = false,
                selected = null,
                activeHint = null,
                showNewGameDialog = false,
                victoryAward = null,
                noMoreMoves = false,
                lastMoveBatch = null,
            )
        }
    }

    fun navigateToStats() {
        val wasGenerating = _uiState.value.isGeneratingDeal
        dealGenerationJob?.cancel()
        dealGenerationJob = null
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.STATS,
                gameState = if (wasGenerating) null else it.gameState,
                isGeneratingDeal = false,
                shuffleGenerationId = 0L,
                selected = null,
                activeHint = null,
                showNewGameDialog = false,
            )
        }
    }

    fun onDealShuffleFinished(generationId: Long) {
        _uiState.update { state ->
            if (state.shuffleGenerationId == generationId && !state.isGeneratingDeal) {
                state.copy(shuffleGenerationId = 0L)
            } else {
                state
            }
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openTutorial() {
        _uiState.update { it.copy(showTutorialDialog = true) }
    }

    fun closeTutorial() {
        _uiState.update { it.copy(showTutorialDialog = false) }
    }

    fun openNewGameDialog() {
        if (_uiState.value.isGeneratingDeal) return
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

    fun updateCardThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(cardThemeMode = mode) }
        }
    }

    fun updateHomeAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(homeAnimationsEnabled = enabled) }
        }
    }

    fun updateShuffleAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(shuffleAnimationsEnabled = enabled) }
        }
    }

    fun updateAccessibleCards(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(accessibleCards = enabled) }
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

    fun updateHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            storage.updateSettings { it.copy(hapticsEnabled = enabled) }
        }
    }

    fun updateSoundEnabled(enabled: Boolean) {
        soundManager.enabled = enabled
        if (enabled) {
            soundManager.playCardMove()
        }
        viewModelScope.launch {
            storage.updateSettings { it.copy(soundEnabled = enabled) }
        }
    }

    fun updateDebugOptionsEnabled(enabled: Boolean) {
        if (!enabled) {
            resetDebugXp()
        }
        viewModelScope.launch {
            storage.updateSettings { it.copy(debugOptionsEnabled = enabled) }
        }
    }

    fun adjustDebugXp(delta: Long) {
        val targetTotal = (persistedProfile.totalXp + debugXpDeltaValue + delta).coerceAtLeast(0L)
        debugXpDeltaValue = targetTotal - persistedProfile.totalXp
        publishProfile()
    }

    fun resetDebugXp() {
        if (debugXpDeltaValue == 0L && _uiState.value.debugXpDelta == 0L) return
        debugXpDeltaValue = 0L
        publishProfile()
    }

    private fun publishProfile() {
        val displayedProfile = if (debugXpDeltaValue == 0L) {
            persistedProfile
        } else {
            persistedProfile.copy(
                totalXp = (persistedProfile.totalXp + debugXpDeltaValue).coerceAtLeast(0L),
            )
        }
        _uiState.update { state ->
            state.copy(
                profile = displayedProfile,
                levelProgress = XpCalculator.calculateLevelProgress(displayedProfile.totalXp),
                debugXpDelta = debugXpDeltaValue,
            )
        }
    }

    fun resetStats() {
        debugXpDeltaValue = 0L
        viewModelScope.launch {
            storage.resetStats()
        }
    }

    fun continueSavedGame() {
        val saved = _uiState.value.savedGamePreview ?: return
        resetDebugXp()
        dealGenerationJob?.cancel()
        dealGenerationJob = null
        autoMoveJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                gameState = saved.state,
                undoStack = saved.undoStack,
                hasRecordedLossForCurrentGame = saved.hasRecordedLossOnRestart,
                isGeneratingDeal = false,
                shuffleGenerationId = 0L,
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
        if (currentState.isGeneratingDeal) return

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

        resetDebugXp()
        dealGenerationJob?.cancel()
        autoMoveJob?.cancel()
        hintClearJob?.cancel()

        val generationId = ++dealGenerationCounter
        val placeholder = DealGenerator.createUnshuffledPlaceholder(difficulty)

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                gameState = placeholder,
                undoStack = emptyList(),
                hasRecordedLossForCurrentGame = false,
                isGeneratingDeal = true,
                shuffleGenerationId = generationId,
                isAutoCompleting = false,
                canAutoComplete = false,
                showNewGameDialog = false,
                victoryAward = null,
                noMoreMoves = false,
                selected = null,
                activeHint = null,
                pendingStreakResetWarning = false,
                lastMoveBatch = null,
            )
        }

        dealGenerationJob = viewModelScope.launch {
            if (isAbandoningActiveStartedGame) {
                storage.updateProfile { profile ->
                    XpCalculator.recordLossOrAbandon(
                        profile = profile,
                        difficulty = activeGame!!.difficulty,
                        elapsedSeconds = activeGame.elapsedSeconds,
                    )
                }
            } else if (activeGame != null && activeGame.hasStarted && !activeGame.isWon && activeGame.elapsedSeconds > 0L) {
                storage.updateProfile { profile ->
                    XpCalculator.recordAdditionalPlayTime(
                        profile = profile,
                        difficulty = activeGame.difficulty,
                        elapsedSeconds = activeGame.elapsedSeconds,
                    )
                }
            } else if (activeGame == null && preview != null) {
                if (preview.state.hasStarted && !preview.state.isWon && !preview.hasRecordedLossOnRestart) {
                    storage.updateProfile { profile ->
                        XpCalculator.recordLossOrAbandon(
                            profile = profile,
                            difficulty = preview.state.difficulty,
                            elapsedSeconds = preview.state.elapsedSeconds,
                        )
                    }
                } else if (preview.state.hasStarted && !preview.state.isWon && preview.state.elapsedSeconds > 0L) {
                    storage.updateProfile { profile ->
                        XpCalculator.recordAdditionalPlayTime(
                            profile = profile,
                            difficulty = preview.state.difficulty,
                            elapsedSeconds = preview.state.elapsedSeconds,
                        )
                    }
                }
            }

            val newDeal = withContext(Dispatchers.Default) {
                DealGenerator.generateDeal(difficulty = difficulty)
            }

            if (_uiState.value.shuffleGenerationId != generationId) return@launch

            val session = SavedGameSession(
                state = newDeal,
                undoStack = emptyList(),
                hasRecordedLossOnRestart = false,
            )
            storage.saveGame(session)

            _uiState.update { state ->
                if (state.shuffleGenerationId == generationId) {
                    state.copy(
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
                } else {
                    state
                }
            }
        }
    }

    fun restartCurrentDeal(confirmedAbandon: Boolean = false) {
        val currentState = _uiState.value
        if (currentState.isGeneratingDeal || currentState.shuffleGenerationId > 0L) return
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

        dealGenerationJob?.cancel()
        dealGenerationJob = null
        resetDebugXp()
        autoMoveJob?.cancel()
        hintClearJob?.cancel()

        viewModelScope.launch {
            var recordedLoss = currentState.hasRecordedLossForCurrentGame
            if (activeGame.hasStarted && !activeGame.isWon && !recordedLoss) {
                storage.updateProfile { profile ->
                    XpCalculator.recordLossOrAbandon(
                        profile = profile,
                        difficulty = activeGame.difficulty,
                        elapsedSeconds = activeGame.elapsedSeconds,
                    )
                }
                recordedLoss = true
            } else if (activeGame.hasStarted && !activeGame.isWon && activeGame.elapsedSeconds > 0L) {
                storage.updateProfile { profile ->
                    XpCalculator.recordAdditionalPlayTime(
                        profile = profile,
                        difficulty = activeGame.difficulty,
                        elapsedSeconds = activeGame.elapsedSeconds,
                    )
                }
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
        if (current.isAutoCompleting || game.isWon || current.isGeneratingDeal || current.shuffleGenerationId > 0L) return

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
                        commitPlayerMove(
                            from = selected.from,
                            cardIndex = selected.cardIndex,
                            to = smartTarget,
                            emitAnimation = true,
                            hapticEffect = MoveHapticEffect.DOUBLE_TAP_MOVE,
                        )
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
        if (current.isAutoCompleting || game.isWon || current.isGeneratingDeal || current.shuffleGenerationId > 0L) return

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
        if (current.isAutoCompleting || game.isWon || current.isGeneratingDeal || current.shuffleGenerationId > 0L) return false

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
        hapticEffect: MoveHapticEffect = MoveHapticEffect.NONE,
    ) {
        val current = _uiState.value
        val prevGame = current.gameState ?: return
        val destStartIdx = destinationStartIndex(prevGame, to)
        val applied = FreeCellRules.applyMove(prevGame, from, cardIndex, to, isAutoMove = false) ?: return
        val nextGame = applied.first
        val move = applied.second

        when {
            hapticEffect == MoveHapticEffect.DOUBLE_TAP_MOVE -> soundManager.playSmartMove()
            to is CardLocation.Foundation -> soundManager.playFoundation()
            else -> soundManager.playCardMove()
        }

        val updatedUndoStack = (current.undoStack + prevGame)
            .takeLast(SavedGameSession.MAX_SAVED_UNDO_HISTORY)

        val resolvedFromIndex = cardIndex
            ?: (from as? CardLocation.Tableau)?.let { prevGame.tableau[it.column].lastIndex }
        val animationBatch = if (emitAnimation) {
            MoveAnimationBatch(
                id = ++animationCounter,
                events = listOf(
                    MoveAnimationEvent(
                        id = ++animationCounter,
                        from = from,
                        to = to,
                        cards = move.cards,
                        fromCardIndex = resolvedFromIndex,
                        destStartIndex = destStartIdx,
                        isFastCascade = false,
                    ),
                ),
                hapticEffect = hapticEffect,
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
                lastMoveBatch = animationBatch ?: it.lastMoveBatch,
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

                val animBatch = MoveAnimationBatch(
                    id = ++animationCounter,
                    events = listOf(
                        MoveAnimationEvent(
                            id = ++animationCounter,
                            from = safeMove.from,
                            to = safeMove.to,
                            cards = safeMove.cards,
                            fromCardIndex = (safeMove.from as? CardLocation.Tableau)?.let { game.tableau[it.column].lastIndex },
                            destStartIndex = destStartIdx,
                            isFastCascade = false,
                        ),
                    ),
                    hapticEffect = MoveHapticEffect.AUTO_MOVE,
                )

                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        canAutoComplete = FreeCellRules.canAutoComplete(nextGame),
                        lastMoveBatch = animBatch,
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
        if (current.isAutoCompleting || game.isWon || current.isGeneratingDeal || current.shuffleGenerationId > 0L || !FreeCellRules.canAutoComplete(game)) return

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
                val animBatch = MoveAnimationBatch(
                    id = ++animationCounter,
                    events = listOf(
                        MoveAnimationEvent(
                            id = ++animationCounter,
                            from = nextMove.from,
                            to = nextMove.to,
                            cards = nextMove.cards,
                            fromCardIndex = (nextMove.from as? CardLocation.Tableau)?.let { latest.tableau[it.column].lastIndex },
                            destStartIndex = destStartIdx,
                            isFastCascade = true,
                        ),
                    ),
                    hapticEffect = MoveHapticEffect.AUTO_MOVE,
                )
                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        lastMoveBatch = animBatch,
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

    private fun indexCards(state: GameState): Map<Int, Pair<CardLocation, Int>> {
        val map = HashMap<Int, Pair<CardLocation, Int>>(52)
        state.freeCells.forEachIndexed { idx, card ->
            if (card != null) map[card.id] = CardLocation.FreeCell(idx) to 0
        }
        state.foundations.forEachIndexed { idx, pile ->
            pile.forEachIndexed { cardIdx, card ->
                map[card.id] = CardLocation.Foundation(idx) to cardIdx
            }
        }
        state.tableau.forEachIndexed { colIdx, col ->
            col.forEachIndexed { cardIdx, card ->
                map[card.id] = CardLocation.Tableau(colIdx) to cardIdx
            }
        }
        return map
    }

    private fun computeUndoAnimationEvents(
        current: GameState,
        restored: GameState,
    ): List<MoveAnimationEvent> {
        val fromMap = indexCards(current)
        val toMap = indexCards(restored)

        data class MovedCard(
            val card: Card,
            val fromLoc: CardLocation,
            val fromIdx: Int,
            val toLoc: CardLocation,
            val toIdx: Int,
        )

        val allCards = Card.fullDeck().associateBy { it.id }
        val moved = mutableListOf<MovedCard>()
        for ((cardId, fromPair) in fromMap) {
            val toPair = toMap[cardId] ?: continue
            if (fromPair.first != toPair.first) {
                val card = allCards[cardId] ?: continue
                moved += MovedCard(
                    card = card,
                    fromLoc = fromPair.first,
                    fromIdx = fromPair.second,
                    toLoc = toPair.first,
                    toIdx = toPair.second,
                )
            }
        }

        return moved
            .groupBy { it.fromLoc to it.toLoc }
            .values
            .map { group ->
                val ordered = group.sortedBy { it.toIdx }
                val first = ordered.first()
                val minFromIdx = ordered.minOf { it.fromIdx }
                MoveAnimationEvent(
                    id = ++animationCounter,
                    from = first.fromLoc,
                    to = first.toLoc,
                    cards = ordered.map { it.card },
                    fromCardIndex = minFromIdx,
                    destStartIndex = first.toIdx,
                    isFastCascade = false,
                )
            }
    }

    fun undo() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.undoStack.isEmpty() || current.isAutoCompleting || game.isWon || current.isGeneratingDeal || current.shuffleGenerationId > 0L) return

        autoMoveJob?.cancel()
        clearHint()

        val previousSnapshot = current.undoStack.last()
        val restored = previousSnapshot.copy(
            elapsedSeconds = game.elapsedSeconds,
            undoCount = game.undoCount + 1,
        )
        val remainingStack = current.undoStack.dropLast(1)
        val undoEvents = computeUndoAnimationEvents(game, restored)
        val undoBatch = if (undoEvents.isNotEmpty()) {
            MoveAnimationBatch(id = ++animationCounter, events = undoEvents)
        } else {
            null
        }
        soundManager.playUndo()

        _uiState.update {
            it.copy(
                gameState = restored,
                undoStack = remainingStack,
                selected = null,
                noMoreMoves = false,
                canAutoComplete = FreeCellRules.canAutoComplete(restored),
                lastMoveBatch = undoBatch ?: it.lastMoveBatch,
            )
        }
        persistCurrentSession()
    }

    fun requestHint() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (current.isAutoCompleting || game.isWon || current.activeHint != null || current.isGeneratingDeal || current.shuffleGenerationId > 0L) return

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

    fun solveCurrentGameWithDebugSolver() {
        val current = _uiState.value
        val game = current.gameState ?: return
        if (!current.settings.debugOptionsEnabled ||
            current.isAutoCompleting ||
            current.isDebugSolving ||
            game.isWon ||
            current.isGeneratingDeal ||
            current.shuffleGenerationId > 0L
        ) {
            return
        }

        resetDebugXp()
        autoMoveJob?.cancel()
        clearHint()
        _uiState.update {
            it.copy(
                isAutoCompleting = true,
                isDebugSolving = true,
                selected = null,
                activeHint = null,
                noMoreMoves = false,
            )
        }

        autoMoveJob = viewModelScope.launch {
            val solution = withContext(Dispatchers.Default) {
                FreeCellSolver.findSolutionMoves(game, maxNodes = 35_000)
            }
            if (solution == null) {
                _uiState.update { it.copy(isAutoCompleting = false, isDebugSolving = false) }
                return@launch
            }

            if (game.hasStarted) {
                storage.updateProfile { profile ->
                    XpCalculator.resetDifficultyStreakOnly(profile, game.difficulty)
                }
            }

            for (move in solution) {
                val latest = _uiState.value.gameState ?: break
                if (latest.isWon) {
                    handleDebugSolverVictory(latest)
                    return@launch
                }
                val delayMs = if (FreeCellRules.canAutoComplete(latest)) 55L else 85L
                delay(delayMs)

                val fromIndex = when (val from = move.from) {
                    is CardLocation.Tableau -> (latest.tableau[from.column].size - move.cards.size).coerceAtLeast(0)
                    else -> null
                }
                val destStartIdx = destinationStartIndex(latest, move.to)
                val applied = FreeCellRules.applyMove(
                    state = latest,
                    from = move.from,
                    cardIndex = fromIndex,
                    to = move.to,
                    isAutoMove = true,
                ) ?: break

                val nextGame = applied.first
                if (move.to is CardLocation.Foundation) {
                    soundManager.playFoundation()
                } else {
                    soundManager.playCardMove()
                }

                val animBatch = MoveAnimationBatch(
                    id = ++animationCounter,
                    events = listOf(
                        MoveAnimationEvent(
                            id = ++animationCounter,
                            from = move.from,
                            to = move.to,
                            cards = applied.second.cards,
                            fromCardIndex = fromIndex,
                            destStartIndex = destStartIdx,
                            isFastCascade = true,
                        ),
                    ),
                    hapticEffect = MoveHapticEffect.AUTO_MOVE,
                )
                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        canAutoComplete = FreeCellRules.canAutoComplete(nextGame),
                        lastMoveBatch = animBatch,
                    )
                }

                if (nextGame.isWon) {
                    handleDebugSolverVictory(nextGame)
                    return@launch
                }
            }

            _uiState.update { it.copy(isAutoCompleting = false, isDebugSolving = false) }
        }
    }

    private fun handleDebugSolverVictory(wonState: GameState) {
        autoMoveJob?.cancel()
        soundManager.playWin()
        val currentLevel = XpCalculator.calculateLevelProgress(persistedProfile.totalXp).level
        val debugAward = XpAward(
            difficulty = wonState.difficulty,
            baseXp = 0,
            newStreak = 0,
            streakMultiplier = 1.0,
            totalXpEarned = 0,
            previousLevel = currentLevel,
            newLevel = currentLevel,
            leveledUp = false,
            levelsGained = 0,
            isDebugSolved = true,
        )
        viewModelScope.launch {
            storage.clearSavedGame()
            _uiState.update {
                it.copy(
                    gameState = wonState,
                    isAutoCompleting = false,
                    isDebugSolving = false,
                    canAutoComplete = false,
                    noMoreMoves = false,
                    selected = null,
                    activeHint = null,
                    victoryAward = debugAward,
                )
            }
        }
    }

    private fun handleVictory(wonState: GameState) {
        resetDebugXp()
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
        if (game.isWon || s.isGeneratingDeal || s.shuffleGenerationId > 0L || s.isDebugSolving || game.dealNumber == 0) return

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
        dealGenerationJob?.cancel()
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
