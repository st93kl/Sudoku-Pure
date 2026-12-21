package com.example.engine

enum class GameMode(
    val displayName: String,
    val shortName: String,
    val subtitle: String
) {
    CLASSIC(
        displayName = "Classic",
        shortName = "Classic",
        subtitle = "Pure 9×9 deduction with unique solutions"
    ),
    KILLER(
        displayName = "Killer",
        shortName = "Killer",
        subtitle = "Dotted cages with exact target sums"
    ),
    GREATER_THAN(
        displayName = "Greater Than",
        shortName = "Greater",
        subtitle = "Inequality markers between adjacent cells"
    );

    companion object {
        fun fromName(name: String?): GameMode =
            entries.firstOrNull { it.name == name } ?: CLASSIC
    }
}

enum class Difficulty(
    val displayName: String,
    val level: Int,
    val classicClues: Int,
    val killerClues: Int,
    val greaterThanClues: Int,
    val techniqueNote: String
) {
    TUTORIAL(
        displayName = "Tutorial",
        level = 1,
        classicClues = 48,
        killerClues = 30,
        greaterThanClues = 26,
        techniqueNote = "Direct singles"
    ),
    EASY(
        displayName = "Easy",
        level = 2,
        classicClues = 41,
        killerClues = 20,
        greaterThanClues = 18,
        techniqueNote = "Naked & hidden singles"
    ),
    MEDIUM(
        displayName = "Medium",
        level = 3,
        classicClues = 34,
        killerClues = 12,
        greaterThanClues = 10,
        techniqueNote = "Box-line scanning"
    ),
    HARD(
        displayName = "Hard",
        level = 4,
        classicClues = 29,
        killerClues = 6,
        greaterThanClues = 5,
        techniqueNote = "Pointing pairs & subsets"
    ),
    EXPERT(
        displayName = "Expert",
        level = 5,
        classicClues = 26,
        killerClues = 2,
        greaterThanClues = 2,
        techniqueNote = "Naked & hidden pairs"
    ),
    MASTER(
        displayName = "Master",
        level = 6,
        classicClues = 24,
        killerClues = 0,
        greaterThanClues = 0,
        techniqueNote = "Deep candidate chains"
    ),
    EXTREME(
        displayName = "Extreme",
        level = 7,
        classicClues = 22,
        killerClues = 0,
        greaterThanClues = 0,
        techniqueNote = "Minimal givens mastery"
    );

    companion object {
        fun fromName(name: String?): Difficulty =
            entries.firstOrNull { it.name == name } ?: EASY
    }
}

enum class GridStyle(val displayName: String) {
    SQUARE("Classic Square"),
    CIRCLE("Soft Circle");

    companion object {
        fun fromName(name: String?): GridStyle =
            entries.firstOrNull { it.name == name } ?: SQUARE
    }
}

data class KillerCage(
    val id: Int,
    val sum: Int,
    val cells: List<Int>
) {
    val anchorCell: Int = cells.minOrNull() ?: 0
}

/**
 * Inequality between two orthogonal adjacent cells inside the same 3x3 box.
 * cellA is always the left (for horizontal) or top (for vertical) cell.
 * aGreaterThanB == true means board[cellA] > board[cellB].
 */
data class InequalityEdge(
    val cellA: Int,
    val cellB: Int,
    val aGreaterThanB: Boolean
) {
    val isHorizontal: Boolean
        get() = (cellB - cellA) == 1
}

data class SudokuPuzzle(
    val mode: GameMode,
    val difficulty: Difficulty,
    val initialBoard: IntArray,
    val solutionBoard: IntArray,
    val cages: List<KillerCage> = emptyList(),
    val inequalities: List<InequalityEdge> = emptyList(),
    val dailyDateKey: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SudokuPuzzle) return false
        return mode == other.mode &&
            difficulty == other.difficulty &&
            initialBoard.contentEquals(other.initialBoard) &&
            solutionBoard.contentEquals(other.solutionBoard) &&
            cages == other.cages &&
            inequalities == other.inequalities &&
            dailyDateKey == other.dailyDateKey
    }

    override fun hashCode(): Int {
        var result = mode.hashCode()
        result = 31 * result + difficulty.hashCode()
        result = 31 * result + initialBoard.contentHashCode()
        result = 31 * result + solutionBoard.contentHashCode()
        result = 31 * result + cages.hashCode()
        result = 31 * result + inequalities.hashCode()
        result = 31 * result + (dailyDateKey?.hashCode() ?: 0)
        return result
    }
}

