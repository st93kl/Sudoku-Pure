package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.engine.BoardUtils
import com.example.engine.GameMode
import com.example.engine.GridStyle
import com.example.engine.InequalityEdge
import com.example.engine.KillerCage
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.LocalSudokuBoardColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SudokuBoardColors
import com.example.viewmodel.GameUiState
import kotlin.math.roundToInt

@Composable
fun SudokuBoard(
    state: GameUiState,
    settings: UserSettings,
    onCellTap: (Int) -> Unit,
    onCellLongPress: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val puzzle = state.puzzle ?: return
    val boardColors = LocalSudokuBoardColors.current
    val density = LocalDensity.current

    val selectedCell = state.selectedCell
    val selectedRow = if (selectedCell in 0..80) BoardUtils.rowOf(selectedCell) else -1
    val selectedCol = if (selectedCell in 0..80) BoardUtils.colOf(selectedCell) else -1
    val selectedBox = if (selectedCell in 0..80) BoardUtils.boxOf(selectedCell) else -1
    val highlightDigit = when {
        state.isPinMode && state.pinnedDigit != null -> state.pinnedDigit
        selectedCell in 0..80 && state.currentBoard[selectedCell] != 0 -> state.currentBoard[selectedCell]
        else -> 0
    }

    val cageByCell = remember(puzzle.cages) {
        HashMap<Int, KillerCage>(81).apply {
            for (cage in puzzle.cages) {
                for (c in cage.cells) put(c, cage)
            }
        }
    }

    val activeHint = state.activeHint
    val isCircleStyle = settings.gridStyle == GridStyle.CIRCLE

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(boardColors.boardSurface)
            .testTag("sudoku_board")
    ) {
        val boardPx = with(density) { maxWidth.toPx() }
        val cellPx = boardPx / 9f
        val cellDp = maxWidth / 9f

        val currentOnCellTap by rememberUpdatedState(onCellTap)
        val currentOnCellLongPress by rememberUpdatedState(onCellLongPress)

        // Layer 1: Cell backgrounds, highlights, grid lines, Killer cages, Greater-Than signs
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(cellPx) {
                    detectTapGestures(
                        onTap = { offset ->
                            val col = (offset.x / cellPx).toInt().coerceIn(0, 8)
                            val row = (offset.y / cellPx).toInt().coerceIn(0, 8)
                            currentOnCellTap(BoardUtils.indexOf(row, col))
                        },
                        onLongPress = { offset ->
                            val col = (offset.x / cellPx).toInt().coerceIn(0, 8)
                            val row = (offset.y / cellPx).toInt().coerceIn(0, 8)
                            currentOnCellLongPress(BoardUtils.indexOf(row, col))
                        }
                    )
                }
        ) {
            val step = size.width / 9f

            // In Soft Circle mode, draw 9 soft rounded 3x3 box pods instead of intersecting lines
            if (isCircleStyle) {
                val boxGap = step * 0.05f
                val boxCorner = CornerRadius(step * 0.36f, step * 0.36f)
                val boxSize = step * 3f - boxGap * 2f
                for (br in 0 until 3) {
                    for (bc in 0 until 3) {
                        val bLeft = bc * 3f * step + boxGap
                        val bTop = br * 3f * step + boxGap
                        drawRoundRect(
                            color = boardColors.peerHighlight.copy(alpha = 0.45f),
                            topLeft = Offset(bLeft, bTop),
                            size = Size(boxSize, boxSize),
                            cornerRadius = boxCorner
                        )
                        drawRoundRect(
                            color = boardColors.cellCircleBorder.copy(alpha = 0.85f),
                            topLeft = Offset(bLeft, bTop),
                            size = Size(boxSize, boxSize),
                            cornerRadius = boxCorner,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            // Draw cell fills (either square or soft circle!)
            for (idx in 0 until 81) {
                val r = BoardUtils.rowOf(idx)
                val c = BoardUtils.colOf(idx)
                val b = BoardUtils.boxOf(idx)
                val left = c * step
                val top = r * step

                val isSelected = idx == selectedCell
                val isHintTarget = activeHint?.targetCell == idx
                val isHintFocus = activeHint != null && idx in activeHint.focusCells
                val isConflict = idx in state.conflictCells
                val isSameDigit = settings.highlightSameNumber &&
                    highlightDigit != 0 &&
                    state.currentBoard[idx] == highlightDigit
                val isPeer = settings.highlightPeers &&
                    selectedCell in 0..80 &&
                    (r == selectedRow || c == selectedCol || b == selectedBox)

                val fillColor = when {
                    isHintTarget -> boardColors.hintTargetCell
                    isHintFocus -> boardColors.hintEliminatorCell
                    isConflict -> boardColors.conflictCell
                    isSelected -> boardColors.selectedCell
                    isSameDigit -> boardColors.sameDigitHighlight
                    isPeer -> boardColors.peerHighlight
                    else -> boardColors.cellSurface
                }

                if (isCircleStyle) {
                    val pad = step * 0.095f
                    val radius = (step - pad * 2f) / 2f
                    val center = Offset(left + step / 2f, top + step / 2f)
                    drawCircle(
                        color = fillColor,
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = if (isSelected) boardColors.userDigit else boardColors.cellCircleBorder,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.dp.toPx())
                    )
                } else {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset(left, top),
                        size = Size(step, step)
                    )
                    if (isSelected) {
                        drawRect(
                            color = boardColors.userDigit,
                            topLeft = Offset(left + 1.dp.toPx(), top + 1.dp.toPx()),
                            size = Size(step - 2.dp.toPx(), step - 2.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            if (!isCircleStyle) {
                // Draw thin & thick grid lines
                for (i in 1..8) {
                    val pos = i * step
                    val isThick = i % 3 == 0
                    val lineColor = if (isThick) boardColors.thickGridLine else boardColors.thinGridLine
                    val strokeWidth = if (isThick) 2.2.dp.toPx() else 0.8.dp.toPx()
                    drawLine(lineColor, Offset(pos, 0f), Offset(pos, size.height), strokeWidth)
                    drawLine(lineColor, Offset(0f, pos), Offset(size.width, pos), strokeWidth)
                }

                // Outer border frame
                val outerStroke = 2.6.dp.toPx()
                drawRoundRect(
                    color = boardColors.outerBorder,
                    topLeft = Offset(outerStroke / 2f, outerStroke / 2f),
                    size = Size(size.width - outerStroke, size.height - outerStroke),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = outerStroke)
                )
            }

            // Killer Sudoku dashed cage outlines
            if (puzzle.mode == GameMode.KILLER && puzzle.cages.isNotEmpty()) {
                drawKillerCages(
                    cages = puzzle.cages,
                    cageByCell = cageByCell,
                    step = step,
                    boardColors = boardColors
                )
            }

            // Greater-Than Sudoku inequality chevrons
            if (puzzle.mode == GameMode.GREATER_THAN && puzzle.inequalities.isNotEmpty()) {
                drawInequalityMarkers(
                    edges = puzzle.inequalities,
                    step = step,
                    boardColors = boardColors
                )
            }
        }

        // Layer 2: Crisp typography for digits, pencil marks, and Killer cage sum badges
        if (!state.isPaused) {
            val digitFontSize = with(density) { (cellPx * 0.54f).toSp() }
            val noteFontSize = with(density) { (cellPx * 0.24f).toSp() }
            val cageSumFontSize = with(density) { (cellPx * 0.21f).toSp() }

            for (idx in 0 until 81) {
                val r = BoardUtils.rowOf(idx)
                val c = BoardUtils.colOf(idx)
                val offsetX = (c * cellPx).roundToInt()
                val offsetY = (r * cellPx).roundToInt()
                val value = state.currentBoard[idx]
                val isGiven = puzzle.initialBoard[idx] != 0
                val isConflict = idx in state.conflictCells
                val cellNotes = state.notes[idx]
                val anchorCage = if (puzzle.mode == GameMode.KILLER) {
                    cageByCell[idx]?.takeIf { it.anchorCell == idx }
                } else null

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(cellDp)
                ) {
                    // Top-left Killer cage sum label
                    if (anchorCage != null) {
                        Text(
                            text = anchorCage.sum.toString(),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = cageSumFontSize,
                            lineHeight = cageSumFontSize,
                            color = boardColors.cageLabel,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 3.5.dp, top = 2.dp)
                        )
                    }

                    if (value != 0) {
                        val textColor = when {
                            isConflict && !isGiven -> boardColors.conflictText
                            isGiven -> boardColors.givenDigit
                            else -> boardColors.userDigit
                        }
                        Text(
                            text = value.toString(),
                            fontFamily = BodyFontFamily,
                            fontWeight = if (isGiven) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = digitFontSize,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(top = if (anchorCage != null) 4.dp else 0.dp)
                        )
                    } else if (cellNotes.isNotEmpty()) {
                        // 3x3 miniature note grid
                        val noteStepPx = cellPx * 0.29f
                        val insetPx = cellPx * 0.065f
                        for (d in cellNotes) {
                            val nr = (d - 1) / 3
                            val nc = (d - 1) % 3
                            val isMatchedNote = settings.highlightSameNumber && highlightDigit == d
                            Text(
                                text = d.toString(),
                                fontFamily = BodyFontFamily,
                                fontWeight = if (isMatchedNote) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = noteFontSize,
                                lineHeight = noteFontSize,
                                color = if (isMatchedNote) boardColors.noteHighlightDigit else boardColors.noteDigit,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (insetPx + nc * noteStepPx).roundToInt(),
                                            (insetPx + nr * noteStepPx + if (anchorCage != null) 3 else 0).roundToInt()
                                        )
                                    }
                                    .size(cellDp * 0.29f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawKillerCages(
    cages: List<KillerCage>,
    cageByCell: Map<Int, KillerCage>,
    step: Float,
    boardColors: SudokuBoardColors
) {
    val inset = step * 0.085f
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4.5f), 0f)
    val strokeWidth = 1.25.dp.toPx()

    for (cage in cages) {
        val cageSet = cage.cells.toSet()
        for (idx in cage.cells) {
            val r = BoardUtils.rowOf(idx)
            val c = BoardUtils.colOf(idx)
            val left = c * step
            val top = r * step
            val right = left + step
            val bottom = top + step

            val hasTop = r > 0 && BoardUtils.indexOf(r - 1, c) in cageSet
            val hasBottom = r < 8 && BoardUtils.indexOf(r + 1, c) in cageSet
            val hasLeft = c > 0 && BoardUtils.indexOf(r, c - 1) in cageSet
            val hasRight = c < 8 && BoardUtils.indexOf(r, c + 1) in cageSet

            val x1 = if (hasLeft) left else left + inset
            val x2 = if (hasRight) right else right - inset
            val y1 = if (hasTop) top else top + inset
            val y2 = if (hasBottom) bottom else bottom - inset

            // Leave top-left corner clean for anchor cell sum label
            val isAnchor = idx == cage.anchorCell
            val topStartX = if (isAnchor) left + step * 0.44f else x1
            val leftStartY = if (isAnchor) top + step * 0.34f else y1

            if (!hasTop && topStartX < x2) {
                drawLine(boardColors.cageStroke, Offset(topStartX, y1), Offset(x2, y1), strokeWidth, pathEffect = dash)
            }
            if (!hasBottom) {
                drawLine(boardColors.cageStroke, Offset(x1, y2), Offset(x2, y2), strokeWidth, pathEffect = dash)
            }
            if (!hasLeft && leftStartY < y2) {
                drawLine(boardColors.cageStroke, Offset(x1, leftStartY), Offset(x1, y2), strokeWidth, pathEffect = dash)
            }
            if (!hasRight) {
                drawLine(boardColors.cageStroke, Offset(x2, y1), Offset(x2, y2), strokeWidth, pathEffect = dash)
            }
        }
    }
}

private fun DrawScope.drawInequalityMarkers(
    edges: List<InequalityEdge>,
    step: Float,
    boardColors: SudokuBoardColors
) {
    val chevronSize = step * 0.13f
    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val bgRadius = step * 0.145f

    for (edge in edges) {
        val rA = BoardUtils.rowOf(edge.cellA)
        val cA = BoardUtils.colOf(edge.cellA)
        val cx: Float
        val cy: Float
        val path = Path()

        if (edge.isHorizontal) {
            cx = (cA + 1) * step
            cy = (rA + 0.5f) * step
            if (edge.aGreaterThanB) {
                // Draw '>' pointing right
                path.moveTo(cx - chevronSize * 0.55f, cy - chevronSize * 0.72f)
                path.lineTo(cx + chevronSize * 0.55f, cy)
                path.lineTo(cx - chevronSize * 0.55f, cy + chevronSize * 0.72f)
            } else {
                // Draw '<' pointing left
                path.moveTo(cx + chevronSize * 0.55f, cy - chevronSize * 0.72f)
                path.lineTo(cx - chevronSize * 0.55f, cy)
                path.lineTo(cx + chevronSize * 0.55f, cy + chevronSize * 0.72f)
            }
        } else {
            cx = (cA + 0.5f) * step
            cy = (rA + 1) * step
            if (edge.aGreaterThanB) {
                // Draw 'v' pointing down (top > bottom)
                path.moveTo(cx - chevronSize * 0.72f, cy - chevronSize * 0.55f)
                path.lineTo(cx, cy + chevronSize * 0.55f)
                path.lineTo(cx + chevronSize * 0.72f, cy - chevronSize * 0.55f)
            } else {
                // Draw '^' pointing up (top < bottom)
                path.moveTo(cx - chevronSize * 0.72f, cy + chevronSize * 0.55f)
                path.lineTo(cx, cy - chevronSize * 0.55f)
                path.lineTo(cx + chevronSize * 0.72f, cy + chevronSize * 0.55f)
            }
        }

        drawCircle(
            color = boardColors.boardSurface,
            radius = bgRadius,
            center = Offset(cx, cy)
        )
        drawPath(
            path = path,
            color = boardColors.inequalityMarker,
            style = stroke
        )
    }
}
