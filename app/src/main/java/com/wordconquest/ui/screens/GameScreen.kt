package com.wordconquest.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wordconquest.game.*
import com.wordconquest.quest.ALL_ENEMIES
import com.wordconquest.quest.QuestEnemy
import com.wordconquest.ui.components.*
import com.wordconquest.ui.theme.*
import com.wordconquest.viewmodel.GameViewModel

@Composable
fun GameScreen(
    mode: GameMode,
    questEnemyIndex: Int = 0,
    onlineCode: String = "",
    onlineIsHost: Boolean = true,
    onBack: () -> Unit
) {
    val vm: GameViewModel = viewModel()
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val savedOptions = remember { loadGameOptions(context) }

    // Init game once
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!initialized) {
            initialized = true
            vm.initGame(
                mode = mode,
                opts = savedOptions,
                questEnemyIndex = questEnemyIndex,
                onlineCode = onlineCode,
                onlineIsHost = onlineIsHost
            )
        }
    }

    // Handle territory bitmap
    val territoryBitmap by remember(state.scoreBlue, state.scoreRed) {
        derivedStateOf { vm.getTerritoryBitmap() }
    }

    val questEnemy = remember(questEnemyIndex) {
        if (mode == GameMode.QUEST) ALL_ENEMIES.getOrNull(questEnemyIndex) else null
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF0f172a))
        .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header: scores + turn info
            TurnHeader(
                state = state,
                totalPx = state.totalPixels,
                modifier = Modifier.fillMaxWidth()
            )

            // Quest enemy indicator
            if (mode == GameMode.QUEST && questEnemy != null) {
                QuestIndicator(enemy = questEnemy)
            }

            // Game board — fills remaining space minus bottom bar
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                val boardSize = minOf(maxWidth, maxHeight)

                Box(Modifier.size(boardSize)) {
                    GameBoard(
                        grid = state.grid,
                        gridSize = state.gridSize,
                        selection = state.selection,
                        currentPlayer = state.currentPlayer,
                        maxRange = if (state.playerShortRange) 2 else state.maxRange,
                        frozenCells = state.frozenCells,
                        territoryBitmap = territoryBitmap,
                        questPower = questEnemy?.power,
                        onCellTap = { vm.onCellTap(it) },
                        onBoardSized = { vm.setCellPx(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Word display bar
            WordBar(
                selection = state.selection,
                grid = state.grid,
                currentPlayer = state.currentPlayer
            )

            // Action buttons
            ActionBar(
                state = state,
                onSubmit = { vm.submitWord() },
                onUndo = { vm.undoLastCell() },
                onClear = { vm.clearSelection() },
                onPass = { vm.passWord() },
                onBack = onBack
            )

            // Turn history (small, scrollable)
            TurnHistory(
                history = state.history,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 90.dp)
            )
        }

        // Game over overlay
        if (state.gameOver) {
            GameOverScreen(
                state = state,
                onPlayAgain = {
                    vm.initGame(
                        mode = mode,
                        opts = savedOptions,
                        questEnemyIndex = questEnemyIndex,
                        onlineCode = onlineCode,
                        onlineIsHost = onlineIsHost
                    )
                },
                onMainMenu = onBack
            )
        }
    }
}

@Composable
private fun QuestIndicator(enemy: QuestEnemy) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1e293b))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = enemy.name,
            color = Orange,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FredokaFamily
        )
        Text(
            text = "• ${enemy.desc}",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
    }
}

@Composable
private fun WordBar(
    selection: List<CellPos>,
    grid: Array<Array<String>>,
    currentPlayer: Team
) {
    val word = selection.joinToString("") { grid[it.row][it.col] }
    val teamColor = when (currentPlayer) {
        Team.BLUE -> TeamBlue
        Team.RED -> TeamRed
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1e293b))
            .padding(vertical = 8.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (word.isEmpty()) "Select letters…" else word,
            color = if (word.isEmpty()) TextSecondary else teamColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FredokaFamily,
            letterSpacing = 4.sp
        )
    }
}

@Composable
private fun ActionBar(
    state: GameState,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onPass: () -> Unit,
    onBack: () -> Unit
) {
    val enabled = !state.gameOver && !state.submitting && !state.aiThinking &&
                  (state.gameMode != GameMode.ONLINE || state.myTurn)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1e293b))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Back
        IconTextButton(
            text = "←",
            onClick = onBack,
            enabled = true,
            color = Color(0xFF475569),
            modifier = Modifier.weight(0.6f)
        )
        // Undo
        IconTextButton(
            text = "Undo",
            onClick = onUndo,
            enabled = enabled && state.selection.isNotEmpty(),
            color = Color(0xFF475569),
            modifier = Modifier.weight(1f)
        )
        // Submit
        IconTextButton(
            text = if (state.submitting) "…" else "Submit",
            onClick = onSubmit,
            enabled = enabled && state.selection.size >= MIN_WORD_LENGTH,
            color = JungleGreenDark,
            modifier = Modifier.weight(1.5f)
        )
        // Clear
        IconTextButton(
            text = "Clear",
            onClick = onClear,
            enabled = enabled && state.selection.isNotEmpty(),
            color = Color(0xFF475569),
            modifier = Modifier.weight(1f)
        )
        // Pass
        IconTextButton(
            text = "Pass",
            onClick = onPass,
            enabled = enabled,
            color = Color(0xFF7c3aed).copy(alpha = 0.7f),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IconTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            disabledContainerColor = color.copy(alpha = 0.3f)
        ),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(44.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FredokaFamily,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun TurnHistory(
    history: List<TurnEntry>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.size - 1)
    }

    if (history.isEmpty()) {
        Box(
            modifier = modifier
                .background(Color(0xFF0f172a))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No turns yet", color = TextSecondary, fontSize = 11.sp)
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.background(Color(0xFF0f172a)),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(history) { entry ->
            HistoryEntry(entry = entry)
        }
    }
}

@Composable
private fun HistoryEntry(entry: TurnEntry) {
    val dotColor = when (entry.player) {
        Team.BLUE -> TeamBlue
        Team.RED -> TeamRed
        else -> Color.Gray
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, RoundedCornerShape(4.dp))
        )
        if (entry.word == null) {
            Text("Passed", color = TextSecondary, fontSize = 11.sp)
        } else {
            Text(entry.word, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            val gainText = when {
                entry.pixelsGained == -1 -> "???"
                entry.pixelsGained == 0  -> "0.0%"
                else -> "+${entry.pixelsGained}"
            }
            Text(
                gainText,
                color = if (entry.pixelsGained > 0) Color(0xFF4ade80) else TextSecondary,
                fontSize = 10.sp
            )
        }
    }
}
