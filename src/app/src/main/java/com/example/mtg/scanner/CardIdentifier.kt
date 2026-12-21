package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.data.scryfall.cancellableIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface Identified {
    data class One(val card: ScryfallCard, val exact: Boolean) : Identified

    data class Several(val cards: List<ScryfallCard>) : Identified

    data object Nothing : Identified
}

class CardIdentifier(private val scryfall: ScryfallClient) {

    suspend fun identify(sighting: Sighting, onNarrowed: (List<ScryfallCard>) -> Unit = {}): Identified {
        val text = sighting.text
        val timesRead = sighting.reads.count { it.setCode == text.setCode && it.collectorNumber == text.collectorNumber }
        val trusted = timesRead >= 2 || (text.name != null && !CardTextParser.isBasicLand(text.name))
        if (text.hasCollectorInfo && trusted) {
            val direct = scryfall.cardBySetAndNumber(text.setCode!!, text.collectorNumber!!)
            if (direct != null && agrees(direct, text)) {
                onNarrowed(listOf(direct))
                val vouched = sighting.isCertain && (text.artist == null || CardTextParser.contains(text.footer, direct.card.artist))
                if (vouched || (distances(listOf(direct), sighting).firstOrNull()?.second ?: 0f) <= CLEAR_MATCH) {
                    return Identified.One(inLanguage(direct, text.language), exact = true)
                }
            }
        }
        val name = text.name ?: return Identified.Nothing
        val filter = badgeQuery(sighting).ifEmpty {
            if (text.artist != null || CardTextParser.isBasicLand(name)) factsQuery(text) else ""
        }
        val (found, complete) = find(name, filter, inEnglish = text.language == null || text.language == "en") ?: return Identified.Nothing
        if (!CardTextParser.typesAgree(text.typeLine, found.first().card.typeLine)) return Identified.Nothing

        val first = compare(found, sighting, complete, onNarrowed)
        val basicLand = CardTextParser.isBasicLand(found.first().name)
        val believable = when {
            first !is Identified.One -> first != null
            basicLand -> PrintingFilter.isBackedUp(first.card, text) || (sighting.badges[printedSet(first.card)] ?: 0f) >= CLEAR_BADGE
            else -> complete || fitsBadge(first.card, sighting)
        }
        if (believable) return first!!
        if (complete || basicLand) return Identified.Nothing
        return compare(printings(found.first().name), sighting, true, onNarrowed) ?: Identified.Nothing
    }

    private suspend fun find(name: String, filter: String, inEnglish: Boolean): Pair<List<ScryfallCard>, Boolean>? {
        val known = names[name]
        if (known != null || inEnglish) printings(known ?: name, filter).ifEmpty { null }?.let { return it to filter.isEmpty() }
        val real = known ?: scryfall.cardByFuzzyName(name)?.name?.also { names.put(name, it) } ?: return null
        if (known == null && (real != name || !inEnglish) && filter.isNotEmpty()) printings(real, filter).ifEmpty { null }?.let { return it to false }
        return printings(real).ifEmpty { null }?.let { it to true }
    }

    private suspend fun compare(cards: List<ScryfallCard>, sighting: Sighting, complete: Boolean, onNarrowed: (List<ScryfallCard>) -> Unit): Identified? {
        val text = sighting.text
        val likely = cards.map { it to PrintingFilter.support(it, sighting.reads) - PrintingFilter.contradictions(it, text) + badgePoints(it, sighting) }
            .sortedByDescending { it.second }.map { it.first }
        onNarrowed(likely)
        val artworks = likely.groupBy { it.illustrationId ?: it.id }.values.map { it.first() }
        var byLooks = distances(artworks.take(FIRST_PICTURES), sighting)
        if (byLooks.isEmpty()) return if (artworks.isEmpty()) null else Identified.Several(likely)
        if (byLooks.first().second > CLEAR_MATCH && artworks.size > FIRST_PICTURES) {
            byLooks = (byLooks + distances(artworks.drop(FIRST_PICTURES).take(MAX_PICTURES), sighting)).sortedBy { it.second }
        }
        if (byLooks.first().second > if (complete) MAX_DISTANCE else CLEAR_MATCH) return null

        val closest = byLooks.first().second
        val lookalikes = byLooks.filter { it.second - closest <= SAME_LOOKS }
        val rivals = lookalikes.flatMap { (card, distance) ->
            likely.filter { it.id == card.id || (it.illustrationId != null && it.illustrationId == card.illustrationId) }.map { it to distance }
        }.toMap()
        val alike = PrintingFilter.withoutGoldBorders(rivals.keys.toList())
        val regular = PrintingFilter.withoutStampedCopies(alike)
        val scored = regular.map { card ->
            card to PrintingFilter.support(card, sighting.reads) + badgePoints(card, sighting) - LOOKS_WEIGHT * rivals.getValue(card)
        }.sortedByDescending { it.second }
        onNarrowed(scored.map { it.first })
        val left = scored.filter { scored.first().second - it.second < CLEAR_LEAD }.map { it.first }
        val only = left.singleOrNull() ?: return Identified.Several(left)
        return Identified.One(inLanguage(only, text.language), exact = regular.size == alike.size)
    }

