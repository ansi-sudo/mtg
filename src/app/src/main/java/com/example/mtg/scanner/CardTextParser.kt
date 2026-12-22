package com.example.mtg.scanner

import java.text.Normalizer

data class OcrLine(val text: String, val x: Float, val y: Float, val left: Float = x, val right: Float = x, val level: Boolean = true)

data class CardText(
    val name: String? = null,
    val setCode: String? = null,
    val collectorNumber: String? = null,
    val language: String? = null,
    val rarity: Char? = null,
    val year: Int? = null,
    val artist: String? = null,
    val typeLine: String? = null,
    val footer: String = "",
) {
    val hasCollectorInfo: Boolean get() = setCode != null && collectorNumber != null

    fun filledIn(other: CardText): CardText = copy(
        setCode = setCode ?: other.setCode,
        collectorNumber = collectorNumber ?: other.collectorNumber,
        language = language ?: other.language,
        rarity = rarity ?: other.rarity,
        year = year ?: other.year,
        artist = artist ?: other.artist,
        footer = listOf(footer, other.footer).filter { it.isNotBlank() }.joinToString(" "),
    )

    val lookupKey: String?
        get() = when {
            hasCollectorInfo -> "cn:$setCode/$collectorNumber/${language ?: ""}"
            name != null -> "name:${CardTextParser.normalizeName(name)}"
            else -> null
        }
}

object CardTextParser {

    const val SAME_NAME = 0.75

    private const val NAME_MAX_Y = 0.2f
    private const val NAME_MAX_X = 0.75f
    private const val SAME_ROW = 0.04f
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

    fun parse(lines: List<OcrLine>, sideways: Boolean = false): CardText {
        val sorted = lines.sortedBy { it.y }

        val collectorLines = sorted.filter { it.y >= COLLECTOR_MIN_Y && it.x <= COLLECTOR_MAX_X }
        val setMatch = collectorLines.asReversed().firstNotNullOfOrNull { line ->
            findSet(line.text)
        }
        val number = findCollectorNumber(collectorLines, allowBare = setMatch != null)
        val typeLine = findTypeLine(sorted)?.text
        val footer = sorted.filter { it.y >= FOOTER_MIN_Y }.joinToString(" ") { it.text }

        return CardText(
            name = typeLine?.let(::basicLandName) ?: findName(sorted, leftmost = sideways)?.let { translateBasic(it, typeLine) },
            setCode = setMatch?.groupValues?.get(1)?.lowercase(),
            collectorNumber = number,
            language = setMatch?.groupValues?.get(2)?.let { LANGUAGES[it] } ?: typeLine?.let(::basicLandLanguage),
            rarity = if (setMatch != null) findRarity(collectorLines) else null,
            year = YEAR.findAll(footer).mapNotNull { it.value.toIntOrNull() }.filter { it in 1994..2099 }.maxOrNull(),
            artist = if (sideways && setMatch == null) null else findArtist(sorted.filter { it.y >= FOOTER_MIN_Y }),
            typeLine = typeLine,
            footer = footer,
        )
    }

    fun findTypeLine(lines: List<OcrLine>): OcrLine? = lines.filter { line ->
        line.y in TYPE_LINE_Y && line.x <= 0.8f && line.text.length <= 60 && TYPE_WORD_START.containsMatchIn(line.text)
    }.minByOrNull { line ->
        val first = TYPE_WORD.find(line.text)?.range?.first ?: 99
        (if (line.text.take(first).none { it.isLetter() }) 0 else 2) + (if (line.text.any { it in "—–-:" }) 0 else 1)
    }

    private fun findSet(text: String): MatchResult? =
        SET_AND_LANG.findAll(text).firstOrNull { m -> m.groupValues[1].any { it.isLetter() } }

    private const val FOOTER_MIN_Y = 0.88f
    private val YEAR = Regex("""(?<!\d)(?:19|20)\d\d(?!\d)""")
    private val RARITY = Regex("""(?:^|\s)([CURML])(?:\s|$)""")

