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

object LifeGameStore {
    private const val PREFS = "life_counter"
    private const val KEY_GAME = "game"
    private const val MAX_UNDO = 200
    private const val KEY_RECENT = "recent_names"
    private const val KEY_GROUPS = "groups"
    private const val MAX_RECENT = 12

    private var prefs: SharedPreferences? = null

    var game by mutableStateOf(LifeGame.newGame(4, 40))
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
        runCatching {
            p.getString(KEY_RECENT, null)?.let { JSONArray(it) }?.let { a -> recentNames.addAll((0 until a.length()).map { a.getString(it) }) }
            p.getString(KEY_GROUPS, null)?.let { JSONArray(it) }?.objects()?.forEach { g ->
                groups += PlayerGroup(g.getString("name"), g.getJSONArray("players").objects().map { GroupMember(it.getString("name"), it.optInt("color")) })
            }
        }.onFailure { Log.w("LifeGameStore", "Couldn't read saved names and groups", it) }
    }

    fun update(change: (LifeGame) -> LifeGame) {
        val next = change(game)
        if (next == game) return
        undoStack.add(game)
        if (undoStack.size > MAX_UNDO) undoStack.removeAt(0)
        set(next)
    }

    fun undo(): String? {
        if (undoStack.isEmpty()) return null
        val undone = game
        val restored = undoStack.removeAt(undoStack.lastIndex)
        set(restored)
        return describeUndo(undone, restored)
    }

    private fun set(next: LifeGame) {
        game = next
        prefs?.edit()?.putString(KEY_GAME, toJson(next).toString())?.apply()
    }


    val recentNames = mutableStateListOf<String>()

    val groups = mutableStateListOf<PlayerGroup>()

    fun rememberNames(names: List<String>) {
        val clean = names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isEmpty()) return
        val rest = recentNames.filter { it !in clean }
        recentNames.clear()
        recentNames.addAll((clean + rest).take(MAX_RECENT))
        prefs?.edit()?.putString(KEY_RECENT, JSONArray(recentNames.toList()).toString())?.apply()
    }

    fun saveGroup(group: PlayerGroup) {
        val at = groups.indexOfFirst { it.name.equals(group.name, ignoreCase = true) }
        if (at >= 0) groups[at] = group else groups += group
        saveGroups()
    }

    fun deleteGroup(group: PlayerGroup) {
        groups.remove(group)
        saveGroups()
    }

    private fun saveGroups() {
        val json = JSONArray(groups.map { g ->
            JSONObject().apply {
                put("name", g.name)
                put("players", JSONArray(g.players.map { JSONObject().apply { put("name", it.name); put("color", it.color) } }))
            }
        })
        prefs?.edit()?.putString(KEY_GROUPS, json.toString())?.apply()
    }

    private fun toJson(g: LifeGame) = JSONObject().apply {
        put("startingLife", g.startingLife)
        put("format", g.format.name)
        put("players", JSONArray(g.players.map { p ->
            JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("color", p.color)
                put("life", p.life)
                put("conceded", p.conceded)
                if (p.flipped) put("flipped", true)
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
                conceded = p.optBoolean("conceded"),
                flipped = p.optBoolean("flipped"),
            )
        }
        val history = json.optJSONArray("history")?.objects()?.filter { it.optString("kind", "Life") == "Life" }?.mapNotNull { e ->
            runCatching {
                LifeEvent(
                    playerId = e.getInt("player"),
                    delta = e.getInt("delta"),
                    valueAfter = e.getInt("after"),
                    at = e.getLong("at"),
                )
            }.getOrNull()
        }.orEmpty()
        return LifeGame(
            players = players,
            startingLife = json.getInt("startingLife"),
            format = runCatching { LifeFormat.valueOf(json.optString("format")) }.getOrDefault(LifeFormat.Commander),
            history = history,
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}

data class GroupMember(val name: String, val color: Int)

data class PlayerGroup(val name: String, val players: List<GroupMember>)
