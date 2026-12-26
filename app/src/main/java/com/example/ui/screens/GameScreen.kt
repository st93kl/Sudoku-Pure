package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.SudokuRepository
import com.example.data.UserSettings
import com.example.engine.BoardUtils
import com.example.engine.GameMode
import com.example.engine.GridStyle
import com.example.engine.SudokuHint
import com.example.engine.TechniqueCatalog
import com.example.ui.components.SudokuBoard
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.LocalSudokuBoardColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.GameUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    settings: UserSettings,
    onSetActive: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onCellTap: (Int) -> Unit,
    onToggleCellNote: (Int, Int) -> Unit = { _, _ -> },
    onDigitTap: (Int) -> Unit,
    onDigitLongPress: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit = {},
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onAutoFillNotes: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestHint: () -> Unit,
    onRevealHintStepTwo: () -> Unit,
    onApplyHint: () -> Unit,
    onDismissHint: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onPlayAnother: () -> Unit,
    onSecondChance: () -> Unit,
    onThemeChange: (AppThemeStyle) -> Unit,
    onGridStyleChange: (GridStyle) -> Unit,
    onToggleAutoClearNotes: (Boolean) -> Unit,
    onToggleInstantCheck: (Boolean) -> Unit,
    onToggleCloseNotesOnInsert: (Boolean) -> Unit = {},
    onLearnTechnique: (String) -> Unit = {},
    onAutoPause: () -> Unit = {},
    onCellLongPressPlacePinned: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showQuickSettings by remember { mutableStateOf(false) }
    var notesPopupCell by remember { mutableStateOf<Int?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onAutoPause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onSetActive(true)
        onDispose { onSetActive(false) }
    }

    BackHandler {
        onNavigateBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (state.isGenerating || state.puzzle == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                    Text(
                        text = stringResource(R.string.game_generating),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Surface
        }

        val puzzle = state.puzzle
        val boardColors = LocalSudokuBoardColors.current
        val handleCellLongPress: (Int) -> Unit = { cell ->
            if (
                state.isPinMode &&
                !state.isPaused &&
                !state.isCompleted &&
                !state.isGameOver &&
                puzzle.initialBoard[cell] == 0
            ) {
                if (state.isNotesMode) {
                    onCellLongPressPlacePinned(cell)
                } else if (state.currentBoard[cell] == 0) {
                    notesPopupCell = cell
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left/Center: Square Board fitted to screen height
                    GameBoardContainer(
                        state = state,
                        settings = settings,
                        onCellTap = onCellTap,
                        onCellLongPress = handleCellLongPress,
                        onTogglePause = onTogglePause,
                        onRestart = onRestart,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    // Center-Right: Top Bar + Contextual Banner + 3x3 Number Keypad
                    Column(
                        modifier = Modifier
                            .widthIn(min = 200.dp, max = 260.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameTopBar(
                            modeName = puzzle.mode.displayName,
                            difficultyName = puzzle.difficulty.displayName,
                            mistakes = state.mistakes,
                            mistakeLimitEnabled = settings.mistakeLimitEnabled && settings.instantMistakeCheck,
                            elapsedSeconds = state.elapsedSeconds,
                            showTimer = settings.showTimer,
                            isPaused = state.isPaused,
                            onBack = onNavigateBack,
                            onTogglePause = onTogglePause,
                            onOpenQuickSettings = { showQuickSettings = true }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            ContextualStatusBanner(
                                state = state,
                                isKillerMode = puzzle.mode == GameMode.KILLER,
                                conflictTextColor = boardColors.conflictText,
                                onRevealHintStepTwo = onRevealHintStepTwo,
                                onApplyHint = onApplyHint,
                                onDismissHint = onDismissHint,
                                onLearnTechnique = onLearnTechnique
                            )
                        }

                        NumberKeypad(
                            remainingCounts = state.remainingCounts,
                            unnotedBoxCounts = state.unnotedBoxCounts,
                            showRemaining = settings.showRemainingCounts,
                            showExclusiveIndicator = settings.showExclusiveCandidateIndicator,
                            pinnedDigit = if (state.isPinMode) state.pinnedDigit else null,
                            isNotesMode = state.isNotesMode,
                            compactGrid = true,
                            onDigitTap = onDigitTap,
                            onDigitLongPress = onDigitLongPress
                        )
                    }

                    // Far Right: Vertical Action Toolbar
                    GameActionToolbar(
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        isNotesMode = state.isNotesMode,
                        isAutoNotesActive = state.isAutoNotesActive,
                        isPinMode = state.isPinMode,
                        vertical = true,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onErase = onErase,
                        onToggleNotes = onToggleNotes,
                        onAutoFillNotes = onAutoFillNotes,
                        onTogglePin = onTogglePin,
                        onRequestHint = onRequestHint,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(62.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    GameTopBar(
                        modeName = puzzle.mode.displayName,
                        difficultyName = puzzle.difficulty.displayName,
                        mistakes = state.mistakes,
                        mistakeLimitEnabled = settings.mistakeLimitEnabled && settings.instantMistakeCheck,
                        elapsedSeconds = state.elapsedSeconds,
                        showTimer = settings.showTimer,
                        isPaused = state.isPaused,
                        onBack = onNavigateBack,
                        onTogglePause = onTogglePause,
                        onOpenQuickSettings = { showQuickSettings = true }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ContextualStatusBanner(
                            state = state,
                            isKillerMode = puzzle.mode == GameMode.KILLER,
                            conflictTextColor = boardColors.conflictText,
                            onRevealHintStepTwo = onRevealHintStepTwo,
                            onApplyHint = onApplyHint,
                            onDismissHint = onDismissHint,
                            onLearnTechnique = onLearnTechnique,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        GameBoardContainer(
                            state = state,
                            settings = settings,
                            onCellTap = onCellTap,
                            onCellLongPress = handleCellLongPress,
                            onTogglePause = onTogglePause,
                            onRestart = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameActionToolbar(
                            canUndo = state.canUndo,
                            canRedo = state.canRedo,
                            isNotesMode = state.isNotesMode,
                            isAutoNotesActive = state.isAutoNotesActive,
                            isPinMode = state.isPinMode,
                            vertical = false,
                            onUndo = onUndo,
                            onRedo = onRedo,
                            onErase = onErase,
                            onToggleNotes = onToggleNotes,
                            onAutoFillNotes = onAutoFillNotes,
                            onTogglePin = onTogglePin,
                            onRequestHint = onRequestHint
                        )

                        NumberKeypad(
                            remainingCounts = state.remainingCounts,
                            unnotedBoxCounts = state.unnotedBoxCounts,
                            showRemaining = settings.showRemainingCounts,
                            showExclusiveIndicator = settings.showExclusiveCandidateIndicator,
                            pinnedDigit = if (state.isPinMode) state.pinnedDigit else null,
                            isNotesMode = state.isNotesMode,
                            compactGrid = false,
                            onDigitTap = onDigitTap,
                            onDigitLongPress = onDigitLongPress
                        )
                    }
                }
            }
        }

        // Victory Dialog
        if (state.isCompleted) {
            VictoryDialog(
                modeName = puzzle.mode.displayName,
                difficultyName = puzzle.difficulty.displayName,
                elapsedSeconds = state.elapsedSeconds,
                mistakes = state.mistakes,
                hintsUsed = state.hintsUsed,
                isNewBest = state.isNewPersonalBest,
                onPlayAnother = onPlayAnother,
                onGoHome = onNavigateBack
            )
        }

        // Game Over (3-Mistakes) Dialog
        if (state.isGameOver) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.game_over_title)) },
                text = { Text(stringResource(R.string.game_over_subtitle)) },
                confirmButton = {
                    Button(onClick = onSecondChance) {
                        Text(stringResource(R.string.game_over_continue))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onRestart) {
                        Text(stringResource(R.string.action_restart))
                    }
                }
            )
        }

        // Pinned-mode Long-Press Notes Popup
        notesPopupCell?.let { popupCell ->
            PinnedNotesPopupDialog(
                cell = popupCell,
                cellNotes = state.notes.getOrElse(popupCell) { emptySet() },
                remainingCounts = state.remainingCounts,
                showRemaining = settings.showRemainingCounts,
                closeImmediately = settings.closeNotesPopupOnInsert,
                onToggleCloseImmediately = onToggleCloseNotesOnInsert,
                onToggleDigit = { digit -> onToggleCellNote(popupCell, digit) },
                onDismiss = { notesPopupCell = null }
            )
        }

        // Quick In-Game Settings Bottom Sheet
        if (showQuickSettings) {
            ModalBottomSheet(onDismissRequest = { showQuickSettings = false }) {
                QuickInGameSettingsSheet(
                    settings = settings,
                    onThemeChange = onThemeChange,
                    onGridStyleChange = onGridStyleChange,
                    onToggleAutoClearNotes = onToggleAutoClearNotes,
                    onToggleInstantCheck = onToggleInstantCheck,
                    onRestart = {
                        showQuickSettings = false
                        onRestart()
                    }
                )
            }
        }
    }
}

@Composable
private fun GameTopBar(
    modeName: String,
    difficultyName: String,
    mistakes: Int,
    mistakeLimitEnabled: Boolean,
    elapsedSeconds: Int,
    showTimer: Boolean,
    isPaused: Boolean,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenQuickSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("game_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = modeName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = difficultyName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(
                            if (isPaused) R.string.action_resume else R.string.action_pause
                        )
                    )
                }
                IconButton(
                    onClick = onOpenQuickSettings,
                    modifier = Modifier.testTag("game_quick_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.action_settings)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mistakesText = if (mistakeLimitEnabled) "Mistakes: $mistakes/3" else "Mistakes: $mistakes"
            Text(
                text = mistakesText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                color = if (mistakes > 0) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (showTimer) {
                Text(
                    text = SudokuRepository.formatDuration(elapsedSeconds),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("game_timer_text")
                )
            }
        }
    }
}

