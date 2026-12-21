package com.example.engine

object SudokuHintEngine {

    fun computeCandidates(
        board: IntArray,
        mode: GameMode,
        cages: List<KillerCage>,
        inequalities: List<InequalityEdge>
    ): Array<Set<Int>> {
        val cageByCell = HashMap<Int, KillerCage>(81)
        for (cage in cages) {
            for (c in cage.cells) cageByCell[c] = cage
        }

        val edgesByCell = HashMap<Int, MutableList<InequalityEdge>>()
        for (edge in inequalities) {
            edgesByCell.getOrPut(edge.cellA) { mutableListOf() }.add(edge)
            edgesByCell.getOrPut(edge.cellB) { mutableListOf() }.add(edge)
        }

        return Array(81) { idx ->
            if (board[idx] != 0) {
                emptySet()
            } else {
                val used = BooleanArray(10)
                for (peer in BoardUtils.peersOf(idx)) {
                    val v = board[peer]
                    if (v in 1..9) used[v] = true
                }

                // Killer cage duplicate & sum constraints
                var minAllowed = 1
                var maxAllowed = 9
                if (mode == GameMode.KILLER) {
                    val cage = cageByCell[idx]
                    if (cage != null) {
                        var filledSum = 0
                        var emptyCount = 0
                        for (c in cage.cells) {
                            val v = board[c]
                            if (v in 1..9) {
                                used[v] = true
                                filledSum += v
                            } else {
                                emptyCount++
                            }
                        }
                        val remaining = cage.sum - filledSum
                        if (emptyCount == 1) {
                            minAllowed = remaining
                            maxAllowed = remaining
                        } else if (emptyCount > 1) {
                            val minOther = (emptyCount - 1) * emptyCount / 2
                            val maxOther = (emptyCount - 1) * (19 - emptyCount) / 2
                            minAllowed = maxOf(minAllowed, remaining - maxOther)
                            maxAllowed = minOf(maxAllowed, remaining - minOther)
                        }
                    }
                }

                // Greater-than adjacent filled cell constraints
                if (mode == GameMode.GREATER_THAN) {
                    val edges = edgesByCell[idx].orEmpty()
                    for (edge in edges) {
                        if (edge.cellA == idx) {
                            val other = board[edge.cellB]
                            if (other != 0) {
                                if (edge.aGreaterThanB) {
                                    minAllowed = maxOf(minAllowed, other + 1)
                                } else {
                                    maxAllowed = minOf(maxAllowed, other - 1)
                                }
                            } else {
                                // Even if empty, a > b means a >= 2; a < b means a <= 8
                                if (edge.aGreaterThanB) {
                                    minAllowed = maxOf(minAllowed, 2)
                                } else {
                                    maxAllowed = minOf(maxAllowed, 8)
                                }
                            }
                        } else {
                            val other = board[edge.cellA]
                            if (other != 0) {
                                if (edge.aGreaterThanB) {
                                    maxAllowed = minOf(maxAllowed, other - 1)
                                } else {
                                    minAllowed = maxOf(minAllowed, other + 1)
                                }
                            } else {
                                if (edge.aGreaterThanB) {
                                    maxAllowed = minOf(maxAllowed, 8)
                                } else {
                                    minAllowed = maxOf(minAllowed, 2)
                                }
                            }
                        }
                    }
                }

                buildSet {
                    for (d in 1..9) {
                        if (!used[d] && d in minAllowed..maxAllowed) add(d)
                    }
                }
            }
        }
    }

