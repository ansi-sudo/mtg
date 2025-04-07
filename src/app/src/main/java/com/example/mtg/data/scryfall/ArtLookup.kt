package com.example.mtg.data.scryfall

import com.example.mtg.data.model.Card
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Remembers Art Series lookups per printing for the session (also the misses, most cards
 * don't have one and it costs two requests to find out).
 */
object ArtLookup {
    private val client = ScryfallClient()
    private val mutex = Mutex()
    private val cache = mutableMapOf<String, ArtRelease?>()

    suspend fun find(card: Card): ArtRelease? {
        val key = "${card.setCode}/${card.collectorNumber}"
        mutex.withLock { if (key in cache) return cache[key] }
        val found = client.artSeriesOf(card.name.substringBefore(" // "), card.setCode, card.collectorNumber)
        mutex.withLock { cache[key] = found }
        return found
    }
}
