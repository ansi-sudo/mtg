package com.example.mtg.data

import androidx.compose.runtime.mutableStateMapOf
import com.example.mtg.data.model.Card
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Every card the app has seen (search results, your collection), by Scryfall id, so screens
 * can navigate with just an id.
 */
object CardCache {
    private val cards = mutableStateMapOf<String, Card>()
    private val client = ScryfallClient()

    fun get(id: String): Card? = cards[id]

    fun remember(card: Card) {
        cards[card.id] = card
    }

    /** From memory, otherwise from Scryfall (e.g. a search result after the app was killed). */
    suspend fun fetch(id: String): Card? = get(id) ?: client.cardById(id)?.also { card ->
        withContext(Dispatchers.Main) { remember(card) }
    }
}
