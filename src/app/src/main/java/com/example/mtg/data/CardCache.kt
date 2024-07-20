package com.example.mtg.data

import androidx.compose.runtime.mutableStateMapOf
import com.example.mtg.data.model.Card

/**
 * Every card the app has seen (search results, your collection), by Scryfall id, so screens
 * can navigate with just an id.
 */
object CardCache {
    private val cards = mutableStateMapOf<String, Card>()

    fun get(id: String): Card? = cards[id]

    fun remember(card: Card) {
        cards[card.id] = card
    }
}
