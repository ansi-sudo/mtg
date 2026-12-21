package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class CardPicture(private val looks: List<CardFingerprint>) {
    fun distance(printing: CardFingerprint): Float = looks.minOf { it.distance(printing) }
}

class CardReader {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun snapshot(picture: Bitmap, guide: RectF): Snapshot? {
        val lines = lines(picture, guide)
        val text = CardTextParser.parse(lines)
        if (text.lookupKey == null || !CardTextParser.looksLikeCard(lines, text)) return null
        return Snapshot(picture, guide, lines, text, sharpness(picture, guide))
    }

    private fun sharpness(picture: Bitmap, guide: RectF): Float {
        val left = (guide.left + 0.08f * guide.width()).toInt().coerceIn(0, picture.width - 2)
        val top = (guide.top + 0.035f * guide.height()).toInt().coerceIn(0, picture.height - 2)
        val w = (0.4f * guide.width()).toInt().coerceAtMost(picture.width - left)
        val h = (0.05f * guide.height()).toInt().coerceAtMost(picture.height - top)
        val pixels = IntArray(w * h)
        picture.getPixels(pixels, 0, w, left, top, w, h)
        var sum = 0.0
        var squares = 0.0
        var steps = 0.0
        for (y in 0 until h) for (x in 0 until w) {
            val green = (pixels[y * w + x] shr 8) and 0xFF
            sum += green
            squares += green * green
            if (x > 1) { val step = green - ((pixels[y * w + x - 2] shr 8) and 0xFF); steps += step * step }
        }
        val n = w * h
        return (steps / (squares - sum * sum / n + n)).toFloat()
    }

    fun lines(picture: Bitmap, guide: RectF): List<OcrLine> =
        recognize(picture, guide, Rect(0, 0, picture.width, picture.height), (NAME_WIDTH / guide.width()).coerceAtMost(1f))

    fun withFooter(lines: List<OcrLine>, picture: Bitmap, guide: RectF): List<OcrLine> {
        val text = CardTextParser.parse(lines)
        val worthALook = (text.name != null || text.typeLine != null) && !(text.hasCollectorInfo && text.artist != null)
        if (!worthALook) return lines
        val footer = Rect(
            guide.left.toInt().coerceAtLeast(0),
            (guide.top + FOOTER_TOP * guide.height()).toInt().coerceIn(0, picture.height - 2),
            guide.right.toInt().coerceAtMost(picture.width),
            (guide.top + FOOTER_BOTTOM * guide.height()).toInt().coerceAtMost(picture.height),
        )
        if (footer.width() < 32 || footer.height() < 16) return lines
        val closer = recognize(picture, guide, footer, (FOOTER_WIDTH / guide.width()).coerceAtLeast(1f))
        return if (closer.isEmpty()) lines else lines.filter { it.y < FOOTER_TOP + 0.02f } + closer
    }

    fun picture(picture: Bitmap, guide: RectF): CardPicture = CardPicture(CardFingerprint.variants(picture, guide))

    fun close() = recognizer.close()

    private fun recognize(picture: Bitmap, guide: RectF, area: Rect, zoom: Float): List<OcrLine> {
        val whole = zoom == 1f && area.width() == picture.width && area.height() == picture.height
        val input = if (whole) picture else {
            Bitmap.createBitmap((area.width() * zoom).toInt(), (area.height() * zoom).toInt(), Bitmap.Config.ARGB_8888).also {
                Canvas(it).drawBitmap(picture, area, Rect(0, 0, it.width, it.height), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        val text = Tasks.await(recognizer.process(InputImage.fromBitmap(input, 0)))
        if (!whole) input.recycle()
        return text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            fun x(px: Float) = (area.left + px / zoom - guide.left) / guide.width()
            val y = (area.top + box.exactCenterY() / zoom - guide.top) / guide.height()
            val center = x(box.exactCenterX())
            if (center !in INSIDE || y !in INSIDE) null
            else OcrLine(line.text, center, y, left = x(box.left.toFloat()), right = x(box.right.toFloat()))
        }
    }

    companion object {
        const val MARGIN = 0.08f
        private val INSIDE = -0.05f..1.05f
        private const val FOOTER_TOP = 0.86f
        private const val FOOTER_BOTTOM = 1.05f
        private const val NAME_WIDTH = 720f
        private const val FOOTER_WIDTH = 2100f
    }
}
