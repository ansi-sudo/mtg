package com.example.mtg.data

import androidx.compose.runtime.mutableStateMapOf
import com.example.mtg.data.model.Card

/**
 * Every card the app has seen (search results, sample data), by Scryfall id, so screens
 * can navigate with just an id. Memory only for now.
 */
object CardCache {
    private val cards = mutableStateMapOf<String, Card>()

    init {
        SampleData.copies.forEach { remember(it.card) }
    }

    fun get(id: String): Card? = cards[id]

    fun remember(card: Card) {
        cards[card.id] = card
    }
}
