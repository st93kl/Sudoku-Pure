package com.example.data

import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuPuzzle
import kotlinx.coroutines.flow.Flow
import java.util.Locale

data class ActiveGameSummary(
    val mode: GameMode,
    val difficulty: Difficulty,
    val filledCount: Int,
    val elapsedSeconds: Int,
    val mistakes: Int
)

data class DifficultyStats(
    val difficulty: Difficulty,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val bestTimeSeconds: Int?,
    val avgTimeSeconds: Int?,
    val flawlessWins: Int
)

class SudokuRepository(
    private val dao: SudokuDao,
    val preferences: UserPreferencesRepository
) {
    val activeGameFlow: Flow<SavedGameEntity?> = dao.observeActiveGame()
    val allRecordsFlow: Flow<List<GameRecordEntity>> = dao.observeAllRecords()

    suspend fun getActiveGame(): SavedGameEntity? = dao.getActiveGame()

    suspend fun saveGameProgress(
        puzzle: SudokuPuzzle,
        currentBoard: IntArray,
        notes: List<Set<Int>>,
        elapsedSeconds: Int,
        mistakes: Int,
        hintsUsed: Int
    ) {
        dao.upsertActiveGame(
            SavedGameEntity(
                id = 1,
                mode = puzzle.mode.name,
                difficulty = puzzle.difficulty.name,
                initialBoard = BoardUtils.serializeBoard(puzzle.initialBoard),
                currentBoard = BoardUtils.serializeBoard(currentBoard),
                solutionBoard = BoardUtils.serializeBoard(puzzle.solutionBoard),
                notesSerialized = BoardUtils.serializeNotes(notes),
                cagesSerialized = BoardUtils.serializeCages(puzzle.cages),
                inequalitiesSerialized = BoardUtils.serializeInequalities(puzzle.inequalities),
                elapsedSeconds = elapsedSeconds,
                mistakes = mistakes,
                hintsUsed = hintsUsed,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearActiveGame() {
        dao.clearActiveGame()
    }

    suspend fun recordGameResult(
        mode: GameMode,
        difficulty: Difficulty,
        won: Boolean,
        durationSeconds: Int,
        mistakes: Int,
        hintsUsed: Int
    ) {
        val now = System.currentTimeMillis()
        dao.insertRecord(
            GameRecordEntity(
                mode = mode.name,
                difficulty = difficulty.name,
                won = won,
                durationSeconds = durationSeconds,
                mistakes = mistakes,
                hintsUsed = hintsUsed,
                completedAtEpochMs = now
            )
        )
        if (won) {
            dao.clearActiveGame()
        }
    }

    companion object {
        fun summarizeActiveGame(entity: SavedGameEntity?): ActiveGameSummary? {
            if (entity == null) return null
            val board = BoardUtils.deserializeBoard(entity.currentBoard)
            return ActiveGameSummary(
                mode = GameMode.fromName(entity.mode),
                difficulty = Difficulty.fromName(entity.difficulty),
                filledCount = board.count { it != 0 },
                elapsedSeconds = entity.elapsedSeconds,
                mistakes = entity.mistakes
            )
        }

        fun formatDuration(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
