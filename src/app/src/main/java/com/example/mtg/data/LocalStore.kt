package com.example.mtg.data

import android.content.Context
import android.content.SharedPreferences
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.Legality
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.model.Rarity
import org.json.JSONArray
import org.json.JSONObject

/*
 * Quick and dirty persistence: the whole collection as one JSON string in SharedPreferences.
 * Fine for a few hundred cards. Cards are stored in full (incl. prices) so the app works
 * offline. Prices go stale though.
 *
 * TODO move to Room once this gets bigger (and refresh prices)
 */
object LocalStore {
    private const val KEY_COLLECTION = "collection"
    private const val KEY_DECKS = "decks"
    private const val KEY_HISTORY = "value_history"
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences("mtg", Context.MODE_PRIVATE)
    }

    fun loadCollection(): Pair<List<CardContainer>, List<OwnedCopy>>? {
        val raw = prefs?.getString(KEY_COLLECTION, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val containers = json.getJSONArray("containers").objects().map {
                CardContainer(it.getString("id"), it.getString("name"), ContainerType.valueOf(it.getString("type")))
            }
            val copies = json.getJSONArray("copies").objects().map {
                OwnedCopy(
                    card = cardFromJson(it.getJSONObject("card")),
                    quantity = it.getInt("quantity"),
                    finish = Finish.valueOf(it.getString("finish")),
                    condition = Condition.valueOf(it.getString("condition")),
                    language = it.optString("language", "EN"),
                    containerId = it.getString("containerId"),
                    addedAt = it.optLong("addedAt"),
                )
            }
            containers to copies
        }.getOrNull()
    }

    fun saveCollection(containers: List<CardContainer>, copies: List<OwnedCopy>) {
        val json = JSONObject()
            .put("containers", JSONArray(containers.map {
                JSONObject().put("id", it.id).put("name", it.name).put("type", it.type.name)
            }))
            .put("copies", JSONArray(copies.map {
                JSONObject()
                    .put("card", cardToJson(it.card))
                    .put("quantity", it.quantity)
                    .put("finish", it.finish.name)
                    .put("condition", it.condition.name)
                    .put("language", it.language)
                    .put("containerId", it.containerId)
                    .put("addedAt", it.addedAt)
            }))
        prefs?.edit()?.putString(KEY_COLLECTION, json.toString())?.apply()
    }

    /** day (epoch day) -> total value */
    fun loadHistory(): Map<Long, Double> {
        val raw = prefs?.getString(KEY_HISTORY, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().associate { it.toLong() to json.getDouble(it) }
        }.getOrDefault(emptyMap())
    }

    fun saveHistory(history: Map<Long, Double>) {
        val json = JSONObject()
        history.forEach { (day, value) -> json.put(day.toString(), value) }
        prefs?.edit()?.putString(KEY_HISTORY, json.toString())?.apply()
    }

    fun loadDecks(): List<Deck>? {
        val raw = prefs?.getString(KEY_DECKS, null) ?: return null
        return runCatching {
            JSONArray(raw).objects().map { d ->
                val cards = d.getJSONArray("cards").objects().map { DeckCard(cardFromJson(it.getJSONObject("card")), it.getInt("quantity")) }
                val coverId = d.optString("cover")
                Deck(
                    id = d.getString("id"),
                    name = d.getString("name"),
                    format = DeckFormat.valueOf(d.getString("format")),
                    cover = cards.firstOrNull { it.card.id == coverId }?.card ?: cards.firstOrNull()?.card,
                    colors = MtgColor.entries.filter { it.symbol in d.optString("colors") },
                    cards = cards,
                    status = d.optString("status").let { s -> DeckStatus.entries.firstOrNull { it.name == s } },
                )
            }
        }.getOrNull()
    }

    fun saveDecks(decks: List<Deck>) {
        val json = JSONArray(decks.map { deck ->
            JSONObject()
                .put("id", deck.id)
                .put("name", deck.name)
                .put("format", deck.format.name)
                .put("cover", deck.cover?.id)
                .put("status", deck.status?.name)
                .put("colors", deck.colors.joinToString("") { it.symbol.toString() })
                .put("cards", JSONArray(deck.cards.map { JSONObject().put("card", cardToJson(it.card)).put("quantity", it.quantity) }))
        })
        prefs?.edit()?.putString(KEY_DECKS, json.toString())?.apply()
    }

    private fun cardToJson(card: Card) = JSONObject()
        .put("id", card.id)
        .put("name", card.name)
        .put("typeLine", card.typeLine)
        .put("manaCost", card.manaCost)
        .put("colors", card.colorIdentity.joinToString("") { it.symbol.toString() })
        .put("rarity", card.rarity.name)
        .put("set", card.setCode)
        .put("setName", card.setName)
        .put("number", card.collectorNumber)
        .put("artist", card.artist)
        .put("image", card.imageNormal)
        .put("artCrop", card.imageArtCrop)
        .put("back", card.imageBack)
        .put("cardmarket", card.cardmarketUrl)
        .put("eur", card.priceEur)
        .put("eurFoil", card.priceEurFoil)
        .put("legal", JSONObject(card.legalities.map { (f, l) -> f.name to l.name }.toMap()))

    private fun cardFromJson(json: JSONObject): Card {
        val legal = json.optJSONObject("legal")
        return Card(
            id = json.getString("id"),
            name = json.getString("name"),
            typeLine = json.optString("typeLine"),
            manaCost = json.optString("manaCost"),
            colorIdentity = MtgColor.entries.filter { it.symbol in json.optString("colors") },
            rarity = Rarity.valueOf(json.getString("rarity")),
            setCode = json.getString("set"),
            setName = json.optString("setName"),
            collectorNumber = json.getString("number"),
            artist = json.optString("artist"),
            imageNormal = json.optString("image").takeIf { json.has("image") && it.isNotEmpty() },
            imageArtCrop = json.optString("artCrop").takeIf { json.has("artCrop") && it.isNotEmpty() },
            priceEur = if (json.has("eur")) json.getDouble("eur") else null,
            priceEurFoil = if (json.has("eurFoil")) json.getDouble("eurFoil") else null,
            imageBack = json.optString("back").takeIf { json.has("back") && it.isNotEmpty() },
            cardmarketUrl = json.optString("cardmarket").takeIf { json.has("cardmarket") && it.isNotEmpty() },
            legalities = DeckFormat.entries.mapNotNull { f ->
                legal?.optString(f.name)?.takeIf { it.isNotEmpty() }?.let { f to Legality.valueOf(it) }
            }.toMap(),
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}
