package com.example.mtg.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mtg.data.db.ContainerEntity
import com.example.mtg.data.db.CopyEntity
import com.example.mtg.data.db.DeckCardEntity
import com.example.mtg.data.db.DeckEntity
import com.example.mtg.data.db.MtgDao
import com.example.mtg.data.db.MtgDatabase
import com.example.mtg.data.db.ValueSnapshotEntity
import com.example.mtg.data.db.toEntity
import com.example.mtg.data.decks.DeckStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Opens the database, loads everything into the stores on start and runs the writes.
 *
 * The stores stay plain Compose state in memory (fast, screens recompose for free); every change
 * is also written here in the background, one write at a time so they stay in order.
 *
 * NOTE: first start after the update imports the old JSON from LocalStore once.
 * LocalStore can go away once everyone has opened this version.
 */
object AppData {
    private var dao: MtgDao? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeLock = Mutex()

    var loaded by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val d = MtgDatabase.create(context.applicationContext).dao()
        dao = d
        scope.launch {
            writeLock.withLock { importLegacy(d) }
            val cards = d.cards()
            val containers = d.containers()
            val copies = d.copies()
            val decks = d.decks()
            val deckCards = d.deckCards()
            val history = d.valueHistory(CollectionStore.today() - 29)
            withContext(Dispatchers.Main) {
                CardCache.load(cards)
                CollectionStore.load(containers, copies, history)
                DeckStore.load(decks, deckCards)
                loaded = true
                CollectionStore.recordValue()
            }
            runCatching { CardCache.refreshStalePrices() }
                .onFailure { Log.w("AppData", "Price refresh failed", it) }
        }
    }

    fun write(block: suspend MtgDao.() -> Unit) {
        val d = dao ?: return
        scope.launch {
            writeLock.withLock {
                runCatching { d.block() }.onFailure { Log.e("AppData", "Database write failed", it) }
            }
        }
    }

    private suspend fun importLegacy(d: MtgDao) {
        if (d.containers().isNotEmpty() || d.decks().isNotEmpty()) return
        val (containers, copies) = LocalStore.loadCollection() ?: (emptyList<com.example.mtg.data.model.CardContainer>() to emptyList())
        val decks = LocalStore.loadDecks().orEmpty()
        if (containers.isEmpty() && decks.isEmpty()) return
        val now = System.currentTimeMillis()
        val cards = (copies.map { it.card } + decks.flatMap { deck -> deck.cards.map { it.card } }).distinctBy { it.id }
        d.upsertCards(cards.map { it.toEntity() })
        containers.forEachIndexed { i, c -> d.upsertContainer(ContainerEntity(c.id, c.name, c.type.name, now + i)) }
        copies.forEach { c ->
            d.upsertCopy(CopyEntity(0, c.card.id, c.quantity, c.finish.name, c.condition.name, c.language, c.containerId, c.addedAt))
        }
        decks.forEachIndexed { i, deck ->
            d.upsertDeck(DeckEntity(deck.id, deck.name, deck.format.name, deck.status?.name, deck.cover?.id, now + i))
            d.upsertDeckCards(deck.cards.mapIndexed { pos, dc -> DeckCardEntity(deck.id, dc.card.id, dc.quantity, pos) })
        }
        LocalStore.loadHistory().forEach { (day, value) -> d.upsertSnapshot(ValueSnapshotEntity(day, value)) }
        Log.i("AppData", "Imported ${copies.size} copies and ${decks.size} decks from the old storage")
    }
}
