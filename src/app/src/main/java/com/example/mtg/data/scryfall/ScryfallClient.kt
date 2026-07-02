package com.example.mtg.data.scryfall

import android.os.SystemClock
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.Legality
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.Rarity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/*
 * Scryfall API (https://scryfall.com/docs/api)
 *  - needs a User-Agent and an Accept header, otherwise requests can get blocked
 *  - asks for 50-100 ms between requests
 *  - /cards/search returns 404 when nothing matches (not an empty list!)
 *  - prices.eur / eur_foil are Cardmarket prices, usd / usd_foil TCGplayer, updated once a day
 *
 * Plain HttpURLConnection + org.json for now, no need for retrofit yet.
 */

data class SearchPage(val cards: List<Card>, val total: Int, val hasMore: Boolean)

class ScryfallClient {

    /** Exact printing. Tries the printed language first, then English. */
    suspend fun cardBySetAndNumber(setCode: String, collectorNumber: String, lang: String? = null): ScryfallCard? {
        val base = "$API/cards/${enc(setCode.lowercase())}/${enc(collectorNumber)}"
        if (lang != null && lang != "en") {
            get("$base/${enc(lang)}")?.let { return it }
        }
        return get(base)
    }

    /** Fuzzy name match ("lightnng bolt" works). Returns Scryfall's default printing. */
    suspend fun cardByFuzzyName(name: String, setCode: String? = null): ScryfallCard? {
        val setParam = setCode?.let { "&set=${enc(it.lowercase())}" } ?: ""
        return get("$API/cards/named?fuzzy=${enc(name)}$setParam")
    }

    suspend fun search(query: String, page: Int = 1): SearchPage {
        val json = getJson("$API/cards/search?q=${enc(query)}&order=edhrec&page=$page")
            ?: return SearchPage(emptyList(), 0, false)
        val data = json.optJSONArray("data") ?: JSONArray()
        val cards = (0 until data.length()).mapNotNull { runCatching { parseCard(data.getJSONObject(it)) }.getOrNull() }
        return SearchPage(cards, json.optInt("total_cards", cards.size), json.optBoolean("has_more"))
    }

    suspend fun cardById(id: String): Card? = getJson("$API/cards/${enc(id)}")?.let(::parseCard)

    /** Many cards at once with /cards/collection, 75 per request (Scryfall's limit). */
    suspend fun cardsByIds(ids: List<String>): List<Card> = collection("id", ids)

    private suspend fun collection(key: String, values: List<String>): List<Card> = values.distinct().chunked(75).flatMap { batch ->
        val body = JSONObject().put(
            "identifiers",
            JSONArray(batch.map { JSONObject().put(key, it) }),
        )
        val json = postJson("$API/cards/collection", body) ?: return@flatMap emptyList()
        val data = json.optJSONArray("data") ?: JSONArray()
        (0 until data.length()).mapNotNull { runCatching { parseCard(data.getJSONObject(it)) }.getOrNull() }
    }

    /**
     * Art Series card showing the same illustration as this printing, if one was released.
     * Matched by illustration_id, so a reprint with new art doesn't get the old art card.
     */
    suspend fun artSeriesOf(name: String, setCode: String, collectorNumber: String): ArtRelease? {
        val printing = getJson("$API/cards/${enc(setCode.lowercase())}/${enc(collectorNumber)}") ?: return null
        val arts = buildSet {
            printing.stringOrNull("illustration_id")?.let(::add)
            printing.optJSONArray("card_faces")?.let { faces ->
                for (i in 0 until faces.length()) faces.optJSONObject(i)?.stringOrNull("illustration_id")?.let(::add)
            }
        }
        if (arts.isEmpty()) return null
        val query = enc("!\"$name\" layout:art_series")
        val json = getJson("$API/cards/search?q=$query&unique=prints&include_extras=true&order=released&dir=desc")
            ?: return null
        val data = json.optJSONArray("data") ?: return null
        for (i in 0 until data.length()) {
            val card = data.getJSONObject(i)
            // art cards are double faced: two different arts, one per face
            val faces = card.optJSONArray("card_faces") ?: continue
            for (f in 0 until faces.length()) {
                val face = faces.optJSONObject(f) ?: continue
                if (face.stringOrNull("name") != name || face.stringOrNull("illustration_id") !in arts) continue
                val image = face.optJSONObject("image_uris")?.stringOrNull("large") ?: continue
                return ArtRelease(
                    imageUrl = image,
                    setName = card.optString("set_name"),
                    collectorNumber = card.optString("collector_number"),
                    artist = face.stringOrNull("artist") ?: card.stringOrNull("artist"),
                )
            }
        }
        return null
    }

    private suspend fun get(url: String): ScryfallCard? = getJson(url)?.let(::parseScanned)

    private suspend fun getJson(url: String): JSONObject? = request(url, null)

    private suspend fun postJson(url: String, body: JSONObject): JSONObject? = request(url, body)

