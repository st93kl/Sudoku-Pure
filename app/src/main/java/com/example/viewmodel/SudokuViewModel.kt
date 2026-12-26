package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveGameSummary
import com.example.data.GameRecordEntity
import com.example.data.SudokuRepository
import com.example.data.UserSettings
import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.GridStyle
import com.example.engine.KillerCage
import com.example.engine.SudokuGenerator
import com.example.engine.SudokuHint
import com.example.engine.SudokuHintEngine
import com.example.engine.SudokuPuzzle
import com.example.engine.TechniqueCatalog
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class BoardSnapshot(
    val board: List<Int>,
    val userNotes: List<Set<Int>>,
    val suppressedAutoNotes: List<Set<Int>> = List(81) { emptySet() },
    val isAutoNotesActive: Boolean = false
)

data class GameUiState(
    val savedGameId: Long = 0L,
    val puzzle: SudokuPuzzle? = null,
    val currentBoard: List<Int> = List(81) { 0 },
    val notes: List<Set<Int>> = List(81) { emptySet() },
    val userNotes: List<Set<Int>> = List(81) { emptySet() },
    val suppressedAutoNotes: List<Set<Int>> = List(81) { emptySet() },
    val isAutoNotesActive: Boolean = false,
    val selectedCell: Int = -1,
    val isNotesMode: Boolean = false,
    val isPinMode: Boolean = false,
    val pinnedDigit: Int? = null,
    val activeHint: SudokuHint? = null,
    val hintStep: Int = 1,
    val elapsedSeconds: Int = 0,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val isGameOver: Boolean = false,
    val isNewPersonalBest: Boolean = false,
    val isGenerating: Boolean = false,
    val undoStack: List<BoardSnapshot> = emptyList(),
    val redoStack: List<BoardSnapshot> = emptyList(),
    val conflictCells: Set<Int> = emptySet()
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun captureSnapshot(): BoardSnapshot = BoardSnapshot(
        board = currentBoard.toList(),
        userNotes = userNotes.map { it.toSet() },
        suppressedAutoNotes = suppressedAutoNotes.map { it.toSet() },
        isAutoNotesActive = isAutoNotesActive
    )

    val remainingCounts: Map<Int, Int>
        get() {
            val counts = IntArray(10)
            for (v in currentBoard) {
                if (v in 1..9) counts[v]++
            }
            return (1..9).associateWith { d -> (9 - counts[d]).coerceAtLeast(0) }
        }

    /**
     * For each digit 1..9, returns how many 3x3 boxes still need either a placed digit
     * or user-placed candidate notes covering the box's open cells / pointing line.
     */
    val unnotedBoxCounts: Map<Int, Int>
        get() {
            val result = HashMap<Int, Int>(9)
            for (d in 1..9) {
                var uncovered = 0
                for (box in 0 until 9) {
                    val boxRowStart = (box / 3) * 3
                    val boxColStart = (box % 3) * 3
                    var hasPlaced = false
                    val openCells = mutableListOf<Int>()
                    val notedCells = mutableListOf<Int>()
                    for (dr in 0 until 3) {
                        for (dc in 0 until 3) {
                            val idx = BoardUtils.indexOf(boxRowStart + dr, boxColStart + dc)
                            val v = currentBoard[idx]
                            if (v == d) {
                                hasPlaced = true
                                break
                            }
                            if (v == 0) {
                                val blockedByPeer = BoardUtils.peersOf(idx).any { currentBoard[it] == d }
                                if (!blockedByPeer) openCells.add(idx)
                                if (d in userNotes[idx]) notedCells.add(idx)
                            }
                        }
                        if (hasPlaced) break
                    }
                    if (!hasPlaced) {
                        val allOpenNoted = openCells.isNotEmpty() && openCells.all { it in notedCells }
                        val isPointingLine = notedCells.size >= 2 && (
                            notedCells.map { BoardUtils.rowOf(it) }.distinct().size == 1 ||
                                notedCells.map { BoardUtils.colOf(it) }.distinct().size == 1
                            )
                        if (!allOpenNoted && !isPointingLine) {
                            uncovered++
                        }
                    }
                }
                result[d] = uncovered
            }
            return result
        }

    val selectedCage: KillerCage?
        get() {
            val p = puzzle ?: return null
            if (p.mode != GameMode.KILLER || selectedCell !in 0..80) return null
            return p.cages.firstOrNull { selectedCell in it.cells }
        }
}

