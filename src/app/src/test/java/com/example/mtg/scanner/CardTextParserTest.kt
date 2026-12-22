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

    @Test
    fun `full-art land is named by its type line`() {
        val land = CardTextParser.parse(
            listOf(
                line("Basic Land — Forest", 0.3f, 0.87f),
                line("L 0276", 0.1f, 0.93f),
                line("DSK • EN Dan Mumford", 0.25f, 0.96f),
                line("™ & © 2024 Wizards of the Coast", 0.75f, 0.96f),
            )
        )
        assertEquals("Forest", land.name)
        assertEquals("dsk", land.setCode)
        assertEquals("276", land.collectorNumber)
        assertEquals("Dan Mumford", land.artist)
        assertEquals(2024, land.year)
        assertEquals('L', land.rarity)
    }

    @Test
    fun `basic lands are recognised in other languages`() {
        fun nameOf(name: String, type: String) = CardTextParser.parse(listOf(line(name, 0.2f, 0.06f), line(type, 0.3f, 0.58f))).name
        assertEquals("Forest", nameOf("Wald", "Standardland — Wald"))
        assertEquals("Island", nameOf("Île", "Terrain de base : île"))
        assertEquals("Swamp", nameOf("Swamp", "Land"))
        assertEquals("Snow-Covered Island", nameOf("Snow-Covered Island", "Basic Snow Land — Island"))
        assertEquals("Breeding Pool", nameOf("Breeding Pool", "Land — Forest Island"))
    }

    @Test
    fun `half a collector line is still used`() {
        val old = CardTextParser.parse(
            listOf(
                line("Forest", 0.2f, 0.06f),
                line("Basic Land — Forest", 0.3f, 0.58f),
                line("John Avon", 0.2f, 0.93f),
                line("™ & © 1993-2009 Wizards of the Coast LLC 246/249", 0.4f, 0.96f),
            )
        )
        assertNull(old.setCode)
        assertEquals("246", old.collectorNumber)
        assertEquals("John Avon", old.artist)
        assertEquals(2009, old.year)
    }

    @Test
    fun `evidence is voted over frames`() {
        val evidence = CardEvidence()
        evidence.add(CardText(name = "Forest", collectorNumber = "276"))
        evidence.add(CardText(name = "Forest", setCode = "dsk", collectorNumber = "276"))
        evidence.add(CardText(name = "Forest", collectorNumber = "278"))
        assertEquals("dsk", evidence.best().setCode)
        assertEquals("276", evidence.best().collectorNumber)
    }

    @Test
    fun `rules text that mentions a type is not the type line`() {
        val lines = listOf(
            line("Auspicious Arrival", 0.3f, 0.06f),
            line("Instant", 0.15f, 0.58f),
            line("an artifact with \"2, Sacrifice this artifact:", 0.4f, 0.7f),
        )
        assertEquals("Instant", CardTextParser.findTypeLine(lines)?.text)
    }

    @Test
    fun `a basic land's type line gives its language`() {
        fun languageOf(type: String) = CardTextParser.parse(listOf(line(type, 0.3f, 0.58f))).language
        assertEquals("fr", languageOf("Terrain de base : plaine"))
        assertEquals("de", languageOf("Standardland — Wald"))
        assertEquals("en", languageOf("Basic Land — Plains"))
        assertNull(languageOf("Land — Forest Island"))
    }

    @Test
    fun sidewaysCardWithTwoTitlesUsesTheLeftOne() {
        val lines = listOf(line("Ice", 0.7f, 0.09f), line("Fire", 0.2f, 0.1f), line("Instant", 0.2f, 0.58f))
        assertEquals("Fire", CardTextParser.parse(lines, sideways = true).name)
        assertEquals("Ice", CardTextParser.parse(lines).name)
    }

    @Test
    fun strayManaSymbolLetterAfterTheNameIsDropped() {
        val lines = listOf(line("Invasion of Zendikar G", 0.3f, 0.08f), line("Battle — Siege", 0.25f, 0.62f))
        assertEquals("Invasion of Zendikar", CardTextParser.parse(lines, sideways = true).name)
    }
}
