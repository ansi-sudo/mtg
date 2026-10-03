package com.example.mtg.scanner

import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class ArtMatcher(private val scryfall: ScryfallClient) {

    data class Match(val card: ScryfallCard, val confident: Boolean)

    suspend fun bestPrinting(name: String, seen: CardFingerprint, preferSet: String? = null): Match? {
        val printings = scryfall.printingsOf(name, max = MAX_PRINTINGS)
        if (printings.isEmpty()) return null
        if (printings.size == 1) return Match(printings.first(), confident = true)

        val scored = fingerprints(printings)
            .map { (card, print) ->
                val bonus = if (preferSet != null && card.setCode.equals(preferSet, ignoreCase = true)) SET_BONUS else 0f
                card to seen.distance(print) - bonus
            }
            .sortedBy { it.second }
        val (best, bestScore) = scored.firstOrNull() ?: return null
        val runnerUp = scored.drop(1).firstOrNull { it.first.imageSmall != best.imageSmall }?.second ?: Float.MAX_VALUE
        val confident = bestScore < MAX_MATCH_DISTANCE && runnerUp - bestScore > MIN_MARGIN
        return Match(best, confident)
    }

    private suspend fun fingerprints(cards: List<ScryfallCard>): List<Pair<ScryfallCard, CardFingerprint>> = coroutineScope {
        val downloads = Semaphore(PARALLEL_DOWNLOADS)
        cards.map { card ->
            async {
                val url = card.imageSmall ?: return@async null
                val print = cache.get(url) ?: downloads.withPermit { download(url) }?.also { cache.put(url, it) }
                print?.let { card to it }
            }
        }.awaitAll().filterNotNull()
    }

    private suspend fun download(url: String): CardFingerprint? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", ScryfallClient.USER_AGENT)
            }
            try {
                if (connection.responseCode != 200) return@runCatching null
                val bitmap = connection.inputStream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
                CardFingerprint.of(bitmap).also { bitmap.recycle() }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private companion object {
        const val MAX_PRINTINGS = 120
        const val PARALLEL_DOWNLOADS = 8
        const val SET_BONUS = 0.15f
        const val MAX_MATCH_DISTANCE = 0.8f
        const val MIN_MARGIN = 0.08f

        val cache = LruCache<String, CardFingerprint>(2_000)
    }
}
