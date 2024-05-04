package com.example.mtg.data.model

/*
 * Format legality from Scryfall's per-card legalities + copy limits.
 * Not checked (yet): deck size, sideboard, commander color identity.
 */
sealed interface DeckLegality {
    data object Legal : DeckLegality

    data class NotLegal(
        val banned: List<Card>,
        val notInFormat: List<Card>,
        val tooManyCopies: List<Card>,
    ) : DeckLegality {
        val problemCount: Int get() = (banned + notInFormat + tooManyCopies).distinct().size
    }

    /** Some card has no legality data (e.g. sample data), so we can't say. */
    data object Unknown : DeckLegality
}

// Basic lands are the only cards you can run any number of. (Relentless Rats etc. ignored)
private fun Card.isBasicLand(): Boolean = typeLine.startsWith("Basic Land")

fun Deck.legality(): DeckLegality {
    if (cards.isEmpty()) return DeckLegality.Unknown
    val copyLimit = if (format == DeckFormat.Commander) 1 else 4
    val banned = mutableListOf<Card>()
    val notInFormat = mutableListOf<Card>()
    val tooManyCopies = mutableListOf<Card>()
    var unknown = false

    for (dc in cards) {
        when (dc.card.legalities[format]) {
            Legality.Legal, Legality.Restricted -> Unit
            Legality.Banned -> banned += dc.card
            Legality.NotLegal -> notInFormat += dc.card
            null -> unknown = true
        }
        if (dc.quantity > copyLimit && !dc.card.isBasicLand()) tooManyCopies += dc.card
    }
    return when {
        banned.isNotEmpty() || notInFormat.isNotEmpty() || tooManyCopies.isNotEmpty() ->
            DeckLegality.NotLegal(banned, notInFormat, tooManyCopies)
        unknown -> DeckLegality.Unknown
        else -> DeckLegality.Legal
    }
}
