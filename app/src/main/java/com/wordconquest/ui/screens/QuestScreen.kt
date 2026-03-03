package com.wordconquest.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wordconquest.R
import com.wordconquest.quest.ALL_ENEMIES
import com.wordconquest.ui.theme.*
import com.wordconquest.viewmodel.QuestViewModel

@Composable
fun QuestScreen(
    onStartBattle: (Int) -> Unit,
    onBack: () -> Unit
) {
    val vm: QuestViewModel = viewModel()
    val defeatedIds by vm.defeatedIds.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        Image(
            painter = painterResource(R.drawable.background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBB0f172a))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC1e293b))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("← Back", fontFamily = FredokaFamily, color = JungleGold)
                }
                Text(
                    "Quest Mode",
                    color = JungleGold,
                    fontSize = 26.sp,
                    fontFamily = FredokaFamily,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                // Reset button
                TextButton(onClick = { vm.resetProgress() }) {
                    Text("Reset", color = Color(0xFFef4444).copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }

            // Progress summary
            val beaten = defeatedIds.size
            val total = ALL_ENEMIES.size
            LinearProgressIndicator(
                progress = { beaten.toFloat() / total },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = Color(0xFF4ade80),
                trackColor = Color(0xFF334155)
            )

            // Enemy chain
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(ALL_ENEMIES) { index, enemy ->
                    val unlocked = vm.isUnlocked(index)
                    val defeated = defeatedIds.contains(enemy.id)

                    EnemyCard(
                        enemy = enemy,
                        index = index,
                        unlocked = unlocked,
                        defeated = defeated,
                        onBattle = { onStartBattle(index) }
                    )

                    // Vine connector (not after last)
                    if (index < ALL_ENEMIES.size - 1) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .background(
                                        if (defeated) Color(0xFF4ade80) else Color(0xFF334155),
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                    }
                }

                // Unlock all checkbox at bottom
                item {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var checked by remember { mutableStateOf(false) }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                checked = it
                                if (it) vm.unlockAll() else vm.resetProgress()
                            },
                            colors = CheckboxDefaults.colors(checkedColor = JungleGreenDark)
                        )
                        Text(
                            "Unlock all enemies (for testing)",
                            color = JungleGold.copy(alpha = 0.4f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyCard(
    enemy: com.wordconquest.quest.QuestEnemy,  // fully qualified to avoid import conflict
    index: Int,
    unlocked: Boolean,
    defeated: Boolean,
    onBattle: () -> Unit
) {
    val diffColor = when (enemy.difficulty) {
        "easy"   -> Color(0xFF4ade80)
        "medium" -> Color(0xFFfbbf24)
        "expert" -> Color(0xFFef4444)
        else     -> Color.Gray
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.45f)
            .background(
                Color(if (defeated) 0xCC1a3d20 else 0xCC1e293b),
                RoundedCornerShape(12.dp)
            )
            .border(
                width = if (defeated) 2.dp else 1.dp,
                color = if (defeated) Color(0xFF4ade80).copy(alpha = 0.5f) else Color(0xFF334155),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Enemy icon (placeholder circle)
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(JungleDark),
            contentAlignment = Alignment.Center
        ) {
            if (unlocked) {
                // Show character image from assets if available
                Text(
                    text = enemy.name.take(2),
                    color = JungleGold,
                    fontSize = 18.sp,
                    fontFamily = FredokaFamily,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            } else {
                Text("🔒", fontSize = 24.sp)
            }
        }

        // Info
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    enemy.name,
                    color = if (unlocked) JungleGold else TextSecondary,
                    fontSize = 15.sp,
                    fontFamily = FredokaFamily,
                    fontWeight = FontWeight.SemiBold
                )
                // Difficulty badge
                Surface(
                    color = diffColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        enemy.difficulty.uppercase(),
                        color = diffColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                enemy.desc,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2
            )
        }

        // Action
        if (defeated) {
            Surface(
                color = Color(0xFF16653480),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "✓ Beaten",
                    color = Color(0xFF4ade80),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else if (unlocked) {
            Button(
                onClick = onBattle,
                colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Battle!", fontFamily = FredokaFamily, color = JungleGold, fontSize = 13.sp)
            }
        } else {
            Surface(
                color = Color(0x33604020),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "Locked",
                    color = Color(0xFFa89070),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
