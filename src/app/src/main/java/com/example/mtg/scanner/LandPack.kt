package com.example.mtg.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import java.nio.ByteBuffer

data class LandPrinting(
    val id: String,
    val name: String,
    val setCode: String,
    val collectorNumber: String,
    val artist: String,
    val year: Int,
    val illustration: String,
    val hasBadge: Boolean,
    val goldBorder: Boolean,
)

class LandScores(val name: String, val badge: FloatArray, val art: FloatArray)

class LandPack private constructor(private val byName: Map<String, Lazy<Group>>) {

    private class Group(
        val printings: List<LandPrinting>,
        val badges: List<FloatArray?>,
        val badgeKinds: List<FloatArray>,
        val kindOf: IntArray,
        val arts: List<FloatArray>,
        val smallArts: List<FloatArray>,
    )

    fun printings(name: String): List<LandPrinting> = byName[name]?.value?.printings.orEmpty()

    fun warmUp() {
        byName.values.forEach { it.value }
        val blank = Bitmap.createBitmap(630, 880, Bitmap.Config.ARGB_8888)
        val guide = RectF(30f, 40f, 600f, 836f)
        repeat(WARM_UP_RUNS) { match(byName.keys.first(), blank, guide, 0.58f) }
        blank.recycle()
    }

    fun match(name: String, picture: Bitmap, guide: RectF, typeLineY: Float?): LandScores? {
        val group = byName[name]?.value ?: return null
        val photo = BrightnessMap(picture, guide)
        val badge = if (typeLineY == null) FloatArray(group.printings.size) { NO_BADGE } else matchBadges(group, photo, typeLineY)
        val needed = badge.max() - BADGE_CUT
        val left = group.printings.indices.filter { badge[it] >= needed || !group.printings[it].hasBadge }
        return LandScores(name, badge, matchArt(group, left, photo))
    }

    private fun matchBadges(group: Group, photo: BrightnessMap, typeLineY: Float): FloatArray {
        val matcher = BadgeMatcher(photo, typeLineY)
        val rough = group.badgeKinds.map(matcher::rough)
        val needed = rough.maxOf { it.likeness } - BADGE_CUT
        return FloatArray(group.printings.size) { i ->
            val badge = group.badges[i] ?: return@FloatArray NO_BADGE
            val place = rough[group.kindOf[i]]
            if (place.likeness < needed) 0f else matcher.closely(badge, place)
        }
    }

    private fun matchArt(group: Group, left: List<Int>, photo: BrightnessMap): FloatArray {
        val art = FloatArray(group.printings.size)
        val places = ART_SCALES.flatMap { s -> ART_SHIFTS_X.flatMap { x -> ART_SHIFTS_Y.map { y -> floatArrayOf(s, x, y) } } }
        val rough = places.map { (s, x, y) -> photo.art(s, x, y, 2) }
        val best = rough.map { view -> left.maxOfOrNull { dot(group.smallArts[it], view) } ?: 0f }
        val close = places.indices.sortedByDescending { best[it] }.take(3).flatMap { p ->
            val (s, x, y) = places[p]
            listOf(-0.015f, 0f, 0.015f).flatMap { dx -> listOf(-0.015f, 0f, 0.015f).map { dy -> photo.art(s, x + dx, y + dy, 1) } }
        }
        for (i in left) for (view in close) art[i] = maxOf(art[i], dot(group.arts[i], view))
        return art
    }

    private fun BrightnessMap.art(scale: Float, dx: Float, dy: Float, step: Int): FloatArray {
        val out = FloatArray((ART_COLS / step) * (ART_ROWS / step))
        var i = 0
        for (r in 0 until ART_ROWS step step) for (c in 0 until ART_COLS step step) {
            val x = 0.09f + 0.82f * c / (ART_COLS - 1)
            val y = 0.12f + 0.40f * r / (ART_ROWS - 1)
            out[i++] = mean(0.5f + (x - 0.5f) * scale + dx, 0.5f + (y - 0.5f) * scale + dy, 0.024f * scale, 0.017f * scale)
        }
        return normalize(out)
    }

    companion object {
        private const val ART_COLS = 24
        private const val ART_ROWS = 18

        private val ART_SCALES = listOf(0.88f, 0.94f, 1f, 1.06f)
        private val ART_SHIFTS_X = listOf(-0.045f, -0.015f, 0.015f, 0.045f)
        private val ART_SHIFTS_Y = listOf(-0.03f, 0f, 0.03f)

        private const val BADGE_CUT = 0.35f

        private const val SAME_BADGE = 0.92f

        private const val NO_BADGE = 0.5f

        private const val WARM_UP_RUNS = 3

        @Volatile private var loaded: LandPack? = null

        val current: LandPack? get() = loaded

        fun get(context: Context): LandPack? = loaded ?: synchronized(this) {
            loaded ?: runCatching { read(context) }.getOrNull()?.also { loaded = it }
        }

        private fun read(context: Context): LandPack {
            val bytes = context.assets.open("lands.bin").use { it.readBytes() }
            val sizes = ByteBuffer.wrap(bytes)
            sizes.getInt()
            val headSize = sizes.getInt()
            val printings = String(bytes, 8, headSize).split('\n').map { row ->
                val f = row.split('\t')
                LandPrinting(f[0], f[1], f[2], f[3], f[4], f[5].toInt(), f[6], hasBadge = f[7] == "1", goldBorder = f[8] == "1")
            }
            return LandPack(printings.indices.groupBy { printings[it].name }.mapValues { (_, at) -> lazy { unpack(bytes, 8 + headSize, printings, at) } })
        }

        private fun unpack(bytes: ByteArray, start: Int, all: List<LandPrinting>, at: List<Int>): Group {
            val artSize = ART_COLS * ART_ROWS
            val badgeSize = BadgeMatcher.BADGE_W * BadgeMatcher.BADGE_H
            fun values(from: Int, size: Int) = normalize(FloatArray(size) { bytes[from + it].toFloat() })
            val printings = at.map { all[it] }
            val arts = at.map { values(start + it * (artSize + badgeSize), artSize) }
            val badges = at.map { if (all[it].hasBadge) values(start + it * (artSize + badgeSize) + artSize, badgeSize) else null }
            val kinds = mutableListOf<FloatArray>()
            val kindsOfSet = HashMap<String, MutableList<Int>>()
            val kindOf = IntArray(at.size) { i ->
                val badge = badges[i] ?: return@IntArray -1
                val small = normalize(halved(badge, BadgeMatcher.BADGE_W, BadgeMatcher.BADGE_H))
                val known = kindsOfSet.getOrPut(printings[i].setCode) { mutableListOf() }
                known.firstOrNull { dot(kinds[it], small) > SAME_BADGE } ?: kinds.size.also { kinds += small; known += it }
            }
            return Group(printings, badges, kinds, kindOf, arts, arts.map { full ->
                normalize(FloatArray(artSize / 4) { full[(it / (ART_COLS / 2)) * 2 * ART_COLS + (it % (ART_COLS / 2)) * 2] })
            })
        }

    }
}
