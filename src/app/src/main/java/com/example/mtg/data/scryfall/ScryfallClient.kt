package com.example.mtg.data.scryfall

import com.example.mtg.data.model.Card
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.Legality
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.Rarity
import kotlinx.coroutines.Dispatchers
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
 *  - prices.eur / eur_foil are Cardmarket prices, updated once a day
 *
 * Plain HttpURLConnection + org.json for now, no need for retrofit yet.
 */

data class SearchPage(val cards: List<Card>, val total: Int, val hasMore: Boolean)

class ScryfallClient {

    suspend fun search(query: String, page: Int = 1): SearchPage {
        val json = getJson("$API/cards/search?q=${enc(query)}&order=edhrec&page=$page")
            ?: return SearchPage(emptyList(), 0, false)
        val data = json.optJSONArray("data") ?: JSONArray()
        val cards = (0 until data.length()).mapNotNull { runCatching { parseCard(data.getJSONObject(it)) }.getOrNull() }
        return SearchPage(cards, json.optInt("total_cards", cards.size), json.optBoolean("has_more"))
    }

    private suspend fun getJson(url: String): JSONObject? = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json;q=0.9,*/*;q=0.8")
        }
        try {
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

    companion object {
        const val USER_AGENT = "MTGInventoryApp/0.1 (Android)"
        private const val API = "https://api.scryfall.com"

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
                priceEurFoil = prices?.stringOrNull("eur_foil")?.toDoubleOrNull(),
                legalities = FORMATS.mapNotNull { (format, key) ->
                    when (legal?.stringOrNull(key)) {
                        "legal" -> format to Legality.Legal
                        "not_legal" -> format to Legality.NotLegal
                        "banned" -> format to Legality.Banned
                        "restricted" -> format to Legality.Restricted
                        else -> null
                    }
                }.toMap(),
            )
        }

        // optString returns "null" for JSON null, so check isNull first
        private fun JSONObject.stringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}
