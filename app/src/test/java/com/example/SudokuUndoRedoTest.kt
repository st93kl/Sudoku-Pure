package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameRecordEntity
import com.example.data.SavedGameEntity
import com.example.data.SudokuDao
import com.example.data.SudokuRepository
import com.example.data.UserPreferencesRepository
import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuGenerator
import com.example.viewmodel.SudokuViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SudokuUndoRedoTest {

    private class FakeSudokuDao : SudokuDao {
        private val savedGames = MutableStateFlow<List<SavedGameEntity>>(emptyList())
        private val records = MutableStateFlow<List<GameRecordEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAllSavedGames(): Flow<List<SavedGameEntity>> = savedGames
        override suspend fun getSavedGameById(id: Long): SavedGameEntity? =
            savedGames.value.firstOrNull { it.id == id }
        override suspend fun upsertSavedGame(game: SavedGameEntity): Long {
            val assignedId = if (game.id > 0L) game.id else nextId++
            val stored = game.copy(id = assignedId)
            val remaining = savedGames.value.filterNot { it.id == assignedId }
            savedGames.value = listOf(stored) + remaining
            return assignedId
        }
        override suspend fun deleteSavedGameById(id: Long) {
            savedGames.value = savedGames.value.filterNot { it.id == id }
        }
        override fun observeAllRecords(): Flow<List<GameRecordEntity>> = records
        override suspend fun insertRecord(record: GameRecordEntity) {
            records.value = listOf(record) + records.value
        }
    }

    private fun createViewModelWithSeededGame(
        dao: FakeSudokuDao = FakeSudokuDao()
    ): Pair<SudokuViewModel, SudokuRepository> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SudokuRepository(dao, UserPreferencesRepository(context))
        val vm = SudokuViewModel(repo)

        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.CLASSIC,
            difficulty = Difficulty.EASY,
            seed = 77L
        )
        val gameId = kotlinx.coroutines.runBlocking {
            repo.saveGameProgress(
                savedGameId = 0L,
                puzzle = puzzle,
                currentBoard = puzzle.initialBoard,
                effectiveNotes = List(81) { emptySet() },
                userNotes = List(81) { emptySet() },
                suppressedAutoNotes = List(81) { emptySet() },
                isAutoNotesActive = false,
                undoStackSerialized = "",
                redoStackSerialized = "",
                elapsedSeconds = 0,
                mistakes = 0,
                hintsUsed = 0
            )
        }
        vm.resumeSavedGame(gameId)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        return vm to repo
    }

    @Test
    fun undoRestoresClearedCandidatesInTargetAndPeersAndRedoReapplies() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!

        // Find two empty peer cells (same row)
        val emptyCells = (0 until 81).filter { puzzle.initialBoard[it] == 0 }
        val targetCell = emptyCells.first()
        val targetRow = targetCell / 9
        val peerCell = emptyCells.first { it != targetCell && it / 9 == targetRow }
        val digit = puzzle.solutionBoard[targetCell]

        // Add candidates to both targetCell and peerCell
        vm.toggleNoteInCell(targetCell, digit)
        vm.toggleNoteInCell(peerCell, digit)
        val notesBeforePlacement = vm.gameState.value.notes
        assertTrue(digit in notesBeforePlacement[targetCell])
        assertTrue(digit in notesBeforePlacement[peerCell])

        // Place digit in targetCell -> clears notes in targetCell and removes digit from peerCell
        vm.selectCell(targetCell)
        vm.onKeypadDigitTap(digit)
        assertEquals(digit, vm.gameState.value.currentBoard[targetCell])
        assertTrue(vm.gameState.value.notes[targetCell].isEmpty())
        assertFalse(digit in vm.gameState.value.notes[peerCell])
        assertTrue(vm.gameState.value.canUndo)
        assertFalse(vm.gameState.value.canRedo)

        // Undo -> restores digit=0 AND restores notes in both targetCell and peerCell
        vm.undo()
        assertEquals(0, vm.gameState.value.currentBoard[targetCell])
        assertEquals(notesBeforePlacement, vm.gameState.value.notes)
        assertTrue(digit in vm.gameState.value.notes[targetCell])
        assertTrue(digit in vm.gameState.value.notes[peerCell])
        assertTrue(vm.gameState.value.canRedo)

        // Redo -> re-applies digit and re-clears notes
        vm.redo()
        assertEquals(digit, vm.gameState.value.currentBoard[targetCell])
        assertTrue(vm.gameState.value.notes[targetCell].isEmpty())
        assertFalse(digit in vm.gameState.value.notes[peerCell])
        assertFalse(vm.gameState.value.canRedo)
    }

    @Test
    fun multiStepUndoRedoAndNewMoveClearsRedoStack() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!
        val emptyCells = (0 until 81).filter { puzzle.initialBoard[it] == 0 }
        val c1 = emptyCells[0]
        val c2 = emptyCells[1]
        val c3 = emptyCells[2]
        val d1 = puzzle.solutionBoard[c1]
        val d2 = puzzle.solutionBoard[c2]
        val d3 = puzzle.solutionBoard[c3]

        vm.selectCell(c1)
        vm.onKeypadDigitTap(d1)
        vm.selectCell(c2)
        vm.onKeypadDigitTap(d2)

        assertEquals(d1, vm.gameState.value.currentBoard[c1])
        assertEquals(d2, vm.gameState.value.currentBoard[c2])

        // Undo 2 steps
        vm.undo()
        assertEquals(0, vm.gameState.value.currentBoard[c2])
        assertEquals(d1, vm.gameState.value.currentBoard[c1])
        vm.undo()
        assertEquals(0, vm.gameState.value.currentBoard[c1])
        assertFalse(vm.gameState.value.canUndo)
        assertTrue(vm.gameState.value.canRedo)

        // Redo 1 step
        vm.redo()
        assertEquals(d1, vm.gameState.value.currentBoard[c1])
        assertEquals(0, vm.gameState.value.currentBoard[c2])
        assertTrue(vm.gameState.value.canRedo)

        // New move clears redoStack
        vm.selectCell(c3)
        vm.onKeypadDigitTap(d3)
        assertEquals(d3, vm.gameState.value.currentBoard[c3])
        assertFalse(vm.gameState.value.canRedo)
    }

    @Test
    fun longPressDigitInNormalModeTogglesNoteOnAndOff() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!
        val emptyCell = (0 until 81).first { puzzle.initialBoard[it] == 0 }

        vm.selectCell(emptyCell)
        assertFalse(vm.gameState.value.isPinMode)
        assertFalse(4 in vm.gameState.value.notes[emptyCell])

        // First long-press adds note
        vm.onKeypadDigitLongPress(4)
        assertFalse(vm.gameState.value.isPinMode)
        assertTrue(4 in vm.gameState.value.notes[emptyCell])

        // Second long-press removes note
        vm.onKeypadDigitLongPress(4)
        assertFalse(vm.gameState.value.isPinMode)
        assertFalse(4 in vm.gameState.value.notes[emptyCell])
    }

    @Test
    fun longPressDigitInNotesModePlacesFullNumber() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!
        val emptyCell = (0 until 81).first { puzzle.initialBoard[it] == 0 }
        val solutionDigit = puzzle.solutionBoard[emptyCell]

        vm.selectCell(emptyCell)
        vm.toggleNotesMode()
        assertTrue(vm.gameState.value.isNotesMode)

        // Long-press in Notes mode places full number instead of adding a note
        vm.onKeypadDigitLongPress(solutionDigit)
        assertEquals(solutionDigit, vm.gameState.value.currentBoard[emptyCell])
        assertTrue(vm.gameState.value.notes[emptyCell].isEmpty())
    }

    @Test
    fun autoNotesTogglePreservesUserNotesAndSuppressedAutoNotes() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!
        val emptyCell = (0 until 81).first { puzzle.initialBoard[it] == 0 }
        val solutionDigit = puzzle.solutionBoard[emptyCell]

        // User manually adds a note (e.g. 9 if not solutionDigit, or any 1..9)
        val userDigit = if (solutionDigit == 9) 8 else 9
        vm.toggleNoteInCell(emptyCell, userDigit)
        assertTrue(userDigit in vm.gameState.value.notes[emptyCell])
        assertFalse(vm.gameState.value.isAutoNotesActive)

        // Turn Auto Notes ON -> solutionDigit appears, userDigit remains
        vm.autoFillNotes()
        assertTrue(vm.gameState.value.isAutoNotesActive)
        assertTrue(solutionDigit in vm.gameState.value.notes[emptyCell])
        assertTrue(userDigit in vm.gameState.value.notes[emptyCell])

        // Remove auto-placed solutionDigit -> it disappears and stays suppressed
        vm.toggleNoteInCell(emptyCell, solutionDigit)
        assertFalse(solutionDigit in vm.gameState.value.notes[emptyCell])

        // Turn Auto Notes OFF -> only userDigit remains
        vm.autoFillNotes()
        assertFalse(vm.gameState.value.isAutoNotesActive)
        assertEquals(setOf(userDigit), vm.gameState.value.notes[emptyCell])

        // Turn Auto Notes ON again -> removed solutionDigit stays removed!
        vm.autoFillNotes()
        assertTrue(vm.gameState.value.isAutoNotesActive)
        assertFalse(solutionDigit in vm.gameState.value.notes[emptyCell])
        assertTrue(userDigit in vm.gameState.value.notes[emptyCell])
    }

    @Test
    fun autoPausePersistsUndoAndRedoAcrossResume() {
        val dao = FakeSudokuDao()
        val (vm1, repo) = createViewModelWithSeededGame(dao)
        val puzzle = vm1.gameState.value.puzzle!!
        val emptyCells = (0 until 81).filter { puzzle.initialBoard[it] == 0 }
        val c1 = emptyCells[0]
        val c2 = emptyCells[1]
        val d1 = puzzle.solutionBoard[c1]
        val d2 = puzzle.solutionBoard[c2]

        vm1.selectCell(c1)
        vm1.onKeypadDigitTap(d1)
        vm1.selectCell(c2)
        vm1.onKeypadDigitTap(d2)
        vm1.undo() // c2 is undone, redoStack has c2

        // Simulate leaving the game -> auto-pauses and persists undo/redo stacks
        vm1.autoPauseIfRunning()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertTrue(vm1.gameState.value.isPaused)
        val savedId = vm1.gameState.value.savedGameId

        // Resume in a fresh ViewModel instance
        val vm2 = SudokuViewModel(repo)
        vm2.resumeSavedGame(savedId)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertFalse(vm2.gameState.value.isPaused)
        assertEquals(d1, vm2.gameState.value.currentBoard[c1])
        assertEquals(0, vm2.gameState.value.currentBoard[c2])
        assertTrue(vm2.gameState.value.canUndo)
        assertTrue(vm2.gameState.value.canRedo)

        // Redo works after resume!
        vm2.redo()
        assertEquals(d2, vm2.gameState.value.currentBoard[c2])
        // Undo works after resume!
        vm2.undo()
        vm2.undo()
        assertEquals(0, vm2.gameState.value.currentBoard[c1])
    }

    @Test
    fun longPressCellInPinAndNotesModePlacesPinnedDigit() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!
        val emptyCell = (0 until 81).first { puzzle.initialBoard[it] == 0 }
        val solutionDigit = puzzle.solutionBoard[emptyCell]

        vm.toggleNotesMode()
        vm.togglePinMode()
        vm.onKeypadDigitTap(solutionDigit)
        assertTrue(vm.gameState.value.isNotesMode)
        assertTrue(vm.gameState.value.isPinMode)
        assertEquals(solutionDigit, vm.gameState.value.pinnedDigit)

        // Tap cell in Pin + Notes mode adds a note
        vm.selectCell(emptyCell)
        assertTrue(solutionDigit in vm.gameState.value.notes[emptyCell])
        assertEquals(0, vm.gameState.value.currentBoard[emptyCell])

        // Long-press cell in Pin + Notes mode places the full pinned digit
        vm.onCellLongPress(emptyCell)
        assertEquals(solutionDigit, vm.gameState.value.currentBoard[emptyCell])
        assertTrue(vm.gameState.value.notes[emptyCell].isEmpty())
    }

    @Test
    fun unnotedBoxCountsTracksOnlyUserPlacedExclusiveNotes() {
        val (vm, _) = createViewModelWithSeededGame()
        val puzzle = vm.gameState.value.puzzle!!

        // Find a box that does not yet have digit 1 placed, and has >= 2 empty cells in the same row
        val box = (0 until 9).first { b ->
            val r0 = (b / 3) * 3
            val c0 = (b % 3) * 3
            val cells = (0 until 3).flatMap { dr -> (0 until 3).map { dc -> BoardUtils.indexOf(r0 + dr, c0 + dc) } }
            cells.none { puzzle.initialBoard[it] == 1 }
        }
        val initialUncovered = vm.gameState.value.unnotedBoxCounts[1]!!

        // Turning Auto Notes ON must NOT change unnotedBoxCounts (user-placed only)
        vm.autoFillNotes()
        assertEquals(initialUncovered, vm.gameState.value.unnotedBoxCounts[1])
        vm.autoFillNotes()

        // Add user notes for digit 1 in two cells in the same row of that box -> pointing pair covers the box
        val r0 = (box / 3) * 3
        val c0 = (box % 3) * 3
        val sameRowEmpty = (0 until 3).flatMap { dr ->
            val rowCells = (0 until 3).map { dc -> BoardUtils.indexOf(r0 + dr, c0 + dc) }
                .filter { puzzle.initialBoard[it] == 0 }
            if (rowCells.size >= 2) rowCells else emptyList()
        }.take(2)
        if (sameRowEmpty.size == 2) {
            vm.toggleNoteInCell(sameRowEmpty[0], 1)
            vm.toggleNoteInCell(sameRowEmpty[1], 1)
            assertEquals(initialUncovered - 1, vm.gameState.value.unnotedBoxCounts[1])
        }
    }
}
