package com.example.mtg.data.decks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.LocalStore
import com.example.mtg.data.SampleData
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.MtgColor
import java.util.UUID

/**
 * Decks, saved with LocalStore like the collection. Colors come from the cards;
 * the cover is the first card added.
 */
object DeckStore {
    private val deckList = mutableStateListOf<Deck>()

    val decks: List<Deck> get() = deckList

    /** Tab on the decks page. Lives here so a newly created dream deck is on screen when you come back. */
    var shownStatus by mutableStateOf(DeckStatus.Built)

    fun load() {
        deckList.clear()
        deckList += LocalStore.loadDecks() ?: listOf(sampleDeck())
        deckList.forEach { deck -> deck.cards.forEach { CardCache.remember(it.card) } }
    }

    fun deck(id: String): Deck? = deckList.firstOrNull { it.id == id }

    fun create(name: String, format: DeckFormat, status: DeckStatus): Deck {
        val deck = Deck("deck-" + UUID.randomUUID(), name.trim(), format, null, emptyList(), emptyList(), status)
        deckList += deck
        shownStatus = status
        save()
        return deck
    }

    fun rename(id: String, name: String) = update(id) { it.copy(name = name.trim()) }

    fun setStatus(id: String, status: DeckStatus) = update(id) { it.copy(status = status) }

    fun delete(id: String) {
        deckList.removeAll { it.id == id }
        save()
    }

    private fun update(id: String, change: (Deck) -> Deck) {
        val i = deckList.indexOfFirst { it.id == id }
        if (i < 0) return
        deckList[i] = change(deckList[i])
        save()
    }

    /** Plain text list, "4 Lightning Bolt" per line, what most sites can import. */
    fun exportText(deck: Deck): String =
        deck.cards.joinToString("\n") { "${it.quantity} ${it.card.name}" }

    fun quantityIn(deckId: String, cardId: String): Int =
        deck(deckId)?.cards?.firstOrNull { it.card.id == cardId }?.quantity ?: 0

    fun setQuantity(deckId: String, card: Card, quantity: Int) {
        val i = deckList.indexOfFirst { it.id == deckId }
        if (i < 0) return
        val deck = deckList[i]
        val others = deck.cards.filter { it.card.id != card.id }
        val cards = if (quantity > 0) {
            val existing = deck.cards.indexOfFirst { it.card.id == card.id }
            if (existing >= 0) deck.cards.map { if (it.card.id == card.id) it.copy(quantity = quantity) else it }
            else deck.cards + DeckCard(card, quantity)
        } else others
        deckList[i] = deck.copy(
            cards = cards,
            cover = deck.cover?.takeIf { c -> cards.any { it.card.id == c.id } } ?: cards.firstOrNull()?.card,
            colors = MtgColor.entries.filter { color -> cards.any { color in it.card.colorIdentity } },
        )
        save()
    }

    /** How many copies of a card (any printing) you own. */
    fun owned(card: DeckCard): Int =
        CollectionStore.copies.filter { it.card.name == card.card.name }.sumOf { it.quantity }

    fun ownedCount(deck: Deck): Int = deck.cards.sumOf { minOf(it.quantity, owned(it)) }

    /** What the missing copies would cost at the cheapest known price (the deck's printing). */
    fun missingCost(deck: Deck): Double = deck.cards.sumOf { dc ->
        (dc.quantity - owned(dc)).coerceAtLeast(0) * (dc.card.priceEur ?: 0.0)
    }

    private fun save() = LocalStore.saveDecks(deckList)

    private fun sampleDeck() = Deck(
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
}
