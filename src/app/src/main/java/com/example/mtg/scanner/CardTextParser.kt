package com.example.mtg.scanner

/*
 * Turns OCR lines (positions relative to the guide frame) into what we need to look a card up.
 *
 * Card layout (roughly, y from the top of the card):
 *   0.00-0.20  name (left), mana cost (right)
 *   0.55-0.60  type line
 *   0.80-1.00  collector line, bottom left:
 *                2014-2022:  "141/280 C"  +  "M20 • EN  Artist Name"
 *                2023+:      "R 0138"     +  "MH2 · EN  Artist Name"
 *              power/toughness is bottom RIGHT, that's why we only look at x <= 0.6
 *
 * Set + number identifies the exact printing (best case). Otherwise fall back to the name.
 */

data class CardText(
    val name: String? = null,
    val setCode: String? = null,
    val collectorNumber: String? = null,
    val language: String? = null,
) {
    val hasCollectorInfo: Boolean get() = setCode != null && collectorNumber != null

    /** Identifies "the same card" between frames, so we don't look it up 30 times a second. */
    val lookupKey: String?
        get() = when {
            hasCollectorInfo -> "cn:$setCode/$collectorNumber/${language ?: ""}"
            name != null -> "name:${CardTextParser.normalizeName(name)}"
            else -> null
        }
}

object CardTextParser {

    private const val NAME_MAX_Y = 0.2f
    private const val NAME_MAX_X = 0.75f
    private const val COLLECTOR_MIN_Y = 0.8f
    private const val COLLECTOR_MAX_X = 0.6f

    // Printed language codes -> Scryfall's lang codes. Some old cards print SP for Spanish etc.
    private val LANGUAGES = mapOf(
        "EN" to "en", "DE" to "de", "FR" to "fr", "IT" to "it", "ES" to "es", "SP" to "es",
        "PT" to "pt", "JP" to "ja", "JA" to "ja", "KO" to "ko", "KR" to "ko", "RU" to "ru",
        "CS" to "zhs", "ZHS" to "zhs", "CT" to "zht", "ZHT" to "zht", "PH" to "ph",
    )

    // "M20 • EN", "MH2·DE", "ONE EN". OCR reads the dot as all sorts of things.
    private val SET_AND_LANG = Regex(
        """(?<![A-Z0-9])([A-Z0-9]{3,5})\s*[•·.*\-+,°]?\s*(${LANGUAGES.keys.joinToString("|")})(?![A-Za-z])"""
    )

    private val NUMBER_WITH_TOTAL = Regex("""(?<![0-9])(\d{1,4})\s*/\s*\d{1,4}(?![0-9])""")

    private val RARITY_THEN_NUMBER = Regex("""(?:^|\s)[CURMLSTP]\s+(\d{1,4}[a-z]?)(?![0-9])""")

    private val NUMBER_THEN_RARITY = Regex("""(?:^|\s)(\d{1,4}[a-z]?)\s+[CURMLSTP](?:\s|$)""")

    private val BARE_NUMBER = Regex("""^\s*(\d{3,4}[a-z]?)\s*$""")

    /**
     * Is this text really a card and not a book page, a deck box, a playmat...?
     * Collector info is enough; otherwise a name plus a type word on the type line
     * (in the languages cards get printed in, old "Summon X" too).
     */
    fun looksLikeCard(lines: List<OcrLine>, text: CardText = parse(lines)): Boolean {
        if (text.hasCollectorInfo) return true
        if (text.name == null) return false
        return lines.any { line ->
            line.y in TYPE_LINE_Y && line.x <= 0.8f && TYPE_WORD.containsMatchIn(line.text)
        }
    }

    private val TYPE_LINE_Y = 0.40f..0.90f

    private val TYPE_WORD = Regex(
        listOf(
            "creature", "instant", "sorcery", "land", "artifact", "enchantment", "planeswalker",
            "battle", "kindred", "tribal", "legendary", "basic", "token", "summon", "interrupt",
            "kreatur", "spontanzauber", "hexerei", "artefakt", "verzauberung", "legendär", "standardland",
            "créature", "éphémère", "rituel", "terrain", "artefact", "enchantement", "légendaire",
            "criatura", "instantáneo", "conjuro", "tierra", "artefacto", "encantamiento", "legendari",
            "creatura", "istantaneo", "stregoneria", "terra", "artefatto", "incantesimo", "leggendari",
            "mágica instantânea", "feitiço", "terreno", "artefato", "encantamento",
        ).joinToString("|", prefix = "(?i)(?<![\\p{L}])(", postfix = ")"),
    )

    fun parse(lines: List<OcrLine>): CardText {
        val sorted = lines.sortedBy { it.y }

        val collectorLines = sorted.filter { it.y >= COLLECTOR_MIN_Y && it.x <= COLLECTOR_MAX_X }
        // set code must contain a letter, otherwise "141 EN" style garbage matches
        val setMatch = collectorLines.asReversed().firstNotNullOfOrNull { line ->
            SET_AND_LANG.findAll(line.text).lastOrNull { m -> m.groupValues[1].any { it.isLetter() } }
        }
        val number = if (setMatch != null) findCollectorNumber(collectorLines) else null

        return CardText(
            name = findName(sorted),
            setCode = setMatch?.takeIf { number != null }?.groupValues?.get(1)?.lowercase(),
            collectorNumber = number,
            language = setMatch?.takeIf { number != null }?.groupValues?.get(2)?.let { LANGUAGES[it] },
        )
    }

    private fun findCollectorNumber(lines: List<OcrLine>): String? {
        val patterns = listOf(NUMBER_WITH_TOTAL, RARITY_THEN_NUMBER, NUMBER_THEN_RARITY, BARE_NUMBER)
        for (pattern in patterns) {
            for (line in lines) {
                val raw = pattern.find(line.text)?.groupValues?.get(1) ?: continue
                // 2023+ cards print 0138, Scryfall wants 138
                return raw.trimStart('0').ifEmpty { "0" }
            }
        }
        return null
    }

    private fun findName(sortedLines: List<OcrLine>): String? =
        sortedLines
            .filter { it.y <= NAME_MAX_Y && it.x <= NAME_MAX_X }
            .map { cleanName(it.text) }
            .firstOrNull { name -> name.count { it.isLetter() } >= 3 }

    private fun cleanName(raw: String): String =
        raw.filter { it.isLetter() || it == ' ' || it == ',' || it == '\'' || it == '-' }
            .replace(Regex("""\s+"""), " ")
            .trim()

    fun normalizeName(name: String): String = name.substringBefore(" // ").lowercase().filter { it.isLetter() }

    /** 0..1, 1 = same name. Levenshtein on the normalized names, so OCR typos still match. */
    fun nameSimilarity(a: String, b: String): Double {
        val x = normalizeName(a)
        val y = normalizeName(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        return 1.0 - levenshtein(x, y).toDouble() / maxOf(x.length, y.length)
    }

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
