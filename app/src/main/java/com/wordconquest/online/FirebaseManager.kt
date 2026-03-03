package com.wordconquest.online

import com.google.firebase.database.*
import com.wordconquest.game.CellPos
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

data class OnlineMove(
    val word: String?,
    val path: List<CellPos>,
    val strength: Int,
    val type: String,  // "word" | "pass"
    val moveCount: Int
)

data class LobbyState(
    val code: String,
    val guestJoined: Boolean,
    val grid: Array<Array<String>>?,
    val ready: Boolean
)

/**
 * Firebase Realtime Database manager for online multiplayer.
 * Database paths match the web version exactly:
 *   games/{code}/grid
 *   games/{code}/lastMove
 *   games/{code}/moveCount
 *   games/{code}/guestJoined
 */
class FirebaseManager {

    private val db = FirebaseDatabase.getInstance()
    private var gameRef: DatabaseReference? = null
    private var gameCode = ""

    private var localMoveCount = 0

    // ===== Create / Join =====

    /**
     * Create a new game as host. Generates a 6-char code and writes initial state.
     */
    suspend fun createGame(grid: Array<Array<String>>): String =
        suspendCancellableCoroutine { cont ->
            val code = generateCode()
            gameCode = code
            gameRef = db.getReference("games/$code")

            val gridData = grid.map { row -> row.toList() }
            val data = mapOf(
                "grid" to gridData,
                "host" to true,
                "guestJoined" to false,
                "moveCount" to 0,
                "lastMove" to null,
                "created" to ServerValue.TIMESTAMP
            )

            gameRef?.setValue(data)
                ?.addOnSuccessListener { cont.resume(code) }
                ?.addOnFailureListener { cont.resumeWithException(it) }
        }

    /**
     * Join an existing game as guest.
     * Returns the shared grid from host.
     */
    suspend fun joinGame(code: String): Array<Array<String>> =
        suspendCancellableCoroutine { cont ->
            gameCode = code
            gameRef = db.getReference("games/$code")

            // Mark guest joined
            gameRef?.child("guestJoined")?.setValue(true)

            // Read grid
            gameRef?.child("grid")?.get()
                ?.addOnSuccessListener { snap ->
                    try {
                        @Suppress("UNCHECKED_CAST")
                        val raw = snap.value as? List<List<String>>
                        if (raw != null) {
                            val grid = raw.map { it.toTypedArray() }.toTypedArray()
                            cont.resume(grid)
                        } else {
                            cont.resumeWithException(Exception("Game not found: $code"))
                        }
                    } catch (e: Exception) {
                        cont.resumeWithException(e)
                    }
                }
                ?.addOnFailureListener { cont.resumeWithException(it) }
        }

    /**
     * Observe lobby state: waits for guest to join.
     */
    fun observeLobby(): Flow<LobbyState> = callbackFlow {
        val ref = gameRef?.child("guestJoined") ?: return@callbackFlow
        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val joined = snap.getValue(Boolean::class.java) ?: false
                trySend(LobbyState(
                    code = gameCode,
                    guestJoined = joined,
                    grid = null,
                    ready = joined
                ))
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Push a move to Firebase.
     */
    suspend fun pushMove(move: OnlineMove): Unit = suspendCancellableCoroutine { cont ->
        val ref = gameRef ?: run { cont.resume(Unit); return@suspendCancellableCoroutine }
        localMoveCount++
        val moveData = mapOf(
            "word" to move.word,
            "path" to move.path.map { mapOf("r" to it.row, "c" to it.col) },
            "strength" to move.strength,
            "type" to move.type,
            "moveCount" to localMoveCount
        )
        ref.child("lastMove").setValue(moveData)
            .addOnSuccessListener { cont.resume(Unit) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    /**
     * Observe incoming moves from opponent.
     */
    fun observeMoves(): Flow<OnlineMove> = callbackFlow {
        val ref = gameRef?.child("lastMove") ?: return@callbackFlow
        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                try {
                    val data = snap.value as? Map<*, *> ?: return
                    val mc = (data["moveCount"] as? Long)?.toInt() ?: return
                    if (mc <= localMoveCount) return  // our own move or old

                    val type = data["type"] as? String ?: "word"
                    val word = data["word"] as? String
                    val strength = (data["strength"] as? Long)?.toInt() ?: 1
                    @Suppress("UNCHECKED_CAST")
                    val pathRaw = data["path"] as? List<Map<*, *>> ?: emptyList()
                    val path = pathRaw.map {
                        CellPos(
                            row = (it["r"] as? Long)?.toInt() ?: 0,
                            col = (it["c"] as? Long)?.toInt() ?: 0
                        )
                    }
                    localMoveCount = mc
                    trySend(OnlineMove(word, path, strength, type, mc))
                } catch (e: Exception) { /* ignore parse errors */ }
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun disconnect() {
        gameRef?.child("presence")?.removeValue()
        gameRef = null
    }

    private fun generateCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
