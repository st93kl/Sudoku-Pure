package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey val id: Int = 1,
    val mode: String,
    val difficulty: String,
    val initialBoard: String,
    val currentBoard: String,
    val solutionBoard: String,
    val notesSerialized: String,
    val cagesSerialized: String,
    val inequalitiesSerialized: String,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    val dailyDateKey: String?,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "game_records")
data class GameRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val difficulty: String,
    val won: Boolean,
    val durationSeconds: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    val dailyDateKey: String?,
    val completedAtEpochMs: Long
)

@Entity(tableName = "daily_completions")
data class DailyCompletionEntity(
    @PrimaryKey val dateKey: String,
    val mode: String,
    val difficulty: String,
    val durationSeconds: Int,
    val mistakes: Int,
    val completedAtEpochMs: Long
)
