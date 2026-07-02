package com.example.mtg.data.model

import com.example.mtg.data.settings.PriceMarket
import com.example.mtg.data.settings.PriceSettings

/*
 * Core data model.
 *
 * Card    = one specific printing (set + collector number). Prices are per printing.
 * OwnedCopy = copies of a printing you own, in one container, with one finish/condition.
 * CardContainer = a physical place (binder, box, ...).
 *
 * Deck  = list of cards for a format. Any printing you own counts for "do I own this?",
 *         so ownership is checked by card name, not by id.
 */

/** The five colors of Magic. Colorless = empty color identity. */
enum class MtgColor(val symbol: Char, val displayName: String) {
    White('W', "White"),
    Blue('U', "Blue"),
    Black('B', "Black"),
    Red('R', "Red"),
    Green('G', "Green"),
}

enum class Rarity(val label: String) {
    Common("Common"), Uncommon("Uncommon"), Rare("Rare"), Mythic("Mythic"), Special("Special"),
}

enum class Finish(val label: String) {
    NonFoil("Non-foil"), Foil("Foil"), Etched("Etched"),
}

enum class Condition(val short: String, val label: String) {
    NearMint("NM", "Near Mint"),
    LightlyPlayed("LP", "Lightly Played"),
    ModeratelyPlayed("MP", "Moderately Played"),
    HeavilyPlayed("HP", "Heavily Played"),
    Damaged("DMG", "Damaged"),
}

/** A specific printing of a card. */
data class Card(
    val id: String,
    val name: String,
    val typeLine: String,
    /** Scryfall notation, e.g. "{2}{B}{B}". */
    val manaCost: String,
    val colorIdentity: List<MtgColor>,
    val rarity: Rarity,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val artist: String,
    val imageNormal: String?,
    val imageArtCrop: String?,
    val priceEur: Double?,
    val priceEurFoil: Double?,
    /** Per-format legality from Scryfall. A format missing here means "unknown". */
    val legalities: Map<DeckFormat, Legality> = emptyMap(),
    /** Image of the back face for double-faced cards (transform, MDFC); null for normal cards. */
    val imageBack: String? = null,
    val cardmarketUrl: String? = null,
    val priceUsd: Double? = null,
    val priceUsdFoil: Double? = null,
    val tcgplayerUrl: String? = null,
    val pricesUpdatedAt: Long = 0,
) {
    /**
     * Mana value (CMC): numbers count as their value, each colored/colorless symbol as 1,
     * X as 0, hybrid like {2/W} as its larger half.
     */
    val manaValue: Int
        get() = Regex("""\{([^}]+)\}""").findAll(manaCost).sumOf { match ->
            match.groupValues[1].split('/').maxOf { part ->
                part.toIntOrNull() ?: when (part) {
                    "X", "Y", "Z", "P" -> 0
                    else -> 1
                }
            }
        }

    fun price(finish: Finish, market: PriceMarket = PriceSettings.market): Double? = when (market) {
        PriceMarket.Cardmarket -> if (finish == Finish.NonFoil) priceEur else priceEurFoil ?: priceEur
        PriceMarket.TcgPlayer -> if (finish == Finish.NonFoil) priceUsd else priceUsdFoil ?: priceUsd
    }

    val hasFoil: Boolean get() = priceEurFoil != null || priceUsdFoil != null

    fun marketUrl(market: PriceMarket = PriceSettings.market): String? = when (market) {
        PriceMarket.Cardmarket -> cardmarketUrl
        PriceMarket.TcgPlayer -> tcgplayerUrl
    }
}

data class OwnedCopy(
    val card: Card,
    val quantity: Int,
    val finish: Finish = Finish.NonFoil,
    val condition: Condition = Condition.NearMint,
    val language: String = "EN",
    val containerId: String,
    /** When it was added (epoch millis). */
    val addedAt: Long = 0,
    val id: Long = 0,
) {
    val value: Double get() = (card.price(finish) ?: 0.0) * quantity
}

enum class ContainerType(val label: String) {
    Binder("Binder"), Box("Box"), TradeBinder("Trade binder"),
}

/** A physical place where cards live: a binder, a box, ... */
data class CardContainer(
    val id: String,
    val name: String,
    val type: ContainerType,
)

/** Scryfall's legality values. */
enum class Legality { Legal, NotLegal, Banned, Restricted }

enum class DeckFormat(val label: String) {
    Commander("Commander"), Modern("Modern"), Standard("Standard"), Pioneer("Pioneer"), Pauper("Pauper"),
}

data class DeckCard(val card: Card, val quantity: Int = 1)

data class Deck(
    val id: String,
    val name: String,
    val format: DeckFormat,
    /** Card whose art represents the deck. Null for a new, empty deck. */
    val cover: Card?,
    val colors: List<MtgColor>,
    val cards: List<DeckCard>,
    val status: DeckStatus? = null,
)

/**
 * Built = sleeved up and sitting in a deck box (the cards are physically in it).
 * Dream = a list I want to build someday, cards are probably still in binders or not owned.
 * Null for old saved decks, treated as built.
 */
enum class DeckStatus(val label: String) {
    Built("Built"),
    Dream("Dream deck"),
}
