package com.wordconquest.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.wordconquest.game.GameMode
import com.wordconquest.game.GameState
import com.wordconquest.game.Team
import com.wordconquest.ui.theme.*

@Composable
fun GameOverScreen(
    state: GameState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val totalPx = state.totalPixels.takeIf { it > 0 } ?: 1
    val blueScore = state.scoreBlue * 100f / totalPx
    val redScore  = state.scoreRed  * 100f / totalPx

    val winner = when {
        state.scoreBlue > state.scoreRed -> Team.BLUE
        state.scoreRed > state.scoreBlue -> Team.RED
        else -> Team.NONE
    }

    val winnerColor = when (winner) {
        Team.BLUE -> TeamBlue
        Team.RED -> TeamRed
        else -> Color.Gray
    }

    val winnerText = when (winner) {
        Team.BLUE -> if (state.gameMode == GameMode.QUEST ||
                         state.gameMode == GameMode.PVC) "CPU Wins!" else "Blue Wins!"
        Team.RED -> "Red Wins!"
        else -> "Tie!"
    }

    Dialog(onDismissRequest = {}) {
        Box(
            modifier = Modifier
                .background(Color(0xFF1e293b), RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Game Over",
                    color = TextSecondary,
                    fontSize = 16.sp,
                    fontFamily = FredokaFamily
                )
                Text(
                    text = winnerText,
                    color = winnerColor,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FredokaFamily,
                    textAlign = TextAlign.Center
                )

                // Score breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ScoreResult(label = "Blue", pct = blueScore, color = TeamBlue,
                        isWinner = winner == Team.BLUE)
                    ScoreResult(label = "Red",  pct = redScore,  color = TeamRed,
                        isWinner = winner == Team.RED)
                }

                // Turn history summary
                if (state.history.isNotEmpty()) {
                    val blueWords = state.history.count { it.player == Team.BLUE && it.word != null }
                    val redWords = state.history.count { it.player == Team.RED && it.word != null }
                    Text(
                        text = "Words played — Blue: $blueWords | Red: $redWords",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Play Again", fontFamily = FredokaFamily, fontSize = 18.sp)
                }
                Button(
                    onClick = onMainMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Main Menu", fontFamily = FredokaFamily, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun ScoreResult(label: String, pct: Float, color: Color, isWinner: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "%.1f%%".format(pct),
            color = if (isWinner) color else TextSecondary,
            fontSize = if (isWinner) 32.sp else 24.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FredokaFamily
        )
    }
}
