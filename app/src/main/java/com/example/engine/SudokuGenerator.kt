package com.example.engine

import kotlin.random.Random

object SudokuGenerator {

    fun generatePuzzle(
        mode: GameMode,
        difficulty: Difficulty,
        seed: Long = System.nanoTime(),
        dailyDateKey: String? = null
    ): SudokuPuzzle {
        val random = Random(seed)
        val solution = generateSolvedBoard(random)

        return when (mode) {
            GameMode.CLASSIC -> {
                val initial = carveClassicBoard(solution, difficulty.classicClues, random)
                SudokuPuzzle(
                    mode = mode,
                    difficulty = difficulty,
                    initialBoard = initial,
                    solutionBoard = solution,
                    dailyDateKey = dailyDateKey
                )
            }

            GameMode.KILLER -> {
                val cages = generateKillerCages(solution, difficulty, random)
                val initial = selectBalancedClues(solution, difficulty.killerClues, random)
                SudokuPuzzle(
                    mode = mode,
                    difficulty = difficulty,
                    initialBoard = initial,
                    solutionBoard = solution,
                    cages = cages,
                    dailyDateKey = dailyDateKey
                )
            }

            GameMode.GREATER_THAN -> {
                val inequalities = buildIntraBoxInequalities(solution)
                val initial = selectBalancedClues(solution, difficulty.greaterThanClues, random)
                SudokuPuzzle(
                    mode = mode,
                    difficulty = difficulty,
                    initialBoard = initial,
                    solutionBoard = solution,
                    inequalities = inequalities,
                    dailyDateKey = dailyDateKey
                )
            }
        }
    }

    fun generateDailyPuzzle(dateKey: String): SudokuPuzzle {
        val seed = dateKey.fold(1125899906842597L) { acc, ch ->
            acc * 31L + ch.code.toLong()
        }
        val dayHash = kotlin.math.abs((seed % 7).toInt())
        val mode = when (dayHash) {
            5 -> GameMode.KILLER
            6 -> GameMode.GREATER_THAN
            else -> GameMode.CLASSIC
        }
        val difficulty = when (dayHash) {
            0 -> Difficulty.EASY
            1, 2 -> Difficulty.MEDIUM
            3, 4 -> Difficulty.HARD
            5 -> Difficulty.MEDIUM
            else -> Difficulty.MEDIUM
        }
        return generatePuzzle(
            mode = mode,
            difficulty = difficulty,
            seed = seed,
            dailyDateKey = dateKey
        )
    }

    fun generateSolvedBoard(random: Random = Random.Default): IntArray {
        val board = IntArray(81)
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

        // Fill the 3 independent diagonal 3x3 boxes first for instant randomness
        for (box in listOf(0, 4, 8)) {
            val digits = (1..9).shuffled(random)
            val cells = BoardUtils.boxCells(box)
            for (i in 0 until 9) {
                val idx = cells[i]
                val d = digits[i]
                val bit = 1 shl d
                board[idx] = d
                rowMask[BoardUtils.rowOf(idx)] = rowMask[BoardUtils.rowOf(idx)] or bit
                colMask[BoardUtils.colOf(idx)] = colMask[BoardUtils.colOf(idx)] or bit
                boxMask[box] = boxMask[box] or bit
            }
        }

        fillRemaining(board, rowMask, colMask, boxMask, random)
        return board
    }

    private fun fillRemaining(
        board: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        random: Random
    ): Boolean {
        var bestCell = -1
        var bestCandidates = 0
        var minCount = 10

        for (i in 0 until 81) {
            if (board[i] != 0) continue
            val r = BoardUtils.rowOf(i)
            val c = BoardUtils.colOf(i)
            val b = BoardUtils.boxOf(i)
            val used = rowMask[r] or colMask[c] or boxMask[b]
            val avail = used.inv() and 0x3FE // bits 1..9
            val count = Integer.bitCount(avail)
            if (count == 0) return false
            if (count < minCount) {
                minCount = count
                bestCell = i
                bestCandidates = avail
                if (count == 1) break
            }
        }

        if (bestCell == -1) return true

        val digits = ArrayList<Int>(minCount)
        for (d in 1..9) {
            if ((bestCandidates and (1 shl d)) != 0) digits.add(d)
        }
        digits.shuffle(random)

        val r = BoardUtils.rowOf(bestCell)
        val c = BoardUtils.colOf(bestCell)
        val b = BoardUtils.boxOf(bestCell)

        for (d in digits) {
            val bit = 1 shl d
            board[bestCell] = d
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit

            if (fillRemaining(board, rowMask, colMask, boxMask, random)) return true

            board[bestCell] = 0
            rowMask[r] = rowMask[r] xor bit
            colMask[c] = colMask[c] xor bit
            boxMask[b] = boxMask[b] xor bit
        }
        return false
    }

    private fun carveClassicBoard(
        solution: IntArray,
        targetClues: Int,
        random: Random
    ): IntArray {
        val puzzle = solution.copyOf()
        val indices = (0 until 81).shuffled(random)
        var cluesRemaining = 81

        for (idx in indices) {
            if (cluesRemaining <= targetClues) break
            val backup = puzzle[idx]
            if (backup == 0) continue

            puzzle[idx] = 0
            if (countSolutions(puzzle, limit = 2) == 1) {
                cluesRemaining--
            } else {
                puzzle[idx] = backup
            }
        }
        return puzzle
    }

