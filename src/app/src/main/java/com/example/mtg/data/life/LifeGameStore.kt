package com.example.mtg.data.life

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * The current game, saved on every change so it survives leaving the app (phone locks,
 * someone checks a card...). The undo stack is memory only.
 */
object LifeGameStore {
    private const val PREFS = "life_counter"
    private const val KEY_GAME = "game"
    private const val MAX_UNDO = 200

    private var prefs: SharedPreferences? = null

    var game by mutableStateOf(LifeGame.newGame(2, 20))
        private set

    private val undoStack = mutableStateListOf<LifeGame>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        p.getString(KEY_GAME, null)?.let { json ->
            runCatching { game = fromJson(JSONObject(json)) }
                .onFailure { Log.w("LifeGameStore", "Couldn't read the saved game; starting fresh", it) }
        }
    }

    fun update(change: (LifeGame) -> LifeGame) {
        val next = change(game)
        if (next == game) return
        undoStack.add(game)
        if (undoStack.size > MAX_UNDO) undoStack.removeAt(0)
        set(next)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        set(undoStack.removeAt(undoStack.lastIndex))
    }

    private fun set(next: LifeGame) {
        game = next
        prefs?.edit()?.putString(KEY_GAME, toJson(next).toString())?.apply()
    }

    private fun toJson(g: LifeGame) = JSONObject().apply {
        put("startingLife", g.startingLife)
        put("players", JSONArray(g.players.map { p ->
            JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("color", p.color)
                put("life", p.life)
            }
        }))
        put("history", JSONArray(g.history.map { e ->
            JSONObject().apply {
                put("player", e.playerId)
                put("delta", e.delta)
                put("after", e.valueAfter)
                put("at", e.at)
            }
        }))
    }

    private fun fromJson(json: JSONObject): LifeGame {
        val players = json.getJSONArray("players").objects().map { p ->
            LifePlayer(
                id = p.getInt("id"),
                name = p.getString("name"),
                color = p.optInt("color"),
                life = p.getInt("life"),
            )
        }
        val history = json.optJSONArray("history")?.objects()?.mapNotNull { e ->
            runCatching {
                LifeEvent(
                    playerId = e.getInt("player"),
                    delta = e.getInt("delta"),
                    valueAfter = e.getInt("after"),
                    at = e.getLong("at"),
                )
            }.getOrNull()
        }.orEmpty()
        return LifeGame(players = players, startingLife = json.getInt("startingLife"), history = history)
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
