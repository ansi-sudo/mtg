package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.sqrt

class CardFingerprint internal constructor(internal val values: FloatArray) {

    fun distance(other: CardFingerprint): Float {
        var sum = 0f
        for (i in values.indices) {
            val d = values[i] - other.values[i]
            sum += d * d
        }
        return sum / values.size
    }

    companion object {
        const val W = 16
        const val H = 22
        private const val TRIM = 0.04f

        fun of(card: Bitmap): CardFingerprint {
            val trimX = (card.width * TRIM).toInt()
            val trimY = (card.height * TRIM).toInt()
            val src = Rect(trimX, trimY, card.width - trimX, card.height - trimY)
            val mid = draw(card, src, W * 4, H * 4)
            val small = draw(mid, Rect(0, 0, mid.width, mid.height), W, H)
            mid.recycle()
            val pixels = IntArray(W * H)
            small.getPixels(pixels, 0, W, 0, 0, W, H)
            small.recycle()
            return fromPixels(pixels)
        }

        internal fun fromPixels(pixels: IntArray): CardFingerprint {
            val n = pixels.size
            val values = FloatArray(n * 3)
            for (channel in 0 until 3) {
                val shift = 16 - 8 * channel
                var mean = 0f
                for (p in pixels) mean += (p shr shift) and 0xFF
                mean /= n
                var variance = 0f
                for (p in pixels) {
                    val d = ((p shr shift) and 0xFF) - mean
                    variance += d * d
                }
                val spread = sqrt(variance / n).coerceAtLeast(1f)
                for (i in 0 until n) values[channel * n + i] = (((pixels[i] shr shift) and 0xFF) - mean) / spread
            }
            return CardFingerprint(values)
        }

        private fun draw(source: Bitmap, src: Rect, width: Int, height: Int): Bitmap {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(source, src, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
            return out
        }
    }
}
