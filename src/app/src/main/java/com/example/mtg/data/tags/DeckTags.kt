package com.example.mtg.data.tags

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.edit
import org.json.JSONArray

/**
 * Free text tags per deck ("budget", "for the kids", "cube"...). Kept apart from the decks in
 * their own prefs file so the deck JSON doesn't change. Case insensitive duplicates are ignored.
 */
object DeckTags {

    private var prefs: SharedPreferences? = null
    private val tags = mutableStateMapOf<String, List<String>>()

    fun init(context: Context) {
        val p = context.getSharedPreferences("deck_tags", Context.MODE_PRIVATE)
        prefs = p
        p.all.forEach { (deckId, json) ->
            (json as? String)?.let { tags[deckId] = decode(it) }
        }
    }

    fun of(deckId: String): List<String> = tags[deckId].orEmpty()

    fun add(deckId: String, tag: String) {
        val clean = tag.trim()
        if (clean.isEmpty() || of(deckId).any { it.equals(clean, ignoreCase = true) }) return
        save(deckId, of(deckId) + clean)
    }

    fun remove(deckId: String, tag: String) = save(deckId, of(deckId) - tag)

    private fun save(deckId: String, list: List<String>) {
        if (list.isEmpty()) tags.remove(deckId) else tags[deckId] = list
        prefs?.edit {
            if (list.isEmpty()) remove(deckId) else putString(deckId, JSONArray(list).toString())
        }
    }

    private fun decode(json: String): List<String> = runCatching {
        val array = JSONArray(json)
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())
}
