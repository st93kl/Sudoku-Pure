package com.example.engine

data class TechniqueLesson(
    val id: String,
    val title: String,
    val tier: String,
    val modeBadge: String,
    val summary: String,
    val steps: List<String>,
    val miniGrid: List<String>,
    val targetIndex: Int,
    val highlightIndices: Set<Int>,
    val drillQuestion: String,
    val drillOptions: List<String>,
    val drillAnswerIndex: Int
)

object TechniqueCatalog {
    val lessons: List<TechniqueLesson> = listOf(
        TechniqueLesson(
            id = "full_house",
            title = "Full House",
            tier = "Beginner",
            modeBadge = "Classic",
            summary = "When eight cells in a single row, column, or 3×3 box are already filled, the last empty cell takes the missing digit.",
            steps = listOf(
                "Scan rows, columns, and boxes that only have one empty square left.",
                "Count 1 through 9 across the eight filled squares in that unit.",
                "Place the single missing digit into the remaining square."
            ),
            miniGrid = listOf("5", "8", "1", "2", "9", "4", "6", "?", "3"),
            targetIndex = 7,
            highlightIndices = setOf(0, 1, 2, 3, 4, 5, 6, 8),
            drillQuestion = "Which digit belongs in the ? cell?",
            drillOptions = listOf("7", "5", "4", "9"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "naked_single",
            title = "Naked Single",
            tier = "Beginner",
            modeBadge = "Classic",
            summary = "When eight digits already occupy a cell's row, column, and 3×3 box, only one legal digit remains.",
            steps = listOf(
                "Pick an empty cell in a crowded row, column, or 3×3 box.",
                "Count which digits 1–9 already appear in its intersecting peers.",
                "If only one digit is missing, place it immediately."
            ),
            miniGrid = listOf("1", "2", "3", "4", "?", "6", "7", "8", "9"),
            targetIndex = 4,
            highlightIndices = setOf(0, 1, 2, 3, 5, 6, 7, 8),
            drillQuestion = "Which digit is missing from the peers?",
            drillOptions = listOf("3", "5", "6", "8"),
            drillAnswerIndex = 1
        ),
        TechniqueLesson(
            id = "hidden_single",
            title = "Hidden Single",
            tier = "Beginner",
            modeBadge = "Classic",
            summary = "Even if a cell has several notes, a digit may only have one possible square left inside its box, row, or column.",
            steps = listOf(
                "Choose a frequent digit (e.g., 7) and scan rows and columns that pass through a 3×3 box.",
                "Cross out any squares in that box already seen by that digit.",
                "If only a single square survives, that digit belongs there."
            ),
            miniGrid = listOf("·", "·", "7", "·", "×", "×", "·", "×", "×"),
            targetIndex = 2,
            highlightIndices = setOf(4, 5, 7, 8),
            drillQuestion = "If 7 is blocked from every other cell in the box, what should you do?",
            drillOptions = listOf("Place 7 in the last open cell", "Remove 7 from the box", "Wait for more givens", "Mark all cells with 7"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "pointing_pair",
            title = "Pointing Pair",
            tier = "Intermediate",
            modeBadge = "Classic",
            summary = "When all notes for a digit inside a 3×3 box lie along one single row or column, that digit cannot appear elsewhere on that line.",
            steps = listOf(
                "Use Pencil Notes to mark candidates inside a 3×3 box.",
                "Spot a digit that appears only in two or three cells aligned in the same row or column.",
                "Erase that digit from all other cells in that row or column outside the box."
            ),
            miniGrid = listOf("4", "4", "·", "·", "·", "·", "·", "·", "·"),
            targetIndex = 0,
            highlightIndices = setOf(0, 1),
            drillQuestion = "4 only appears in the top row of this box. Where is 4 eliminated?",
            drillOptions = listOf("Rest of the top row outside the box", "Rest of this 3×3 box", "Bottom row of the box", "Nowhere"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "naked_pair",
            title = "Naked Pair",
            tier = "Intermediate",
            modeBadge = "Classic",
            summary = "Two cells in the same row, column, or box sharing the exact same two candidates lock those digits away from every other cell in that unit.",
            steps = listOf(
                "Look for two cells in a unit whose pencil marks are both identical pairs, such as {3, 8}.",
                "Since 3 and 8 must fill those two squares, remove 3 and 8 from all peer notes in that unit.",
                "Watch for newly revealed singles!"
            ),
            miniGrid = listOf("38", "·", "38", "·", "5", "·", "·", "·", "9"),
            targetIndex = 0,
            highlightIndices = setOf(0, 2),
            drillQuestion = "With {3, 8} locked in two cells of a row, what is removed from peers in that row?",
            drillOptions = listOf("3 and 8", "5 and 9", "Only 3", "Nothing"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "box_line_reduction",
            title = "Box/Line Reduction",
            tier = "Intermediate",
            modeBadge = "Classic",
            summary = "When every candidate for a digit in a row or column falls inside one 3×3 box, that digit cannot appear elsewhere in that box.",
            steps = listOf(
                "Pick a digit and scan a row or column for its pencil marks.",
                "Check if all of those marks sit inside the same 3×3 box.",
                "Remove that digit from all other cells in that 3×3 box."
            ),
            miniGrid = listOf("2", "2", "·", "×", "×", "×", "×", "×", "×"),
            targetIndex = 0,
            highlightIndices = setOf(0, 1, 3, 4, 5, 6, 7, 8),
            drillQuestion = "All 2s in the top row sit inside this box. Where is 2 eliminated?",
            drillOptions = listOf("Other cells in this 3×3 box", "Other cells in the top row", "Only the center cell", "Nowhere"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "hidden_pair",
            title = "Hidden Pair",
            tier = "Intermediate",
            modeBadge = "Classic",
            summary = "When two digits appear as candidates in only the same two cells of a unit, all other candidates in those two cells can be removed.",
            steps = listOf(
                "Scan a row, column, or box for two digits that each appear in only two cells.",
                "Verify that both digits occupy the exact same two cells.",
                "Erase every other pencil note from those two cells."
            ),
            miniGrid = listOf("27", "·", "·", "·", "27", "·", "·", "·", "·"),
            targetIndex = 0,
            highlightIndices = setOf(0, 4),
            drillQuestion = "2 and 7 only appear in these two cells of the box. What happens to other notes inside them?",
            drillOptions = listOf("Erase all other notes in those two cells", "Erase 2 and 7 from those two cells", "Place 2 in both cells", "Clear the whole box"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "x_wing",
            title = "X-Wing",
            tier = "Advanced",
            modeBadge = "Classic",
            summary = "When a digit can only sit in the exact same two columns across two different rows, those four corners eliminate the digit from the rest of both columns.",
            steps = listOf(
                "Find two rows where a digit appears as a candidate in only two columns.",
                "Check if those two columns align vertically to form a rectangle.",
                "Eliminate that digit from all other cells in those two columns."
            ),
            miniGrid = listOf("6", "·", "6", "·", "·", "·", "6", "·", "6"),
            targetIndex = 0,
            highlightIndices = setOf(0, 2, 6, 8),
            drillQuestion = "6 forms an X-Wing rectangle across two rows. Where is 6 eliminated?",
            drillOptions = listOf("Other cells in those two columns", "Only the four corners", "The center cell", "All 9 boxes"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "y_wing",
            title = "Y-Wing",
            tier = "Advanced",
            modeBadge = "Classic",
            summary = "A pivot cell with candidates {A, B} linked to pincers {A, C} and {B, C} forces C into one of the pincers, eliminating C from shared peers.",
            steps = listOf(
                "Find a bi-value pivot cell {A, B} that sees two bi-value pincers {A, C} and {B, C}.",
                "Notice that whichever digit the pivot takes, one pincer must become C.",
                "Remove candidate C from any cell that sees both pincers."
            ),
            miniGrid = listOf("12", "·", "13", "·", "·", "·", "23", "·", "×"),
            targetIndex = 0,
            highlightIndices = setOf(2, 6, 8),
            drillQuestion = "Pivot {1, 2} sees pincers {1, 3} and {2, 3}. Which candidate is eliminated from shared peers?",
            drillOptions = listOf("1", "2", "3", "1 and 2"),
            drillAnswerIndex = 2
        ),
        TechniqueLesson(
            id = "swordfish",
            title = "Swordfish",
            tier = "Advanced",
            modeBadge = "Classic",
            summary = "Three rows where a digit's candidates sit within the exact same three columns eliminate that digit from all other rows in those columns.",
            steps = listOf(
                "Find three rows where a candidate digit appears in two or three cells.",
                "Check that all those candidates align into the same three columns.",
                "Remove that digit from all other cells in those three columns."
            ),
            miniGrid = listOf("4", "4", "·", "·", "4", "4", "4", "·", "4"),
            targetIndex = 0,
            highlightIndices = setOf(0, 1, 4, 5, 6, 8),
            drillQuestion = "4 aligns across three rows in the same three columns. Where is 4 eliminated?",
            drillOptions = listOf("Other rows in those three columns", "Only the marked cells", "Adjacent boxes only", "Nowhere"),
            drillAnswerIndex = 0
        ),
        TechniqueLesson(
            id = "killer_rule_45",
            title = "Rule of 45 & Cages",
            tier = "Killer",
            modeBadge = "Killer",
            summary = "Every complete row, column, and 3×3 box always sums to 45. Compare cage sums inside a box to deduce overhanging cells.",
            steps = listOf(
                "Remember: 1 + 2 + 3 + 4 + 5 + 6 + 7 + 8 + 9 = 45.",
                "Look for 2-cell cages with unique combinations: 3 = {1,2}, 4 = {1,3}, 16 = {7,9}, 17 = {8,9}.",
                "When all cells in a cage except one are filled, subtract the filled sum from the cage total."
            ),
            miniGrid = listOf("17", "8", "9", "3", "1", "2", "·", "·", "·"),
            targetIndex = 2,
            highlightIndices = setOf(0, 1, 2),
            drillQuestion = "A 2-cell Killer cage has a target sum of 17. Which two digits must it contain?",
            drillOptions = listOf("7 and 9", "8 and 9", "6 and 9", "7 and 8"),
            drillAnswerIndex = 1
        ),
        TechniqueLesson(
            id = "killer_innies_outies",
            title = "Innies & Outies",
            tier = "Killer",
            modeBadge = "Killer",
            summary = "Use the Rule of 45 to find a single cell sticking into or out of a 3×3 box, row, or column.",
            steps = listOf(
                "Add the totals of all cages that sit completely inside a 3×3 box plus one overhanging cage.",
                "Subtract 45 from that total to get the exact value of the single outie cell.",
                "For an innie, subtract the inner cages' sum from 45 to solve the single remaining cell."
            ),
            miniGrid = listOf("12", "·", "·", "15", "·", "·", "22", "·", "4"),
            targetIndex = 8,
            highlightIndices = setOf(0, 3, 6),
            drillQuestion = "Cages inside a box plus one overhanging cell sum to 49. What is the outie cell?",
            drillOptions = listOf("3", "4", "5", "9"),
            drillAnswerIndex = 1
        ),
        TechniqueLesson(
            id = "greater_than_chains",
            title = "Inequality Chains",
            tier = "Greater Than",
            modeBadge = "Greater",
            summary = "Follow chains of > and < arrows inside each 3×3 box to identify extreme highs (9), extreme lows (1), and narrow candidate ranges.",
            steps = listOf(
                "A square that is greater than all its neighbors in a box is a strong candidate for 9.",
                "A square that is less than all its neighbors is a strong candidate for 1.",
                "A chain of four cells A > B > C > D forces A ≥ 4 and D ≤ 6 before any digits are placed!"
            ),
            miniGrid = listOf("9", ">", "7", "∨", "·", "∨", "5", ">", "2"),
            targetIndex = 0,
            highlightIndices = setOf(0, 2, 6, 8),
            drillQuestion = "In a chain A > B > C > D, what is the minimum possible digit for A?",
            drillOptions = listOf("1", "3", "4", "6"),
            drillAnswerIndex = 2
        ),
        TechniqueLesson(
            id = "greater_than_bounds",
            title = "Mid-Chain Bounds",
            tier = "Greater Than",
            modeBadge = "Greater",
            summary = "In any inequality chain A > B > C, inner cells cannot hold extreme digits 1 or 9, which quickly narrows pencil notes.",
            steps = listOf(
                "Count how many cells sit below a cell in a chain to find its minimum possible digit.",
                "Count how many cells sit above a cell in a chain to find its maximum possible digit.",
                "Remove impossible low or high candidates before solving the box."
            ),
            miniGrid = listOf("7", ">", "5", "·", "∨", "·", "·", "3", "·"),
            targetIndex = 2,
            highlightIndices = setOf(0, 2, 7),
            drillQuestion = "In A > B > C, which digits can NEVER go in the middle cell B?",
            drillOptions = listOf("1 and 9", "2 and 8", "4 and 5", "3 and 7"),
            drillAnswerIndex = 0
        )
    )

    val filterTiers: List<String> = listOf(
        "All", "Beginner", "Intermediate", "Advanced", "Killer", "Greater Than"
    )

    fun lessonIdForHint(techniqueName: String): String? = when {
        techniqueName.startsWith("Hidden Single") -> "hidden_single"
        techniqueName == "Naked Single" -> "naked_single"
        techniqueName == "Pointing Pair" -> "pointing_pair"
        techniqueName == "Naked Pair" -> "naked_pair"
        techniqueName == "Killer Cage Sum" -> "killer_rule_45"
        techniqueName == "Inequality Squeeze" -> "greater_than_chains"
        else -> null
    }

    fun killerCombinations(cageSize: Int, targetSum: Int): List<List<Int>> {
        if (cageSize !in 2..4) return emptyList()
        val results = mutableListOf<List<Int>>()
        fun backtrack(start: Int, remainingSum: Int, current: MutableList<Int>) {
            if (current.size == cageSize) {
                if (remainingSum == 0) results.add(current.toList())
                return
            }
            val slotsLeft = cageSize - current.size
            for (d in start..9) {
                if (d > remainingSum) break
                val minPossible = (0 until slotsLeft).sumOf { d + it }
                val maxPossible = (0 until slotsLeft).sumOf { 9 - it }
                if (remainingSum < minPossible || remainingSum > maxPossible) continue
                current.add(d)
                backtrack(d + 1, remainingSum - d, current)
                current.removeAt(current.lastIndex)
            }
        }
        backtrack(1, targetSum, mutableListOf())
        return results
    }
}