data class SudokuHint(
    val techniqueName: String,
    val stepOneTitle: String,
    val stepOneExplanation: String,
    val stepTwoExplanation: String,
    val targetCell: Int,
    val suggestedDigit: Int,
    val eliminateCandidates: Map<Int, Set<Int>> = emptyMap(),
    val focusCells: Set<Int> = emptySet(),
    val isErrorFix: Boolean = false
)

object BoardUtils {
    fun rowOf(index: Int): Int = index / 9
    fun colOf(index: Int): Int = index % 9
    fun boxOf(index: Int): Int = (index / 27) * 3 + (index % 9) / 3
    fun indexOf(row: Int, col: Int): Int = row * 9 + col

    fun peersOf(index: Int): Set<Int> {
        val r = rowOf(index)
        val c = colOf(index)
        val br = (r / 3) * 3
        val bc = (c / 3) * 3
        val peers = LinkedHashSet<Int>(20)
        for (i in 0 until 9) {
            peers.add(indexOf(r, i))
            peers.add(indexOf(i, c))
        }
        for (dr in 0 until 3) {
            for (dc in 0 until 3) {
                peers.add(indexOf(br + dr, bc + dc))
            }
        }
        peers.remove(index)
        return peers
    }

    fun rowCells(row: Int): List<Int> = List(9) { indexOf(row, it) }
    fun colCells(col: Int): List<Int> = List(9) { indexOf(it, col) }
    fun boxCells(box: Int): List<Int> {
        val br = (box / 3) * 3
        val bc = (box % 3) * 3
        return buildList(9) {
            for (dr in 0 until 3) {
                for (dc in 0 until 3) {
                    add(indexOf(br + dr, bc + dc))
                }
            }
        }
    }

    fun cellLabel(index: Int): String = "R${rowOf(index) + 1}C${colOf(index) + 1}"

    fun serializeBoard(board: IntArray): String = board.joinToString("")

    fun deserializeBoard(raw: String): IntArray {
        val result = IntArray(81)
        for (i in 0 until minOf(81, raw.length)) {
            result[i] = raw[i].digitToIntOrNull() ?: 0
        }
        return result
    }

    fun serializeNotes(notes: List<Set<Int>>): String =
        notes.joinToString(",") { set -> set.sorted().joinToString("") }

    fun deserializeNotes(raw: String): List<Set<Int>> {
        if (raw.isBlank()) return List(81) { emptySet() }
        val parts = raw.split(",")
        return List(81) { idx ->
            val token = parts.getOrNull(idx).orEmpty()
            token.mapNotNull { it.digitToIntOrNull() }.filter { it in 1..9 }.toSet()
        }
    }

    fun serializeCages(cages: List<KillerCage>): String =
        cages.joinToString(";") { cage ->
            "${cage.id}:${cage.sum}:${cage.cells.joinToString(",")}"
        }

    fun deserializeCages(raw: String): List<KillerCage> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 3) return@mapNotNull null
            val id = parts[0].toIntOrNull() ?: return@mapNotNull null
            val sum = parts[1].toIntOrNull() ?: return@mapNotNull null
            val cells = parts[2].split(",").mapNotNull { it.toIntOrNull() }
            if (cells.isEmpty()) null else KillerCage(id = id, sum = sum, cells = cells)
        }
    }

    fun serializeInequalities(edges: List<InequalityEdge>): String =
        edges.joinToString(";") { edge ->
            "${edge.cellA}:${edge.cellB}:${if (edge.aGreaterThanB) 1 else 0}"
        }

    fun deserializeInequalities(raw: String): List<InequalityEdge> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 3) return@mapNotNull null
            val a = parts[0].toIntOrNull() ?: return@mapNotNull null
            val b = parts[1].toIntOrNull() ?: return@mapNotNull null
            val gt = parts[2] == "1"
            InequalityEdge(cellA = a, cellB = b, aGreaterThanB = gt)
        }
    }
}
