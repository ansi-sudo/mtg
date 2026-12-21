package com.example.mtg.scanner

import kotlin.math.abs

enum class Framing { Whole, Unclear, CutOff }

object CardFraming {

    fun of(lines: List<OcrLine>): Framing {
        val own = lines.filter { it.x in 0.05f..0.95f && it.y in -0.05f..1f }
        if (own.any { it.left < -PAST_EDGE || it.right > 1 + PAST_EDGE }) return Framing.CutOff
        val title = own.filter { line -> line.y <= LOWEST_TITLE && line.text.count { it.isLetter() } >= 3 }.minByOrNull { it.y }
            ?: return Framing.Unclear
        if (title.y < HIGHEST_TITLE) return Framing.CutOff
        val seesBottom = own.any { it.y > title.y + 0.6f && SMALL_PRINT.containsMatchIn(it.text) }
        val typeLine = CardTextParser.findTypeLine(own)
        val height = if (typeLine == null) 1f else (typeLine.y - title.y) / TITLE_TO_TYPE
        if (!seesBottom && title.y > LOW_TITLE && title.y + TITLE_TO_BOTTOM * height > 1 + PAST_BOTTOM) return Framing.CutOff
        return if (own.minOf { it.left } <= LEFT_TEXT) Framing.Whole else Framing.Unclear
    }

    fun isStill(before: List<OcrLine>, now: List<OcrLine>): Boolean {
        val moves = now.mapNotNull { line -> before.filter { CardTextParser.nameSimilarity(it.text, line.text) >= SAME_LINE }.minByOrNull { abs(it.y - line.y) }?.let { maxOf(abs(it.x - line.x), abs(it.y - line.y)) } }
        return moves.isNotEmpty() && moves.sorted()[moves.size / 2] <= STILL
    }

    private val SMALL_PRINT = Regex("""(?i)wizards|coast|\btm\b|™|©|\b[A-Z0-9]{3,5}\s*[•·.*]\s*(EN|DE|FR|IT|ES|SP|PT)\b""")

    private const val PAST_EDGE = 0.03f
    private const val PAST_BOTTOM = 0.05f
    private const val HIGHEST_TITLE = 0.015f
    private const val LOW_TITLE = 0.13f
    private const val LOWEST_TITLE = 0.25f
    private const val LEFT_TEXT = 0.18f
    private const val TITLE_TO_TYPE = 0.52f
    private const val TITLE_TO_BOTTOM = 0.93f
    private const val SAME_LINE = 0.7
    private const val STILL = 0.025f
}