class SudokuViewModel(
    private val repository: SudokuRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    val savedGames: StateFlow<List<ActiveGameSummary>> = repository.savedGamesFlow
        .map { list -> list.map { SudokuRepository.summarizeSavedGame(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allRecords: StateFlow<List<GameRecordEntity>> = repository.allRecordsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _gameState = MutableStateFlow(GameUiState())
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private var timerJob: Job? = null
    private var isGameScreenActive: Boolean = false
    private val persistMutex = Mutex()

    fun setGameScreenActive(active: Boolean) {
        isGameScreenActive = active
        if (active) {
            startTimerIfNeeded()
        } else {
            autoPauseIfRunning()
        }
    }

    fun autoPauseIfRunning() {
        val state = _gameState.value
        if (state.puzzle == null || state.isCompleted || state.isGameOver || state.isGenerating) return
        if (!state.isPaused) {
            _gameState.update { it.copy(isPaused = true) }
        }
        timerJob?.cancel()
        persistCurrentGame()
    }

    fun startNewGame(mode: GameMode, difficulty: Difficulty) {
        timerJob?.cancel()
        _gameState.value = GameUiState(isGenerating = true)
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                SudokuGenerator.generatePuzzle(mode = mode, difficulty = difficulty)
            }
            val initialList = puzzle.initialBoard.toList()
            _gameState.value = GameUiState(
                savedGameId = 0L,
                puzzle = puzzle,
                currentBoard = initialList,
                notes = List(81) { emptySet() },
                userNotes = List(81) { emptySet() },
                suppressedAutoNotes = List(81) { emptySet() },
                isAutoNotesActive = false,
                selectedCell = initialList.indexOfFirst { it == 0 }.takeIf { it >= 0 } ?: 0,
                isGenerating = false
            )
            persistCurrentGame()
            startTimerIfNeeded()
        }
    }

    fun resumeSavedGame(gameId: Long) {
        timerJob?.cancel()
        viewModelScope.launch {
            val saved = repository.getSavedGameById(gameId) ?: return@launch
            val puzzle = SudokuPuzzle(
                mode = GameMode.fromName(saved.mode),
                difficulty = Difficulty.fromName(saved.difficulty),
                initialBoard = BoardUtils.deserializeBoard(saved.initialBoard),
                solutionBoard = BoardUtils.deserializeBoard(saved.solutionBoard),
                cages = BoardUtils.deserializeCages(saved.cagesSerialized),
                inequalities = BoardUtils.deserializeInequalities(saved.inequalitiesSerialized)
            )
            val boardList = BoardUtils.deserializeBoard(saved.currentBoard).toList()
            val userNotesList = if (saved.userNotesSerialized.isNotBlank()) {
                BoardUtils.deserializeNotes(saved.userNotesSerialized)
            } else {
                BoardUtils.deserializeNotes(saved.notesSerialized)
            }
            val suppressedList = BoardUtils.deserializeNotes(saved.suppressedAutoNotesSerialized)
            val effectiveNotes = computeEffectiveNotes(
                board = boardList,
                puzzle = puzzle,
                userNotes = userNotesList,
                suppressedAutoNotes = suppressedList,
                isAutoNotesActive = saved.isAutoNotesActive
            )
            val undoList = deserializeSnapshots(saved.undoStackSerialized)
            val redoList = deserializeSnapshots(saved.redoStackSerialized)
            val conflicts = computeConflictCells(boardList, puzzle, settings.value.instantMistakeCheck)

            _gameState.value = GameUiState(
                savedGameId = saved.id,
                puzzle = puzzle,
                currentBoard = boardList,
                notes = effectiveNotes,
                userNotes = userNotesList,
                suppressedAutoNotes = suppressedList,
                isAutoNotesActive = saved.isAutoNotesActive,
                selectedCell = boardList.indexOfFirst { it == 0 }.takeIf { it >= 0 } ?: 0,
                elapsedSeconds = saved.elapsedSeconds,
                mistakes = saved.mistakes,
                hintsUsed = saved.hintsUsed,
                isPaused = false,
                undoStack = undoList,
                redoStack = redoList,
                conflictCells = conflicts
            )
            startTimerIfNeeded()
        }
    }

    fun deleteSavedGame(gameId: Long) {
        viewModelScope.launch {
            repository.deleteSavedGame(gameId)
        }
    }

    fun restartCurrentGame() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        val initialList = puzzle.initialBoard.toList()
        _gameState.value = GameUiState(
            savedGameId = state.savedGameId,
            puzzle = puzzle,
            currentBoard = initialList,
            notes = List(81) { emptySet() },
            userNotes = List(81) { emptySet() },
            suppressedAutoNotes = List(81) { emptySet() },
            isAutoNotesActive = false,
            selectedCell = initialList.indexOfFirst { it == 0 }.takeIf { it >= 0 } ?: 0
        )
        persistCurrentGame()
        startTimerIfNeeded()
    }

    fun selectCell(index: Int) {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isPaused || state.isCompleted || state.isGameOver || index !in 0..80) return

        // Pin mode: tapping an editable empty cell directly applies the pinned digit!
        if (state.isPinMode) {
            val pinned = state.pinnedDigit
            if (pinned != null && puzzle.initialBoard[index] == 0) {
                val existingValue = state.currentBoard[index]
                if (existingValue == 0 || existingValue == pinned) {
                    _gameState.update { it.copy(selectedCell = index) }
                    applyDigitToCell(index, pinned)
                    return
                }
            }
            // If tapping a filled cell in pin mode, switch pinned digit to that cell's digit
            val tappedDigit = state.currentBoard[index]
            if (tappedDigit in 1..9) {
                _gameState.update { it.copy(selectedCell = index, pinnedDigit = tappedDigit) }
                return
            }
        }

        _gameState.update { it.copy(selectedCell = index) }
    }

    fun onCellLongPress(index: Int) {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isPaused || state.isCompleted || state.isGameOver || index !in 0..80) return
        if (state.isPinMode && state.isNotesMode) {
            val pinned = state.pinnedDigit ?: return
            if (puzzle.initialBoard[index] == 0) {
                val existingValue = state.currentBoard[index]
                if (existingValue == 0 || existingValue == pinned) {
                    _gameState.update { it.copy(selectedCell = index) }
                    applyDigitToCell(index, pinned, forceDigitPlacement = true)
                }
            }
        }
    }

    fun onKeypadDigitTap(digit: Int) {
        val state = _gameState.value
        if (state.puzzle == null || state.isPaused || state.isCompleted || state.isGameOver) return
        if (digit !in 1..9) return

        if (state.isPinMode) {
            _gameState.update {
                it.copy(pinnedDigit = if (it.pinnedDigit == digit) null else digit)
            }
            return
        }

        val cell = state.selectedCell
        if (cell in 0..80) {
            applyDigitToCell(cell, digit)
        }
    }

    fun onKeypadDigitLongPress(digit: Int) {
        val state = _gameState.value
        if (state.puzzle == null || state.isPaused || state.isCompleted || state.isGameOver) return
        if (digit !in 1..9) return

        if (state.isPinMode) {
            _gameState.update {
                it.copy(pinnedDigit = digit)
            }
            return
        }

        val cell = state.selectedCell
        if (cell in 0..80) {
            if (state.isNotesMode) {
                applyDigitToCell(cell, digit, forceDigitPlacement = true)
            } else {
                toggleNoteInCell(cell, digit)
            }
        }
    }

    fun togglePinMode() {
        _gameState.update { state ->
            val nextPin = !state.isPinMode
            val autoDigit = if (nextPin) {
                state.pinnedDigit
                    ?: state.selectedCell.takeIf { it in 0..80 }
                        ?.let { state.currentBoard[it].takeIf { d -> d in 1..9 } }
                    ?: (1..9).firstOrNull { (state.remainingCounts[it] ?: 0) > 0 }
            } else {
                null
            }
            state.copy(isPinMode = nextPin, pinnedDigit = autoDigit)
        }
    }

    fun toggleNotesMode() {
        _gameState.update { it.copy(isNotesMode = !it.isNotesMode) }
    }

    fun toggleNoteInCell(cell: Int, digit: Int) {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isPaused || state.isCompleted || state.isGameOver) return
        if (cell !in 0..80 || digit !in 1..9) return
        if (puzzle.initialBoard[cell] != 0 || state.currentBoard[cell] != 0) return

        val snapshot = state.captureSnapshot()
        val (nextUserNotes, nextSuppressed) = applyNoteToggleToLists(
            cell = cell,
            digit = digit,
            isCurrentlyShown = digit in state.notes[cell],
            isAutoNotesActive = state.isAutoNotesActive,
            userNotes = state.userNotes,
            suppressedAutoNotes = state.suppressedAutoNotes
        )
        val effectiveNotes = computeEffectiveNotes(
            board = state.currentBoard,
            puzzle = puzzle,
            userNotes = nextUserNotes,
            suppressedAutoNotes = nextSuppressed,
            isAutoNotesActive = state.isAutoNotesActive
        )
        _gameState.update {
            it.copy(
                selectedCell = cell,
                notes = effectiveNotes,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                undoStack = (it.undoStack + snapshot).takeLast(50),
                redoStack = emptyList(),
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun autoFillNotes() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isPaused || state.isCompleted || state.isGameOver) return

        val snapshot = state.captureSnapshot()
        val nextAutoActive = !state.isAutoNotesActive
        val effectiveNotes = computeEffectiveNotes(
            board = state.currentBoard,
            puzzle = puzzle,
            userNotes = state.userNotes,
            suppressedAutoNotes = state.suppressedAutoNotes,
            isAutoNotesActive = nextAutoActive
        )
        _gameState.update {
            it.copy(
                isAutoNotesActive = nextAutoActive,
                notes = effectiveNotes,
                undoStack = (it.undoStack + snapshot).takeLast(50),
                redoStack = emptyList(),
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun eraseSelectedCell() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        val cell = state.selectedCell
        if (cell !in 0..80 || state.isPaused || state.isCompleted || state.isGameOver) return
        if (puzzle.initialBoard[cell] != 0) return
        if (state.currentBoard[cell] == 0 && state.notes[cell].isEmpty()) return

        val snapshot = state.captureSnapshot()
        val nextBoard = state.currentBoard.toMutableList().apply { this[cell] = 0 }
        val nextUserNotes = state.userNotes.toMutableList().apply { this[cell] = emptySet() }
        val nextSuppressed = state.suppressedAutoNotes.toMutableList().apply { this[cell] = emptySet() }
        val effectiveNotes = computeEffectiveNotes(
            board = nextBoard,
            puzzle = puzzle,
            userNotes = nextUserNotes,
            suppressedAutoNotes = nextSuppressed,
            isAutoNotesActive = state.isAutoNotesActive
        )
        val conflicts = computeConflictCells(nextBoard, puzzle, settings.value.instantMistakeCheck)

        _gameState.update {
            it.copy(
                currentBoard = nextBoard,
                notes = effectiveNotes,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                undoStack = (it.undoStack + snapshot).takeLast(50),
                redoStack = emptyList(),
                conflictCells = conflicts,
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun undo() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.undoStack.isEmpty() || state.isPaused || state.isCompleted || state.isGameOver) return

        val currentSnapshot = state.captureSnapshot()
        val previous = state.undoStack.last()
        val effectiveNotes = computeEffectiveNotes(
            board = previous.board,
            puzzle = puzzle,
            userNotes = previous.userNotes,
            suppressedAutoNotes = previous.suppressedAutoNotes,
            isAutoNotesActive = previous.isAutoNotesActive
        )
        val conflicts = computeConflictCells(previous.board, puzzle, settings.value.instantMistakeCheck)
        _gameState.update {
            it.copy(
                currentBoard = previous.board,
                notes = effectiveNotes,
                userNotes = previous.userNotes,
                suppressedAutoNotes = previous.suppressedAutoNotes,
                isAutoNotesActive = previous.isAutoNotesActive,
                undoStack = it.undoStack.dropLast(1),
                redoStack = (it.redoStack + currentSnapshot).takeLast(50),
                conflictCells = conflicts,
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun redo() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.redoStack.isEmpty() || state.isPaused || state.isCompleted || state.isGameOver) return

        val currentSnapshot = state.captureSnapshot()
        val next = state.redoStack.last()
        val effectiveNotes = computeEffectiveNotes(
            board = next.board,
            puzzle = puzzle,
            userNotes = next.userNotes,
            suppressedAutoNotes = next.suppressedAutoNotes,
            isAutoNotesActive = next.isAutoNotesActive
        )
        val conflicts = computeConflictCells(next.board, puzzle, settings.value.instantMistakeCheck)
        _gameState.update {
            it.copy(
                currentBoard = next.board,
                notes = effectiveNotes,
                userNotes = next.userNotes,
                suppressedAutoNotes = next.suppressedAutoNotes,
                isAutoNotesActive = next.isAutoNotesActive,
                undoStack = (it.undoStack + currentSnapshot).takeLast(50),
                redoStack = it.redoStack.dropLast(1),
                conflictCells = conflicts,
                activeHint = null
            )
        }
        checkVictoryOrSave()
    }

    fun requestHint() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isPaused || state.isCompleted || state.isGameOver) return

        viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                SudokuHintEngine.findNextHint(
                    board = state.currentBoard.toIntArray(),
                    solution = puzzle.solutionBoard,
                    notes = state.notes,
                    mode = puzzle.mode,
                    cages = puzzle.cages,
                    inequalities = puzzle.inequalities
                )
            } ?: return@launch

            _gameState.update {
                it.copy(
                    activeHint = hint,
                    hintStep = 1,
                    selectedCell = hint.targetCell
                )
            }
        }
    }

    fun revealHintStepTwo() {
        _gameState.update { it.copy(hintStep = 2) }
    }

    fun dismissHint() {
        _gameState.update { it.copy(activeHint = null, hintStep = 1) }
    }

    fun applyActiveHint() {
        val state = _gameState.value
        val hint = state.activeHint ?: return
        val puzzle = state.puzzle ?: return

        if (hint.suggestedDigit in 1..9) {
            val snapshot = state.captureSnapshot()
            val nextBoard = state.currentBoard.toMutableList()
            nextBoard[hint.targetCell] = hint.suggestedDigit

            val nextUserNotes = state.userNotes.toMutableList()
            val nextSuppressed = state.suppressedAutoNotes.toMutableList()
            nextUserNotes[hint.targetCell] = emptySet()
            nextSuppressed[hint.targetCell] = emptySet()
            if (settings.value.autoClearNotes) {
                for (peer in BoardUtils.peersOf(hint.targetCell)) {
                    if (hint.suggestedDigit in nextUserNotes[peer]) {
                        nextUserNotes[peer] = nextUserNotes[peer] - hint.suggestedDigit
                    }
                }
            }
            val effectiveNotes = computeEffectiveNotes(
                board = nextBoard,
                puzzle = puzzle,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                isAutoNotesActive = state.isAutoNotesActive
            )
            val conflicts = computeConflictCells(nextBoard, puzzle, settings.value.instantMistakeCheck)
            _gameState.update {
                it.copy(
                    currentBoard = nextBoard,
                    notes = effectiveNotes,
                    userNotes = nextUserNotes,
                    suppressedAutoNotes = nextSuppressed,
                    undoStack = (it.undoStack + snapshot).takeLast(50),
                    redoStack = emptyList(),
                    hintsUsed = it.hintsUsed + 1,
                    activeHint = null,
                    hintStep = 1,
                    selectedCell = hint.targetCell,
                    conflictCells = conflicts
                )
            }
            TechniqueCatalog.lessonIdForHint(hint.techniqueName)?.let { lessonId ->
                recordTechniquePractice(lessonId)
            }
            checkVictoryOrSave()
        } else if (hint.eliminateCandidates.isNotEmpty()) {
            val snapshot = state.captureSnapshot()
            val nextUserNotes = state.userNotes.toMutableList()
            val nextSuppressed = state.suppressedAutoNotes.toMutableList()
            for ((cellIdx, toRemove) in hint.eliminateCandidates) {
                nextUserNotes[cellIdx] = nextUserNotes[cellIdx] - toRemove
                if (state.isAutoNotesActive) {
                    nextSuppressed[cellIdx] = nextSuppressed[cellIdx] + toRemove
                }
            }
            val effectiveNotes = computeEffectiveNotes(
                board = state.currentBoard,
                puzzle = puzzle,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                isAutoNotesActive = state.isAutoNotesActive
            )
            _gameState.update {
                it.copy(
                    notes = effectiveNotes,
                    userNotes = nextUserNotes,
                    suppressedAutoNotes = nextSuppressed,
                    undoStack = (it.undoStack + snapshot).takeLast(50),
                    redoStack = emptyList(),
                    hintsUsed = it.hintsUsed + 1,
                    activeHint = null,
                    hintStep = 1
                )
            }
            TechniqueCatalog.lessonIdForHint(hint.techniqueName)?.let { lessonId ->
                recordTechniquePractice(lessonId)
            }
            persistCurrentGame()
        }
    }

    fun togglePause() {
        val state = _gameState.value
        if (state.puzzle == null || state.isCompleted || state.isGameOver) return
        val nextPaused = !state.isPaused
        _gameState.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            timerJob?.cancel()
            persistCurrentGame()
        } else {
            startTimerIfNeeded()
        }
    }

    fun continueAfterGameOver() {
        _gameState.update {
            it.copy(
                isGameOver = false,
                mistakes = (it.mistakes - 1).coerceAtLeast(0)
            )
        }
        startTimerIfNeeded()
    }

    // Preferences updates
    fun setThemeStyle(style: AppThemeStyle) = viewModelScope.launch { repository.preferences.setThemeStyle(style) }
    fun setGridStyle(style: GridStyle) = viewModelScope.launch { repository.preferences.setGridStyle(style) }
    fun setAutoClearNotes(enabled: Boolean) = viewModelScope.launch { repository.preferences.setAutoClearNotes(enabled) }
    fun setHighlightSameNumber(enabled: Boolean) = viewModelScope.launch { repository.preferences.setHighlightSameNumber(enabled) }
    fun setHighlightPeers(enabled: Boolean) = viewModelScope.launch { repository.preferences.setHighlightPeers(enabled) }
    fun setShowRemainingCounts(enabled: Boolean) = viewModelScope.launch { repository.preferences.setShowRemainingCounts(enabled) }
    fun setInstantMistakeCheck(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setInstantMistakeCheck(enabled)
            val state = _gameState.value
            val puzzle = state.puzzle ?: return@launch
            _gameState.update {
                it.copy(conflictCells = computeConflictCells(it.currentBoard, puzzle, enabled))
            }
        }
    }
    fun setMistakeLimitEnabled(enabled: Boolean) = viewModelScope.launch { repository.preferences.setMistakeLimitEnabled(enabled) }
    fun setShowTimer(enabled: Boolean) = viewModelScope.launch { repository.preferences.setShowTimer(enabled) }
    fun setCloseNotesPopupOnInsert(enabled: Boolean) = viewModelScope.launch { repository.preferences.setCloseNotesPopupOnInsert(enabled) }
    fun setShowExclusiveCandidateIndicator(enabled: Boolean) = viewModelScope.launch { repository.preferences.setShowExclusiveCandidateIndicator(enabled) }
    fun recordTechniquePractice(lessonId: String) = viewModelScope.launch { repository.preferences.incrementTechniqueMastery(lessonId) }

    private fun applyDigitToCell(cell: Int, digit: Int, forceDigitPlacement: Boolean = false) {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (puzzle.initialBoard[cell] != 0) return

        val prefs = settings.value
        val snapshot = state.captureSnapshot()

        if (state.isNotesMode && !forceDigitPlacement) {
            if (state.currentBoard[cell] != 0) return
            val (nextUserNotes, nextSuppressed) = applyNoteToggleToLists(
                cell = cell,
                digit = digit,
                isCurrentlyShown = digit in state.notes[cell],
                isAutoNotesActive = state.isAutoNotesActive,
                userNotes = state.userNotes,
                suppressedAutoNotes = state.suppressedAutoNotes
            )
            val effectiveNotes = computeEffectiveNotes(
                board = state.currentBoard,
                puzzle = puzzle,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                isAutoNotesActive = state.isAutoNotesActive
            )
            _gameState.update {
                it.copy(
                    notes = effectiveNotes,
                    userNotes = nextUserNotes,
                    suppressedAutoNotes = nextSuppressed,
                    undoStack = (it.undoStack + snapshot).takeLast(50),
                    redoStack = emptyList(),
                    activeHint = null
                )
            }
            persistCurrentGame()
            return
        }

        // Toggle off if same non-given digit is tapped again
        val currentVal = state.currentBoard[cell]
        val newVal = if (currentVal == digit) 0 else digit
        val nextBoard = state.currentBoard.toMutableList().apply { this[cell] = newVal }
        val nextUserNotes = state.userNotes.toMutableList()
        val nextSuppressed = state.suppressedAutoNotes.toMutableList()
        if (newVal != 0) {
            nextUserNotes[cell] = emptySet()
            nextSuppressed[cell] = emptySet()
            if (prefs.autoClearNotes) {
                for (peer in BoardUtils.peersOf(cell)) {
                    if (newVal in nextUserNotes[peer]) {
                        nextUserNotes[peer] = nextUserNotes[peer] - newVal
                    }
                }
            }
        }
        val effectiveNotes = computeEffectiveNotes(
            board = nextBoard,
            puzzle = puzzle,
            userNotes = nextUserNotes,
            suppressedAutoNotes = nextSuppressed,
            isAutoNotesActive = state.isAutoNotesActive
        )

        val isMistake = newVal != 0 && newVal != puzzle.solutionBoard[cell]
        val nextMistakes = if (isMistake && prefs.instantMistakeCheck) state.mistakes + 1 else state.mistakes
        val hitLimit = prefs.mistakeLimitEnabled && prefs.instantMistakeCheck && nextMistakes >= 3
        val conflicts = computeConflictCells(nextBoard, puzzle, prefs.instantMistakeCheck)

        _gameState.update {
            it.copy(
                currentBoard = nextBoard,
                notes = effectiveNotes,
                userNotes = nextUserNotes,
                suppressedAutoNotes = nextSuppressed,
                mistakes = nextMistakes,
                isGameOver = hitLimit,
                undoStack = (it.undoStack + snapshot).takeLast(50),
                redoStack = emptyList(),
                conflictCells = conflicts,
                activeHint = null
            )
        }

        if (hitLimit) {
            timerJob?.cancel()
            viewModelScope.launch {
                repository.recordGameResult(
                    mode = puzzle.mode,
                    difficulty = puzzle.difficulty,
                    won = false,
                    durationSeconds = _gameState.value.elapsedSeconds,
                    mistakes = nextMistakes,
                    hintsUsed = _gameState.value.hintsUsed,
                    savedGameId = _gameState.value.savedGameId
                )
            }
        } else {
            checkVictoryOrSave()
        }
    }

    private fun checkVictoryOrSave() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        val solved = (0 until 81).all { state.currentBoard[it] == puzzle.solutionBoard[it] }
        if (solved) {
            timerJob?.cancel()
            val prevBest = allRecords.value
                .filter {
                    it.won &&
                        it.mode == puzzle.mode.name &&
                        it.difficulty == puzzle.difficulty.name
                }
                .minOfOrNull { it.durationSeconds }
            val isNewBest = prevBest == null || state.elapsedSeconds < prevBest

            _gameState.update {
                it.copy(
                    isCompleted = true,
                    isNewPersonalBest = isNewBest,
                    activeHint = null
                )
            }
            viewModelScope.launch {
                repository.recordGameResult(
                    mode = puzzle.mode,
                    difficulty = puzzle.difficulty,
                    won = true,
                    durationSeconds = state.elapsedSeconds,
                    mistakes = state.mistakes,
                    hintsUsed = state.hintsUsed,
                    savedGameId = state.savedGameId
                )
            }
        } else {
            persistCurrentGame()
        }
    }

    private fun persistCurrentGame() {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (state.isCompleted || state.isGenerating) return
        viewModelScope.launch {
            persistMutex.withLock {
                val latest = _gameState.value
                if (latest.puzzle == null || latest.isCompleted || latest.isGenerating) return@withLock
                val rowId = repository.saveGameProgress(
                    savedGameId = latest.savedGameId,
                    puzzle = latest.puzzle,
                    currentBoard = latest.currentBoard.toIntArray(),
                    effectiveNotes = latest.notes,
                    userNotes = latest.userNotes,
                    suppressedAutoNotes = latest.suppressedAutoNotes,
                    isAutoNotesActive = latest.isAutoNotesActive,
                    undoStackSerialized = serializeSnapshots(latest.undoStack),
                    redoStackSerialized = serializeSnapshots(latest.redoStack),
                    elapsedSeconds = latest.elapsedSeconds,
                    mistakes = latest.mistakes,
                    hintsUsed = latest.hintsUsed
                )
                if (latest.savedGameId == 0L && rowId > 0L) {
                    _gameState.update { it.copy(savedGameId = rowId) }
                }
            }
        }
    }

    private fun startTimerIfNeeded() {
        timerJob?.cancel()
        if (!isGameScreenActive) return
        val state = _gameState.value
        if (state.puzzle == null || state.isPaused || state.isCompleted || state.isGameOver || state.isGenerating) {
            return
        }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _gameState.value
                if (current.isPaused || current.isCompleted || current.isGameOver || !isGameScreenActive) {
                    break
                }
                val nextSeconds = current.elapsedSeconds + 1
                _gameState.update { it.copy(elapsedSeconds = nextSeconds) }
                if (nextSeconds % 10 == 0) {
                    persistCurrentGame()
                }
            }
        }
    }

    private fun applyNoteToggleToLists(
        cell: Int,
        digit: Int,
        isCurrentlyShown: Boolean,
        isAutoNotesActive: Boolean,
        userNotes: List<Set<Int>>,
        suppressedAutoNotes: List<Set<Int>>
    ): Pair<List<Set<Int>>, List<Set<Int>>> {
        val nextUserNotes = userNotes.toMutableList()
        val nextSuppressed = suppressedAutoNotes.toMutableList()
        if (isCurrentlyShown) {
            nextUserNotes[cell] = nextUserNotes[cell] - digit
            if (isAutoNotesActive) {
                nextSuppressed[cell] = nextSuppressed[cell] + digit
            }
        } else {
            nextUserNotes[cell] = nextUserNotes[cell] + digit
            nextSuppressed[cell] = nextSuppressed[cell] - digit
        }
        return nextUserNotes to nextSuppressed
    }

    private fun computeEffectiveNotes(
        board: List<Int>,
        puzzle: SudokuPuzzle,
        userNotes: List<Set<Int>>,
        suppressedAutoNotes: List<Set<Int>>,
        isAutoNotesActive: Boolean
    ): List<Set<Int>> {
        if (!isAutoNotesActive) {
            return List(81) { i -> if (board[i] == 0) userNotes[i] else emptySet() }
        }
        val candidates = SudokuHintEngine.computeCandidates(
            board = board.toIntArray(),
            mode = puzzle.mode,
            cages = puzzle.cages,
            inequalities = puzzle.inequalities
        )
        return List(81) { i ->
            if (board[i] != 0) emptySet()
            else (candidates[i] - suppressedAutoNotes[i]) + userNotes[i]
        }
    }

    private fun serializeSnapshots(snapshots: List<BoardSnapshot>): String {
        if (snapshots.isEmpty()) return ""
        return snapshots.joinToString("\n") { snap ->
            listOf(
                BoardUtils.serializeBoard(snap.board.toIntArray()),
                BoardUtils.serializeNotes(snap.userNotes),
                BoardUtils.serializeNotes(snap.suppressedAutoNotes),
                if (snap.isAutoNotesActive) "1" else "0"
            ).joinToString("|")
        }
    }

    private fun deserializeSnapshots(raw: String): List<BoardSnapshot> {
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 4) return@mapNotNull null
            BoardSnapshot(
                board = BoardUtils.deserializeBoard(parts[0]).toList(),
                userNotes = BoardUtils.deserializeNotes(parts[1]),
                suppressedAutoNotes = BoardUtils.deserializeNotes(parts[2]),
                isAutoNotesActive = parts[3] == "1"
            )
        }
    }

    private fun computeConflictCells(
        board: List<Int>,
        puzzle: SudokuPuzzle,
        instantMistakeCheck: Boolean
    ): Set<Int> {
        val conflicts = mutableSetOf<Int>()
        for (i in 0 until 81) {
            val v = board[i]
            if (v == 0) continue
            // Duplicate peer check (always highlighted)
            for (peer in BoardUtils.peersOf(i)) {
                if (board[peer] == v) {
                    conflicts.add(i)
                    conflicts.add(peer)
                }
            }
            // Instant solution mismatch check (toggleable)
            if (instantMistakeCheck && puzzle.initialBoard[i] == 0 && v != puzzle.solutionBoard[i]) {
                conflicts.add(i)
            }
        }
        // Killer cage duplicate or exceeded sum check
        if (puzzle.mode == GameMode.KILLER) {
            for (cage in puzzle.cages) {
                val values = cage.cells.map { board[it] }.filter { it != 0 }
                val hasDup = values.size != values.toSet().size
                val sum = values.sum()
                val isFull = values.size == cage.cells.size
                if (hasDup || sum > cage.sum || (isFull && sum != cage.sum)) {
                    for (c in cage.cells) {
                        if (board[c] != 0) conflicts.add(c)
                    }
                }
            }
        }
        // Greater-than edge violation check
        if (puzzle.mode == GameMode.GREATER_THAN) {
            for (edge in puzzle.inequalities) {
                val a = board[edge.cellA]
                val b = board[edge.cellB]
                if (a != 0 && b != 0) {
                    val valid = if (edge.aGreaterThanB) a > b else a < b
                    if (!valid) {
                        conflicts.add(edge.cellA)
                        conflicts.add(edge.cellB)
                    }
                }
            }
        }
        return conflicts
    }

    companion object {
        fun factory(repository: SudokuRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SudokuViewModel(repository) as T
                }
            }
    }
}
