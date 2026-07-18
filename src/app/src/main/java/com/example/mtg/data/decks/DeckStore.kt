package com.example.mtg.data.decks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mtg.data.AppData
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.db.DeckCardEntity
import com.example.mtg.data.db.DeckEntity
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.MtgColor
import java.util.UUID

/**
 * Decks. Same idea as CollectionStore: a light record per deck in memory (card ids + quantities),
 * turned into [Deck] with the cards from CardCache when read, every change written to the database.
 * Colors come from the cards; the cover is the first card added unless one was picked.
 */
object DeckStore {

    private data class Record(
        val id: String,
        val name: String,
        val format: DeckFormat,
        val status: DeckStatus?,
        val coverId: String?,
        val createdAt: Long,
        val cards: List<Pair<String, Int>>,
    )

    private val records = mutableStateListOf<Record>()

    val decks: List<Deck> get() = records.map { it.toDeck() }

    /** Tab on the decks page. Lives here so a newly created dream deck is on screen when you come back. */
    var shownStatus by mutableStateOf(DeckStatus.Built)

    fun deck(id: String): Deck? = records.firstOrNull { it.id == id }?.toDeck()

    fun quantityIn(deckId: String, cardId: String): Int =
        records.firstOrNull { it.id == deckId }?.cards?.firstOrNull { it.first == cardId }?.second ?: 0

    fun create(name: String, format: DeckFormat, status: DeckStatus): Deck {
        val record = Record(newId(), name.trim(), format, status, null, System.currentTimeMillis(), emptyList())
        records += record
        shownStatus = status
        saveDeck(record)
        return record.toDeck()
    }

    fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) update(id) { it.copy(name = clean) }
    }

    fun setStatus(id: String, status: DeckStatus) = update(id) { it.copy(status = status) }

    fun delete(id: String) {
        records.removeAll { it.id == id }
        AppData.write {
            deleteDeckCards(id)
            deleteDeck(id)
            deleteUnusedCards()
        }
    }

    fun maxQuantity(deckId: String, card: Card): Int {
        val record = records.firstOrNull { it.id == deckId } ?: return 0
        if (record.status != DeckStatus.Built) return 99
        val current = record.cards.firstOrNull { it.first == card.id }?.second ?: 0
        return maxOf(CollectionStore.ownedQuantity(card.id), current)
    }

    fun setQuantity(deckId: String, card: Card, wanted: Int) {
        val quantity = minOf(wanted, maxQuantity(deckId, card))
        val record = records.firstOrNull { it.id == deckId } ?: return
        if (quantity > 0) CardCache.keep(card)
        val existing = record.cards.indexOfFirst { it.first == card.id }
        val cards = when {
            quantity <= 0 -> record.cards.filterNot { it.first == card.id }
            existing >= 0 -> record.cards.toMutableList().apply { this[existing] = card.id to quantity }
            else -> record.cards + (card.id to quantity)
        }
        update(deckId) { it.copy(cards = cards) }
        AppData.write {
            if (quantity <= 0) {
                deleteDeckCard(deckId, card.id)
                deleteUnusedCards()
            } else {
                upsertDeckCards(listOf(DeckCardEntity(deckId, card.id, quantity, cards.indexOfFirst { it.first == card.id })))
            }
        }
    }

    /** How many copies of a card (any printing) you own. */
    fun owned(card: DeckCard): Int =
        CollectionStore.copies.filter { it.card.name == card.card.name }.sumOf { it.quantity }

    fun ownedCount(deck: Deck): Int = deck.cards.sumOf { minOf(it.quantity, owned(it)) }

    /** What the missing copies would cost at the cheapest known price (the deck's printing). */
    fun missingCost(deck: Deck): Double = deck.cards.sumOf { dc ->
        (dc.quantity - owned(dc)).coerceAtLeast(0) * (dc.card.price(Finish.NonFoil) ?: 0.0)
    }

    /** Plain text list, "4 Lightning Bolt" per line, what most sites can import. */
    fun exportText(deck: Deck): String =
        deck.cards.joinToString("\n") { "${it.quantity} ${it.card.name}" }

    internal fun load(decks: List<DeckEntity>, cards: List<DeckCardEntity>) {
        val byDeck = cards.groupBy { it.deckId }
        records.clear()
        records += decks.map { d ->
            Record(
                id = d.id,
                name = d.name,
                format = runCatching { DeckFormat.valueOf(d.format) }.getOrDefault(DeckFormat.Commander),
                status = d.status?.let { runCatching { DeckStatus.valueOf(it) }.getOrNull() },
                coverId = d.coverCardId,
                createdAt = d.createdAt,
                cards = byDeck[d.id].orEmpty().sortedBy { it.position }.map { it.cardId to it.quantity },
            )
        }
    }

    private fun update(id: String, change: (Record) -> Record) {
        val i = records.indexOfFirst { it.id == id }
        if (i < 0) return
        val record = change(records[i])
        records[i] = record
        saveDeck(record)
    }

    private fun saveDeck(r: Record) = AppData.write {
        upsertDeck(DeckEntity(r.id, r.name, r.format.name, r.status?.name, r.coverId, r.createdAt))
    }

    private fun newId() = "deck-" + UUID.randomUUID()

    private fun Record.toDeck(): Deck {
        val deckCards = cards.mapNotNull { (cardId, qty) -> CardCache.get(cardId)?.let { DeckCard(it, qty) } }
        val identity = deckCards.flatMap { it.card.colorIdentity }.toSet()
        return Deck(
            id = id,
            name = name,
            format = format,
            cover = coverId?.let(CardCache::get) ?: deckCards.firstOrNull()?.card,
            colors = MtgColor.entries.filter { it in identity },
            cards = deckCards,
            status = status,
        )
    }
}
