package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal class BrightnessMap(picture: Bitmap, private val guide: RectF) {
    private val w = picture.width / 2
    private val h = picture.height / 2
    private val sums = IntArray((w + 1) * (h + 1))

    init {
        val half = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(half).drawBitmap(picture, Rect(0, 0, w * 2, h * 2), Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
        val pixels = IntArray(w * h)
        half.getPixels(pixels, 0, w, 0, 0, w, h)
        half.recycle()
        for (y in 0 until h) {
            var row = 0
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                row += (77 * ((c shr 16) and 0xFF) + 150 * ((c shr 8) and 0xFF) + 29 * (c and 0xFF)) shr 8
                sums[(y + 1) * (w + 1) + x + 1] = sums[y * (w + 1) + x + 1] + row
            }
        }
    }

    fun mean(cx: Float, cy: Float, bw: Float, bh: Float): Float {
        val x0 = ((guide.left + (cx - bw / 2) * guide.width()) / 2).roundToInt().coerceIn(0, w - 1)
        val x1 = ((guide.left + (cx + bw / 2) * guide.width()) / 2).roundToInt().coerceIn(x0 + 1, w)
        val y0 = ((guide.top + (cy - bh / 2) * guide.height()) / 2).roundToInt().coerceIn(0, h - 1)
        val y1 = ((guide.top + (cy + bh / 2) * guide.height()) / 2).roundToInt().coerceIn(y0 + 1, h)
        val row = w + 1
        return (sums[y1 * row + x1] - sums[y0 * row + x1] - sums[y1 * row + x0] + sums[y0 * row + x0]).toFloat() / ((x1 - x0) * (y1 - y0))
    }
}

internal fun halved(from: FloatArray, w: Int, h: Int) = FloatArray((w / 2) * (h / 2)) {
    val x = it % (w / 2) * 2
    val y = it / (w / 2) * 2
    (from[y * w + x] + from[y * w + x + 1] + from[(y + 1) * w + x] + from[(y + 1) * w + x + 1]) / 4
}

internal fun window(from: FloatArray, width: Int, x: Int, y: Int, w: Int, h: Int): FloatArray {
    val out = FloatArray(w * h)
    for (row in 0 until h) from.copyInto(out, row * w, (y + row) * width + x, (y + row) * width + x + w)
    return normalize(out)
}

internal fun normalize(values: FloatArray): FloatArray {
    var mean = 0f
    for (v in values) mean += v
    mean /= values.size
    var length = 0f
    for (i in values.indices) { values[i] -= mean; length += values[i] * values[i] }
    length = sqrt(length).coerceAtLeast(1e-3f)
    for (i in values.indices) values[i] /= length
    return values
}

internal fun dot(a: FloatArray, b: FloatArray): Float {
    var sum = 0f
    for (i in a.indices) sum += a[i] * b[i]
    return sum
}