    fun findNextHint(
        board: IntArray,
        solution: IntArray,
        notes: List<Set<Int>>,
        mode: GameMode,
        cages: List<KillerCage>,
        inequalities: List<InequalityEdge>
    ): SudokuHint? {
        // 1. Check for wrong user entries first
        for (i in 0 until 81) {
            if (board[i] != 0 && board[i] != solution[i]) {
                val conflictingPeers = BoardUtils.peersOf(i).filter { board[it] == board[i] }.toSet()
                return SudokuHint(
                    techniqueName = "Conflict Check",
                    stepOneTitle = "Check ${BoardUtils.cellLabel(i)}",
                    stepOneExplanation = "The digit ${board[i]} in ${BoardUtils.cellLabel(i)} does not fit the valid solution and blocks future deductions.",
                    stepTwoExplanation = "Replace ${board[i]} in ${BoardUtils.cellLabel(i)} with ${solution[i]} to get back on track.",
                    targetCell = i,
                    suggestedDigit = solution[i],
                    focusCells = conflictingPeers,
                    isErrorFix = true
                )
            }
        }

        val candidates = computeCandidates(board, mode, cages, inequalities)

        // 2. Killer Cage Last Empty Cell Deduction
        if (mode == GameMode.KILLER) {
            for (cage in cages) {
                val emptyCells = cage.cells.filter { board[it] == 0 }
                if (emptyCells.size == 1) {
                    val target = emptyCells.first()
                    val currentSum = cage.cells.sumOf { board[it] }
                    val needed = cage.sum - currentSum
                    if (needed in 1..9) {
                        val filledPeers = cage.cells.filter { it != target }.toSet()
                        return SudokuHint(
                            techniqueName = "Killer Cage Sum",
                            stepOneTitle = "Inspect Cage (${cage.sum})",
                            stepOneExplanation = "This cage totals ${cage.sum} and already adds up to $currentSum across its filled cells, leaving only ${BoardUtils.cellLabel(target)} empty.",
                            stepTwoExplanation = "Subtracting $currentSum from ${cage.sum} leaves $needed. Place $needed in ${BoardUtils.cellLabel(target)}.",
                            targetCell = target,
                            suggestedDigit = needed,
                            focusCells = filledPeers
                        )
                    }
                }
            }
        }

        // 3. Greater-Than Direct Squeeze Deduction
        if (mode == GameMode.GREATER_THAN) {
            for (i in 0 until 81) {
                if (board[i] != 0) continue
                val cands = candidates[i]
                if (cands.size == 1) {
                    val digit = cands.first()
                    val classicUsed = BoardUtils.peersOf(i).map { board[it] }.filter { it != 0 }.toSet()
                    if ((1..9).count { it !in classicUsed } > 1) {
                        val adjEdges = inequalities.filter { it.cellA == i || it.cellB == i }
                        val neighborCells = adjEdges.map { if (it.cellA == i) it.cellB else it.cellA }.toSet()
                        return SudokuHint(
                            techniqueName = "Inequality Squeeze",
                            stepOneTitle = "Follow Signs at ${BoardUtils.cellLabel(i)}",
                            stepOneExplanation = "Look at the inequality signs touching ${BoardUtils.cellLabel(i)} together with its row, column, and box digits. Only one number satisfies every sign.",
                            stepTwoExplanation = "Every other candidate violates either an inequality sign or a peer digit, forcing $digit into ${BoardUtils.cellLabel(i)}.",
                            targetCell = i,
                            suggestedDigit = digit,
                            focusCells = neighborCells
                        )
                    }
                }
            }
        }

        // 4. Naked Single
        for (i in 0 until 81) {
            if (board[i] == 0 && candidates[i].size == 1) {
                val digit = candidates[i].first()
                val eliminators = BoardUtils.peersOf(i).filter { board[it] != 0 }.toSet()
                return SudokuHint(
                    techniqueName = "Naked Single",
                    stepOneTitle = "Focus on ${BoardUtils.cellLabel(i)}",
                    stepOneExplanation = "Check every digit already placed in Row ${BoardUtils.rowOf(i) + 1}, Column ${BoardUtils.colOf(i) + 1}, and Box ${BoardUtils.boxOf(i) + 1}. Eight digits are already eliminated for ${BoardUtils.cellLabel(i)}.",
                    stepTwoExplanation = "The only remaining candidate for ${BoardUtils.cellLabel(i)} is $digit. Place $digit there.",
                    targetCell = i,
                    suggestedDigit = digit,
                    focusCells = eliminators
                )
            }
        }

        // 5. Hidden Single (Box, Row, Column)
        findHiddenSingle(board, candidates)?.let { return it }

        // 6. Pointing Pair / Box-Line Reduction (if it eliminates user notes or simplifies)
        findPointingPair(board, candidates, notes)?.let { return it }

        // 7. Naked Pair (if it eliminates user notes)
        findNakedPair(board, candidates, notes)?.let { return it }

        // 8. Guided deduction for advanced boards (most constrained empty cell)
        val bestEmpty = (0 until 81)
            .filter { board[it] == 0 }
            .minByOrNull { candidates[it].size.takeIf { s -> s > 0 } ?: 10 }
            ?: return null

        val digit = solution[bestEmpty]
        val contextPeers = BoardUtils.peersOf(bestEmpty).filter { board[it] != 0 }.toSet()
        val candsText = candidates[bestEmpty].sorted().joinToString(", ")
        return SudokuHint(
            techniqueName = "Guided Deduction",
            stepOneTitle = "Narrow Down ${BoardUtils.cellLabel(bestEmpty)}",
            stepOneExplanation = "Cell ${BoardUtils.cellLabel(bestEmpty)} is one of the tightest spots on the board with candidates {$candsText}. Trace how each candidate interacts with its peers.",
            stepTwoExplanation = "Only $digit leads to a valid completion of the grid. Place $digit in ${BoardUtils.cellLabel(bestEmpty)}.",
            targetCell = bestEmpty,
            suggestedDigit = digit,
            focusCells = contextPeers
        )
    }

