package com.example.mtg.scanner

class Sighting(val text: CardText, val reads: List<CardText>, val pictures: List<CardPicture>, val badges: Map<String, Float>) {
    val isCertain: Boolean
        get() = text.hasCollectorInfo && text.name != null && !CardTextParser.isBasicLand(text.name) &&
            (text.artist != null || reads.count { it.setCode == text.setCode && it.collectorNumber == text.collectorNumber } >= 2)
}

class CardEvidence {

    private val names = Votes<String>()
    private val sets = Votes<String>()
    private val numbers = Votes<String>()
    private val languages = Votes<String>()
    private val rarities = Votes<Char>()
    private val years = Votes<Int>()
    private val artists = Votes<String>()
    private val typeLines = Votes<String>()
    private val footers = ArrayDeque<String>()
    private val recent = ArrayDeque<CardText>()
    private val pictures = ArrayDeque<CardPicture>()

    private val lands = ArrayDeque<LandScores>()
    private var landName: String? = null
    private val badges = ArrayDeque<Map<String, Float>>()

    val landScores: List<LandScores> get() = lands
    val reads: List<CardText> get() = recent

    fun add(text: CardText) {
        names.add(text.name)
        sets.add(text.setCode)
        numbers.add(text.collectorNumber)
        languages.add(text.language)
        rarities.add(text.rarity)
        years.add(text.year)
        artists.add(text.artist)
        typeLines.add(text.typeLine)
        recent.addLast(text)
        if (recent.size > MAX_READS) recent.removeFirst()
        if (text.footer.isNotBlank()) {
            footers.addLast(text.footer)
            if (footers.size > MAX_FOOTERS) footers.removeFirst()
        }
    }

    fun add(scores: LandScores) {
        if (landName != scores.name) lands.clear()
        landName = scores.name
        lands.addLast(scores)
        if (lands.size > MAX_READS) lands.removeFirst()
    }

    fun add(picture: CardPicture) {
        pictures.addLast(picture)
        if (pictures.size > MAX_PICTURES) pictures.removeFirst()
    }

    fun add(likeness: Map<String, Float>) {
        if (likeness.isEmpty()) return
        badges.addLast(likeness)
        if (badges.size > MAX_PICTURES) badges.removeFirst()
    }

    fun sighting() = Sighting(best(), recent.toList(), pictures.toList(), averageBadges())

    private fun averageBadges(): Map<String, Float> =
        badges.flatMap { it.keys }.distinct()
            .map { set -> set to badges.sumOf { (it[set] ?: 0f).toDouble() }.toFloat() / badges.size }
            .sortedByDescending { it.second }.toMap()

    fun best() = CardText(
        name = names.winner,
        setCode = sets.winner,
        collectorNumber = numbers.winner,
        language = languages.winner,
        rarity = rarities.winner,
        year = years.winner,
        artist = artists.winner,
        typeLine = typeLines.winner,
        footer = footers.joinToString(" | "),
    )

    private class Votes<T : Any> {
        private val counts = LinkedHashMap<T, Int>()
        val winner: T? get() = counts.maxByOrNull { it.value }?.key
        fun add(value: T?) { if (value != null) counts[value] = (counts[value] ?: 0) + 1 }
    }

    private companion object {
        const val MAX_FOOTERS = 4
        const val MAX_READS = 12
        const val MAX_PICTURES = 4
    }
}
