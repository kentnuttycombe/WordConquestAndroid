package com.wordconquest.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.wordconquest.game.CellPos
import com.wordconquest.game.Team
import com.wordconquest.ui.theme.TeamBlue
import com.wordconquest.ui.theme.TeamRed
import kotlin.math.cos
import kotlin.math.sin

/**
 * Particle + flash overlay drawn on top of the game board.
 * Triggered by word submission success.
 */
@Composable
fun GameOverlay(
    flashEvent: com.wordconquest.viewmodel.FlashEvent?,
    gridSize: Int,
    cellPx: Int,
    modifier: Modifier = Modifier
) {
    if (flashEvent == null) return

    val infiniteTransition = rememberInfiniteTransition(label = "flash")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flashAlpha"
    )

    val flashColor = when (flashEvent.team) {
        Team.BLUE -> TeamBlue.copy(alpha = alpha * 0.45f)
        Team.RED  -> TeamRed.copy(alpha = alpha * 0.45f)
        else      -> Color.Transparent
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (flashEvent.path.size < 3) return@Canvas
        val cellF = cellPx.toFloat()
        val path = androidx.compose.ui.graphics.Path()
        flashEvent.path.forEachIndexed { i, cell ->
            val cx = cell.col * cellF + cellF / 2f
            val cy = cell.row * cellF + cellF / 2f
            if (i == 0) path.moveTo(cx, cy) else path.lineTo(cx, cy)
        }
        path.close()
        drawPath(path, color = flashColor)
    }
}
