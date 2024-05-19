package com.example.mtg.data.scryfall

import com.example.mtg.data.model.Card

/** What a scanner lookup returns: the card plus the bits the scanner needs (language, small image). */
data class ScryfallCard(
    val id: String,
    val name: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val rarity: String,
    val lang: String,
    val imageSmall: String?,
    val imageNormal: String?,
    val priceEur: Double?,
    val priceEurFoil: Double?,
    val card: Card,
) {
    /** "Delver of Secrets // Insectile Aberration" -> "Delver of Secrets" (what's printed on the front) */
    val frontName: String get() = name.substringBefore(" // ")
}
