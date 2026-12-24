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
import kotlinx.coroutines.withContext

data class BoardSnapshot(
    val board: List<Int>,
    val notes: List<Set<Int>>
)

data class GameUiState(
    val puzzle: SudokuPuzzle? = null,
    val currentBoard: List<Int> = List(81) { 0 },
    val notes: List<Set<Int>> = List(81) { emptySet() },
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
        notes = notes.map { it.toSet() }
    )

    val remainingCounts: Map<Int, Int>
        get() {
            val counts = IntArray(10)
            for (v in currentBoard) {
                if (v in 1..9) counts[v]++
            }
            return (1..9).associateWith { d -> (9 - counts[d]).coerceAtLeast(0) }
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

    val activeGameSummary: StateFlow<ActiveGameSummary?> = repository.activeGameFlow
        .map { SudokuRepository.summarizeActiveGame(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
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

    fun setGameScreenActive(active: Boolean) {
        isGameScreenActive = active
        if (active) {
            startTimerIfNeeded()
        } else {
            timerJob?.cancel()
            persistCurrentGame()
        }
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
                puzzle = puzzle,
                currentBoard = initialList,
                notes = List(81) { emptySet() },
                selectedCell = initialList.indexOfFirst { it == 0 }.takeIf { it >= 0 } ?: 0,
                isGenerating = false
            )
            persistCurrentGame()
            startTimerIfNeeded()
        }
    }

    fun resumeSavedGame() {
        timerJob?.cancel()
        viewModelScope.launch {
            val saved = repository.getActiveGame() ?: return@launch
            val puzzle = SudokuPuzzle(
                mode = GameMode.fromName(saved.mode),
                difficulty = Difficulty.fromName(saved.difficulty),
                initialBoard = BoardUtils.deserializeBoard(saved.initialBoard),
                solutionBoard = BoardUtils.deserializeBoard(saved.solutionBoard),
                cages = BoardUtils.deserializeCages(saved.cagesSerialized),
                inequalities = BoardUtils.deserializeInequalities(saved.inequalitiesSerialized)
            )
            val boardList = BoardUtils.deserializeBoard(saved.currentBoard).toList()
            val notesList = BoardUtils.deserializeNotes(saved.notesSerialized)
            val conflicts = computeConflictCells(boardList, puzzle, settings.value.instantMistakeCheck)
            _gameState.value = GameUiState(
                puzzle = puzzle,
                currentBoard = boardList,
                notes = notesList,
                selectedCell = boardList.indexOfFirst { it == 0 }.takeIf { it >= 0 } ?: 0,
                elapsedSeconds = saved.elapsedSeconds,
                mistakes = saved.mistakes,
                hintsUsed = saved.hintsUsed,
                conflictCells = conflicts
            )
            startTimerIfNeeded()
        }
    }

    fun restartCurrentGame() {
        val puzzle = _gameState.value.puzzle ?: return
        val initialList = puzzle.initialBoard.toList()
        _gameState.value = GameUiState(
            puzzle = puzzle,
            currentBoard = initialList,
            notes = List(81) { emptySet() },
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
        val nextNotes = state.notes.toMutableList()
        val existing = nextNotes[cell]
        nextNotes[cell] = if (digit in existing) existing - digit else existing + digit
        _gameState.update {
            it.copy(
                selectedCell = cell,
                notes = nextNotes,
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

        val boardArray = state.currentBoard.toIntArray()
        val candidates = SudokuHintEngine.computeCandidates(
            board = boardArray,
            mode = puzzle.mode,
            cages = puzzle.cages,
            inequalities = puzzle.inequalities
        )
        val snapshot = state.captureSnapshot()
        val updatedNotes = List(81) { i ->
            if (state.currentBoard[i] == 0) candidates[i] else emptySet()
        }
        _gameState.update {
            it.copy(
                notes = updatedNotes,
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
        val nextNotes = state.notes.toMutableList().apply { this[cell] = emptySet() }
        val conflicts = computeConflictCells(nextBoard, puzzle, settings.value.instantMistakeCheck)

        _gameState.update {
            it.copy(
                currentBoard = nextBoard,
                notes = nextNotes,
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
        val conflicts = computeConflictCells(previous.board, puzzle, settings.value.instantMistakeCheck)
        _gameState.update {
            it.copy(
                currentBoard = previous.board,
                notes = previous.notes,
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
        val conflicts = computeConflictCells(next.board, puzzle, settings.value.instantMistakeCheck)
        _gameState.update {
            it.copy(
                currentBoard = next.board,
                notes = next.notes,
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

            val nextNotes = state.notes.toMutableList()
            nextNotes[hint.targetCell] = emptySet()
            if (settings.value.autoClearNotes) {
                for (peer in BoardUtils.peersOf(hint.targetCell)) {
                    if (hint.suggestedDigit in nextNotes[peer]) {
                        nextNotes[peer] = nextNotes[peer] - hint.suggestedDigit
                    }
                }
            }
            val conflicts = computeConflictCells(nextBoard, puzzle, settings.value.instantMistakeCheck)
            _gameState.update {
                it.copy(
                    currentBoard = nextBoard,
                    notes = nextNotes,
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
            val nextNotes = state.notes.toMutableList()
            for ((cellIdx, toRemove) in hint.eliminateCandidates) {
                nextNotes[cellIdx] = nextNotes[cellIdx] - toRemove
            }
            _gameState.update {
                it.copy(
                    notes = nextNotes,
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
    fun recordTechniquePractice(lessonId: String) = viewModelScope.launch { repository.preferences.incrementTechniqueMastery(lessonId) }

    private fun applyDigitToCell(cell: Int, digit: Int, forceDigitPlacement: Boolean = false) {
        val state = _gameState.value
        val puzzle = state.puzzle ?: return
        if (puzzle.initialBoard[cell] != 0) return

        val prefs = settings.value
        val snapshot = state.captureSnapshot()

        if (state.isNotesMode && !forceDigitPlacement) {
            if (state.currentBoard[cell] != 0) return
            val nextNotes = state.notes.toMutableList()
            val existing = nextNotes[cell]
            nextNotes[cell] = if (digit in existing) existing - digit else existing + digit
            _gameState.update {
                it.copy(
                    notes = nextNotes,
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
        val nextNotes = state.notes.toMutableList()
        if (newVal != 0) {
            nextNotes[cell] = emptySet()
            if (prefs.autoClearNotes) {
                for (peer in BoardUtils.peersOf(cell)) {
                    if (newVal in nextNotes[peer]) {
                        nextNotes[peer] = nextNotes[peer] - newVal
                    }
                }
            }
        }

        val isMistake = newVal != 0 && newVal != puzzle.solutionBoard[cell]
        val nextMistakes = if (isMistake && prefs.instantMistakeCheck) state.mistakes + 1 else state.mistakes
        val hitLimit = prefs.mistakeLimitEnabled && prefs.instantMistakeCheck && nextMistakes >= 3
        val conflicts = computeConflictCells(nextBoard, puzzle, prefs.instantMistakeCheck)

        _gameState.update {
            it.copy(
                currentBoard = nextBoard,
                notes = nextNotes,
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
                    hintsUsed = _gameState.value.hintsUsed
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
                    hintsUsed = state.hintsUsed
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
            repository.saveGameProgress(
                puzzle = puzzle,
                currentBoard = state.currentBoard.toIntArray(),
                notes = state.notes,
                elapsedSeconds = state.elapsedSeconds,
                mistakes = state.mistakes,
                hintsUsed = state.hintsUsed
            )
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
