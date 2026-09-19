package com.example.mtg.data.model

sealed interface DeckLegality {
    data object Legal : DeckLegality

    data class NotLegal(
        val banned: List<Card>,
        val notInFormat: List<Card>,
        val tooManyCopies: List<Card>,
        val outsideColors: List<Card> = emptyList(),
    ) : DeckLegality {
        val problemCount: Int get() = (banned + notInFormat + tooManyCopies + outsideColors).distinct().size
    }

    data object Unknown : DeckLegality
}

private fun Card.isBasicLand(): Boolean = typeLine.startsWith("Basic Land")

fun Deck.legality(): DeckLegality {
    if (cards.isEmpty()) return DeckLegality.Unknown
    val copyLimit = if (format == DeckFormat.Commander) 1 else 4
    val banned = mutableListOf<Card>()
    val notInFormat = mutableListOf<Card>()
    val tooManyCopies = mutableListOf<Card>()
    val identity = commander?.colorIdentity?.toSet()
    val outsideColors = mutableListOf<Card>()
    var unknown = false

    for (dc in cards) {
        when (dc.card.legalities[format]) {
            Legality.Legal, Legality.Restricted -> Unit
            Legality.Banned -> banned += dc.card
            Legality.NotLegal -> notInFormat += dc.card
            null -> unknown = true
        }
        if (dc.quantity > copyLimit && !dc.card.isBasicLand()) tooManyCopies += dc.card
        if (format == DeckFormat.Commander && identity != null && !identity.containsAll(dc.card.colorIdentity)) outsideColors += dc.card
    }
    return when {
        banned.isNotEmpty() || notInFormat.isNotEmpty() || tooManyCopies.isNotEmpty() || outsideColors.isNotEmpty() ->
            DeckLegality.NotLegal(banned, notInFormat, tooManyCopies, outsideColors)
        unknown -> DeckLegality.Unknown
        else -> DeckLegality.Legal
    }
}
