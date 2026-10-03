package com.example.mtg.scanner

data class OcrLine(val text: String, val x: Float, val y: Float)

data class CardText(
    val name: String? = null,
    val setCode: String? = null,
    val collectorNumber: String? = null,
    val language: String? = null,
) {
    val hasCollectorInfo: Boolean get() = setCode != null && collectorNumber != null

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

    private val LANGUAGES = mapOf(
        "EN" to "en", "DE" to "de", "FR" to "fr", "IT" to "it", "ES" to "es", "SP" to "es",
        "PT" to "pt", "JP" to "ja", "JA" to "ja", "KO" to "ko", "KR" to "ko", "RU" to "ru",
        "CS" to "zhs", "ZHS" to "zhs", "CT" to "zht", "ZHT" to "zht", "PH" to "ph",
    )

    private val SET_AND_LANG = Regex(
        """(?<![A-Z0-9])([A-Z0-9]{3,5})\s*[•·.*\-+,°]?\s*(${LANGUAGES.keys.joinToString("|")})(?![A-Za-z])"""
    )

    private val NUMBER_WITH_TOTAL = Regex("""(?<![0-9])(\d{1,4})\s*/\s*\d{1,4}(?![0-9])""")

    private val RARITY_THEN_NUMBER = Regex("""(?:^|\s)[CURMLSTP]\s+(\d{1,4}[a-z]?)(?![0-9])""")

    private val NUMBER_THEN_RARITY = Regex("""(?:^|\s)(\d{1,4}[a-z]?)\s+[CURMLSTP](?:\s|$)""")

    private val BARE_NUMBER = Regex("""^\s*(\d{3,4}[a-z]?)\s*$""")

    fun parse(lines: List<OcrLine>): CardText {
        val sorted = lines.sortedBy { it.y }

        val collectorLines = sorted.filter { it.y >= COLLECTOR_MIN_Y && it.x <= COLLECTOR_MAX_X }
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

    private fun findCollectorNumber(lines: List<OcrLine>): String? {
        val patterns = listOf(NUMBER_WITH_TOTAL, RARITY_THEN_NUMBER, NUMBER_THEN_RARITY, BARE_NUMBER)
        for (pattern in patterns) {
            for (line in lines) {
                val raw = pattern.find(line.text)?.groupValues?.get(1) ?: continue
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
