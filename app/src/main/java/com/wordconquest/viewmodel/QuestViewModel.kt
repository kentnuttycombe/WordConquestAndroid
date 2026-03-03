package com.wordconquest.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.wordconquest.quest.ALL_ENEMIES
import com.wordconquest.quest.QuestEnemy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val QUEST_PREFS = "quest_progress"
private const val KEY_DEFEATED = "defeated"

class QuestViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(QUEST_PREFS, Context.MODE_PRIVATE)

    private val _defeatedIds = MutableStateFlow(loadDefeated())
    val defeatedIds: StateFlow<Set<String>> = _defeatedIds.asStateFlow()

    val enemies: List<QuestEnemy> = ALL_ENEMIES

    fun markDefeated(enemyId: String) {
        val newSet = _defeatedIds.value + enemyId
        _defeatedIds.value = newSet
        saveDefeated(newSet)
    }

    fun isUnlocked(index: Int): Boolean {
        if (index == 0) return true
        // Enemy is unlocked if the previous enemy is defeated
        val prev = ALL_ENEMIES.getOrNull(index - 1) ?: return false
        return _defeatedIds.value.contains(prev.id)
    }

    fun isDefeated(enemyId: String) = _defeatedIds.value.contains(enemyId)

    fun resetProgress() {
        _defeatedIds.value = emptySet()
        prefs.edit().remove(KEY_DEFEATED).apply()
    }

    fun unlockAll() {
        val all = ALL_ENEMIES.map { it.id }.toSet()
        _defeatedIds.value = all
        saveDefeated(all)
    }

    private fun loadDefeated(): Set<String> {
        val str = prefs.getString(KEY_DEFEATED, "") ?: ""
        return if (str.isEmpty()) emptySet()
        else str.split(",").filter { it.isNotEmpty() }.toSet()
    }

    private fun saveDefeated(set: Set<String>) {
        prefs.edit().putString(KEY_DEFEATED, set.joinToString(",")).apply()
    }
}
