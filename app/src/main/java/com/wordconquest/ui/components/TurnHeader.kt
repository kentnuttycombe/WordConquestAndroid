package com.wordconquest.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.game.GameMode
import com.wordconquest.game.GameState
import com.wordconquest.game.Team
import com.wordconquest.ui.theme.*

@Composable
fun TurnHeader(
    state: GameState,
    totalPx: Int,
    modifier: Modifier = Modifier
) {
    val blueScore = if (totalPx > 0) state.scoreBlue * 100f / totalPx else 0f
    val redScore  = if (totalPx > 0) state.scoreRed  * 100f / totalPx else 0f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF1e293b))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Blue score panel
        ScorePanel(
            team = Team.BLUE,
            score = blueScore,
            turnsLeft = state.turnsLeft[Team.BLUE] ?: 0,
            isActive = state.currentPlayer == Team.BLUE && !state.gameOver,
            label = if (state.gameMode == GameMode.QUEST ||
                        state.gameMode == GameMode.PVC) "CPU" else "Blue",
            modifier = Modifier.weight(1f)
        )

        // Center: turn info / message
        Column(
            modifier = Modifier
                .weight(1.5f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.timerEnabled && !state.gameOver && state.currentPlayer == Team.RED) {
                TimerDisplay(remaining = state.timerRemaining, total = state.timerSeconds)
            }
            Text(
                text = state.message.take(60),
                color = TextPrimary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                maxLines = 2
            )
        }

        // Red score panel
        ScorePanel(
            team = Team.RED,
            score = redScore,
            turnsLeft = state.turnsLeft[Team.RED] ?: 0,
            isActive = state.currentPlayer == Team.RED && !state.gameOver,
            label = "Red",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ScorePanel(
    team: Team,
    score: Float,
    turnsLeft: Int,
    isActive: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    val teamColor = when (team) {
        Team.BLUE -> TeamBlue
        Team.RED -> TeamRed
        else -> Color.Gray
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) teamColor.copy(alpha = 0.15f) else Color.Transparent)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) teamColor else teamColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = teamColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "%.1f%%".format(score),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FredokaFamily
        )
        Text(
            text = "$turnsLeft turns",
            color = TextSecondary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun TimerDisplay(remaining: Int, total: Int) {
    val fraction = if (total > 0) remaining.toFloat() / total else 0f
    val color = when {
        fraction > 0.5f -> Color(0xFF4ade80)
        fraction > 0.25f -> Color(0xFFfbbf24)
        else -> Color(0xFFef4444)
    }
    Text(
        text = "⏱ $remaining",
        color = color,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
    )
}
