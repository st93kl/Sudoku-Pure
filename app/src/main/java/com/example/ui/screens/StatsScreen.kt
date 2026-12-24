package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DifficultyStats
import com.example.data.GameRecordEntity
import com.example.data.SudokuRepository
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.ui.theme.LocalSudokuBoardColors
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    records: List<GameRecordEntity>,
    modifier: Modifier = Modifier
) {
    var selectedMode by rememberSaveable { mutableStateOf(GameMode.CLASSIC) }
    var expandedDifficulty by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredRecords = remember(records, selectedMode) {
        records.filter { it.mode == selectedMode.name }
    }
    val wonRecords = remember(filteredRecords) { filteredRecords.filter { it.won } }
    val winRate = if (filteredRecords.isEmpty()) 0 else (wonRecords.size * 100) / filteredRecords.size
    val bestTime = wonRecords.minOfOrNull { it.durationSeconds }
    val flawlessCount = wonRecords.count { it.mistakes == 0 }

    val recordsByDifficulty = remember(filteredRecords) {
        Difficulty.entries.associateWith { diff ->
            filteredRecords
                .filter { it.difficulty == diff.name }
                .sortedByDescending { it.completedAtEpochMs }
        }
    }

    val breakdown = remember(recordsByDifficulty) {
        Difficulty.entries.map { diff ->
            val diffRecords = recordsByDifficulty[diff].orEmpty()
            val diffWins = diffRecords.filter { it.won }
            DifficultyStats(
                difficulty = diff,
                gamesPlayed = diffRecords.size,
                gamesWon = diffWins.size,
                bestTimeSeconds = diffWins.minOfOrNull { it.durationSeconds },
                avgTimeSeconds = if (diffWins.isEmpty()) null else diffWins.sumOf { it.durationSeconds } / diffWins.size,
                flawlessWins = diffWins.count { it.mistakes == 0 }
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Mode filter chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.shortName) },
                            modifier = Modifier.testTag("stats_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredRecords.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.stats_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.stats_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Summary KPI Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatsKpiCard(
                            label = stringResource(R.string.stats_games_won),
                            value = wonRecords.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatsKpiCard(
                            label = stringResource(R.string.stats_win_rate),
                            value = "$winRate%",
                            modifier = Modifier.weight(1f)
                        )
                        StatsKpiCard(
                            label = stringResource(R.string.stats_best_time),
                            value = bestTime?.let { SudokuRepository.formatDuration(it) } ?: "--:--",
                            modifier = Modifier.weight(1f)
                        )
                        StatsKpiCard(
                            label = stringResource(R.string.stats_perfect),
                            value = flawlessCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Per-Difficulty Breakdown
                item {
                    Text(
                        text = "By Difficulty",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(breakdown, key = { it.difficulty.name }) { stat ->
                    val diffKey = stat.difficulty.name
                    DifficultyStatRow(
                        stat = stat,
                        records = recordsByDifficulty[stat.difficulty].orEmpty(),
                        expanded = expandedDifficulty == diffKey,
                        onToggle = {
                            expandedDifficulty = if (expandedDifficulty == diffKey) null else diffKey
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatsKpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DifficultyStatRow(
    stat: DifficultyStats,
    records: List<GameRecordEntity>,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val boardColors = LocalSudokuBoardColors.current
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Surface(
        onClick = { if (records.isNotEmpty()) onToggle() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_difficulty_${stat.difficulty.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stat.difficulty.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (stat.flawlessWins > 0) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Flawless wins",
                            tint = boardColors.successAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${stat.gamesWon}/${stat.gamesPlayed} won",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Best: ${stat.bestTimeSeconds?.let { SudokuRepository.formatDuration(it) } ?: "--:--"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Avg: ${stat.avgTimeSeconds?.let { SudokuRepository.formatDuration(it) } ?: "--:--"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Flawless: ${stat.flawlessWins}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded && records.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    records.forEach { record ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFormatter.format(Date(record.completedAtEpochMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = SudokuRepository.formatDuration(record.durationSeconds),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${record.mistakes} ${if (record.mistakes == 1) "error" else "errors"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
