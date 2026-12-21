package com.example.mtg.data.scryfall

import com.example.mtg.data.model.Card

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
    val imageBack: String? = null,
    val priceEur: Double?,
    val priceEurFoil: Double?,
    val card: Card,
    val releasedYear: Int? = null,
    val illustrationId: String? = null,
    val goldBorder: Boolean = false,
) {
    val frontName: String get() = name.substringBefore(" // ")
}