    fun countSolutions(board: IntArray, limit: Int = 2): Int {
        val work = board.copyOf()
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

        for (i in 0 until 81) {
            val d = work[i]
            if (d != 0) {
                val bit = 1 shl d
                val r = BoardUtils.rowOf(i)
                val c = BoardUtils.colOf(i)
                val b = BoardUtils.boxOf(i)
                if (((rowMask[r] or colMask[c] or boxMask[b]) and bit) != 0) return 0
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        var count = 0
        fun dfs() {
            if (count >= limit) return

            var bestCell = -1
            var bestAvail = 0
            var minCount = 10

            for (i in 0 until 81) {
                if (work[i] != 0) continue
                val r = BoardUtils.rowOf(i)
                val c = BoardUtils.colOf(i)
                val b = BoardUtils.boxOf(i)
                val avail = (rowMask[r] or colMask[c] or boxMask[b]).inv() and 0x3FE
                val bits = Integer.bitCount(avail)
                if (bits == 0) return
                if (bits < minCount) {
                    minCount = bits
                    bestCell = i
                    bestAvail = avail
                    if (bits == 1) break
                }
            }

            if (bestCell == -1) {
                count++
                return
            }

            val r = BoardUtils.rowOf(bestCell)
            val c = BoardUtils.colOf(bestCell)
            val b = BoardUtils.boxOf(bestCell)

            var mask = bestAvail
            while (mask != 0) {
                val bit = mask and -mask
                val d = Integer.numberOfTrailingZeros(bit)
                work[bestCell] = d
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit

                dfs()

                work[bestCell] = 0
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit
                if (count >= limit) return
                mask = mask xor bit
            }
        }

        dfs()
        return count
    }

    private fun generateKillerCages(
        solution: IntArray,
        difficulty: Difficulty,
        random: Random
    ): List<KillerCage> {
        val assigned = IntArray(81) { -1 }
        val cageCellsList = mutableListOf<MutableList<Int>>()
        val maxSize = when (difficulty) {
            Difficulty.TUTORIAL, Difficulty.EASY -> 3
            Difficulty.MEDIUM, Difficulty.HARD -> 4
            Difficulty.EXPERT, Difficulty.MASTER, Difficulty.EXTREME -> 5
        }
        val order = (0 until 81).shuffled(random)

        for (start in order) {
            if (assigned[start] != -1) continue
            val cageId = cageCellsList.size
            val desiredSize = when {
                maxSize <= 3 -> random.nextInt(2, 4)
                else -> {
                    val roll = random.nextInt(100)
                    when {
                        roll < 35 -> 2
                        roll < 72 -> 3
                        roll < 92 -> 4
                        else -> maxSize
                    }
                }
            }
            val cells = mutableListOf(start)
            val usedDigits = mutableSetOf(solution[start])
            assigned[start] = cageId

            while (cells.size < desiredSize) {
                val frontier = cells.flatMap { orthogonalNeighbors(it) }
                    .distinct()
                    .filter { n -> assigned[n] == -1 && solution[n] !in usedDigits }
                if (frontier.isEmpty()) break
                val next = frontier[random.nextInt(frontier.size)]
                cells.add(next)
                usedDigits.add(solution[next])
                assigned[next] = cageId
            }

            cageCellsList.add(cells)
        }

        // Merge any single-cell orphan cages into an adjacent cage if digits remain distinct
        for (cageId in cageCellsList.indices) {
            val cells = cageCellsList[cageId]
            if (cells.size != 1) continue
            val single = cells.first()
            val digit = solution[single]
            val candidateNeighborCage = orthogonalNeighbors(single)
                .map { assigned[it] }
                .distinct()
                .filter { nId ->
                    nId != cageId &&
                        cageCellsList[nId].size in 1..4 &&
                        cageCellsList[nId].none { solution[it] == digit }
                }
                .minByOrNull { cageCellsList[it].size }

            if (candidateNeighborCage != null) {
                cageCellsList[candidateNeighborCage].add(single)
                assigned[single] = candidateNeighborCage
                cells.clear()
            }
        }

        return cageCellsList
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, cells ->
                val sorted = cells.sorted()
                KillerCage(
                    id = idx,
                    sum = sorted.sumOf { solution[it] },
                    cells = sorted
                )
            }
    }

    private fun buildIntraBoxInequalities(solution: IntArray): List<InequalityEdge> {
        val edges = mutableListOf<InequalityEdge>()
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val idx = BoardUtils.indexOf(r, c)
                // Horizontal neighbor within the same 3x3 box
                if (c % 3 < 2) {
                    val right = BoardUtils.indexOf(r, c + 1)
                    edges.add(
                        InequalityEdge(
                            cellA = idx,
                            cellB = right,
                            aGreaterThanB = solution[idx] > solution[right]
                        )
                    )
                }
                // Vertical neighbor within the same 3x3 box
                if (r % 3 < 2) {
                    val bottom = BoardUtils.indexOf(r + 1, c)
                    edges.add(
                        InequalityEdge(
                            cellA = idx,
                            cellB = bottom,
                            aGreaterThanB = solution[idx] > solution[bottom]
                        )
                    )
                }
            }
        }
        return edges
    }

    private fun selectBalancedClues(
        solution: IntArray,
        clueCount: Int,
        random: Random
    ): IntArray {
        val board = IntArray(81)
        if (clueCount <= 0) return board
        val chosen = (0 until 81).shuffled(random).take(clueCount.coerceAtMost(81))
        for (idx in chosen) {
            board[idx] = solution[idx]
        }
        return board
    }

    private fun orthogonalNeighbors(index: Int): List<Int> {
        val r = BoardUtils.rowOf(index)
        val c = BoardUtils.colOf(index)
        return buildList(4) {
            if (r > 0) add(BoardUtils.indexOf(r - 1, c))
            if (r < 8) add(BoardUtils.indexOf(r + 1, c))
            if (c > 0) add(BoardUtils.indexOf(r, c - 1))
            if (c < 8) add(BoardUtils.indexOf(r, c + 1))
        }
    }
}