    private fun findRarity(lines: List<OcrLine>): Char? =
        lines.filter { line -> line.text.any { it.isDigit() } }
            .firstNotNullOfOrNull { RARITY.find(it.text)?.groupValues?.get(1)?.first() }

    private val ILLUSTRATED = Regex("""(?i)^\W*ill?us\.?\s*(?:©?\s*\d{4})?\s*""")
    private val NOT_ARTIST = Regex("""(?i)wizards|coast|tm\b|™|©|\d""")

    private fun findArtist(footer: List<OcrLine>): String? {
        val afterSet = footer.firstNotNullOfOrNull { line ->
            findSet(line.text)?.let { line.text.substring(it.range.last + 1) }
        }
        val credited = footer.firstOrNull { ILLUSTRATED.containsMatchIn(it.text) }?.text?.replace(ILLUSTRATED, "")
        val plain = footer.filter { it.x <= 0.7f && !NOT_ARTIST.containsMatchIn(it.text) }.map { it.text }
        return (listOf(afterSet, credited) + plain).firstNotNullOfOrNull { raw ->
            raw?.replace(Regex("""[^\p{L} .'\-]"""), " ")?.replace(Regex("""\s+"""), " ")?.trim(' ', '.', '-', '\'')
                ?.takeIf { name -> ' ' in name && name.length in 6..40 && !NOT_ARTIST.containsMatchIn(name) }
        }
    }

    private val BASIC_LANGUAGES = listOf("en", "de", "fr", "it", "es", "pt")

    private val BASIC_LANDS = listOf(
        "Plains" to listOf("plains", "ebene", "plaine", "pianura", "llanura", "planicie"),
        "Island" to listOf("island", "insel", "ile", "isola", "isla", "ilha"),
        "Swamp" to listOf("swamp", "sumpf", "marais", "palude", "pantano"),
        "Mountain" to listOf("mountain", "gebirge", "montagne", "montagna", "montana", "montanha"),
        "Forest" to listOf("forest", "wald", "foret", "foresta", "bosque", "floresta"),
    )

    private val BASIC_WORD = Regex("""(?<![a-z])(basic|standardland|base|basica|basico)(?![a-z])""")
    private val LAND_WORD = Regex("""(?<![a-z])(land|standardland|terrain|terra|tierra|terreno)(?![a-z])""")
    private val SNOW_WORD = Regex("""(?<![a-z])(snow|verschneites?|verschneit|neigeux?|enneigee?|neve|nevada|nevado)(?![a-z])""")

    fun isBasicLand(name: String): Boolean = BASIC_LANDS.any { name.removePrefix("Snow-Covered ") == it.first }

    private fun basicNamed(word: String): String? = BASIC_LANDS.firstOrNull { word in it.second }?.first

    private fun basicLandName(typeLine: String): String? {
        val plain = plainText(typeLine)
        if (!BASIC_WORD.containsMatchIn(plain) || !LAND_WORD.containsMatchIn(plain)) return null
        val name = plain.split(Regex("[^a-z]+")).firstNotNullOfOrNull(::basicNamed) ?: return null
        return if (SNOW_WORD.containsMatchIn(plain)) "Snow-Covered $name" else name
    }

    private fun basicLandLanguage(typeLine: String): String? {
        if (basicLandName(typeLine) == null) return null
        val words = plainText(typeLine).split(Regex("[^a-z]+"))
        return BASIC_LANDS.firstNotNullOfOrNull { (_, names) -> names.indexOfFirst { it in words }.takeIf { it >= 0 } }?.let { BASIC_LANGUAGES[it] }
    }

    private fun translateBasic(name: String, typeLine: String?): String {
        if (typeLine == null || !LAND_WORD.containsMatchIn(plainText(typeLine))) return name
        val plain = plainText(name).trim()
        return basicNamed(plain)
            ?: BASIC_LANDS.firstOrNull { (_, words) -> words.any { nameSimilarity(it, plain) >= 0.8 } }?.first
            ?: name
    }

    private val ENGLISH_TYPES = listOf(
        "creature", "instant", "sorcery", "land", "artifact", "enchantment", "planeswalker", "battle",
    )

