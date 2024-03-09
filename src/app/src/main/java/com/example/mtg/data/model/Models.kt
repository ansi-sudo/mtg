package com.example.mtg.data.model

/*
 * Core data model.
 *
 * Card    = one specific printing (set + collector number). Prices are per printing.
 * OwnedCopy = copies of a printing you own, in one container, with one finish/condition.
 * CardContainer = a physical place (binder, box, ...).
 *
 * Decks will reference cards by name later so any printing can fill a slot.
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
    // TODO prices: EUR only for now (Cardmarket). Maybe USD later?
    val priceEur: Double?,
    val priceEurFoil: Double?,
)

data class OwnedCopy(
    val card: Card,
    val quantity: Int,
    val finish: Finish = Finish.NonFoil,
    val condition: Condition = Condition.NearMint,
    val language: String = "EN",
    val containerId: String,
) {
    val value: Double get() = ((if (finish == Finish.NonFoil) card.priceEur else card.priceEurFoil ?: card.priceEur) ?: 0.0) * quantity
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