    private fun findHiddenSingle(
        board: IntArray,
        candidates: Array<Set<Int>>
    ): SudokuHint? {
        // Boxes first (most intuitive for humans)
        for (box in 0 until 9) {
            val cells = BoardUtils.boxCells(box)
            for (d in 1..9) {
                val spots = cells.filter { board[it] == 0 && d in candidates[it] }
                if (spots.size == 1) {
                    val target = spots.first()
                    val blockers = cells.flatMap { c ->
                        if (c == target || board[c] != 0) emptyList()
                        else BoardUtils.peersOf(c).filter { board[it] == d }
                    }.toSet()
                    return SudokuHint(
                        techniqueName = "Hidden Single (Box)",
                        stepOneTitle = "Scan Box ${box + 1} for $d",
                        stepOneExplanation = "Look at every empty square inside Box ${box + 1}. Existing ${d}s in neighboring rows and columns block all other squares.",
                        stepTwoExplanation = "${BoardUtils.cellLabel(target)} is the only square in Box ${box + 1} that can hold $d.",
                        targetCell = target,
                        suggestedDigit = d,
                        focusCells = blockers + cells.filter { it != target && board[it] == 0 }
                    )
                }
            }
        }

        // Rows
        for (row in 0 until 9) {
            val cells = BoardUtils.rowCells(row)
            for (d in 1..9) {
                val spots = cells.filter { board[it] == 0 && d in candidates[it] }
                if (spots.size == 1) {
                    val target = spots.first()
                    val blockers = cells.flatMap { c ->
                        if (c == target || board[c] != 0) emptyList()
                        else BoardUtils.peersOf(c).filter { board[it] == d }
                    }.toSet()
                    return SudokuHint(
                        techniqueName = "Hidden Single (Row)",
                        stepOneTitle = "Scan Row ${row + 1} for $d",
                        stepOneExplanation = "Trace where the digit $d can legally sit across Row ${row + 1}. Columns and boxes rule out every square except one.",
                        stepTwoExplanation = "Only ${BoardUtils.cellLabel(target)} can contain $d in Row ${row + 1}.",
                        targetCell = target,
                        suggestedDigit = d,
                        focusCells = blockers
                    )
                }
            }
        }

        // Columns
        for (col in 0 until 9) {
            val cells = BoardUtils.colCells(col)
            for (d in 1..9) {
                val spots = cells.filter { board[it] == 0 && d in candidates[it] }
                if (spots.size == 1) {
                    val target = spots.first()
                    val blockers = cells.flatMap { c ->
                        if (c == target || board[c] != 0) emptyList()
                        else BoardUtils.peersOf(c).filter { board[it] == d }
                    }.toSet()
                    return SudokuHint(
                        techniqueName = "Hidden Single (Column)",
                        stepOneTitle = "Scan Column ${col + 1} for $d",
                        stepOneExplanation = "Check every empty square down Column ${col + 1} for digit $d. Rows and boxes eliminate all but one spot.",
                        stepTwoExplanation = "${BoardUtils.cellLabel(target)} is the only valid square for $d in Column ${col + 1}.",
                        targetCell = target,
                        suggestedDigit = d,
                        focusCells = blockers
                    )
                }
            }
        }

        return null
    }

