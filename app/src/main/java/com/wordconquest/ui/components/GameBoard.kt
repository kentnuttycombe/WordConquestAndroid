package com.wordconquest.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.game.*
import com.wordconquest.ui.theme.*

/**
 * Compose Canvas game board.
 * Draw order mirrors web version:
 * 1. Dark background
 * 2. Territory bitmap
 * 3. Grid lines
 * 4. Out-of-range overlay
 * 5. Splitboard divider
 * 6. Frozen cells
 * 7. Selection lines
 * 8. Selection highlights
 * 9. Closing dashed line
 * 10. Letters
 */
@Composable
fun GameBoard(
    grid: Array<Array<String>>,
    gridSize: Int,
    selection: List<CellPos>,
    currentPlayer: Team,
    maxRange: Int,
    frozenCells: List<FrozenCell>,
    territoryBitmap: Bitmap?,
    questPower: String?,
    onCellTap: (CellPos) -> Unit,
    onBoardSized: (cellPx: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    // Derive selected set for O(1) lookup
    val selSet = remember(selection) { selection.toSet() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(gridSize, maxRange) {
                detectTapGestures { offset ->
                    val canvasWidth = size.width.toFloat()
                    val cellPxF = canvasWidth / gridSize
                    val col = (offset.x / cellPxF).toInt().coerceIn(0, gridSize - 1)
                    val row = (offset.y / cellPxF).toInt().coerceIn(0, gridSize - 1)
                    onCellTap(CellPos(row, col))
                }
            }
    ) {
        val canvasW = size.width
        val cellPxF = canvasW / gridSize

        // Notify parent of cell size for territory calculations
        onBoardSized(cellPxF.toInt().coerceAtLeast(1))

        // 1. Background
        drawRect(color = Color(0xFF0f172a))

        // 2. Territory bitmap
        if (territoryBitmap != null && !territoryBitmap.isRecycled) {
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint()
                canvas.nativeCanvas.drawBitmap(
                    territoryBitmap,
                    android.graphics.Rect(0, 0, territoryBitmap.width, territoryBitmap.height),
                    android.graphics.RectF(0f, 0f, canvasW, canvasW),
                    paint
                )
            }
        }

        // 3. Grid lines
        val gridColor = Color(0xFF334155)
        val strokeW = 1.dp.toPx()
        for (i in 0..gridSize) {
            val pos = i * cellPxF
            drawLine(gridColor, Offset(pos, 0f), Offset(pos, size.height), strokeW)
            drawLine(gridColor, Offset(0f, pos), Offset(size.width, pos), strokeW)
        }

        // 4. Out-of-range overlay (and splitboard right-half dimming)
        val splitboard = questPower == "splitboard"
        val halfCol = gridSize / 2
        if (selection.isNotEmpty() || splitboard) {
            val last = selection.lastOrNull()
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    if (selSet.contains(CellPos(r, c))) continue
                    val blocked = splitboard && c >= halfCol
                    val outOfRange = last != null && !blocked &&
                        (Math.abs(r - last.row) + Math.abs(c - last.col)) > maxRange
                    if (blocked || (last != null && outOfRange)) {
                        drawRect(
                            color = Color(if (blocked) 0x77000000L else 0x55000000L),
                            topLeft = Offset(c * cellPxF, r * cellPxF),
                            size = Size(cellPxF, cellPxF)
                        )
                    }
                }
            }
        }

        // 5. Splitboard divider
        if (questPower == "splitboard") {
            val divX = (gridSize / 2) * cellPxF
            drawLine(Color(0xFFFFD700), Offset(divX, 0f), Offset(divX, size.height), 2.dp.toPx())
        }

        // 6. Frozen cells
        for (f in frozenCells) {
            val left = f.col * cellPxF
            val top = f.row * cellPxF
            drawRect(Color(0x66AADDFF), topLeft = Offset(left, top), size = Size(cellPxF, cellPxF))
            drawRect(Color(0xFF88CCFF), topLeft = Offset(left, top), size = Size(cellPxF, cellPxF),
                style = Stroke(width = 2.dp.toPx()))
        }

        // 7+8. Selection lines and highlights
        val teamColor = when (currentPlayer) {
            Team.BLUE -> TeamBlue
            Team.RED  -> TeamRed
            else      -> Color.White
        }
        if (selection.size >= 2) {
            for (i in 0 until selection.size - 1) {
                val a = selection[i]; val b = selection[i + 1]
                drawLine(
                    color = teamColor.copy(alpha = 0.7f),
                    start = Offset(a.col * cellPxF + cellPxF / 2, a.row * cellPxF + cellPxF / 2),
                    end   = Offset(b.col * cellPxF + cellPxF / 2, b.row * cellPxF + cellPxF / 2),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
        val pad = cellPxF * 0.08f
        for (cell in selection) {
            drawRect(
                color = teamColor.copy(alpha = 0.3f),
                topLeft = Offset(cell.col * cellPxF + pad, cell.row * cellPxF + pad),
                size = Size(cellPxF - pad * 2, cellPxF - pad * 2)
            )
            drawRect(
                color = teamColor,
                topLeft = Offset(cell.col * cellPxF + pad, cell.row * cellPxF + pad),
                size = Size(cellPxF - pad * 2, cellPxF - pad * 2),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 9. Dashed closing line (selection.size >= 3)
        if (selection.size >= 3) {
            val first = selection.first(); val last = selection.last()
            drawLine(
                color = teamColor.copy(alpha = 0.5f),
                start = Offset(last.col * cellPxF + cellPxF / 2, last.row * cellPxF + cellPxF / 2),
                end   = Offset(first.col * cellPxF + cellPxF / 2, first.row * cellPxF + cellPxF / 2),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        }

        // 10. Letters
        drawLetters(grid, gridSize, cellPxF, selSet, frozenCells, textMeasurer)
    }
}

private fun DrawScope.drawLetters(
    grid: Array<Array<String>>,
    gridSize: Int,
    cellPx: Float,
    selSet: Set<CellPos>,
    frozenCells: List<FrozenCell>,
    textMeasurer: TextMeasurer
) {
    val frozenSet = frozenCells.map { CellPos(it.row, it.col) }.toSet()
    val fontSize = (cellPx * 0.46f).sp

    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            val letter = grid[r][c]
            if (letter.isEmpty()) continue

            val cellPos = CellPos(r, c)
            val isSelected = selSet.contains(cellPos)
            val isFrozen = frozenSet.contains(cellPos)

            val textColor = when {
                isFrozen   -> Color(0xFF88CCFF)
                isSelected -> Color(0xFFFFFF00)
                else       -> Color.White
            }
            val weight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold

            val style = TextStyle(color = textColor, fontSize = fontSize, fontWeight = weight)
            val measured = textMeasurer.measure(letter, style)
            val cx = c * cellPx + cellPx / 2f - measured.size.width / 2f
            val cy = r * cellPx + cellPx / 2f - measured.size.height / 2f

            // Shadow
            drawText(
                textMeasurer = textMeasurer,
                text = letter,
                style = style.copy(color = Color.Black.copy(alpha = 0.65f)),
                topLeft = Offset(cx + 1.5f, cy + 2f)
            )
            // Main letter
            drawText(
                textMeasurer = textMeasurer,
                text = letter,
                style = style,
                topLeft = Offset(cx, cy)
            )
        }
    }
}
