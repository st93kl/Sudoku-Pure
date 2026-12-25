package com.example.data

import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuPuzzle
import kotlinx.coroutines.flow.Flow
import java.util.Locale

data class ActiveGameSummary(
    val id: Long,
    val mode: GameMode,
    val difficulty: Difficulty,
    val filledCount: Int,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val updatedAtEpochMs: Long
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
    val savedGamesFlow: Flow<List<SavedGameEntity>> = dao.observeAllSavedGames()
    val allRecordsFlow: Flow<List<GameRecordEntity>> = dao.observeAllRecords()

    suspend fun getSavedGameById(id: Long): SavedGameEntity? = dao.getSavedGameById(id)

    suspend fun saveGameProgress(
        savedGameId: Long,
        puzzle: SudokuPuzzle,
        currentBoard: IntArray,
        effectiveNotes: List<Set<Int>>,
        userNotes: List<Set<Int>>,
        suppressedAutoNotes: List<Set<Int>>,
        isAutoNotesActive: Boolean,
        undoStackSerialized: String,
        redoStackSerialized: String,
        elapsedSeconds: Int,
        mistakes: Int,
        hintsUsed: Int
    ): Long {
        return dao.upsertSavedGame(
            SavedGameEntity(
                id = savedGameId,
                mode = puzzle.mode.name,
                difficulty = puzzle.difficulty.name,
                initialBoard = BoardUtils.serializeBoard(puzzle.initialBoard),
                currentBoard = BoardUtils.serializeBoard(currentBoard),
                solutionBoard = BoardUtils.serializeBoard(puzzle.solutionBoard),
                notesSerialized = BoardUtils.serializeNotes(effectiveNotes),
                userNotesSerialized = BoardUtils.serializeNotes(userNotes),
                suppressedAutoNotesSerialized = BoardUtils.serializeNotes(suppressedAutoNotes),
                isAutoNotesActive = isAutoNotesActive,
                undoStackSerialized = undoStackSerialized,
                redoStackSerialized = redoStackSerialized,
                cagesSerialized = BoardUtils.serializeCages(puzzle.cages),
                inequalitiesSerialized = BoardUtils.serializeInequalities(puzzle.inequalities),
                elapsedSeconds = elapsedSeconds,
                mistakes = mistakes,
                hintsUsed = hintsUsed,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSavedGame(id: Long) {
        if (id > 0L) {
            dao.deleteSavedGameById(id)
        }
    }

    suspend fun recordGameResult(
        mode: GameMode,
        difficulty: Difficulty,
        won: Boolean,
        durationSeconds: Int,
        mistakes: Int,
        hintsUsed: Int,
        savedGameId: Long = 0L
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
        if (won && savedGameId > 0L) {
            dao.deleteSavedGameById(savedGameId)
        }
    }

    companion object {
        fun summarizeSavedGame(entity: SavedGameEntity): ActiveGameSummary {
            val board = BoardUtils.deserializeBoard(entity.currentBoard)
            return ActiveGameSummary(
                id = entity.id,
                mode = GameMode.fromName(entity.mode),
                difficulty = Difficulty.fromName(entity.difficulty),
                filledCount = board.count { it != 0 },
                elapsedSeconds = entity.elapsedSeconds,
                mistakes = entity.mistakes,
                updatedAtEpochMs = entity.updatedAtEpochMs
            )
        }

        fun formatDuration(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