@Composable
private fun HintWalkthroughCard(
    hint: SudokuHint,
    step: Int,
    onReveal: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    onLearnTechnique: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val boardColors = LocalSudokuBoardColors.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hint_walkthrough_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.2.dp, boardColors.hintAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = boardColors.hintAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${hint.techniqueName} · Step $step/2",
                        style = MaterialTheme.typography.labelSmall,
                        color = boardColors.hintAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_dismiss),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = if (step == 1) hint.stepOneExplanation else hint.stepTwoExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            val lessonId = TechniqueCatalog.lessonIdForHint(hint.techniqueName)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lessonId != null) {
                    TextButton(
                        onClick = { onLearnTechnique(lessonId) },
                        modifier = Modifier.testTag("hint_learn_button")
                    ) {
                        Text(stringResource(R.string.action_learn_this))
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step == 1) {
                        TextButton(
                            onClick = onReveal,
                            modifier = Modifier.testTag("hint_reveal_button")
                        ) {
                            Text(stringResource(R.string.action_next_step))
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledTonalButton(
                        onClick = onApply,
                        modifier = Modifier.testTag("hint_apply_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_apply_hint))
                    }
                }
            }
        }
    }
}

@Composable
private fun PausedOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.game_paused_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.game_paused_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_resume))
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_restart))
            }
        }
    }
}

