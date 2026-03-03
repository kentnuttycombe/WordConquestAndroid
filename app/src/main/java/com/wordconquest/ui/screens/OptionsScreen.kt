package com.wordconquest.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.game.AiDifficulty
import com.wordconquest.game.GameOptions
import com.wordconquest.ui.theme.*

private const val PREFS_NAME = "wordconquest_options"

@Composable
fun OptionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    // Load saved options
    var boardSize by remember { mutableIntStateOf(prefs.getInt("boardSize", 11)) }
    var turnsEach by remember { mutableIntStateOf(prefs.getInt("turnsEach", 7)) }
    var timerEnabled by remember { mutableStateOf(prefs.getBoolean("timerEnabled", false)) }
    var timerSeconds by remember { mutableIntStateOf(prefs.getInt("timerSeconds", 30)) }
    var aiDiffStr by remember { mutableStateOf(prefs.getString("aiDiff", "MEDIUM") ?: "MEDIUM") }

    fun saveOptions() {
        prefs.edit()
            .putInt("boardSize", boardSize)
            .putInt("turnsEach", turnsEach)
            .putBoolean("timerEnabled", timerEnabled)
            .putInt("timerSeconds", timerSeconds)
            .putString("aiDiff", aiDiffStr)
            .apply()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0f172a))
            .windowInsetsPadding(WindowInsets.systemBars)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    saveOptions()
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))
            ) {
                Text("← Back", fontFamily = FredokaFamily, color = JungleGold)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Options",
                color = JungleGold,
                fontSize = 28.sp,
                fontFamily = FredokaFamily,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Board Size
        OptionSection("Board Size") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(9, 10, 11, 12, 13).forEach { size ->
                    FilterChip(
                        selected = boardSize == size,
                        onClick = { boardSize = size },
                        label = { Text("${size}×${size}", fontFamily = FredokaFamily) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JungleGreenDark,
                            selectedLabelColor = JungleGold
                        )
                    )
                }
            }
        }

        // Turns per player
        OptionSection("Turns Per Player") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionButton("-") { if (turnsEach > 3) turnsEach-- }
                Text(
                    "$turnsEach",
                    color = JungleGold,
                    fontSize = 24.sp,
                    fontFamily = FredokaFamily,
                    fontWeight = FontWeight.Bold
                )
                OptionButton("+") { if (turnsEach < 15) turnsEach++ }
            }
        }

        // AI Difficulty
        OptionSection("CPU Difficulty") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiDifficulty.values().forEach { diff ->
                    FilterChip(
                        selected = aiDiffStr == diff.name,
                        onClick = { aiDiffStr = diff.name },
                        label = {
                            Text(
                                diff.name.lowercase().replaceFirstChar { it.uppercase() },
                                fontFamily = FredokaFamily
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JungleGreenDark,
                            selectedLabelColor = JungleGold
                        )
                    )
                }
            }
        }

        // Turn Timer
        OptionSection("Turn Timer") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Switch(
                    checked = timerEnabled,
                    onCheckedChange = { timerEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = JungleGold, checkedTrackColor = JungleGreenDark)
                )
                Text(
                    if (timerEnabled) "Enabled" else "Disabled",
                    color = if (timerEnabled) JungleGold else TextSecondary,
                    fontFamily = FredokaFamily
                )
            }

            if (timerEnabled) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OptionButton("-") { if (timerSeconds > 10) timerSeconds -= 5 }
                    Text(
                        "${timerSeconds}s",
                        color = JungleGold,
                        fontSize = 20.sp,
                        fontFamily = FredokaFamily
                    )
                    OptionButton("+") { if (timerSeconds < 120) timerSeconds += 5 }
                }
            }
        }

        // Save button
        Button(
            onClick = {
                saveOptions()
                onBack()
            },
            colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Save & Return", fontFamily = FredokaFamily, fontSize = 18.sp, color = JungleGold)
        }
    }
}

@Composable
private fun OptionSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1e293b), RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, color = JungleGold, fontSize = 16.sp, fontFamily = FredokaFamily, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun OptionButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

// ===== Helper to load options from SharedPreferences =====
fun loadGameOptions(context: Context): GameOptions {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return GameOptions(
        boardSize = prefs.getInt("boardSize", 11),
        turnsEach = prefs.getInt("turnsEach", 7),
        timerEnabled = prefs.getBoolean("timerEnabled", false),
        timerSeconds = prefs.getInt("timerSeconds", 30),
        aiDifficulty = try {
            AiDifficulty.valueOf(prefs.getString("aiDiff", "MEDIUM") ?: "MEDIUM")
        } catch (e: Exception) {
            AiDifficulty.MEDIUM
        }
    )
}