    private fun badgePoints(card: ScryfallCard, sighting: Sighting): Double =
        BADGE_WEIGHT * (sighting.badges[printedSet(card)] ?: sighting.badges[card.setCode.lowercase()] ?: UNKNOWN_BADGE)

    private fun fitsBadge(card: ScryfallCard, sighting: Sighting): Boolean {
        val best = sighting.badges.values.firstOrNull() ?: return true
        return (sighting.badges[printedSet(card)] ?: 0f) >= best - BADGE_SPREAD
    }

    private fun printedSet(card: ScryfallCard) = PrintingFilter.printedSetAndNumber(card.setCode, card.collectorNumber).first

    private fun badgeQuery(sighting: Sighting): String {
        if (sighting.badges.isEmpty()) return ""
        return (listOfNotNull(sighting.text.setCode) + sighting.badges.keys).distinct().take(MAX_SETS)
            .joinToString(" or ", prefix = "(", postfix = ")") { "e:$it" }
    }

    private fun agrees(card: ScryfallCard, text: CardText): Boolean =
        (text.name == null || CardTextParser.nameSimilarity(text.name, card.frontName) >= CardTextParser.SAME_NAME || text.language != "en") &&
            CardTextParser.typesAgree(text.typeLine, card.card.typeLine)

    private suspend fun inLanguage(card: ScryfallCard, language: String?): ScryfallCard {
        if (language == null || language == card.lang) return card
        return scryfall.cardBySetAndNumber(card.setCode, card.collectorNumber, language)?.takeIf { it.lang == language } ?: card
    }

    private suspend fun printings(name: String, filter: String = ""): List<ScryfallCard> =
        printings["$name|$filter"]
            ?: scryfall.printingsOf(name, MAX_PRINTINGS, filter).also { printings.put("$name|$filter", it) }

    private fun factsQuery(text: CardText): String {
        val strong = listOfNotNull(
            text.setCode?.let { "set:$it" },
            text.collectorNumber?.let { "cn:$it" },
            text.artist?.let { "artist:\"${it.replace("\"", "")}\"" },
        )
        val facts = strong + listOfNotNull(text.year?.let { "year=$it" }, text.year?.let { "year=${it + 1}" })
        return if (facts.isEmpty()) "" else facts.joinToString(" or ", prefix = "(", postfix = ")")
    }

    private suspend fun distances(cards: List<ScryfallCard>, sighting: Sighting): List<Pair<ScryfallCard, Float>> {
        val prints = each(cards) { card ->
            val url = card.imageSmall ?: return@each null
            fingerprints[url] ?: download(url)?.let { bitmap ->
                CardFingerprint.of(bitmap).also { bitmap.recycle(); fingerprints.put(url, it) }
            }
        }
        return withContext(Dispatchers.Default) {
            prints.map { (card, print) -> card to sighting.pictures.minOf { it.distance(print) } }.sortedBy { it.second }
        }
    }

    private suspend fun <T : Any> each(cards: List<ScryfallCard>, work: suspend (ScryfallCard) -> T?): List<Pair<ScryfallCard, T>> =
        coroutineScope {
            val downloads = Semaphore(PARALLEL_DOWNLOADS)
            cards.map { card -> async { downloads.withPermit { work(card) }?.let { card to it } } }.awaitAll().filterNotNull()
        }

    private suspend fun download(url: String): Bitmap? = cancellableIO {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", ScryfallClient.USER_AGENT)
            }
            try {
                if (connection.responseCode == 200) connection.inputStream.use { BitmapFactory.decodeStream(it) } else null
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private companion object {
        const val MAX_PRINTINGS = 1_000
        const val FIRST_PICTURES = 16
        const val MAX_PICTURES = 80

        const val MAX_SETS = 60
        const val PARALLEL_DOWNLOADS = 8

        const val CLEAR_MATCH = 0.6f
        const val MAX_DISTANCE = 0.8f

        const val SAME_LOOKS = 0.10f

        const val LOOKS_WEIGHT = 1f

        const val BADGE_WEIGHT = 10.0

        const val UNKNOWN_BADGE = 0.4f

        const val CLEAR_BADGE = 0.6f

        const val BADGE_SPREAD = 0.25f

        const val CLEAR_LEAD = 1.0

        val names = LruCache<String, String>(500)
        val printings = LruCache<String, List<ScryfallCard>>(60)
        val fingerprints = LruCache<String, CardFingerprint>(2_000)
    }
}
