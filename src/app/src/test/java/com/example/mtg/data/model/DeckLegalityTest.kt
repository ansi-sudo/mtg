package com.example.mtg.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckLegalityTest {

    private fun card(
        id: String,
        legal: Map<DeckFormat, Legality> = DeckFormat.entries.associateWith { Legality.Legal },
        typeLine: String = "Creature",
    ) = Card(
        id = id, name = id, typeLine = typeLine, manaCost = "{1}", colorIdentity = emptyList(),
        rarity = Rarity.Common, setCode = "TST", setName = "Test", collectorNumber = "1", artist = "",
        imageNormal = null, imageArtCrop = null, priceEur = null, priceEurFoil = null, legalities = legal,
    )

    private fun deck(format: DeckFormat, vararg cards: DeckCard) =
        Deck("d", "Deck", format, cards.first().card, emptyList(), cards.toList())

    @Test fun allLegal() =
        assertEquals(DeckLegality.Legal, deck(DeckFormat.Modern, DeckCard(card("a"), 4)).legality())

    @Test fun bannedCard() {
        val ring = card("ring", mapOf(DeckFormat.Modern to Legality.Banned))
        val result = deck(DeckFormat.Modern, DeckCard(card("a")), DeckCard(ring)).legality()
        assertTrue(result is DeckLegality.NotLegal)
        assertEquals(listOf(ring), (result as DeckLegality.NotLegal).banned)
        assertEquals(1, result.problemCount)
    }

    @Test fun notInFormat() {
        val old = card("old", mapOf(DeckFormat.Pioneer to Legality.NotLegal))
        val result = deck(DeckFormat.Pioneer, DeckCard(old)).legality() as DeckLegality.NotLegal
        assertEquals(listOf(old), result.notInFormat)
    }

    @Test fun commanderIsSingleton() {
        val result = deck(DeckFormat.Commander, DeckCard(card("a"), 2)).legality() as DeckLegality.NotLegal
        assertEquals(1, result.tooManyCopies.size)
    }

    @Test fun fourOfIsFineOutsideCommander() =
        assertEquals(DeckLegality.Legal, deck(DeckFormat.Standard, DeckCard(card("a"), 4)).legality())

    @Test fun fiveOfIsTooMany() {
        val result = deck(DeckFormat.Standard, DeckCard(card("a"), 5)).legality() as DeckLegality.NotLegal
        assertEquals(1, result.tooManyCopies.size)
    }

    @Test fun basicLandsAreExempt() {
        val forest = card("forest", typeLine = "Basic Land — Forest")
        assertEquals(DeckLegality.Legal, deck(DeckFormat.Commander, DeckCard(forest, 30)).legality())
    }

    @Test fun missingDataIsUnknown() =
        assertEquals(DeckLegality.Unknown, deck(DeckFormat.Modern, DeckCard(card("a", emptyMap()))).legality())

    @Test fun commanderColoursLimitTheDeck() {
        val leader = card("leader").copy(colorIdentity = listOf(MtgColor.Green))
        val elf = card("elf").copy(colorIdentity = listOf(MtgColor.Green))
        val bolt = card("bolt").copy(colorIdentity = listOf(MtgColor.Red))
        val base = deck(DeckFormat.Commander, DeckCard(leader), DeckCard(elf), DeckCard(bolt))
        assertEquals(DeckLegality.Legal, base.legality())
        val result = base.copy(commander = leader).legality() as DeckLegality.NotLegal
        assertEquals(listOf(bolt), result.outsideColors)
    }
}
