package com.wordconquest.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wordconquest.game.*
import com.wordconquest.network.DictionaryService
import com.wordconquest.quest.QuestEngine
import com.wordconquest.quest.ALL_ENEMIES
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val dictionaryService = DictionaryService(application)
    private val questEngine = QuestEngine()

    // ===== Mutable state =====
    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    // Territory map (lives outside state because it's mutable and large)
    private var territory: TerritoryMap? = null

    // Internal resolution: 60px per cell. Territory bitmap is always drawn scaled to canvas width.
    // The canvas only needs cellPx for touch-to-cell mapping (computed in Canvas itself).
    private val cellPx: Int = 60

    // Options
    var options = GameOptions()

    // Pending flash/particle triggers (observed by UI)
    private val _flashEvent = MutableStateFlow<FlashEvent?>(null)
    val flashEvent: StateFlow<FlashEvent?> = _flashEvent.asStateFlow()

    private val _particleEvent = MutableStateFlow<ParticleEvent?>(null)
    val particleEvent: StateFlow<ParticleEvent?> = _particleEvent.asStateFlow()

    // Timer
    private var timerJob: Job? = null

    // Snake stealth moves
    private val snakeMoves = mutableListOf<TerritoryMap.StealthMove>()

    // Walrus spell tracking
    private var walrusSpellsUsed = 0
    private var walrusSpellOrder = listOf<String>()
    private var walrusDoubleNext = false

    // Hippo double-turn
    private var hippoFirstTurn = false

    // Online
    private var onlineCode = ""
    private var onlineIsHost = true

    // ===== Initialization =====

    fun initGame(
        mode: GameMode,
        opts: GameOptions = GameOptions(),
        questEnemyIndex: Int = 0,
        onlineCode: String = "",
        onlineIsHost: Boolean = true
    ) {
        viewModelScope.launch {
            options = opts
            this@GameViewModel.onlineCode = onlineCode
            this@GameViewModel.onlineIsHost = onlineIsHost

            val enemy = if (mode == GameMode.QUEST) ALL_ENEMIES.getOrNull(questEnemyIndex) else null
            val boardSize = enemy?.boardSize ?: opts.boardSize
            val turnsEach = enemy?.turns ?: opts.turnsEach
            val aiDiff = enemy?.aiDiff ?: opts.aiDifficulty
            val maxRange = if (enemy?.power == "range") 7 else DEFAULT_MAX_RANGE

            // Load dictionary
            dictionaryService.loadDictionary()
            if (enemy?.power == "science") {
                dictionaryService.loadScientificTerms()
            }

            // Generate grid
            val bag = GameEngine.letterBagFor(enemy?.power)
            val grid = if (mode == GameMode.TUTORIAL) {
                TUTORIAL_GRID.map { it.toTypedArray() }.toTypedArray()
            } else {
                GameEngine.generateGrid(boardSize, bag)
            }

            // Territory
            territory = TerritoryMap(boardSize, cellPx)

            // Apply headstart for Dastardly Duck
            if (enemy?.power == "headstart") {
                territory?.applyHeadstart(TEAM_BLUE)
            }

            // In PvC: Blue = CPU, Red = Human. Red goes first ... actually in web version Blue goes first.
            // Web: "player = 'blue'" initially in PvC, and CPU (blue) takes turn first.
            // So in PvC, Blue = CPU goes first.
            val startPlayer = if (mode == GameMode.PVP || mode == GameMode.TUTORIAL) Team.RED else Team.BLUE

            // Walrus spell order
            if (enemy?.power == "spells") {
                walrusSpellOrder = listOf("shove", "freeze", "doubleturn").shuffled()
                walrusSpellsUsed = 0
            }

            val totalPx = boardSize * cellPx * boardSize * cellPx

            _state.value = GameState(
                grid = grid,
                gridSize = boardSize,
                selection = emptyList(),
                currentPlayer = startPlayer,
                turnsLeft = mapOf(
                    Team.BLUE to (enemy?.aiTurns ?: turnsEach),
                    Team.RED to turnsEach
                ),
                maxRange = maxRange,
                gameOver = false,
                gameMode = mode,
                message = if (mode == GameMode.PVC || mode == GameMode.QUEST) "CPU is thinking…" else "Red's turn",
                submitting = false,
                aiThinking = mode == GameMode.PVC || mode == GameMode.QUEST,
                questEnemyIndex = questEnemyIndex,
                questTurnCount = 0,
                frozenCells = emptyList(),
                hippoFirstTurn = false,
                playerShortRange = false,
                onlineCode = onlineCode,
                onlineIsHost = onlineIsHost,
                myTurn = if (mode == GameMode.ONLINE) onlineIsHost else true,
                totalPixels = totalPx,
                history = emptyList(),
                timerEnabled = opts.timerEnabled || enemy?.power == "impatience",
                timerSeconds = if (enemy?.power == "impatience") 15 else opts.timerSeconds,
                timerRemaining = if (enemy?.power == "impatience") 15 else opts.timerSeconds
            )

            // CPU takes first turn in PvC/Quest
            if (mode == GameMode.PVC || mode == GameMode.QUEST) {
                delay(600)
                aiTakeTurn()
            }

            // Start timer for Red's first turn (PvP only, after human player is set)
            if (mode == GameMode.PVP && opts.timerEnabled) {
                startTimer()
            }
        }
    }

    // No-op: territory uses fixed internal resolution. Canvas handles its own cellPxF.
    fun setCellPx(px: Int) { /* Internal resolution is fixed at 60px/cell */ }

    // ===== Selection =====

    fun onCellTap(cell: CellPos) {
        val s = _state.value
        if (s.gameOver || s.submitting || s.aiThinking) return
        if (s.gameMode == GameMode.ONLINE && !s.myTurn) return
        if (s.gameMode == GameMode.TUTORIAL && !canSelectInTutorial(cell)) return

        val grid = s.grid

        // Deselect if already selected
        if (s.selection.contains(cell)) {
            // Only allow deselecting the last cell
            if (s.selection.last() == cell) {
                _state.update { it.copy(selection = it.selection.dropLast(1)) }
            }
            return
        }

        val canSel = GameEngine.canSelect(
            current = s.selection,
            next = cell,
            grid = grid,
            maxRange = if (s.playerShortRange) 2 else s.maxRange,
            frozenCells = s.frozenCells,
            splitboard = currentEnemyPower() == "splitboard",
            gridSize = s.gridSize,
            playerIsRed = true
        )
        if (!canSel) return

        val newSel = s.selection + cell
        val word = newSel.map { grid[it.row][it.col] }.joinToString("")
        _state.update { it.copy(
            selection = newSel,
            message = word
        )}
    }

    fun clearSelection() {
        _state.update { it.copy(selection = emptyList(), message = "") }
    }

    fun undoLastCell() {
        val s = _state.value
        if (s.selection.isEmpty()) return
        val newSel = s.selection.dropLast(1)
        val word = newSel.map { s.grid[it.row][it.col] }.joinToString("")
        _state.update { it.copy(selection = newSel, message = word) }
    }

    // ===== Submit =====

    fun submitWord() {
        val s = _state.value
        if (s.gameOver || s.submitting || s.aiThinking) return
        if (s.gameMode == GameMode.ONLINE && !s.myTurn) return
        if (s.selection.size < MIN_WORD_LENGTH) {
            _state.update { it.copy(message = "Minimum 3 letters!") }
            return
        }

        val word = s.selection.map { s.grid[it.row][it.col] }.joinToString("")
        val strength = GameEngine.strengthForLength(s.selection.size)

        // Tutorial: skip validation
        if (s.gameMode == GameMode.TUTORIAL) {
            finalizeWord(word, strength, s.selection.toList())
            return
        }

        // Quest: Nerdy Newt — only number words
        val enemy = currentEnemy()
        if (enemy?.power == "numbers") {
            val valid = NEWT_NUMBER_WORDS.contains(word.uppercase())
            if (!valid) {
                _state.update { it.copy(message = "\"$word\" is not valid! Only number words allowed.") }
                return
            }
            finalizeWord(word, strength, s.selection.toList())
            return
        }

        // Decisive Dog: selections are permanent — validate immediately
        val isDecisive = enemy?.power == "decisive"

        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = "Checking \"$word\"…") }

            val valid = dictionaryService.validateWord(
                word,
                useScientific = enemy?.power == "science"
            )

            if (!valid) {
                if (isDecisive) {
                    // Lose turn
                    _state.update { it.copy(
                        submitting = false,
                        selection = emptyList(),
                        message = "\"$word\" invalid — you lose your turn!"
                    )}
                    passWithoutChoice()
                } else {
                    _state.update { it.copy(
                        submitting = false,
                        message = "\"$word\" is not a valid word!"
                    )}
                }
                return@launch
            }

            _state.update { it.copy(submitting = false) }
            finalizeWord(word, strength, s.selection.toList())
        }
    }

    private fun finalizeWord(word: String, strength: Int, path: List<CellPos>) {
        val s = _state.value
        val terr = territory ?: return

        // Collinear check
        val area = GameEngine.polygonArea(path,
            cellCenterX = { col -> col * cellPx + cellPx / 2 },
            cellCenterY = { row -> row * cellPx + cellPx / 2 }
        )
        val isCollinear = area < 1.0

        // Stealth: don't update territory visually yet (Snake power)
        val isSnake = currentEnemyPower() == "stealth"

        val currentTeamInt = s.currentPlayer.toTeamInt()
        val superStrength = currentEnemyPower() == "superstrength"

        var pixelsGained = 0

        if (!isCollinear) {
            if (isSnake) {
                // Record for later reveal
                snakeMoves.add(TerritoryMap.StealthMove(path, currentTeamInt, strength))
                pixelsGained = -1  // marker for stealth
            } else {
                val before = terr.countScores()
                terr.applyCapture(path, currentTeamInt, strength, superStrength)
                val after = terr.countScores()
                pixelsGained = when (s.currentPlayer) {
                    Team.BLUE -> (after[TEAM_BLUE] ?: 0) - (before[TEAM_BLUE] ?: 0)
                    Team.RED  -> (after[TEAM_RED]  ?: 0) - (before[TEAM_RED]  ?: 0)
                    else -> 0
                }

                // Trigger flash
                _flashEvent.value = FlashEvent(path, s.currentPlayer)
            }
        }

        // Remove used letters
        val newGrid = s.grid.map { it.clone() }.toTypedArray()
        GameEngine.removeUsedLetters(newGrid, path)

        // Update scores
        val scores = terr.countScores()
        val totalPx = terr.totalPixels()

        val newHistory = s.history + TurnEntry(
            player = s.currentPlayer,
            word = word,
            strength = strength,
            pixelsGained = pixelsGained
        )

        val msg = when {
            isCollinear -> "\"$word\" accepted — no territory (collinear)."
            isSnake -> "\"$word\" played (hidden)."
            else -> "\"$word\" played! +${GameEngine.formatScorePercent(pixelsGained, totalPx)}"
        }

        _state.update { it.copy(
            grid = newGrid,
            selection = emptyList(),
            message = msg,
            history = newHistory,
            scoreBlue = scores[TEAM_BLUE] ?: 0,
            scoreRed  = scores[TEAM_RED]  ?: 0,
            totalPixels = totalPx
        )}

        advanceTurn()
    }

    // ===== Pass =====

    fun passWord() {
        val s = _state.value
        if (s.gameOver || s.submitting || s.aiThinking) return
        val newHistory = s.history + TurnEntry(s.currentPlayer, null, 0, 0)
        _state.update { it.copy(
            selection = emptyList(),
            history = newHistory,
            message = "Turn passed."
        )}
        passWithoutChoice()
    }

    private fun passWithoutChoice() {
        advanceTurn()
    }

    // ===== Turn advancement =====

    private fun advanceTurn() {
        stopTimer()
        val s = _state.value
        val mode = s.gameMode
        val enemy = currentEnemy()

        // Quest post-turn powers
        var newState = s
        if (mode == GameMode.QUEST && enemy != null) {
            newState = questEngine.applyPostTurnPower(newState, enemy, territory)
        }

        // Decrement turns
        val newTurns = newState.turnsLeft.toMutableMap()
        val dec = newTurns[newState.currentPlayer] ?: 0
        newTurns[newState.currentPlayer] = dec - 1

        // Check game over
        val blueDone = (newTurns[Team.BLUE] ?: 0) <= 0
        val redDone = (newTurns[Team.RED] ?: 0) <= 0
        val gameOver = blueDone && redDone

        if (gameOver) {
            endGame(newState, newTurns)
            return
        }

        // Next player
        val nextPlayer = when {
            // Hippo double-turn: Blue plays twice
            mode == GameMode.QUEST && enemy?.power == "doubleturn" && !hippoFirstTurn -> {
                hippoFirstTurn = true
                Team.BLUE  // Blue plays again
            }
            else -> {
                hippoFirstTurn = false
                if (newState.currentPlayer == Team.BLUE) Team.RED else Team.BLUE
            }
        }

        // If one player is done, skip them
        val effectiveNext = when {
            nextPlayer == Team.BLUE && (newTurns[Team.BLUE] ?: 0) <= 0 -> Team.RED
            nextPlayer == Team.RED && (newTurns[Team.RED] ?: 0) <= 0 -> Team.BLUE
            else -> nextPlayer
        }

        // Quest: tick frozen cells
        val newFrozen = GameEngine.tickFrozenCells(newState.frozenCells)

        // Quest pre-turn powers
        var postState = newState.copy(
            currentPlayer = effectiveNext,
            turnsLeft = newTurns,
            frozenCells = newFrozen,
            questTurnCount = newState.questTurnCount + 1,
            aiThinking = false,
            selection = emptyList()
        )

        if (mode == GameMode.QUEST && enemy != null) {
            postState = questEngine.applyPreTurnPower(postState, enemy, territory)
        }

        _state.value = postState

        // AI turn?
        val isAiTurn = (mode == GameMode.PVC && effectiveNext == Team.BLUE) ||
                       (mode == GameMode.QUEST && effectiveNext == Team.BLUE)

        if (isAiTurn) {
            _state.update { it.copy(aiThinking = true, message = "CPU thinking…") }
            viewModelScope.launch {
                delay(600)
                aiTakeTurn()
            }
        } else {
            // Start human timer
            val cur = _state.value
            if (cur.timerEnabled) startTimer()
            _state.update { it.copy(
                message = if (effectiveNext == Team.RED) "Your turn!" else "Blue's turn"
            )}
        }
    }

    private fun endGame(s: GameState, finalTurns: Map<Team, Int>) {
        val terr = territory

        // Snake: reveal all stealth moves
        if (currentEnemyPower() == "stealth" && snakeMoves.isNotEmpty()) {
            terr?.revealStealthMoves(snakeMoves)
            snakeMoves.clear()
        }

        val scores = terr?.countScores() ?: emptyMap()
        val blueScore = scores[TEAM_BLUE] ?: 0
        val redScore = scores[TEAM_RED] ?: 0
        val total = terr?.totalPixels() ?: 1

        val winner = when {
            blueScore > redScore -> Team.BLUE
            redScore > blueScore -> Team.RED
            else -> Team.NONE
        }

        val winMsg = when (winner) {
            Team.BLUE -> if (s.gameMode == GameMode.QUEST) "${currentEnemy()?.name} wins!" else "Blue Wins!"
            Team.RED -> "Red Wins!"
            else -> "Tie!"
        }

        _state.update { it.copy(
            gameOver = true,
            turnsLeft = finalTurns,
            message = winMsg,
            aiThinking = false,
            scoreBlue = blueScore,
            scoreRed = redScore,
            totalPixels = total
        )}

        stopTimer()
    }

    // ===== AI =====

    private suspend fun aiTakeTurn() {
        val s = _state.value
        if (s.gameOver) return

        val enemy = currentEnemy()
        val power = enemy?.power
        val diff = enemy?.aiDiff ?: options.aiDifficulty
        val ai = AiPlayer(diff)

        val gridSize = s.gridSize
        val grid = s.grid

        // Determine AI word set and constraints
        val (wordSet, prefixSet) = when (power) {
            "science"     -> buildPenguinSets()
            "selfobsessed" -> AiPlayer.buildCondorWordSets()
            "numbers"     -> AiPlayer.buildNewtWordSets()
            else          -> AiPlayer.buildWordSets(AI_WORDS_RAW)
        }

        val aiRange = if (power == "range") 7 else if (power == "numbers") 3 else DEFAULT_MAX_RANGE
        val aiMaxLen = when (power) {
            "shortwords" -> 3
            "science", "selfobsessed" -> 8
            "numbers" -> 9
            "range" -> 4
            else -> 5
        }
        val aiMinLen = if (power == "science" || power == "selfobsessed") 6 else MIN_WORD_LENGTH
        val halfStart = if (power == "splitboard") gridSize / 2 else 0
        val maxCandidates = if (power == "selfobsessed") 200 else 0

        val candidates = withContext(Dispatchers.Default) {
            ai.findWords(
                grid = grid,
                gridSize = gridSize,
                wordSet = wordSet,
                prefixSet = prefixSet,
                maxRange = aiRange,
                minLen = aiMinLen,
                maxLen = aiMaxLen,
                halfStart = halfStart,
                maxCandidates = maxCandidates
            )
        }

        val totalPx = territory?.totalPixels() ?: (gridSize * cellPx).let { it * it }
        val best = ai.chooseBestWord(candidates, cellPx, totalPx, power)

        if (best == null) {
            // AI passes
            val newHistory = s.history + TurnEntry(Team.BLUE, null, 0, 0)
            _state.update { it.copy(
                aiThinking = false,
                history = newHistory,
                message = "CPU passed."
            )}
            advanceTurn()
            return
        }

        val strength = GameEngine.strengthForLength(best.path.size)
        val superStr = power == "superstrength"

        // Animate selection briefly
        _state.update { it.copy(selection = best.path) }
        delay(400)

        finalizeWord(best.word, strength, best.path)
    }

    // ===== Timer =====

    private fun startTimer() {
        stopTimer()
        val timerSecs = _state.value.timerSeconds
        _state.update { it.copy(timerRemaining = timerSecs) }
        timerJob = viewModelScope.launch {
            var remaining = timerSecs
            while (remaining > 0) {
                delay(1000)
                remaining--
                _state.update { it.copy(timerRemaining = remaining) }
            }
            // Time up — auto-pass
            _state.update { it.copy(message = "Time's up!") }
            passWord()
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // ===== Helpers =====

    private fun currentEnemy() = if (_state.value.gameMode == GameMode.QUEST)
        ALL_ENEMIES.getOrNull(_state.value.questEnemyIndex) else null

    private fun currentEnemyPower() = currentEnemy()?.power

    private fun canSelectInTutorial(cell: CellPos): Boolean = true  // Tutorial allows any valid selection

    private fun buildPenguinSets(): Pair<Set<String>, Set<String>> {
        val sci = dictionaryService.getScientificSet()
        val filtered = sci.filter { it.length >= 6 }.toHashSet()
        val prefixSet = HashSet<String>()
        for (w in filtered) for (i in 1..w.length) prefixSet.add(w.substring(0, i))
        return filtered to prefixSet
    }

    // Get territory bitmap for rendering
    fun getTerritoryBitmap() = territory?.getRenderBitmap()

    fun getTerritoryMap() = territory
}

// ===== Events for one-shot UI triggers =====
data class FlashEvent(val path: List<CellPos>, val team: Team)
data class ParticleEvent(val x: Float, val y: Float, val team: Team)