    private fun findPointingPair(
        board: IntArray,
        candidates: Array<Set<Int>>,
        notes: List<Set<Int>>
    ): SudokuHint? {
        for (box in 0 until 9) {
            val boxCells = BoardUtils.boxCells(box)
            for (d in 1..9) {
                val spots = boxCells.filter { board[it] == 0 && d in candidates[it] }
                if (spots.size !in 2..3) continue

                val rows = spots.map { BoardUtils.rowOf(it) }.distinct()
                if (rows.size == 1) {
                    val r = rows.first()
                    val affected = BoardUtils.rowCells(r)
                        .filter { it !in spots && board[it] == 0 && d in notes[it] }
                    if (affected.isNotEmpty()) {
                        return SudokuHint(
                            techniqueName = "Pointing Pair",
                            stepOneTitle = "Locked $d in Box ${box + 1}",
                            stepOneExplanation = "Inside Box ${box + 1}, digit $d can only appear in Row ${r + 1}. That locks $d out of the rest of Row ${r + 1}.",
                            stepTwoExplanation = "Remove note $d from ${affected.joinToString { BoardUtils.cellLabel(it) }}.",
                            targetCell = affected.first(),
                            suggestedDigit = 0,
                            eliminateCandidates = affected.associateWith { setOf(d) },
                            focusCells = spots.toSet()
                        )
                    }
                }

                val cols = spots.map { BoardUtils.colOf(it) }.distinct()
                if (cols.size == 1) {
                    val c = cols.first()
                    val affected = BoardUtils.colCells(c)
                        .filter { it !in spots && board[it] == 0 && d in notes[it] }
                    if (affected.isNotEmpty()) {
                        return SudokuHint(
                            techniqueName = "Pointing Pair",
                            stepOneTitle = "Locked $d in Box ${box + 1}",
                            stepOneExplanation = "Inside Box ${box + 1}, digit $d is restricted to Column ${c + 1}, eliminating $d from the rest of Column ${c + 1}.",
                            stepTwoExplanation = "Remove note $d from ${affected.joinToString { BoardUtils.cellLabel(it) }}.",
                            targetCell = affected.first(),
                            suggestedDigit = 0,
                            eliminateCandidates = affected.associateWith { setOf(d) },
                            focusCells = spots.toSet()
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findNakedPair(
        board: IntArray,
        candidates: Array<Set<Int>>,
        notes: List<Set<Int>>
    ): SudokuHint? {
        val units = buildList {
            for (i in 0 until 9) {
                add("Row ${i + 1}" to BoardUtils.rowCells(i))
                add("Column ${i + 1}" to BoardUtils.colCells(i))
                add("Box ${i + 1}" to BoardUtils.boxCells(i))
            }
        }

        for ((unitName, unitCells) in units) {
            val pairCells = unitCells.filter { board[it] == 0 && candidates[it].size == 2 }
            for (a in 0 until pairCells.size) {
                for (b in a + 1 until pairCells.size) {
                    val c1 = pairCells[a]
                    val c2 = pairCells[b]
                    if (candidates[c1] == candidates[c2]) {
                        val pair = candidates[c1]
                        val affected = unitCells.filter { cell ->
                            cell != c1 && cell != c2 && board[cell] == 0 && notes[cell].any { it in pair }
                        }
                        if (affected.isNotEmpty()) {
                            val pairText = pair.sorted().joinToString(" & ")
                            return SudokuHint(
                                techniqueName = "Naked Pair",
                                stepOneTitle = "Pair {$pairText} in $unitName",
                                stepOneExplanation = "${BoardUtils.cellLabel(c1)} and ${BoardUtils.cellLabel(c2)} can only hold $pairText, so no other square in $unitName can take either digit.",
                                stepTwoExplanation = "Eliminate $pairText from the notes of ${affected.joinToString { BoardUtils.cellLabel(it) }}.",
                                targetCell = affected.first(),
                                suggestedDigit = 0,
                                eliminateCandidates = affected.associateWith { pair },
                                focusCells = setOf(c1, c2)
                            )
                        }
                    }
                }
            }
        }
        return null
    }
}