    fun typesAgree(seen: String?, actual: String): Boolean {
        val words = plainText(seen ?: return true).split(Regex("[^a-z]+"))
        val read = ENGLISH_TYPES.filter { it in words }
        val real = ENGLISH_TYPES.filter { it in actual.lowercase() }
        return read.isEmpty() || real.isEmpty() || read.any { it in real }
    }

    fun looksLikeCard(lines: List<OcrLine>, text: CardText = parse(lines)): Boolean {
        if (text.hasCollectorInfo) return true
        if (text.name == null) return false
        return text.typeLine != null
    }

    private val TYPE_LINE_Y = 0.40f..0.90f

    private val TYPE_WORD = Regex(
        listOf(
            "creature", "instant", "sorcery", "land", "artifact", "enchantment", "planeswalker",
            "battle", "plane", "phenomenon", "kindred", "tribal", "legendary", "basic", "token", "summon", "interrupt",
            "kreatur", "spontanzauber", "hexerei", "artefakt", "verzauberung", "legendär", "standardland",
            "créature", "éphémère", "rituel", "terrain", "artefact", "enchantement", "légendaire",
            "criatura", "instantáneo", "conjuro", "tierra", "artefacto", "encantamiento", "legendari",
            "creatura", "istantaneo", "stregoneria", "terra", "artefatto", "incantesimo", "leggendari",
            "mágica instantânea", "feitiço", "terreno", "artefato", "encantamento",
        ).joinToString("|", prefix = "(?i)(?<![\\p{L}])(", postfix = ")"),
    )

    private val TYPE_WORD_START = Regex("^[^\\p{L}]*(?:[\\p{L}]+ ){0,2}?" + TYPE_WORD.pattern, RegexOption.IGNORE_CASE)

    private fun findCollectorNumber(lines: List<OcrLine>, allowBare: Boolean): String? {
        val patterns = if (allowBare) listOf(NUMBER_WITH_TOTAL, RARITY_THEN_NUMBER, NUMBER_THEN_RARITY, BARE_NUMBER)
        else listOf(NUMBER_WITH_TOTAL)
        for (pattern in patterns) {
            for (line in lines) {
                val raw = pattern.find(line.text)?.groupValues?.get(1) ?: continue
                return raw.replace('o', '0').trimStart('0').ifEmpty { "0" }
            }
        }
        return null
    }

    private fun findName(sortedLines: List<OcrLine>, leftmost: Boolean): String? {
        val titles = sortedLines
            .filter { it.y <= NAME_MAX_Y && it.x <= NAME_MAX_X }
            .map { it to cleanName(it.text) }
            .filter { (_, name) -> name.count { it.isLetter() } >= 3 }
        val highest = titles.firstOrNull() ?: return null
        if (!leftmost) return highest.second
        return titles.filter { (line, _) -> line.y - highest.first.y <= SAME_ROW }.minBy { (line, _) -> line.x }.second
    }

    private fun cleanName(raw: String): String =
        raw.filter { it.isLetter() || it == ' ' || it == ',' || it == '\'' || it == '-' }
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""(?<=\S{2}) [A-Za-z]$"""), "")
            .trim()

    fun normalizeName(name: String): String = name.substringBefore(" // ").lowercase().filter { it.isLetter() }

    fun nameSimilarity(a: String, b: String): Double {
        val x = normalizeName(a)
        val y = normalizeName(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        return 1.0 - levenshtein(x, y).toDouble() / maxOf(x.length, y.length)
    }

    fun plainText(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "").lowercase()

    fun contains(text: String, needle: String): Boolean {
        val hay = plainText(text).filter { it.isLetter() }
        val word = plainText(needle).filter { it.isLetter() }
        if (word.length < 4 || hay.isEmpty()) return false
        var column = IntArray(word.length + 1) { it }
        var best = column[word.length]
        for (letter in hay) {
            val next = IntArray(word.length + 1)
            for (i in 1..word.length) {
                next[i] = minOf(next[i - 1] + 1, column[i] + 1, column[i - 1] + if (word[i - 1] == letter) 0 else 1)
            }
            column = next
            best = minOf(best, column[word.length])
        }
        return best <= word.length / 5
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
