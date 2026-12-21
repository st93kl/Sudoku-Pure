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
    val highlightIndices: Set<Int>
)

object TechniqueCatalog {
    val lessons: List<TechniqueLesson> = listOf(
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
            highlightIndices = setOf(0, 1, 2, 3, 5, 6, 7, 8)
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
            highlightIndices = setOf(4, 5, 7, 8)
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
            highlightIndices = setOf(0, 1)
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
            highlightIndices = setOf(0, 2)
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
            highlightIndices = setOf(0, 2, 6, 8)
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
            highlightIndices = setOf(0, 1, 2)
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
            highlightIndices = setOf(0, 2, 6, 8)
        )
    )
}
