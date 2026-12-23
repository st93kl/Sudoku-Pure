package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.TechniqueCatalog
import com.example.engine.TechniqueLesson
import com.example.ui.theme.LocalSudokuBoardColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    masteryCounts: Map<String, Int> = emptyMap(),
    initialLessonId: String? = null,
    onConsumeInitialLesson: () -> Unit = {},
    onPracticeSolved: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var expandedId by rememberSaveable { mutableStateOf(TechniqueCatalog.lessons.first().id) }
    var showCageLookup by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val filteredLessons = remember(selectedFilter) {
        if (selectedFilter == "All") TechniqueCatalog.lessons
        else TechniqueCatalog.lessons.filter { it.tier == selectedFilter }
    }

    LaunchedEffect(initialLessonId) {
        if (!initialLessonId.isNullOrBlank()) {
            selectedFilter = "All"
            expandedId = initialLessonId
            val idx = TechniqueCatalog.lessons.indexOfFirst { it.id == initialLessonId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx + 1)
            }
            onConsumeInitialLesson()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.learn_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showCageLookup = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("killer_cage_lookup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cage Sums",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TechniqueCatalog.filterTiers) { tier ->
                    FilterChip(
                        selected = selectedFilter == tier,
                        onClick = { selectedFilter = tier },
                        label = { Text(tier) },
                        modifier = Modifier.testTag("learn_filter_${tier.lowercase().replace(" ", "_")}")
                    )
                }
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.learn_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(filteredLessons, key = { it.id }) { lesson ->
                    TechniqueLessonCard(
                        lesson = lesson,
                        masteryCount = masteryCounts[lesson.id] ?: 0,
                        expanded = expandedId == lesson.id,
                        onToggle = {
                            expandedId = if (expandedId == lesson.id) "" else lesson.id
                        },
                        onPracticeSolved = { onPracticeSolved(lesson.id) }
                    )
                }
            }
        }

        if (showCageLookup) {
            ModalBottomSheet(onDismissRequest = { showCageLookup = false }) {
                KillerCageLookupSheet()
            }
        }
    }
}

@Composable
private fun TechniqueLessonCard(
    lesson: TechniqueLesson,
    masteryCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPracticeSolved: () -> Unit
) {
    val boardColors = LocalSudokuBoardColors.current
    var drillSolved by remember(lesson.id) { mutableStateOf(false) }
    var wrongTapIndex by remember(lesson.id) { mutableStateOf<Int?>(null) }

    Surface(
        onClick = onToggle,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("technique_card_${lesson.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = lesson.tier,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (masteryCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = boardColors.successAccent.copy(alpha = 0.16f),
                                modifier = Modifier.testTag("mastery_badge_${lesson.id}")
                            ) {
                                Text(
                                    text = "✓ $masteryCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = boardColors.successAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Interactive 3x3 Practice Drill Mini-Grid
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(boardColors.thinGridLine)
                            .padding(1.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        for (r in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                for (c in 0 until 3) {
                                    val idx = r * 3 + c
                                    val cellBg = when {
                                        drillSolved && idx == lesson.targetIndex ->
                                            boardColors.successAccent.copy(alpha = 0.35f)
                                        wrongTapIndex == idx ->
                                            boardColors.conflictCell
                                        idx == lesson.targetIndex ->
                                            boardColors.hintTargetCell
                                        idx in lesson.highlightIndices ->
                                            boardColors.hintEliminatorCell
                                        else -> boardColors.cellSurface
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(cellBg)
                                            .clickable {
                                                if (idx == lesson.targetIndex) {
                                                    if (!drillSolved) {
                                                        drillSolved = true
                                                        wrongTapIndex = null
                                                        onPracticeSolved()
                                                    }
                                                } else {
                                                    wrongTapIndex = idx
                                                }
                                            }
                                            .testTag("drill_${lesson.id}_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (drillSolved && idx == lesson.targetIndex) "✓"
                                            else lesson.miniGrid.getOrElse(idx) { "" },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (drillSolved && idx == lesson.targetIndex)
                                                boardColors.successAccent
                                            else boardColors.givenDigit
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = when {
                            drillSolved -> "Solved!"
                            wrongTapIndex != null -> "Try target"
                            else -> "Tap target"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = when {
                            drillSolved -> boardColors.successAccent
                            wrongTapIndex != null -> boardColors.conflictText
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lesson.steps.forEachIndexed { idx, stepText ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KillerCageLookupSheet() {
    var cageSize by remember { mutableIntStateOf(2) }
    val minSum = (1..cageSize).sum()
    val maxSum = (0 until cageSize).sumOf { 9 - it }
    var targetSum by remember { mutableIntStateOf(5) }
    val clampedSum = targetSum.coerceIn(minSum, maxSum)
    val combos = remember(cageSize, clampedSum) {
        TechniqueCatalog.killerCombinations(cageSize, clampedSum)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Killer Cage Combinations",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cells:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            (2..4).forEach { size ->
                FilterChip(
                    selected = cageSize == size,
                    onClick = {
                        cageSize = size
                        val newMin = (1..size).sum()
                        val newMax = (0 until size).sumOf { 9 - it }
                        targetSum = targetSum.coerceIn(newMin, newMax)
                    },
                    label = { Text("$size cells") }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Target Sum: $clampedSum",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { targetSum = (clampedSum - 1).coerceAtLeast(minSum) },
                    enabled = clampedSum > minSum
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease sum")
                }
                IconButton(
                    onClick = { targetSum = (clampedSum + 1).coerceAtMost(maxSum) },
                    enabled = clampedSum < maxSum
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase sum")
                }
            }
        }

        if (combos.isEmpty()) {
            Text(
                text = "No combinations available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                combos.forEach { combo ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = combo.joinToString(" + "),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
