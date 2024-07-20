package com.example.mtg.data.decks

import androidx.compose.runtime.mutableStateListOf
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.SampleData
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.MtgColor
import java.util.UUID

// In memory like the collection. One sample deck so the list isn't empty.
object DeckStore {
    // TODO save decks too
    private val deckList = mutableStateListOf(
        Deck(
            id = "sample-deck",
            name = "Jund Lands",
            format = DeckFormat.Modern,
            cover = SampleData.wrenn,
            colors = listOf(MtgColor.Black, MtgColor.Red, MtgColor.Green),
            cards = listOf(
                DeckCard(SampleData.wrenn, 4),
                DeckCard(SampleData.bolt, 4),
                DeckCard(SampleData.sheoldred, 2),
                DeckCard(SampleData.llanowar, 4),
            ),
        )
    )

    val decks: List<Deck> get() = deckList

    fun deck(id: String): Deck? = deckList.firstOrNull { it.id == id }

    fun create(name: String, format: DeckFormat): Deck {
        val deck = Deck("deck-" + UUID.randomUUID(), name.trim(), format, null, emptyList(), emptyList())
        deckList += deck
        return deck
    }

    /** How many copies of a card (any printing) you own. */
    fun owned(card: DeckCard): Int =
        CollectionStore.copies.filter { it.card.name == card.card.name }.sumOf { it.quantity }

    fun ownedCount(deck: Deck): Int = deck.cards.sumOf { minOf(it.quantity, owned(it)) }
}
