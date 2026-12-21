package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SudokuDao {
    @Query("SELECT * FROM saved_games WHERE id = 1 LIMIT 1")
    fun observeActiveGame(): Flow<SavedGameEntity?>

    @Query("SELECT * FROM saved_games WHERE id = 1 LIMIT 1")
    suspend fun getActiveGame(): SavedGameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActiveGame(game: SavedGameEntity)

    @Query("DELETE FROM saved_games WHERE id = 1")
    suspend fun clearActiveGame()

    @Query("SELECT * FROM game_records ORDER BY completedAtEpochMs DESC")
    fun observeAllRecords(): Flow<List<GameRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: GameRecordEntity)

    @Query("SELECT * FROM daily_completions ORDER BY dateKey DESC")
    fun observeDailyCompletions(): Flow<List<DailyCompletionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyCompletion(completion: DailyCompletionEntity)
}
