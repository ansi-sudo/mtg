package com.example.mtg.scanner

import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Rarity
import com.example.mtg.data.scryfall.ScryfallCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintingFilterTest {

    private fun forest(set: String, number: String, artist: String, year: Int): ScryfallCard {
        val card = Card(
            id = "$set/$number", name = "Forest", typeLine = "Basic Land — Forest", manaCost = "", colorIdentity = emptyList(),
            rarity = Rarity.Common, setCode = set, setName = set, collectorNumber = number, artist = artist,
            imageNormal = null, imageArtCrop = null, priceEur = null, priceEurFoil = null,
        )
        return ScryfallCard(
            id = card.id, name = card.name, setCode = set, setName = set, collectorNumber = number, rarity = "common", lang = "en",
            imageSmall = null, imageNormal = null, priceEur = null, priceEurFoil = null, card = card, releasedYear = year,
        )
    }

    private val dskFullArt = forest("dsk", "276", "Dan Mumford", 2024)
    private val dsk = forest("dsk", "285", "Martin de Diego Sádaba", 2024)
    private val woe = forest("woe", "276", "Adam Paquette", 2023)
    private val woeOnTheList = forest("plst", "WOE-276", "Adam Paquette", 2024)
    private val all = listOf(dskFullArt, dsk, woe, woeOnTheList)

    @Test
    fun `every fact read crosses off printings`() {
        assertEquals(listOf(dskFullArt, dsk), fewestContradictions(all, CardText(setCode = "dsk")))
        assertEquals(listOf(dskFullArt), fewestContradictions(all, CardText(setCode = "dsk", collectorNumber = "276")))
        assertEquals(listOf(dsk), fewestContradictions(all, CardText(footer = "DSK EN Martin de Diego Sadaba")))
    }

    @Test
    fun `one misread fact doesn't cross off the right card`() {
        val misread = CardText(setCode = "dsk", collectorNumber = "276", footer = "L 0276 DSK EN MARTIN DE DlEGO SADABA", year = 2024)
        assertEquals(listOf(dskFullArt, dsk), fewestContradictions(all, misread))
        assertEquals(listOf(dskFullArt), fewestContradictions(all, CardText(setCode = "xyz", collectorNumber = "276", footer = "Dan Mumford")))
    }

    @Test
    fun `list reprints give way to the original`() {
        assertEquals(listOf(woe), PrintingFilter.withoutStampedCopies(listOf(woe, woeOnTheList)))
        assertEquals(listOf(woeOnTheList), PrintingFilter.withoutStampedCopies(listOf(woeOnTheList)))
    }

    @Test
    fun `badly read lines still speak for the right one of two printings with the same art`() {
        val m15 = forest("m15", "251", "Nils Hamm", 2014)
        val c15 = forest("c15", "324", "Nils Hamm", 2015)
        val cm2 = forest("cm2", "281", "Nils Hamm", 2018)
        fun lead(reads: List<CardText>, over: ScryfallCard) = PrintingFilter.support(m15, reads) - PrintingFilter.support(over, reads)
        assertTrue(lead(List(2) { CardText(setCode = "n1s", collectorNumber = "351") }, over = c15) > 1.0)
        assertTrue(lead(List(2) { CardText(year = 2014) }, over = c15) >= 1.0)
        assertTrue(lead(listOf(CardText(collectorNumber = "281")), over = cm2) > -0.5)
    }

    @Test
    fun `a number alone doesn't back up a card`() {
        assertEquals(false, PrintingFilter.isBackedUp(woe, CardText(collectorNumber = "276")))
        assertTrue(PrintingFilter.isBackedUp(woe, CardText(collectorNumber = "276", year = 2023)))
        assertTrue(PrintingFilter.isBackedUp(woe, CardText(footer = "WOE EN ADAM PAQUETTE")))
        assertTrue(PrintingFilter.isBackedUp(dsk, CardText(setCode = "d5k")))
    }

    private fun fewestContradictions(cards: List<ScryfallCard>, text: CardText): List<ScryfallCard> {
        val scored = cards.map { it to PrintingFilter.contradictions(it, text) }
        return scored.filter { it.second == scored.minOf { least -> least.second } }.map { it.first }
    }
}
