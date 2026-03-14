package com.example.mtg.data

import androidx.compose.runtime.mutableStateMapOf
import com.example.mtg.data.db.CardEntity
import com.example.mtg.data.db.toCard
import com.example.mtg.data.db.toEntity
import com.example.mtg.data.model.Card
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Every card the app has seen, by Scryfall id, so screens can navigate with just an id.
 * [remember] = only in memory (search results), [keep] = also saved, for cards you own or
 * have in a deck.
 */
object CardCache {
    private val cards = mutableStateMapOf<String, Card>()
    private val client = ScryfallClient()

    fun get(id: String): Card? = cards[id]

    fun remember(card: Card) {
        cards[card.id] = card
    }

    fun keep(card: Card) {
        cards[card.id] = card
        AppData.write { upsertCards(listOf(card.toEntity())) }
    }

    suspend fun fetch(id: String): Card? = get(id) ?: client.cardById(id)?.also { card ->
        withContext(Dispatchers.Main) { remember(card) }
    }

    internal fun load(entities: List<CardEntity>) {
        entities.forEach { cards[it.id] = it.toCard() }
    }
}
