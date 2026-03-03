package com.wordconquest.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/**
 * Pixel-level territory tracking.
 * owner[i] = team ordinal (TEAM_NONE, TEAM_BLUE, TEAM_RED, TEAM_NEUTRAL)
 * strength[i] = 0–5 per pixel
 *
 * The "canvas" is gridSize × gridSize pixels, where each cell = CELL_PX pixels wide.
 * We use a small internal resolution (1 px per cell center mapping) that still
 * does polygon fill via Android Canvas/Path on a temporary Bitmap.
 */
class TerritoryMap(val gridSize: Int, val cellPx: Int) {

    val gridPx: Int = gridSize * cellPx

    // Territory storage: parallel arrays indexed as [row * gridPx + col]
    val owner: IntArray = IntArray(gridPx * gridPx) { TEAM_NONE }
    val strength: IntArray = IntArray(gridPx * gridPx) { 0 }

    // Offscreen bitmap for rendering territory colors
    private var renderBitmap: Bitmap = Bitmap.createBitmap(gridPx, gridPx, Bitmap.Config.ARGB_8888)

    fun reset() {
        owner.fill(TEAM_NONE)
        strength.fill(0)
        renderBitmap.eraseColor(Color.TRANSPARENT)
    }

    /**
     * Apply a word capture: fill the polygon defined by [path] cell centers
     * and update owner/strength arrays accordingly.
     *
     * attacker: TEAM_BLUE or TEAM_RED
     * wordStrength: 1–5 (min(wordLength - 2, 5))
     * superStrength: if true (Tenacious Turtle), always use strength 5
     */
    fun applyCapture(
        path: List<CellPos>,
        attackerTeam: Int,
        wordStrength: Int,
        superStrength: Boolean = false
    ) {
        val str = if (superStrength) MAX_STRENGTH else wordStrength

        // Build polygon on a temporary 1-bit mask bitmap
        val maskBmp = Bitmap.createBitmap(gridPx, gridPx, Bitmap.Config.ARGB_8888)
        val mc = Canvas(maskBmp)
        val paint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = false
        }

        val p = Path()
        path.forEachIndexed { i, cell ->
            val cx = cellCenterX(cell.col).toFloat()
            val cy = cellCenterY(cell.row).toFloat()
            if (i == 0) p.moveTo(cx, cy) else p.lineTo(cx, cy)
        }
        p.close()
        mc.drawPath(p, paint)

        // Scan mask pixels and update territory
        val pixels = IntArray(gridPx * gridPx)
        maskBmp.getPixels(pixels, 0, gridPx, 0, 0, gridPx, gridPx)
        maskBmp.recycle()

        for (i in pixels.indices) {
            val r = Color.red(pixels[i])
            if (r < 128) continue  // not inside polygon

            val co = owner[i]
            val cs = strength[i]

            when {
                co == TEAM_NONE || co == TEAM_NEUTRAL -> {
                    owner[i] = attackerTeam
                    strength[i] = str
                }
                co == attackerTeam -> {
                    strength[i] = minOf(cs + str, MAX_STRENGTH)
                }
                else -> { // enemy territory
                    when {
                        str < cs -> strength[i] = cs - str
                        str == cs -> {
                            owner[i] = TEAM_NEUTRAL
                            strength[i] = 0
                        }
                        else -> {
                            owner[i] = attackerTeam
                            strength[i] = str - cs
                        }
                    }
                }
            }
        }

        rebuildRenderBitmap()
    }

    /**
     * Count pixels owned by each team.
     */
    fun countScores(): Map<Int, Int> {
        var blue = 0; var red = 0
        for (i in owner.indices) {
            when (owner[i]) {
                TEAM_BLUE -> blue++
                TEAM_RED -> red++
            }
        }
        return mapOf(TEAM_BLUE to blue, TEAM_RED to red)
    }

    fun totalPixels(): Int = gridPx * gridPx

    /**
     * Rebuild the ARGB bitmap from owner/strength arrays.
     * Called after every capture.
     */
    fun rebuildRenderBitmap() {
        val pixels = IntArray(gridPx * gridPx)
        for (i in pixels.indices) {
            val o = owner[i]
            if (o == TEAM_NONE) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            val rgb = TEAM_RGB[o] ?: continue
            val alpha = if (o == TEAM_NEUTRAL) NEUTRAL_ALPHA else {
                val s = strength[i]
                if (s > 0) STR_ALPHA[s] else 0
            }
            pixels[i] = Color.argb(alpha, rgb.r, rgb.g, rgb.b)
        }
        renderBitmap.setPixels(pixels, 0, gridPx, 0, 0, gridPx, gridPx)
    }

    fun getRenderBitmap(): Bitmap = renderBitmap

    // ===== Helpers =====

    /** Center X coordinate (in pixels) for a given column */
    fun cellCenterX(col: Int): Int = col * cellPx + cellPx / 2

    /** Center Y coordinate (in pixels) for a given row */
    fun cellCenterY(row: Int): Int = row * cellPx + cellPx / 2

    /**
     * Apply a headstart: fill the AI's starting area (Duck power).
     * Fills ~20% of the board for TEAM_BLUE at strength 1.
     */
    fun applyHeadstart(attacker: Int = TEAM_BLUE) {
        val half = gridPx / 2
        val quarterW = gridPx / 5
        for (row in 0 until gridPx) {
            for (col in (half - quarterW)..(half + quarterW)) {
                if (col < 0 || col >= gridPx) continue
                val i = row * gridPx + col
                owner[i] = attacker
                strength[i] = 1
            }
        }
        rebuildRenderBitmap()
    }

    /**
     * Reveal all stealth moves (Snake power end-of-game).
     */
    fun revealStealthMoves(moves: List<StealthMove>) {
        for (m in moves) {
            applyCapture(m.path, m.attackerTeam, m.strength)
        }
    }

    data class StealthMove(val path: List<CellPos>, val attackerTeam: Int, val strength: Int)
}
