package com.example.mtg.data.decks

import androidx.compose.runtime.mutableStateListOf
import com.example.mtg.data.AppData
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.db.DeckCardEntity
import com.example.mtg.data.db.DeckEntity
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.tags.DeckTags
import java.util.UUID

object DeckStore {

    private data class Record(
        val id: String,
        val name: String,
        val format: DeckFormat,
        val status: DeckStatus?,
        val coverId: String?,
        val createdAt: Long,
        val cards: List<Pair<String, Int>>,
        val commanderId: String? = null,
        val fanLeftId: String? = null,
        val fanRightId: String? = null,
    ) {
        fun withoutCard(cardId: String) = copy(
            coverId = coverId.takeUnless { it == cardId },
            commanderId = commanderId.takeUnless { it == cardId },
        )
    }

    private val records = mutableStateListOf<Record>()

    val decks: List<Deck> get() = records.map { it.toDeck() }

    fun deck(id: String): Deck = deckOrNull(id)!!

    fun deckOrNull(id: String): Deck? = records.firstOrNull { it.id == id }?.toDeck()

    fun quantityIn(deckId: String, cardId: String): Int =
        records.firstOrNull { it.id == deckId }?.cards?.firstOrNull { it.first == cardId }?.second ?: 0

    fun create(name: String, format: DeckFormat, status: DeckStatus, tags: List<String>): Deck {
        val record = Record(newId(), name.trim(), format, status, null, System.currentTimeMillis(), emptyList())
        records += record
        saveDeck(record)
        tags.forEach { DeckTags.add(record.id, it) }
        return record.toDeck()
    }

    fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) update(id) { it.copy(name = clean) }
    }

    fun setStatus(id: String, status: DeckStatus) = update(id) { it.copy(status = status) }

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
        update(deckId) {
            val changed = it.copy(cards = cards)
            if (quantity <= 0) changed.withoutCard(card.id).copy(coverId = it.coverId) else changed
        }
        AppData.write {
            if (quantity <= 0) {
                deleteDeckCard(deckId, card.id)
                deleteUnusedCards()
            } else {
                upsertDeckCards(listOf(DeckCardEntity(deckId, card.id, quantity, cards.indexOfFirst { it.first == card.id })))
            }
        }
    }

    fun setCommander(deckId: String, card: Card?): Boolean {
        if (card != null && quantityIn(deckId, card.id) == 0) {
            if (maxQuantity(deckId, card) < 1) return false
            setQuantity(deckId, card, 1)
        }
        if (card != null) CardCache.keep(card)
        update(deckId) { it.copy(commanderId = card?.id) }
        return true
    }

    fun addCards(deckId: String, cards: List<Pair<Card, Int>>): Int {
        var added = 0
        for ((card, copies) in cards) {
            val before = quantityIn(deckId, card.id)
            setQuantity(deckId, card, before + copies)
            added += quantityIn(deckId, card.id) - before
        }
        return added
    }

    fun setCover(deckId: String, card: Card) {
        CardCache.keep(card)
        update(deckId) { it.copy(coverId = card.id) }
    }

    fun setHeader(deckId: String, left: Card?, cover: Card?, right: Card?) {
        listOfNotNull(left, cover, right).forEach(CardCache::keep)
        update(deckId) { it.copy(fanLeftId = left?.id, coverId = cover?.id, fanRightId = right?.id) }
    }

    fun moveCard(fromId: String, toId: String, card: Card, copies: Int): Int {
        val moved = addCards(toId, listOf(card to copies))
        if (moved > 0) setQuantity(fromId, card, quantityIn(fromId, card.id) - moved)
        return moved
    }

    fun removeCard(deckId: String, card: Card): DeckCardRemoval? {
        val record = records.firstOrNull { it.id == deckId } ?: return null
        val position = record.cards.indexOfFirst { it.first == card.id }
        if (position < 0) return null
        val removal = DeckCardRemoval(
            deckId = deckId,
            card = card,
            quantity = record.cards[position].second,
            position = position,
            wasCommander = record.commanderId == card.id,
            wasCover = record.coverId == card.id,
        )
        CardCache.keep(card)
        update(deckId) { it.copy(cards = it.cards.filterNot { (id, _) -> id == card.id }).withoutCard(card.id) }
        AppData.write { deleteDeckCard(deckId, card.id) }
        return removal
    }

    fun undo(removal: DeckCardRemoval) {
        val record = records.firstOrNull { it.id == removal.deckId } ?: return
        if (record.cards.any { it.first == removal.card.id }) return
        val cards = record.cards.toMutableList().apply {
            add(removal.position.coerceAtMost(size), removal.card.id to removal.quantity)
        }
        update(removal.deckId) {
            it.copy(
                cards = cards,
                commanderId = if (removal.wasCommander) removal.card.id else it.commanderId,
                coverId = if (removal.wasCover) removal.card.id else it.coverId,
            )
        }
        AppData.write {
            upsertDeckCards(cards.mapIndexed { i, (cardId, qty) -> DeckCardEntity(removal.deckId, cardId, qty, i) })
        }
    }

    fun duplicate(id: String): Deck {
        val original = records.first { it.id == id }
        val copy = original.copy(id = newId(), name = "${original.name} (copy)", createdAt = System.currentTimeMillis())
        records += copy
        saveDeck(copy)
        AppData.write { upsertDeckCards(copy.cards.mapIndexed { i, (cardId, qty) -> DeckCardEntity(copy.id, cardId, qty, i) }) }
        DeckTags.of(id).forEach { DeckTags.add(copy.id, it) }
        return copy.toDeck()
    }

    fun delete(id: String) {
        records.removeAll { it.id == id }
        AppData.write {
            deleteDeckCards(id)
            deleteDeck(id)
            deleteUnusedCards()
        }
        DeckTags.of(id).forEach { DeckTags.remove(id, it) }
    }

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
                commanderId = d.commanderCardId,
                fanLeftId = d.fanLeftCardId,
                fanRightId = d.fanRightCardId,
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
        upsertDeck(DeckEntity(r.id, r.name, r.format.name, r.status?.name, r.coverId, r.createdAt, r.commanderId, r.fanLeftId, r.fanRightId))
    }

    private fun newId() = "deck-" + UUID.randomUUID()

    private fun Record.toDeck(): Deck {
        val deckCards = cards.mapNotNull { (cardId, qty) -> CardCache.get(cardId)?.let { DeckCard(it, qty) } }
        val commander = commanderId?.let(CardCache::get)
        val fanLeft = fanLeftId?.let(CardCache::get)
        val fanRight = fanRightId?.let(CardCache::get)
        val fanIds = setOfNotNull(fanLeft?.id, fanRight?.id)
        val identity = (commander?.colorIdentity ?: deckCards.flatMap { it.card.colorIdentity }).toSet()
        return Deck(
            id = id,
            name = name,
            format = format,
            cover = coverId?.let(CardCache::get) ?: commander ?: deckCards.firstOrNull { it.card.id !in fanIds }?.card,
            colors = MtgColor.entries.filter { it in identity },
            cards = deckCards,
            status = status,
            commander = commander,
            fanLeft = fanLeft,
            fanRight = fanRight,
        )
    }
}

data class DeckCardRemoval(
    val deckId: String,
    val card: Card,
    val quantity: Int,
    val position: Int,
    val wasCommander: Boolean,
    val wasCover: Boolean,
)
