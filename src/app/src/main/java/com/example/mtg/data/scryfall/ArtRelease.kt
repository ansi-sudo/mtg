package com.example.mtg.data.scryfall

/** An Art Series card with the same illustration as a printing. [imageUrl] is the "large" scan. */
data class ArtRelease(
    val imageUrl: String,
    val setName: String,
    val collectorNumber: String,
    val artist: String?,
)
