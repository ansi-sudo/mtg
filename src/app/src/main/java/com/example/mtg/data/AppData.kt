package com.example.mtg.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mtg.data.db.MtgDao
import com.example.mtg.data.db.MtgDatabase
import com.example.mtg.data.decks.DeckStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
}
