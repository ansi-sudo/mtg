package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.roundToInt
import kotlin.math.sqrt

class CardFingerprint private constructor(private val whole: FloatArray, private val art: FloatArray) {

    fun distance(other: CardFingerprint): Float =
        (1 - ART_WEIGHT) * difference(whole, other.whole) + ART_WEIGHT * difference(art, other.art)

    private fun difference(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        for (i in a.indices) {
            val d = a[i] - b[i]
            sum += d * d
        }
        return sum / a.size
    }

    companion object {
        const val W = 16
        const val H = 22
        private const val ART_WEIGHT = 0.6f
        private val ART_ROWS = 2..11
        private val ART_COLUMNS = 1..14
        private const val TRIM = 0.04f
        private const val MID_W = W * 4
        private const val MID_H = H * 4
        private val SHIFTS = listOf(0f, -0.06f, -0.03f, 0.03f, 0.06f)
        private val SCALES = listOf(1f, 0.94f, 0.88f, 1.06f)

        fun of(card: Bitmap): CardFingerprint {
            val mid = shrink(card, MID_W, MID_H)
            return trimmed(mid, 0f, 0f, 1f).also { mid.recycle() }
        }

        fun variants(frame: Bitmap, guide: RectF): List<CardFingerprint> {
            val scale = MID_W / guide.width()
            val mid = shrink(frame, (frame.width * scale).roundToInt(), (frame.height * scale).roundToInt())
            val left = guide.left * scale / MID_W
            val top = guide.top * scale / MID_H
            return SCALES.flatMap { size ->
                SHIFTS.flatMap { dx -> SHIFTS.map { dy -> trimmed(mid, left + dx + (1 - size) / 2, top + dy + (1 - size) / 2, size) } }
            }.also { mid.recycle() }
        }

        private fun trimmed(mid: Bitmap, left: Float, top: Float, size: Float): CardFingerprint {
            val src = Rect(
                ((left + TRIM * size) * MID_W).roundToInt(), ((top + TRIM * size) * MID_H).roundToInt(),
                ((left + (1 - TRIM) * size) * MID_W).roundToInt(), ((top + (1 - TRIM) * size) * MID_H).roundToInt(),
            )
            val small = draw(mid, src, W, H)
            val pixels = IntArray(W * H)
            small.getPixels(pixels, 0, W, 0, 0, W, H)
            small.recycle()
            return fromPixels(pixels)
        }

        internal fun fromPixels(pixels: IntArray): CardFingerprint {
            val all = pixels.indices.toList()
            val art = all.filter { it / W in ART_ROWS && it % W in ART_COLUMNS }
            return CardFingerprint(normalized(pixels, all), normalized(pixels, art))
        }

        private fun normalized(pixels: IntArray, at: List<Int>): FloatArray {
            val level = FloatArray(at.size) {
                val c = pixels[at[it]]
                0.3f * ((c shr 16) and 0xFF) + 0.59f * ((c shr 8) and 0xFF) + 0.11f * (c and 0xFF)
            }
            val mean = level.average().toFloat()
            var variance = 0f
            for (v in level) variance += (v - mean) * (v - mean)
            val spread = sqrt(variance / level.size).coerceAtLeast(1f)
            return FloatArray(level.size) { (level[it] - mean) / spread }
        }

        private fun shrink(source: Bitmap, width: Int, height: Int): Bitmap {
            var current = source
            while (current.width >= width * 4 || current.height >= height * 4) {
                val half = draw(current, Rect(0, 0, current.width, current.height), current.width / 2, current.height / 2)
                if (current !== source) current.recycle()
                current = half
            }
            return draw(current, Rect(0, 0, current.width, current.height), width, height)
                .also { if (current !== source) current.recycle() }
        }

        private fun draw(source: Bitmap, src: Rect, width: Int, height: Int): Bitmap {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(source, src, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
            return out
        }
    }
}
