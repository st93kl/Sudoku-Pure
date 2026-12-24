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
        private val activeGame = MutableStateFlow<SavedGameEntity?>(null)
        private val records = MutableStateFlow<List<GameRecordEntity>>(emptyList())

        override fun observeActiveGame(): Flow<SavedGameEntity?> = activeGame
        override suspend fun getActiveGame(): SavedGameEntity? = activeGame.value
        override suspend fun upsertActiveGame(game: SavedGameEntity) {
            activeGame.value = game
        }
        override suspend fun clearActiveGame() {
            activeGame.value = null
        }
        override fun observeAllRecords(): Flow<List<GameRecordEntity>> = records
        override suspend fun insertRecord(record: GameRecordEntity) {
            records.value = listOf(record) + records.value
        }
    }

    private fun createViewModelWithSeededGame(): SudokuViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SudokuRepository(FakeSudokuDao(), UserPreferencesRepository(context))
        val vm = SudokuViewModel(repo)

        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.CLASSIC,
            difficulty = Difficulty.EASY,
            seed = 77L
        )
        val saved = SavedGameEntity(
            id = 1,
            mode = puzzle.mode.name,
            difficulty = puzzle.difficulty.name,
            initialBoard = BoardUtils.serializeBoard(puzzle.initialBoard),
            currentBoard = BoardUtils.serializeBoard(puzzle.initialBoard),
            solutionBoard = BoardUtils.serializeBoard(puzzle.solutionBoard),
            notesSerialized = BoardUtils.serializeNotes(List(81) { emptySet() }),
            cagesSerialized = "",
            inequalitiesSerialized = "",
            elapsedSeconds = 0,
            mistakes = 0,
            hintsUsed = 0,
            updatedAtEpochMs = 0L
        )
        // Load synchronously via FakeSudokuDao + Robolectric main looper
        kotlinx.coroutines.runBlocking {
            repo.saveGameProgress(
                puzzle = puzzle,
                currentBoard = puzzle.initialBoard,
                notes = List(81) { emptySet() },
                elapsedSeconds = 0,
                mistakes = 0,
                hintsUsed = 0
            )
        }
        vm.resumeSavedGame()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        return vm
    }

    @Test
    fun undoRestoresClearedCandidatesInTargetAndPeersAndRedoReapplies() {
        val vm = createViewModelWithSeededGame()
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
        val vm = createViewModelWithSeededGame()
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
        val vm = createViewModelWithSeededGame()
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
        val vm = createViewModelWithSeededGame()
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
}
