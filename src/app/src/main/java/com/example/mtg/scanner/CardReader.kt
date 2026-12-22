package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.abs

class CardPicture(private val looks: List<CardFingerprint>) {
    fun distance(printing: CardFingerprint): Float = looks.minOf { it.distance(printing) }
}

class CardReader {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private var turns = listOf(CLOCKWISE, COUNTERCLOCKWISE)

    fun snapshot(picture: Bitmap, guide: RectF): Snapshot? {
        val lines = lines(picture, guide)
        val text = CardTextParser.parse(lines)
        val level = CardTextParser.parse(lines.filter { it.level })
        val upright = level.name != null && (text.typeLine != null || text.hasCollectorInfo)
        if (!upright) sidewaysSnapshot(picture, guide)?.let { return it }
        if (!upright && lines.any { !it.level }) bottomEdgeSnapshot(picture, guide, lines, text)?.let { return it }
        if (text.lookupKey == null || !CardTextParser.looksLikeCard(lines, text)) return null
        return Snapshot(picture, guide, lines, text, sharpness(picture, guide))
    }

    private fun sidewaysSnapshot(picture: Bitmap, guide: RectF): Snapshot? {
        for (turn in turns) {
            val across = turned(picture, turn)
            val acrossGuide = turned(guide, picture, turn)
            val lines = lines(across, acrossGuide, levelOnly = true)
            val text = CardTextParser.parse(lines, sideways = true)
            val found = text.name != null && text.typeLine != null
            val sharpness = if (found) sharpness(across, acrossGuide) else 0f
            across.recycle()
            if (!found) continue
            turns = listOf(turn, turns.first { it != turn })
            if (turn == CLOCKWISE) return Snapshot(picture, guide, lines, text, sharpness, sideways = true)
            val headUp = turned(picture, HALF_TURN)
            val headUpGuide = turned(guide, picture, HALF_TURN)
            picture.recycle()
            return Snapshot(headUp, headUpGuide, lines, text, sharpness, sideways = true)
        }
        return null
    }

    private fun bottomEdgeSnapshot(picture: Bitmap, guide: RectF, lines: List<OcrLine>, text: CardText): Snapshot? {
        val found = CardTextParser.parse(footer(picture, guide))
        if (!found.hasCollectorInfo) return null
        return Snapshot(picture, guide, lines, text.filledIn(found), sharpness(picture, guide), sideways = true)
    }

    private fun turned(picture: Bitmap, degrees: Int): Bitmap =
        Bitmap.createBitmap(picture, 0, 0, picture.width, picture.height, Matrix().apply { postRotate(degrees.toFloat()) }, false)

    private fun turned(guide: RectF, picture: Bitmap, degrees: Int): RectF = when (degrees) {
        CLOCKWISE -> RectF(picture.height - guide.bottom, guide.left, picture.height - guide.top, guide.right)
        COUNTERCLOCKWISE -> RectF(guide.top, picture.width - guide.right, guide.bottom, picture.width - guide.left)
        else -> RectF(picture.width - guide.right, picture.height - guide.bottom, picture.width - guide.left, picture.height - guide.top)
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

    fun lines(picture: Bitmap, guide: RectF, levelOnly: Boolean = false): List<OcrLine> {
        val zoom = (NAME_WIDTH / minOf(guide.width(), guide.height())).coerceAtMost(1f)
        return recognize(picture, guide, Rect(0, 0, picture.width, picture.height), zoom, levelOnly)
    }

    fun read(snapshot: Snapshot): CardText {
        if (!snapshot.sideways) {
            return CardTextParser.parse(withFooter(snapshot.lines, snapshot.picture, snapshot.guide))
        }
        val bottomEdge = footer(snapshot.picture, snapshot.guide, levelOnly = true)
        return snapshot.text.filledIn(CardTextParser.parse(bottomEdge))
    }

    private fun withFooter(lines: List<OcrLine>, picture: Bitmap, guide: RectF): List<OcrLine> {
        val text = CardTextParser.parse(lines)
        val worthALook = (text.name != null || text.typeLine != null) && !(text.hasCollectorInfo && text.artist != null)
        if (!worthALook) return lines
        val closer = footer(picture, guide)
        return if (closer.isEmpty()) lines else lines.filter { it.y < FOOTER_TOP + 0.02f } + closer
    }

    private fun footer(picture: Bitmap, guide: RectF, levelOnly: Boolean = false): List<OcrLine> {
        val footer = Rect(
            guide.left.toInt().coerceAtLeast(0),
            (guide.top + FOOTER_TOP * guide.height()).toInt().coerceIn(0, picture.height - 2),
            guide.right.toInt().coerceAtMost(picture.width),
            (guide.top + FOOTER_BOTTOM * guide.height()).toInt().coerceAtMost(picture.height),
        )
        if (footer.width() < 32 || footer.height() < 16) return emptyList()
        return recognize(picture, guide, footer, (FOOTER_WIDTH / guide.width()).coerceAtLeast(1f), levelOnly)
    }

    fun picture(picture: Bitmap, guide: RectF): CardPicture = CardPicture(CardFingerprint.variants(picture, guide))

    fun close() = recognizer.close()

    private fun recognize(picture: Bitmap, guide: RectF, area: Rect, zoom: Float, levelOnly: Boolean): List<OcrLine> {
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
            val level = abs(line.angle) <= MAX_TILT
            if (levelOnly && !level) return@mapNotNull null
            fun x(px: Float) = (area.left + px / zoom - guide.left) / guide.width()
            val y = (area.top + box.exactCenterY() / zoom - guide.top) / guide.height()
            val center = x(box.exactCenterX())
            if (center !in INSIDE || y !in INSIDE) null
            else OcrLine(line.text, center, y, left = x(box.left.toFloat()), right = x(box.right.toFloat()), level = level)
        }
    }

    companion object {
        const val MARGIN = 0.08f
        private val INSIDE = -0.05f..1.05f
        private const val FOOTER_TOP = 0.86f
        private const val FOOTER_BOTTOM = 1.05f
        private const val NAME_WIDTH = 720f
        private const val FOOTER_WIDTH = 2100f
        private const val CLOCKWISE = 90
        private const val HALF_TURN = 180
        private const val COUNTERCLOCKWISE = 270
        private const val MAX_TILT = 30f
    }
}
