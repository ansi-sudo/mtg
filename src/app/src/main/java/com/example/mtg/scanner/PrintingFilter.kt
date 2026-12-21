package com.example.mtg.scanner

import com.example.mtg.data.scryfall.ScryfallCard

object PrintingFilter {

    fun contradictions(card: ScryfallCard, text: CardText): Int {
        val (set, number) = printedSetAndNumber(card)
        var count = 0
        if (text.setCode != null && text.setCode != set && "p${text.setCode}" != set) count += STRONG
        if (text.collectorNumber != null && digits(text.collectorNumber) != digits(number)) count += STRONG
        if (text.footer.isNotEmpty() && card.card.artist.isNotEmpty() && !creditsArtist(text.footer, card.card.artist)) count += STRONG
        if (text.year != null && card.releasedYear != null && !isReprintStamp(card) && card.releasedYear !in text.year..text.year + 1) count += WEAK
        val rarity = when (text.rarity) { 'C', 'L' -> "common"; 'U' -> "uncommon"; 'R' -> "rare"; 'M' -> "mythic"; else -> null }
        if (rarity != null && rarity != card.rarity) count += WEAK
        return count
    }

    fun isBackedUp(card: ScryfallCard, text: CardText): Boolean {
        val (set, number) = printedSetAndNumber(card)
        if (card.card.artist.isNotEmpty() && creditsArtist(text.footer, card.card.artist)) return true
        if (text.setCode != null && likeness(text.setCode, set) >= 0.75) return true
        return text.collectorNumber != null && digits(text.collectorNumber) == digits(number) &&
            text.year != null && card.releasedYear != null && card.releasedYear in text.year..text.year + 1
    }

    fun support(card: ScryfallCard, reads: List<CardText>): Double = support(card.setCode, card.collectorNumber, card.releasedYear, reads)

    fun support(setCode: String, collectorNumber: String, releasedYear: Int?, reads: List<CardText>): Double {
        val (set, number) = printedSetAndNumber(setCode, collectorNumber)
        return reads.sumOf { read ->
            var sum = 0.0
            if (read.setCode != null) sum += likeness(read.setCode, set.takeIf { it.length < 4 } ?: set.removePrefix("p"))
            if (read.collectorNumber != null) sum += likeness(digits(read.collectorNumber), digits(number))
            if (read.year != null && releasedYear != null) sum += when (releasedYear - read.year) {
                0 -> 1.0
                1 -> 0.5
                else -> 0.0
            }
            sum
        }
    }

    internal fun likeness(read: String, printed: String): Double {
        if (read.isEmpty() || printed.isEmpty()) return 0.0
        val a = read.lowercase()
        val b = printed.lowercase()
        var row = DoubleArray(b.length + 1) { it.toDouble() }
        for (i in a.indices) {
            val next = DoubleArray(b.length + 1)
            next[0] = i + 1.0
            for (j in b.indices) {
                val swap = if (a[i] == b[j]) 0.0 else if (LOOKALIKES.any { a[i] in it && b[j] in it }) 0.3 else 1.0
                next[j + 1] = minOf(next[j] + 1, row[j + 1] + 1, row[j] + swap)
            }
            row = next
        }
        return 1 - row[b.length] / maxOf(a.length, b.length)
    }

    private val LOOKALIKES = listOf("1il7", "5s", "0odq", "8b3", "2z", "6g", "mnhw", "cg", "uv", "ef")

    fun withoutStampedCopies(printings: List<ScryfallCard>): List<ScryfallCard> {
        val regular = printings.filterNot(::isStampedCopy).map { printedSetAndNumber(it) }.toSet()
        return printings.filterNot { card ->
            val (set, number) = printedSetAndNumber(card)
            isStampedCopy(card) && ((set to digits(number)) in regular || (set.removePrefix("p") to digits(number)) in regular)
        }
    }

    fun withoutGoldBorders(printings: List<ScryfallCard>): List<ScryfallCard> =
        printings.filterNot { it.goldBorder }.ifEmpty { printings }

    private fun isReprintStamp(card: ScryfallCard) = REPRINT_NUMBER.matches(card.collectorNumber)

    private fun isStampedCopy(card: ScryfallCard) = isStampedCopy(card.setCode, card.collectorNumber)

    fun isStampedCopy(setCode: String, collectorNumber: String) =
        REPRINT_NUMBER.matches(collectorNumber) || collectorNumber.endsWith("★") || (setCode.length == 4 && setCode.startsWith("p"))

    private fun printedSetAndNumber(card: ScryfallCard) = printedSetAndNumber(card.setCode, card.collectorNumber)

    fun printedSetAndNumber(setCode: String, collectorNumber: String): Pair<String, String> =
        REPRINT_NUMBER.matchEntire(collectorNumber)?.destructured?.let { (set, number) -> set.lowercase() to number }
            ?: (setCode.lowercase() to collectorNumber)

    private fun creditsArtist(footer: String, artist: String): Boolean =
        artist.split(" & ").any { CardTextParser.contains(footer, it) }

    private fun digits(number: String) = number.filter { it.isDigit() }.trimStart('0')

    private val REPRINT_NUMBER = Regex("([A-Z0-9]{3,5})-(\\w+)")
    private const val STRONG = 2
    private const val WEAK = 1
}
