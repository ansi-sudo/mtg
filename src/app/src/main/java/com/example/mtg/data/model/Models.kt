package com.example.mtg.data.model

import com.example.mtg.data.settings.PriceMarket
import com.example.mtg.data.settings.PriceSettings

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

data class Card(
    val id: String,
    val name: String,
    val typeLine: String,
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
    val legalities: Map<DeckFormat, Legality> = emptyMap(),
    val imageBack: String? = null,
    val cardmarketUrl: String? = null,
    val priceUsd: Double? = null,
    val priceUsdFoil: Double? = null,
    val tcgplayerUrl: String? = null,
    val pricesUpdatedAt: Long = 0,
    val sideways: Boolean = false,
) {
    val hasBack: Boolean get() = imageBack != null

    val sidewaysBack: Boolean get() = sideways && imageBack == null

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

data class OwnedPrinting(val card: Card, val finish: Finish, val quantity: Int, val addedAt: Long) {
    val foil: Boolean get() = finish != Finish.NonFoil
    val price: Double? get() = card.price(finish)
}

data class OwnedCopy(
    val card: Card,
    val quantity: Int,
    val finish: Finish = Finish.NonFoil,
    val condition: Condition = Condition.NearMint,
    val language: String = "EN",
    val containerId: String,
    val id: Long = 0,
    val addedAt: Long = 0,
) {
    val value: Double get() = (card.price(finish) ?: 0.0) * quantity
}

enum class ContainerType(val label: String) {
    Binder("Binder"), Box("Box"), TradeBinder("Trade binder"),
}

data class CardContainer(
    val id: String,
    val name: String,
    val type: ContainerType,
) {
    val isMain: Boolean get() = id == "main"
}

enum class Legality { Legal, NotLegal, Banned, Restricted }

enum class DeckFormat(val label: String, val deckSize: Int) {
    Commander("Commander", 100), Modern("Modern", 60), Standard("Standard", 60), Pioneer("Pioneer", 60), Pauper("Pauper", 60),
}

data class DeckCard(val card: Card, val quantity: Int = 1)

data class Deck(
    val id: String,
    val name: String,
    val format: DeckFormat,
    val cover: Card?,
    val colors: List<MtgColor>,
    val cards: List<DeckCard>,
    val status: DeckStatus? = null,
    val commander: Card? = null,
    val fanLeft: Card? = null,
    val fanRight: Card? = null,
)

enum class DeckStatus(val label: String) {
    Built("Built"),
    Concept("Concept"),
    Dream("Dream deck"),
}
