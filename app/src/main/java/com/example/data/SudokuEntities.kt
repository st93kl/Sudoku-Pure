package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val difficulty: String,
    val initialBoard: String,
    val currentBoard: String,
    val solutionBoard: String,
    val notesSerialized: String,
    val userNotesSerialized: String = "",
    val suppressedAutoNotesSerialized: String = "",
    val isAutoNotesActive: Boolean = false,
    val undoStackSerialized: String = "",
    val redoStackSerialized: String = "",
    val cagesSerialized: String,
    val inequalitiesSerialized: String,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val hintsUsed: Int,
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
    val completedAtEpochMs: Long
)
