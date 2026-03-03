package com.wordconquest.quest

import com.wordconquest.game.*

/**
 * Handles quest-specific power effects applied pre/post turn.
 */
class QuestEngine {

    /**
     * Apply pre-turn power effects (called before the active player takes their turn).
     */
    fun applyPreTurnPower(
        state: GameState,
        enemy: QuestEnemy,
        territory: TerritoryMap?
    ): GameState {
        return when (enemy.power) {
            "shakeup" -> applyShakeup(state, enemy)
            "shove"   -> applyShove(state, enemy)
            "spells"  -> applyWalrusSpell(state, enemy, territory)
            else      -> state
        }
    }

    /**
     * Apply post-turn power effects (called after the active player submits/passes).
     */
    fun applyPostTurnPower(
        state: GameState,
        enemy: QuestEnemy,
        territory: TerritoryMap?
    ): GameState {
        return state
    }

    // ===== Shakeup (Rowdy Raccoon) =====
    // Scramble the board every 2 turns (when questTurnCount % 2 == 0)
    private fun applyShakeup(state: GameState, enemy: QuestEnemy): GameState {
        if (state.questTurnCount % 2 != 0) return state
        val newGrid = GameEngine.shakeupGrid(state.grid, state.gridSize)
        return state.copy(
            grid = newGrid,
            message = "Rowdy Raccoon scrambles the board!",
            selection = emptyList()
        )
    }

    // ===== Shove (Pushy Possum) =====
    // Shove board in a random direction every 3 turns
    private fun applyShove(state: GameState, enemy: QuestEnemy): GameState {
        if (state.questTurnCount % 3 != 0) return state
        val direction = (0..3).random()
        val dirName = listOf("up", "down", "left", "right")[direction]
        val newGrid = GameEngine.shoveGrid(state.grid, state.gridSize, direction)
        return state.copy(
            grid = newGrid,
            message = "Pushy Possum shoves the board $dirName!",
            selection = emptyList()
        )
    }

    // ===== Walrus spells =====
    private var walrusSpellsUsed = 0
    private var walrusSpellOrder = listOf("shove", "freeze", "doubleturn")

    private fun applyWalrusSpell(state: GameState, enemy: QuestEnemy, territory: TerritoryMap?): GameState {
        // Cast spells on AI turns 3, 5, 7 (questTurnCount)
        val spellTurns = listOf(3, 5, 7)
        if (state.questTurnCount !in spellTurns) return state
        if (walrusSpellsUsed >= walrusSpellOrder.size) return state

        val spell = walrusSpellOrder[walrusSpellsUsed]
        walrusSpellsUsed++

        return when (spell) {
            "shove" -> {
                val dir = (0..3).random()
                val newGrid = GameEngine.shoveGrid(state.grid, state.gridSize, dir)
                state.copy(
                    grid = newGrid,
                    message = "Wizardly Walrus casts Shove!",
                    selection = emptyList()
                )
            }
            "freeze" -> {
                val frozen = GameEngine.freezeRandomCells(state.grid, state.gridSize, 4, 2)
                state.copy(
                    frozenCells = state.frozenCells + frozen,
                    message = "Wizardly Walrus casts Freeze! ${frozen.size} cells frozen."
                )
            }
            "doubleturn" -> {
                // AI (Blue) gets an extra turn — handled in advanceTurn
                state.copy(message = "Wizardly Walrus casts Double Turn!")
            }
            else -> state
        }
    }
}
