package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.ActiveGameSummary
import com.example.data.DailyCompletionEntity
import com.example.data.GameRecordEntity
import com.example.data.UserSettings
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuPuzzle
import com.example.ui.theme.PureSudokuTheme
import com.example.viewmodel.GameUiState

@Preview(name = "1. Home", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeScreenPreview() {
    PureSudokuTheme {
        HomeScreen(
            activeGame = ActiveGameSummary(
                mode = GameMode.CLASSIC,
                difficulty = Difficulty.MEDIUM,
                filledCount = 46,
                elapsedSeconds = 245,
                mistakes = 1,
                dailyDateKey = null
            ),
            records = listOf(
                GameRecordEntity(
                    id = 1,
                    mode = GameMode.CLASSIC.name,
                    difficulty = Difficulty.EASY.name,
                    won = true,
                    durationSeconds = 185,
                    mistakes = 0,
                    hintsUsed = 0,
                    dailyDateKey = null,
                    completedAtEpochMs = 1_700_000_000_000L
                )
            ),
            dailyCompletions = emptyList(),
            onResumeGame = {},
            onStartNewGame = { _, _ -> },
            onStartDailyToday = {}
        )
    }
}

@Preview(name = "2. Game", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun GameScreenPreview() {
    val initialBoard = intArrayOf(
        5, 3, 0, 0, 7, 0, 0, 0, 0,
        6, 0, 0, 1, 9, 5, 0, 0, 0,
        0, 9, 8, 0, 0, 0, 0, 6, 0,
        8, 0, 0, 0, 6, 0, 0, 0, 3,
        4, 0, 0, 8, 0, 3, 0, 0, 1,
        7, 0, 0, 0, 2, 0, 0, 0, 6,
        0, 6, 0, 0, 0, 0, 2, 8, 0,
        0, 0, 0, 4, 1, 9, 0, 0, 5,
        0, 0, 0, 0, 8, 0, 0, 7, 9
    )
    val solutionBoard = intArrayOf(
        5, 3, 4, 6, 7, 8, 9, 1, 2,
        6, 7, 2, 1, 9, 5, 3, 4, 8,
        1, 9, 8, 3, 4, 2, 5, 6, 7,
        8, 5, 9, 7, 6, 1, 4, 2, 3,
        4, 2, 6, 8, 5, 3, 7, 9, 1,
        7, 1, 3, 9, 2, 4, 8, 5, 6,
        9, 6, 1, 5, 3, 7, 2, 8, 4,
        2, 8, 7, 4, 1, 9, 6, 3, 5,
        3, 4, 5, 2, 8, 6, 1, 7, 9
    )
    val currentBoard = initialBoard.toMutableList().apply {
        this[2] = 4
        this[3] = 6
        this[10] = 7
    }
    PureSudokuTheme {
        GameScreen(
            state = GameUiState(
                puzzle = SudokuPuzzle(
                    mode = GameMode.CLASSIC,
                    difficulty = Difficulty.MEDIUM,
                    initialBoard = initialBoard,
                    solutionBoard = solutionBoard
                ),
                currentBoard = currentBoard,
                selectedCell = 2,
                elapsedSeconds = 192,
                mistakes = 1
            ),
            settings = UserSettings(),
            onSetActive = {},
            onNavigateBack = {},
            onCellTap = {},
            onDigitTap = {},
            onDigitLongPress = {},
            onUndo = {},
            onErase = {},
            onToggleNotes = {},
            onAutoFillNotes = {},
            onTogglePin = {},
            onRequestHint = {},
            onRevealHintStepTwo = {},
            onApplyHint = {},
            onDismissHint = {},
            onTogglePause = {},
            onRestart = {},
            onPlayAnother = {},
            onSecondChance = {},
            onThemeChange = {},
            onGridStyleChange = {},
            onToggleAutoClearNotes = {},
            onToggleInstantCheck = {}
        )
    }
}

@Preview(name = "3. Daily & Learn", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DailyAndLearnScreenPreview() {
    PureSudokuTheme {
        DailyAndLearnScreen(
            dailyCompletions = listOf(
                DailyCompletionEntity(
                    dateKey = "2026-12-21",
                    mode = GameMode.CLASSIC.name,
                    difficulty = Difficulty.MEDIUM.name,
                    durationSeconds = 310,
                    mistakes = 0,
                    completedAtEpochMs = 1_700_000_000_000L
                )
            ),
            onPlayDailyDate = {}
        )
    }
}

@Preview(name = "4. Stats", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun StatsScreenPreview() {
    PureSudokuTheme {
        StatsScreen(
            records = listOf(
                GameRecordEntity(
                    id = 1,
                    mode = GameMode.CLASSIC.name,
                    difficulty = Difficulty.EASY.name,
                    won = true,
                    durationSeconds = 185,
                    mistakes = 0,
                    hintsUsed = 0,
                    dailyDateKey = null,
                    completedAtEpochMs = 1_700_000_000_000L
                ),
                GameRecordEntity(
                    id = 2,
                    mode = GameMode.CLASSIC.name,
                    difficulty = Difficulty.MEDIUM.name,
                    won = true,
                    durationSeconds = 342,
                    mistakes = 1,
                    hintsUsed = 1,
                    dailyDateKey = null,
                    completedAtEpochMs = 1_700_050_000_000L
                )
            )
        )
    }
}

@Preview(name = "5. Settings", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun SettingsScreenPreview() {
    PureSudokuTheme {
        SettingsScreen(
            settings = UserSettings(),
            onThemeChange = {},
            onGridStyleChange = {},
            onAutoClearNotesChange = {},
            onHighlightSameChange = {},
            onHighlightPeersChange = {},
            onShowRemainingChange = {},
            onInstantMistakeChange = {},
            onMistakeLimitChange = {},
            onShowTimerChange = {}
        )
    }
}
