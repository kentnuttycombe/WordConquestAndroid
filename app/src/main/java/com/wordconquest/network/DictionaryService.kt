package com.wordconquest.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Dictionary validation service.
 * Primary: local dictionary.txt loaded from assets.
 * Fallback: dictionaryapi.dev remote API.
 */
class DictionaryService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private var dictionarySet: HashSet<String>? = null
    private var scientificSet: HashSet<String>? = null

    /**
     * Load dictionary.txt from assets into a Set.
     * Called once on game start; subsequent calls are no-ops.
     */
    suspend fun loadDictionary() = withContext(Dispatchers.IO) {
        if (dictionarySet != null) return@withContext
        try {
            val set = HashSet<String>()
            context.assets.open("dictionary.txt").use { stream ->
                BufferedReader(InputStreamReader(stream)).forEachLine { line ->
                    val word = line.trim().uppercase()
                    if (word.isNotEmpty()) set.add(word)
                }
            }
            dictionarySet = set
        } catch (e: Exception) {
            // Asset not found; will fall back to remote API
            dictionarySet = HashSet()
        }
    }

    /**
     * Load scientific_terms.txt from assets.
     */
    suspend fun loadScientificTerms() = withContext(Dispatchers.IO) {
        if (scientificSet != null) return@withContext
        try {
            val set = HashSet<String>()
            context.assets.open("scientific_terms.txt").use { stream ->
                BufferedReader(InputStreamReader(stream)).forEachLine { line ->
                    val word = line.trim().uppercase()
                    if (word.isNotEmpty()) set.add(word)
                }
            }
            scientificSet = set
        } catch (e: Exception) {
            scientificSet = HashSet()
        }
    }

    fun getDictionarySet(): Set<String> = dictionarySet ?: emptySet()
    fun getScientificSet(): Set<String> = scientificSet ?: emptySet()

    /**
     * Validate a word.
     * 1. Check local dictionary
     * 2. If not found locally, returns false (remote API disabled for speed)
     */
    suspend fun validateWord(word: String, useScientific: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            val upper = word.uppercase()

            // Scientific mode: accept science terms too
            if (useScientific) {
                val sci = scientificSet
                if (sci != null && sci.contains(upper)) return@withContext true
            }

            val dict = dictionarySet
            if (dict != null) {
                return@withContext dict.contains(upper)
            }

            // Fallback: remote API
            return@withContext validateRemote(upper)
        }

    private fun validateRemote(word: String): Boolean {
        return try {
            val url = "https://api.dictionaryapi.dev/api/v2/entries/en/${word.lowercase()}"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
