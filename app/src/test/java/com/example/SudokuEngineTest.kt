package com.example

import com.example.engine.BoardUtils
import com.example.engine.Difficulty
import com.example.engine.GameMode
import com.example.engine.SudokuGenerator
import com.example.engine.SudokuHintEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuEngineTest {

    @Test
    fun classicGeneratorProducesValidUniqueSolution() {
        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.CLASSIC,
            difficulty = Difficulty.MEDIUM,
            seed = 42L
        )
        assertEquals(81, puzzle.solutionBoard.size)
        assertValidSolvedGrid(puzzle.solutionBoard)
        assertEquals(1, SudokuGenerator.countSolutions(puzzle.initialBoard, limit = 2))
    }

    @Test
    fun killerGeneratorPartitionsAllCellsWithoutDuplicateDigits() {
        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.KILLER,
            difficulty = Difficulty.HARD,
            seed = 101L
        )
        assertValidSolvedGrid(puzzle.solutionBoard)
        val coveredCells = puzzle.cages.flatMap { it.cells }
        assertEquals(81, coveredCells.size)
        assertEquals((0 until 81).toSet(), coveredCells.toSet())

        for (cage in puzzle.cages) {
            val digits = cage.cells.map { puzzle.solutionBoard[it] }
            assertEquals("Duplicate digit in killer cage", digits.size, digits.toSet().size)
            assertEquals("Incorrect cage sum", digits.sum(), cage.sum)
        }
    }

    @Test
    fun greaterThanGeneratorMatchesSolutionInequalities() {
        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.GREATER_THAN,
            difficulty = Difficulty.EXPERT,
            seed = 777L
        )
        assertValidSolvedGrid(puzzle.solutionBoard)
        assertEquals(108, puzzle.inequalities.size)
        for (edge in puzzle.inequalities) {
            val a = puzzle.solutionBoard[edge.cellA]
            val b = puzzle.solutionBoard[edge.cellB]
            if (edge.aGreaterThanB) {
                assertTrue("Expected $a > $b", a > b)
            } else {
                assertTrue("Expected $a < $b", a < b)
            }
        }
    }

    @Test
    fun dailyPuzzleIsDeterministicPerDateKey() {
        val p1 = SudokuGenerator.generateDailyPuzzle("2026-12-13")
        val p2 = SudokuGenerator.generateDailyPuzzle("2026-12-13")
        assertEquals(p1, p2)
    }

    @Test
    fun hintEngineDetectsNakedSingleAndMistakeFixes() {
        val puzzle = SudokuGenerator.generatePuzzle(
            mode = GameMode.CLASSIC,
            difficulty = Difficulty.TUTORIAL,
            seed = 12L
        )
        // Leave only 1 cell empty -> guaranteed Naked Single
        val nearlyDone = puzzle.solutionBoard.copyOf()
        nearlyDone[0] = 0
        val hint = SudokuHintEngine.findNextHint(
            board = nearlyDone,
            solution = puzzle.solutionBoard,
            notes = List(81) { emptySet() },
            mode = GameMode.CLASSIC,
            cages = emptyList(),
            inequalities = emptyList()
        )
        assertNotNull(hint)
        assertEquals(0, hint!!.targetCell)
        assertEquals(puzzle.solutionBoard[0], hint.suggestedDigit)
        assertEquals("Naked Single", hint.techniqueName)

        // Introduce a mistake -> Conflict Check should fire first
        val withMistake = puzzle.solutionBoard.copyOf()
        withMistake[0] = if (puzzle.solutionBoard[0] == 9) 1 else puzzle.solutionBoard[0] + 1
        val fixHint = SudokuHintEngine.findNextHint(
            board = withMistake,
            solution = puzzle.solutionBoard,
            notes = List(81) { emptySet() },
            mode = GameMode.CLASSIC,
            cages = emptyList(),
            inequalities = emptyList()
        )
        assertNotNull(fixHint)
        assertTrue(fixHint!!.isErrorFix)
        assertEquals(puzzle.solutionBoard[0], fixHint.suggestedDigit)
    }

    private fun assertValidSolvedGrid(board: IntArray) {
        val expected = (1..9).toSet()
        for (i in 0 until 9) {
            assertEquals(expected, BoardUtils.rowCells(i).map { board[it] }.toSet())
            assertEquals(expected, BoardUtils.colCells(i).map { board[it] }.toSet())
            assertEquals(expected, BoardUtils.boxCells(i).map { board[it] }.toSet())
        }
    }
}
