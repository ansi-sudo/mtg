package com.example.mtg.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import java.nio.ByteBuffer

internal class BadgeMatcher(photo: BrightnessMap, typeLineY: Float) {

    class Place(val scale: Int, val x: Int, val y: Int, val likeness: Float)

    private val strips = SCALES.map { scale ->
        FloatArray(STRIP_W * STRIP_H) { i ->
            val x = (BADGE_X - ROOM_X + i % STRIP_W + 0.5f) / CARD_W - 0.5f
            val y = (i / STRIP_W + 0.5f - STRIP_H / 2f) / CARD_H
            photo.mean(0.5f + x * scale, typeLineY + y * scale, scale / CARD_W, scale / CARD_H)
        }
    }
    private val places = strips.indices.flatMap { s ->
        (0..STRIP_H / 2 - BADGE_H / 2).flatMap { y -> (0..STRIP_W / 2 - BADGE_W / 2).map { x -> Triple(s, x, y) } }
    }
    private val views = strips.map { halved(it, STRIP_W, STRIP_H) }.let { small ->
        places.map { (s, x, y) -> window(small[s], STRIP_W / 2, x, y, BADGE_W / 2, BADGE_H / 2) }
    }
    private val closeUps = HashMap<Int, FloatArray>()

    fun rough(small: FloatArray): Place {
        var best = -1f
        var at = 0
        for (v in views.indices) {
            val likeness = dot(small, views[v])
            if (likeness > best) { best = likeness; at = v }
        }
        val (s, x, y) = places[at]
        return Place(s, 2 * x, 2 * y, best)
    }

    fun closely(badge: FloatArray, place: Place): Float {
        var best = 0f
        for (y in place.y - 1..place.y + 1) for (x in place.x - 1..place.x + 1) {
            if (x < 0 || y < 0 || x + BADGE_W > STRIP_W || y + BADGE_H > STRIP_H) continue
            val view = closeUps.getOrPut((place.scale * 1000 + y) * 1000 + x) { window(strips[place.scale], STRIP_W, x, y, BADGE_W, BADGE_H) }
            best = maxOf(best, dot(badge, view))
        }
        return best
    }

    companion object {
        private const val CARD_W = 240
        private const val CARD_H = 335
        private const val BADGE_X = 190
        const val BADGE_W = 38
        const val BADGE_H = 18

        private const val ROOM_X = 12
        private const val STRIP_W = BADGE_W + 2 * ROOM_X
        private const val STRIP_H = BADGE_H + 10
        private val SCALES = listOf(0.9f, 0.95f, 1f, 1.05f)
    }
}

class Badges private constructor(private val looks: List<Look>) {

    private class Look(val sets: List<String>, val full: FloatArray, val small: FloatArray)

    fun match(picture: Bitmap, guide: RectF, typeLineY: Float): Map<String, Float> {
        val matcher = BadgeMatcher(BrightnessMap(picture, guide), if (typeLineY > LOWEST_Y) USUAL_Y else typeLineY)
        val rough = looks.map { matcher.rough(it.small) }
        val needed = rough.maxOf { it.likeness } - ROUGH_CUT
        val bySet = HashMap<String, Float>()
        for (i in looks.indices) if (rough[i].likeness >= needed) {
            val likeness = matcher.closely(looks[i].full, rough[i])
            for (set in looks[i].sets) if (likeness > (bySet[set] ?: 0f)) bySet[set] = likeness
        }
        return bySet.entries.filter { it.value >= MIN_LIKENESS }.sortedByDescending { it.value }.associate { it.key to it.value }
    }

    companion object {
        private const val ROUGH_CUT = 0.4f

        private const val MIN_LIKENESS = 0.4f

        private const val LOWEST_Y = 0.65f
        private const val USUAL_Y = 0.592f

        @Volatile private var loaded: Badges? = null

        fun get(context: Context): Badges? = loaded ?: synchronized(this) {
            loaded ?: runCatching { read(context) }.getOrNull()?.also { loaded = it }
        }

        private fun read(context: Context): Badges {
            val bytes = context.assets.open("badges.bin").use { it.readBytes() }
            val headSize = ByteBuffer.wrap(bytes).getInt(4)
            val size = BadgeMatcher.BADGE_W * BadgeMatcher.BADGE_H
            return Badges(String(bytes, 8, headSize).split('\n').mapIndexed { i, row ->
                val full = normalize(FloatArray(size) { bytes[8 + headSize + i * size + it].toFloat() })
                Look(row.split('\t')[1].split(','), full, normalize(halved(full, BadgeMatcher.BADGE_W, BadgeMatcher.BADGE_H)))
            })
        }
    }
}
