package com.wordconquest.game

import kotlin.math.abs
import kotlin.math.floor

/**
 * Pure game logic — no Android UI dependencies (except through TerritoryMap).
 * Matches the web version's game rules.
 */
object GameEngine {

    // ===== Grid generation =====

    /**
     * Generate a random grid from [letterBag].
     * Tries to avoid adjacent duplicate letters (up to 20 attempts).
     */
    fun generateGrid(size: Int, letterBag: String = LETTER_BAG): Array<Array<String>> {
        val grid = Array(size) { Array(size) { "" } }
        for (r in 0 until size) {
            for (c in 0 until size) {
                var letter: String
                var attempts = 0
                do {
                    letter = letterBag[letterBag.indices.random()].toString()
                    attempts++
                } while (attempts < 20 && hasAdjacentDuplicate(grid, r, c, letter, size))
                grid[r][c] = letter
            }
        }
        return grid
    }

    private fun hasAdjacentDuplicate(grid: Array<Array<String>>, r: Int, c: Int, letter: String, size: Int): Boolean {
        val neighbors = listOf(-1 to -1, -1 to 0, -1 to 1, 0 to -1)
        for ((dr, dc) in neighbors) {
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until size && nc in 0 until size && grid[nr][nc] == letter) return true
        }
        return false
    }

    /**
     * Returns the letter bag for the given quest enemy power (if any).
     */
    fun letterBagFor(questPower: String?): String = when (questPower) {
        "selfobsessed" -> CONDOR_LETTERS
        "numbers" -> NEWT_LETTERS
        else -> LETTER_BAG
    }

    // ===== Selection validation =====

    /**
     * Check if [next] can be appended to [current] selection.
     * Rules:
     * - Not already selected
     * - Not an empty cell (already used)
     * - Within manhattan distance [maxRange] of the last selected cell
     */
    fun canSelect(
        current: List<CellPos>,
        next: CellPos,
        grid: Array<Array<String>>,
        maxRange: Int,
        frozenCells: List<FrozenCell> = emptyList(),
        splitboard: Boolean = false,
        gridSize: Int = DEFAULT_BOARD_SIZE,
        playerIsRed: Boolean = true  // in splitboard, Red=player uses left half
    ): Boolean {
        if (grid[next.row][next.col].isEmpty()) return false
        if (current.any { it == next }) return false
        if (frozenCells.any { it.row == next.row && it.col == next.col }) return false

        // Splitboard: player (Red/human) uses LEFT half (col < gridSize/2)
        // They cannot select cells on the right half (AI's side)
        if (splitboard && next.col >= gridSize / 2) return false

        if (current.isEmpty()) return true
        val last = current.last()
        return manhattanDistance(last, next) <= maxRange
    }

    fun manhattanDistance(a: CellPos, b: CellPos): Int =
        abs(a.row - b.row) + abs(a.col - b.col)

    /**
     * Check if [next] is in range of the last cell in [current].
     * If selection is empty, any non-empty cell is in range.
     */
    fun inRange(current: List<CellPos>, candidate: CellPos, maxRange: Int): Boolean {
        if (current.isEmpty()) return true
        return manhattanDistance(current.last(), candidate) <= maxRange
    }

    // ===== Geometry =====

    /**
     * Shoelace formula for polygon area in pixel space.
     * Returns 0 if path is collinear (line, not polygon).
     */
    fun polygonArea(path: List<CellPos>, cellCenterX: (Int) -> Int, cellCenterY: (Int) -> Int): Double {
        if (path.size < 3) return 0.0
        var area = 0.0
        for (i in path.indices) {
            val j = (i + 1) % path.size
            val xi = cellCenterX(path[i].col).toDouble()
            val yi = cellCenterY(path[i].row).toDouble()
            val xj = cellCenterX(path[j].col).toDouble()
            val yj = cellCenterY(path[j].row).toDouble()
            area += xi * yj - xj * yi
        }
        return Math.abs(area) / 2.0
    }

    /**
     * Check if selection is collinear (all points on same line → no territory).
     * We use the polygon area: if < 1 (sub-pixel), it's collinear.
     */
    fun isCollinear(path: List<CellPos>, cellCenterX: (Int) -> Int, cellCenterY: (Int) -> Int): Boolean =
        polygonArea(path, cellCenterX, cellCenterY) < 1.0

    // ===== Word mechanics =====

    /** Strength for a given word length: min(length - 2, 5), clamped to [1, 5] */
    fun strengthForLength(length: Int): Int = (length - 2).coerceIn(1, MAX_STRENGTH)

    /** Remove used letters from the grid (set cells to "") */
    fun removeUsedLetters(grid: Array<Array<String>>, selection: List<CellPos>) {
        for (cell in selection) {
            grid[cell.row][cell.col] = ""
        }
    }

    // ===== Quest helpers =====

    /**
     * Apply the "Shakeup" power (Rowdy Raccoon): randomly redistribute letters.
     * Returns new grid.
     */
    fun shakeupGrid(grid: Array<Array<String>>, size: Int): Array<Array<String>> {
        val letters = mutableListOf<String>()
        for (r in 0 until size) for (c in 0 until size) {
            if (grid[r][c].isNotEmpty()) letters.add(grid[r][c])
        }
        letters.shuffle()
        var idx = 0
        val newGrid = Array(size) { Array(size) { "" } }
        for (r in 0 until size) for (c in 0 until size) {
            if (grid[r][c].isNotEmpty() && idx < letters.size) {
                newGrid[r][c] = letters[idx++]
            }
        }
        return newGrid
    }

    /**
     * Apply the "Shove" power (Pushy Possum): shift all letters in a random direction.
     * direction: 0=up, 1=down, 2=left, 3=right
     * Returns the new grid.
     */
    fun shoveGrid(grid: Array<Array<String>>, size: Int, direction: Int): Array<Array<String>> {
        val newGrid = Array(size) { Array(size) { "" } }
        for (r in 0 until size) {
            for (c in 0 until size) {
                val nr: Int; val nc: Int
                when (direction) {
                    0 -> { nr = r - 1; nc = c }  // up
                    1 -> { nr = r + 1; nc = c }  // down
                    2 -> { nr = r; nc = c - 1 }  // left
                    else -> { nr = r; nc = c + 1 }  // right
                }
                if (nr in 0 until size && nc in 0 until size) {
                    newGrid[nr][nc] = grid[r][c]
                }
                // cells that fall off the edge are lost
            }
        }
        // Fill empty cells with new letters
        for (r in 0 until size) for (c in 0 until size) {
            if (newGrid[r][c].isEmpty()) {
                newGrid[r][c] = LETTER_BAG[LETTER_BAG.indices.random()].toString()
            }
        }
        return newGrid
    }

    /**
     * Apply the "Freeze" power (Wizardly Walrus): freeze [count] random cells.
     */
    fun freezeRandomCells(grid: Array<Array<String>>, size: Int, count: Int, turnsLeft: Int): List<FrozenCell> {
        val nonEmpty = mutableListOf<CellPos>()
        for (r in 0 until size) for (c in 0 until size) {
            if (grid[r][c].isNotEmpty()) nonEmpty.add(CellPos(r, c))
        }
        nonEmpty.shuffle()
        return nonEmpty.take(count).map { FrozenCell(it.row, it.col, turnsLeft) }
    }

    /**
     * Decrement frozen cell counters; return updated list (removing expired ones).
     */
    fun tickFrozenCells(frozen: List<FrozenCell>): List<FrozenCell> =
        frozen.mapNotNull { if (it.turnsLeft <= 1) null else it.copy(turnsLeft = it.turnsLeft - 1) }

    // ===== Scoring =====

    fun formatScorePercent(pixels: Int, total: Int): String {
        if (total == 0) return "0.0%"
        val pct = pixels * 100.0 / total
        return "%.1f%%".format(pct)
    }
}