    private suspend fun request(url: String, body: JSONObject?): JSONObject? = withContext(Dispatchers.IO) {
        respectRateLimit()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json;q=0.9,*/*;q=0.8")
            if (body != null) {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray()) }
            when (val code = connection.responseCode) {
                200 -> JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                // 400 = query syntax Scryfall doesn't understand (happens while typing "t:" etc)
                404, 400 -> null
                else -> throw IOException("Scryfall returned HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun respectRateLimit() = rateLimitMutex.withLock {
        val wait = lastRequestAt + MIN_REQUEST_INTERVAL_MS - SystemClock.elapsedRealtime()
        if (wait > 0) delay(wait)
        lastRequestAt = SystemClock.elapsedRealtime()
    }

    private fun parseScanned(json: JSONObject): ScryfallCard {
        val card = parseCard(json)
        val faces = json.optJSONArray("card_faces")
        val images = json.optJSONObject("image_uris") ?: faces?.optJSONObject(0)?.optJSONObject("image_uris")
        return ScryfallCard(
            id = card.id,
            name = json.getString("name"),
            setCode = card.setCode,
            setName = card.setName,
            collectorNumber = card.collectorNumber,
            rarity = json.optString("rarity"),
            lang = json.optString("lang", "en"),
            imageSmall = images?.stringOrNull("small"),
            imageNormal = card.imageNormal,
            priceEur = card.priceEur,
            priceEurFoil = card.priceEurFoil,
            card = card,
        )
    }

    companion object {
        const val USER_AGENT = "MTGInventoryApp/0.1 (Android)"
        private const val API = "https://api.scryfall.com"
        private const val MIN_REQUEST_INTERVAL_MS = 100L

        private val rateLimitMutex = Mutex()
        private var lastRequestAt = 0L

        // our formats -> Scryfall's keys in "legalities"
        private val FORMATS = mapOf(
            DeckFormat.Commander to "commander",
            DeckFormat.Modern to "modern",
            DeckFormat.Standard to "standard",
            DeckFormat.Pioneer to "pioneer",
            DeckFormat.Pauper to "pauper",
        )

        fun parseCard(json: JSONObject): Card {
            // double faced cards have no top level image_uris, the images are per face
            val faces = json.optJSONArray("card_faces")
            val front = faces?.optJSONObject(0)
            val images = json.optJSONObject("image_uris") ?: front?.optJSONObject("image_uris")
            // split/adventure cards have card_faces too but one image, only real DFCs have a back
            val backImages = if (json.has("image_uris")) null else faces?.optJSONObject(1)?.optJSONObject("image_uris")
            val prices = json.optJSONObject("prices")
            val identity = json.optJSONArray("color_identity")
            val legal = json.optJSONObject("legalities")
            return Card(
                id = json.getString("id"),
                name = json.getString("name"),
                typeLine = json.stringOrNull("type_line") ?: front?.stringOrNull("type_line") ?: "",
                manaCost = json.stringOrNull("mana_cost") ?: front?.stringOrNull("mana_cost") ?: "",
                colorIdentity = MtgColor.entries.filter { color ->
                    identity != null && (0 until identity.length()).any { identity.optString(it) == color.symbol.toString() }
                },
                rarity = when (json.optString("rarity")) {
                    "common" -> Rarity.Common
                    "uncommon" -> Rarity.Uncommon
                    "rare" -> Rarity.Rare
                    "mythic" -> Rarity.Mythic
                    else -> Rarity.Special
                },
                setCode = json.getString("set"),
                setName = json.optString("set_name"),
                collectorNumber = json.getString("collector_number"),
                artist = json.stringOrNull("artist") ?: front?.stringOrNull("artist") ?: "",
                imageNormal = images?.stringOrNull("normal"),
                imageArtCrop = images?.stringOrNull("art_crop"),
                priceEur = prices?.stringOrNull("eur")?.toDoubleOrNull(),
                priceEurFoil = (prices?.stringOrNull("eur_foil") ?: prices?.stringOrNull("eur_etched"))?.toDoubleOrNull(),
                legalities = FORMATS.mapNotNull { (format, key) ->
                    when (legal?.stringOrNull(key)) {
                        "legal" -> format to Legality.Legal
                        "not_legal" -> format to Legality.NotLegal
                        "banned" -> format to Legality.Banned
                        "restricted" -> format to Legality.Restricted
                        else -> null
                    }
                }.toMap(),
                imageBack = backImages?.stringOrNull("normal"),
                cardmarketUrl = json.optJSONObject("purchase_uris")?.stringOrNull("cardmarket"),
                priceUsd = prices?.stringOrNull("usd")?.toDoubleOrNull(),
                priceUsdFoil = (prices?.stringOrNull("usd_foil") ?: prices?.stringOrNull("usd_etched"))?.toDoubleOrNull(),
                tcgplayerUrl = json.optJSONObject("purchase_uris")?.stringOrNull("tcgplayer"),
                pricesUpdatedAt = System.currentTimeMillis(),
            )
        }

        private fun JSONObject.stringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}
