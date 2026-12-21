package com.example.data

import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuPuzzle
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.Locale

data class ActiveGameSummary(
    val mode: GameMode,
    val difficulty: Difficulty,
    val filledCount: Int,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val dailyDateKey: String?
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
    val dailyCompletionsFlow: Flow<List<DailyCompletionEntity>> = dao.observeDailyCompletions()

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
                dailyDateKey = puzzle.dailyDateKey,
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
        hintsUsed: Int,
        dailyDateKey: String?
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
                dailyDateKey = dailyDateKey,
                completedAtEpochMs = now
            )
        )
        if (won && !dailyDateKey.isNullOrBlank()) {
            dao.upsertDailyCompletion(
                DailyCompletionEntity(
                    dateKey = dailyDateKey,
                    mode = mode.name,
                    difficulty = difficulty.name,
                    durationSeconds = durationSeconds,
                    mistakes = mistakes,
                    completedAtEpochMs = now
                )
            )
        }
        if (won) {
            dao.clearActiveGame()
        }
    }

    companion object {
        fun todayDateKey(): String {
            val cal = Calendar.getInstance()
            return formatDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun formatDateKey(year: Int, month1Based: Int, dayOfMonth: Int): String =
            String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth)

        fun computeDailyStreaks(completedKeys: Set<String>): Pair<Int, Int> {
            if (completedKeys.isEmpty()) return 0 to 0

            val cal = Calendar.getInstance()
            var currentStreak = 0
            val todayKey = formatDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            // If today isn't completed yet, start checking from yesterday
            if (todayKey !in completedKeys) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (true) {
                val key = formatDateKey(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                if (key in completedKeys) {
                    currentStreak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }

            // Compute best streak across sorted date keys
            val sortedDates = completedKeys.mapNotNull { parseDateToDayIndex(it) }.sorted()
            var bestStreak = 0
            var run = 0
            var prevDay: Long? = null
            for (day in sortedDates) {
                run = if (prevDay != null && day == prevDay + 1L) run + 1 else 1
                if (run > bestStreak) bestStreak = run
                prevDay = day
            }
            return currentStreak to bestStreak
        }

        private fun parseDateToDayIndex(dateKey: String): Long? {
            val parts = dateKey.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m - 1)
                set(Calendar.DAY_OF_MONTH, d)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis / 86_400_000L
        }

        fun summarizeActiveGame(entity: SavedGameEntity?): ActiveGameSummary? {
            if (entity == null) return null
            val board = BoardUtils.deserializeBoard(entity.currentBoard)
            return ActiveGameSummary(
                mode = GameMode.fromName(entity.mode),
                difficulty = Difficulty.fromName(entity.difficulty),
                filledCount = board.count { it != 0 },
                elapsedSeconds = entity.elapsedSeconds,
                mistakes = entity.mistakes,
                dailyDateKey = entity.dailyDateKey
            )
        }

        fun formatDuration(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
