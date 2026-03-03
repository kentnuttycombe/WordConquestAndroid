package com.wordconquest.game

data class CellPos(val row: Int, val col: Int)

enum class Team {
    NONE, BLUE, RED, NEUTRAL;

    fun toTeamInt(): Int = when (this) {
        NONE -> TEAM_NONE
        BLUE -> TEAM_BLUE
        RED -> TEAM_RED
        NEUTRAL -> TEAM_NEUTRAL
    }

    companion object {
        fun fromInt(v: Int): Team = when (v) {
            TEAM_BLUE -> BLUE
            TEAM_RED -> RED
            TEAM_NEUTRAL -> NEUTRAL
            else -> NONE
        }
    }
}

enum class GameMode { PVP, PVC, TUTORIAL, QUEST, ONLINE }

enum class AiDifficulty { EASY, MEDIUM, EXPERT }

data class GameOptions(
    val boardSize: Int = DEFAULT_BOARD_SIZE,
    val turnsEach: Int = DEFAULT_TURNS_EACH,
    val timerEnabled: Boolean = false,
    val timerSeconds: Int = 30,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM
)

data class GameState(
    val grid: Array<Array<String>> = emptyGrid(),
    val gridSize: Int = DEFAULT_BOARD_SIZE,
    val selection: List<CellPos> = emptyList(),
    val currentPlayer: Team = Team.RED,  // Red goes first (human in PvC)
    val turnsLeft: Map<Team, Int> = mapOf(Team.BLUE to DEFAULT_TURNS_EACH, Team.RED to DEFAULT_TURNS_EACH),
    val maxRange: Int = DEFAULT_MAX_RANGE,
    val gameOver: Boolean = false,
    val gameMode: GameMode = GameMode.PVP,
    val message: String = "",
    val submitting: Boolean = false,
    val aiThinking: Boolean = false,
    val questEnemyIndex: Int = 0,
    // Quest state
    val questTurnCount: Int = 0,
    val frozenCells: List<FrozenCell> = emptyList(),
    val hippoFirstTurn: Boolean = false,
    val playerShortRange: Boolean = false,
    // Online state
    val onlineCode: String = "",
    val onlineIsHost: Boolean = true,
    val myTurn: Boolean = true,
    // Scores (pixel counts)
    val scoreBlue: Int = 0,
    val scoreRed: Int = 0,
    val totalPixels: Int = 1,
    // Turn history
    val history: List<TurnEntry> = emptyList(),
    // Timer
    val timerEnabled: Boolean = false,
    val timerSeconds: Int = 30,
    val timerRemaining: Int = 30
) {
    // Suppress equals/hashCode for grid arrays
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

data class FrozenCell(val row: Int, val col: Int, val turnsLeft: Int)

data class TurnEntry(
    val player: Team,
    val word: String?,
    val strength: Int,
    val pixelsGained: Int   // -1 = stealth (Snake power)
)

data class WordCandidate(
    val word: String,
    val path: List<CellPos>,
    val area: Double = 0.0,
    val score: Double = 0.0
)

private fun emptyGrid(): Array<Array<String>> =
    Array(DEFAULT_BOARD_SIZE) { Array(DEFAULT_BOARD_SIZE) { "" } }
