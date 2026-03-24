package com.example.mtg.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTextParserTest {

    private fun line(text: String, x: Float, y: Float) = OcrLine(text, x, y)

    @Test
    fun `2014-2022 style collector line`() {
        val result = CardTextParser.parse(
            listOf(
                line("Lightning Bolt", 0.3f, 0.06f),
                line("Lightning Bolt deals 3 damage to any target.", 0.5f, 0.7f),
                line("141/280 C", 0.15f, 0.93f),
                line("M20 • EN Christopher Moeller", 0.3f, 0.96f),
                line("™ & © 2019 Wizards of the Coast", 0.8f, 0.96f),
            )
        )
        assertEquals("Lightning Bolt", result.name)
        assertEquals("m20", result.setCode)
        assertEquals("141", result.collectorNumber)
        assertEquals("en", result.language)
    }

    @Test
    fun `2023+ style collector line strips leading zeros`() {
        val result = CardTextParser.parse(
            listOf(
                line("Ragavan, Nimble Pilferer", 0.35f, 0.06f),
                line("R 0138", 0.1f, 0.93f),
                line("MH2 · DE Simon Dominic", 0.3f, 0.96f),
            )
        )
        assertEquals("mh2", result.setCode)
        assertEquals("138", result.collectorNumber)
        assertEquals("de", result.language)
    }

    @Test
    fun `power toughness on the right is not a collector number`() {
        val result = CardTextParser.parse(
            listOf(
                line("Grizzly Bears", 0.3f, 0.06f),
                line("2/2", 0.88f, 0.9f),
                line("ONE EN", 0.15f, 0.96f),
                line("0175", 0.1f, 0.93f),
            )
        )
        assertEquals("175", result.collectorNumber)
        assertEquals("one", result.setCode)
    }

    @Test
    fun `old card without collector line falls back to name`() {
        val result = CardTextParser.parse(
            listOf(
                line("Serra Angel", 0.3f, 0.06f),
                line("Flying, vigilance", 0.5f, 0.65f),
                line("Illus. Douglas Shuler", 0.3f, 0.95f),
            )
        )
        assertEquals("Serra Angel", result.name)
        assertNull(result.setCode)
        assertNull(result.collectorNumber)
        assertTrue(result.lookupKey!!.startsWith("name:"))
    }

    @Test
    fun `mana cost text is ignored for the name`() {
        val result = CardTextParser.parse(
            listOf(
                line("3UU", 0.9f, 0.05f),
                line("Counterspell", 0.25f, 0.06f),
            )
        )
        assertEquals("Counterspell", result.name)
    }

    @Test
    fun `nothing readable gives no lookup key`() {
        assertNull(CardTextParser.parse(emptyList()).lookupKey)
    }

    @Test
    fun `name similarity tolerates OCR typos`() {
        assertTrue(CardTextParser.nameSimilarity("Lightnlng Bolt", "Lightning Bolt") > 0.85)
        assertTrue(CardTextParser.nameSimilarity("Counterspell", "Lightning Bolt") < 0.5)
        assertEquals(1.0, CardTextParser.nameSimilarity("Delver of Secrets", "Delver of Secrets // Insectile Aberration"), 0.0)
    }

    @Test
    fun `card with a collector line counts as a card`() {
        val lines = listOf(
            line("Ragavan, Nimble Pilferer", 0.35f, 0.06f),
            line("R 0138", 0.1f, 0.93f),
            line("MH2 · EN Simon Dominic", 0.3f, 0.96f),
        )
        assertTrue(CardTextParser.looksLikeCard(lines))
    }

    @Test
    fun `old card needs a type line`() {
        val withType = listOf(
            line("Serra Angel", 0.3f, 0.06f),
            line("Summon Angel", 0.3f, 0.57f),
            line("Flying, vigilance", 0.4f, 0.68f),
        )
        assertTrue(CardTextParser.looksLikeCard(withType))
        assertTrue(CardTextParser.looksLikeCard(withType.drop(1) + line("Kreatur — Engel", 0.3f, 0.57f) + withType.first()))
    }

    @Test
    fun `text that is not a card is ignored`() {
        val bookPage = listOf(
            line("Chapter Seven", 0.3f, 0.06f),
            line("It was a dark and stormy night", 0.5f, 0.5f),
            line("and the rain fell in torrents", 0.5f, 0.6f),
        )
        assertEquals(false, CardTextParser.looksLikeCard(bookPage))
        assertEquals(false, CardTextParser.looksLikeCard(listOf(line("Lightning Bolt", 0.3f, 0.06f))))
    }
}
