package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.SudokuDatabase
import com.example.data.SudokuRepository
import com.example.data.UserPreferencesRepository
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.PureSudokuTheme
import com.example.viewmodel.SudokuViewModel

object Routes {
    const val PLAY = "play"
    const val LEARN = "learn"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val GAME = "game"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    NavDestination(Routes.PLAY, R.string.nav_play, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(Routes.LEARN, R.string.nav_learn, Icons.Rounded.School, Icons.Outlined.School),
    NavDestination(Routes.STATS, R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PureSudokuApp()
        }
    }
}

@Composable
fun PureSudokuApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        SudokuRepository(
            dao = SudokuDatabase.getInstance(context).sudokuDao(),
            preferences = UserPreferencesRepository(context)
        )
    }
    val viewModel: SudokuViewModel = viewModel(factory = SudokuViewModel.factory(repository))

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedGames by viewModel.savedGames.collectAsStateWithLifecycle()
    val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.PLAY
    val showNavigationChrome = currentRoute != Routes.GAME
    var focusedLessonId by rememberSaveable { mutableStateOf<String?>(null) }

    PureSudokuTheme(themeStyle = settings.themeStyle) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            val navigateToTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (showNavigationChrome && useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (showNavigationChrome) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showNavigationChrome && !useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("nav_bar_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.PLAY,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Routes.PLAY) {
                            HomeScreen(
                                savedGames = savedGames,
                                records = allRecords,
                                onResumeGame = { gameId ->
                                    viewModel.resumeSavedGame(gameId)
                                    navController.navigate(Routes.GAME)
                                },
                                onDeleteSavedGame = viewModel::deleteSavedGame,
                                onStartNewGame = { mode, difficulty ->
                                    viewModel.startNewGame(mode, difficulty)
                                    navController.navigate(Routes.GAME)
                                }
                            )
                        }

                        composable(Routes.LEARN) {
                            LearnScreen(
                                masteryCounts = settings.techniqueMastery,
                                initialLessonId = focusedLessonId,
                                onConsumeInitialLesson = { focusedLessonId = null },
                                onPracticeSolved = viewModel::recordTechniquePractice
                            )
                        }

                        composable(Routes.STATS) {
                            StatsScreen(records = allRecords)
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                onThemeChange = viewModel::setThemeStyle,
                                onGridStyleChange = viewModel::setGridStyle,
                                onAutoClearNotesChange = viewModel::setAutoClearNotes,
                                onHighlightSameChange = viewModel::setHighlightSameNumber,
                                onHighlightPeersChange = viewModel::setHighlightPeers,
                                onShowRemainingChange = viewModel::setShowRemainingCounts,
                                onInstantMistakeChange = viewModel::setInstantMistakeCheck,
                                onMistakeLimitChange = viewModel::setMistakeLimitEnabled,
                                onShowTimerChange = viewModel::setShowTimer,
                                onCloseNotesOnInsertChange = viewModel::setCloseNotesPopupOnInsert,
                                onShowCandidateIndicatorChange = viewModel::setShowExclusiveCandidateIndicator
                            )
                        }

                        composable(Routes.GAME) {
                            GameScreen(
                                state = gameState,
                                settings = settings,
                                onSetActive = viewModel::setGameScreenActive,
                                onNavigateBack = { navController.popBackStack() },
                                onCellTap = viewModel::selectCell,
                                onToggleCellNote = viewModel::toggleNoteInCell,
                                onDigitTap = viewModel::onKeypadDigitTap,
                                onDigitLongPress = viewModel::onKeypadDigitLongPress,
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onErase = viewModel::eraseSelectedCell,
                                onToggleNotes = viewModel::toggleNotesMode,
                                onAutoFillNotes = viewModel::autoFillNotes,
                                onTogglePin = viewModel::togglePinMode,
                                onRequestHint = viewModel::requestHint,
                                onRevealHintStepTwo = viewModel::revealHintStepTwo,
                                onApplyHint = viewModel::applyActiveHint,
                                onDismissHint = viewModel::dismissHint,
                                onTogglePause = viewModel::togglePause,
                                onRestart = viewModel::restartCurrentGame,
                                onPlayAnother = {
                                    val puzzle = gameState.puzzle
                                    if (puzzle != null) {
                                        viewModel.startNewGame(puzzle.mode, puzzle.difficulty)
                                    }
                                },
                                onSecondChance = viewModel::continueAfterGameOver,
                                onThemeChange = viewModel::setThemeStyle,
                                onGridStyleChange = viewModel::setGridStyle,
                                onToggleAutoClearNotes = viewModel::setAutoClearNotes,
                                onToggleInstantCheck = viewModel::setInstantMistakeCheck,
                                onToggleCloseNotesOnInsert = viewModel::setCloseNotesPopupOnInsert,
                                onLearnTechnique = { lessonId ->
                                    focusedLessonId = lessonId
                                    navController.popBackStack()
                                    navigateToTab(Routes.LEARN)
                                },
                                onAutoPause = viewModel::autoPauseIfRunning,
                                onCellLongPressPlacePinned = viewModel::onCellLongPress
                            )
                        }
                    }
                }
            }
        }
    }
}
