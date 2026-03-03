package com.wordconquest.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.game.CellPos
import com.wordconquest.game.GameMode
import com.wordconquest.ui.theme.*

/**
 * Tutorial overlay — displayed over the game board during Tutorial mode.
 * The GameScreen handles actual game rendering; this composable provides
 * the step-by-step instructional overlay.
 */

data class TutorialStep(
    val title: String,
    val description: String,
    val action: String,  // "tap", "submit", "pass", "info"
    val targetCells: List<CellPos> = emptyList()
)

val TUTORIAL_STEPS = listOf(
    TutorialStep(
        title = "Welcome!",
        description = "Word Conquest is a territory game. Spell words by tapping letters on the grid to claim land.",
        action = "info"
    ),
    TutorialStep(
        title = "Select Letters",
        description = "Tap letters to select them. Each letter must be within 4 steps (Manhattan distance) of the previous one.",
        action = "tap",
        targetCells = listOf(CellPos(0, 0), CellPos(1, 1), CellPos(2, 2))
    ),
    TutorialStep(
        title = "Form a Word",
        description = "Select 3 or more letters that spell a valid word. The letters you select form the corners of your territory polygon.",
        action = "tap"
    ),
    TutorialStep(
        title = "Submit!",
        description = "Once you have a word, tap Submit. The polygon formed by your selected letters will become your territory!",
        action = "submit"
    ),
    TutorialStep(
        title = "Territory",
        description = "Longer words = stronger territory (strength 1–5). Strength 5 territory is hard to capture!",
        action = "info"
    ),
    TutorialStep(
        title = "Capture Enemy Territory",
        description = "Select letters that form a polygon over enemy territory to capture it. Your strength must exceed theirs.",
        action = "tap"
    ),
    TutorialStep(
        title = "You're Ready!",
        description = "Most territory wins when both players run out of turns. Good luck!",
        action = "info"
    )
)

@Composable
fun TutorialOverlay(
    step: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (step >= TUTORIAL_STEPS.size) return

    val tutStep = TUTORIAL_STEPS[step]

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                slideInVertically { it } + fadeIn() togetherWith
                slideOutVertically { -it } + fadeOut()
            }
        ) { s ->
            val ts = TUTORIAL_STEPS.getOrNull(s) ?: return@AnimatedContent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xEE1e293b), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Step ${s + 1} / ${TUTORIAL_STEPS.size}",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = FredokaFamily
                    )
                    TextButton(onClick = onSkip) {
                        Text("Skip Tutorial", color = TextSecondary, fontSize = 12.sp)
                    }
                }

                // Title
                Text(
                    ts.title,
                    color = JungleGold,
                    fontSize = 22.sp,
                    fontFamily = FredokaFamily,
                    fontWeight = FontWeight.SemiBold
                )

                // Description
                Text(
                    ts.description,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start
                )

                // Action hint
                if (ts.action != "info") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = JungleGreenDark.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                when (ts.action) {
                                    "tap" -> "👆 Tap letters on the board above"
                                    "submit" -> "✓ Tap Submit when ready"
                                    "pass" -> "→ Tap Pass"
                                    else -> ""
                                },
                                color = JungleGold.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(8.dp),
                                fontFamily = FredokaFamily
                            )
                        }
                    }
                }

                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (s == TUTORIAL_STEPS.size - 1) "Start Playing!" else "Next →",
                        fontFamily = FredokaFamily,
                        fontSize = 16.sp,
                        color = JungleGold
                    )
                }
            }
        }
    }
}