@Composable
private fun ContextualStatusBanner(
    state: GameUiState,
    isKillerMode: Boolean,
    conflictTextColor: androidx.compose.ui.graphics.Color,
    onRevealHintStepTwo: () -> Unit,
    onApplyHint: () -> Unit,
    onDismissHint: () -> Unit,
    onLearnTechnique: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.activeHint != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        state.activeHint?.let { hint ->
            HintWalkthroughCard(
                hint = hint,
                step = state.hintStep,
                onReveal = onRevealHintStepTwo,
                onApply = onApplyHint,
                onDismiss = onDismissHint,
                onLearnTechnique = onLearnTechnique,
                modifier = modifier
            )
        }
    }

    if (state.activeHint == null) {
        val selectedCage = state.selectedCage
        if (isKillerMode && selectedCage != null) {
            val filledSum = selectedCage.cells.sumOf { state.currentBoard[it] }
            val emptyInCage = selectedCage.cells.count { state.currentBoard[it] == 0 }
            val remaining = selectedCage.sum - filledSum
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cage Sum: ${selectedCage.sum} (${selectedCage.cells.size} cells)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (emptyInCage == 0) "Filled: $filledSum"
                        else "Need $remaining in $emptyInCage left",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remaining < 0) conflictTextColor
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (state.isPinMode) {
            StatusBannerPill(
                text = if (state.pinnedDigit != null) {
                    if (state.isNotesMode) {
                        "Pin active: tap cells to note ${state.pinnedDigit}, hold cell to place."
                    } else {
                        "Pin active: tap cells to place ${state.pinnedDigit}, hold cell for notes."
                    }
                } else {
                    if (state.isNotesMode) {
                        "Pin active: tap digit to lock it in, hold cell to place."
                    } else {
                        "Pin active: tap digit to lock it in, hold cell for notes."
                    }
                },
                icon = Icons.Rounded.PushPin,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier
            )
        } else if (state.isNotesMode) {
            StatusBannerPill(
                text = "Notes active: tap digit to note, hold digit to place.",
                icon = Icons.Rounded.Edit,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier
            )
        } else {
            StatusBannerPill(
                text = "Default: tap digit to place, hold digit to note.",
                icon = Icons.Outlined.Edit,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StatusBannerPill(
    text: String,
    icon: ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun GameBoardContainer(
    state: GameUiState,
    settings: UserSettings,
    onCellTap: (Int) -> Unit,
    onCellLongPress: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSize = minOf(maxWidth, maxHeight, 460.dp)
        Box(
            modifier = Modifier.size(boardSize),
            contentAlignment = Alignment.Center
        ) {
            SudokuBoard(
                state = state,
                settings = settings,
                onCellTap = onCellTap,
                onCellLongPress = onCellLongPress,
                modifier = Modifier.fillMaxSize()
            )

            if (state.isPaused) {
                PausedOverlay(
                    onResume = onTogglePause,
                    onRestart = onRestart
                )
            }
        }
    }
}

@Composable
private fun GameActionToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    isNotesMode: Boolean,
    isAutoNotesActive: Boolean,
    isPinMode: Boolean,
    vertical: Boolean = false,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onAutoFillNotes: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestHint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content: @Composable (Modifier) -> Unit = { itemModifier ->
        ToolActionButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            label = stringResource(R.string.action_undo),
            enabled = canUndo,
            active = false,
            onClick = onUndo,
            modifier = itemModifier.testTag("tool_undo_button")
        )
        ToolActionButton(
            icon = Icons.AutoMirrored.Rounded.Redo,
            label = stringResource(R.string.action_redo),
            enabled = canRedo,
            active = false,
            onClick = onRedo,
            modifier = itemModifier.testTag("tool_redo_button")
        )
        ToolActionButton(
            icon = Icons.Outlined.Backspace,
            label = stringResource(R.string.action_erase),
            enabled = true,
            active = false,
            onClick = onErase,
            modifier = itemModifier.testTag("tool_erase_button")
        )
        ToolActionButton(
            icon = if (isNotesMode) Icons.Rounded.Edit else Icons.Outlined.Edit,
            label = stringResource(R.string.action_notes),
            enabled = true,
            active = isNotesMode,
            onClick = onToggleNotes,
            modifier = itemModifier.testTag("tool_notes_button")
        )
        ToolActionButton(
            icon = Icons.Rounded.AutoFixHigh,
            label = "Auto",
            enabled = true,
            active = isAutoNotesActive,
            onClick = onAutoFillNotes,
            modifier = itemModifier.testTag("tool_auto_notes_button")
        )
        ToolActionButton(
            icon = if (isPinMode) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
            label = stringResource(R.string.action_pin),
            enabled = true,
            active = isPinMode,
            onClick = onTogglePin,
            modifier = itemModifier.testTag("tool_pin_button")
        )
        ToolActionButton(
            icon = Icons.Outlined.Lightbulb,
            label = stringResource(R.string.action_hint),
            enabled = true,
            active = false,
            onClick = onRequestHint,
            modifier = itemModifier.testTag("tool_hint_button")
        )
    }

    if (vertical) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content(Modifier.weight(1f).fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            content(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ToolActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier
            .padding(horizontal = 2.dp)
            .height(54.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = BodyFontFamily,
                    fontSize = 10.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberKeypad(
    remainingCounts: Map<Int, Int>,
    unnotedBoxCounts: Map<Int, Int>,
    showRemaining: Boolean,
    showExclusiveIndicator: Boolean,
    pinnedDigit: Int?,
    isNotesMode: Boolean,
    compactGrid: Boolean = false,
    onDigitTap: (Int) -> Unit,
    onDigitLongPress: (Int) -> Unit
) {
    val digitKey: @Composable (Int, Modifier) -> Unit = { digit, keyModifier ->
        val remaining = remainingCounts[digit] ?: 0
        val unnotedBoxes = unnotedBoxCounts[digit] ?: 9
        val isCompleted = remaining == 0
        val isPinned = pinnedDigit == digit
        val bgColor = when {
            isPinned -> MaterialTheme.colorScheme.primary
            isCompleted -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        }
        val digitColor = when {
            isPinned -> MaterialTheme.colorScheme.onPrimary
            isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            isNotesMode -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        }
        val indicatorColor = if (isPinned) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (isCompleted) 0.45f else 0.78f
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(
                width = if (isPinned) 1.5.dp else 1.dp,
                color = if (isPinned) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = keyModifier
                .height(if (compactGrid) 48.dp else 60.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = { onDigitTap(digit) },
                    onLongClick = { onDigitLongPress(digit) }
                )
                .testTag("keypad_digit_$digit")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showExclusiveIndicator && !isCompleted) {
                    Text(
                        text = if (unnotedBoxes == 0) "✓" else unnotedBoxes.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = indicatorColor,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 5.dp)
                            .testTag("keypad_exclusive_$digit")
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = digit.toString(),
                        style = (if (compactGrid) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall)
                            .copy(fontWeight = FontWeight.Bold),
                        color = digitColor
                    )
                    if (showRemaining) {
                        Text(
                            text = if (isCompleted) "✓" else remaining.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = indicatorColor
                        )
                    }
                }
            }
        }
    }

    if (compactGrid) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 3) {
                        digitKey(row * 3 + col + 1, Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (digit in 1..9) {
                digitKey(digit, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VictoryDialog(
    modeName: String,
    difficultyName: String,
    elapsedSeconds: Int,
    mistakes: Int,
    hintsUsed: Int,
    isNewBest: Boolean,
    onPlayAnother: () -> Unit,
    onGoHome: () -> Unit
) {
    val boardColors = LocalSudokuBoardColors.current
    AlertDialog(
        onDismissRequest = onGoHome,
        title = null,
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(boardColors.goldAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Victory Trophy",
                            tint = boardColors.goldAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.game_victory_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$modeName · $difficultyName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                if (isNewBest) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.game_victory_new_best),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    VictoryMetric("Time", SudokuRepository.formatDuration(elapsedSeconds))
                    VictoryMetric("Mistakes", mistakes.toString())
                    VictoryMetric("Hints", hintsUsed.toString())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onPlayAnother,
                modifier = Modifier.testTag("victory_play_again_button")
            ) {
                Text(stringResource(R.string.action_new_game))
            }
        },
        dismissButton = {
            TextButton(onClick = onGoHome) {
                Text(stringResource(R.string.nav_play))
            }
        }
    )
}

@Composable
private fun VictoryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickInGameSettingsSheet(
    settings: UserSettings,
    onThemeChange: (AppThemeStyle) -> Unit,
    onGridStyleChange: (GridStyle) -> Unit,
    onToggleAutoClearNotes: (Boolean) -> Unit,
    onToggleInstantCheck: (Boolean) -> Unit,
    onRestart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Quick Board Settings",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        ThemeSwatchRow(
            selectedTheme = settings.themeStyle,
            onSelectTheme = onThemeChange
        )
        GridStylePicker(
            selected = settings.gridStyle,
            onSelect = onGridStyleChange
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_auto_clear_notes),
            checked = settings.autoClearNotes,
            onCheckedChange = onToggleAutoClearNotes
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_check_mistakes),
            checked = settings.instantMistakeCheck,
            onCheckedChange = onToggleInstantCheck
        )
        OutlinedButton(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_restart))
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PinnedNotesPopupDialog(
    cell: Int,
    cellNotes: Set<Int>,
    remainingCounts: Map<Int, Int>,
    showRemaining: Boolean,
    closeImmediately: Boolean,
    onToggleCloseImmediately: (Boolean) -> Unit,
    onToggleDigit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .testTag("pinned_notes_popup")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notes · ${BoardUtils.cellLabel(cell)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_dismiss),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleCloseImmediately(!closeImmediately) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("notes_popup_close_immediately_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.notes_popup_close_immediately),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = closeImmediately,
                        onCheckedChange = onToggleCloseImmediately,
                        modifier = Modifier.testTag("notes_popup_close_immediately_switch")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val digit = row * 3 + col + 1
                                val remaining = remainingCounts[digit] ?: 0
                                val isCompleted = remaining == 0
                                val isNoteActive = digit in cellNotes

                                val bgColor = when {
                                    isCompleted -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                                    isNoteActive -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                }
                                val digitColor = when {
                                    isCompleted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isNoteActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                val borderColor = when {
                                    isCompleted -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    isNoteActive -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }

                                Surface(
                                    onClick = {
                                        onToggleDigit(digit)
                                        if (closeImmediately) {
                                            onDismiss()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = bgColor,
                                    border = BorderStroke(
                                        if (isNoteActive && !isCompleted) 1.5.dp else 1.dp,
                                        borderColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp)
                                        .testTag("notes_popup_digit_$digit")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = digit.toString(),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = digitColor
                                        )
                                        if (isCompleted || showRemaining) {
                                            Text(
                                                text = if (isCompleted) "✓" else remaining.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (isNoteActive && !isCompleted) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                        alpha = if (isCompleted) 0.45f else 0.78f
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
