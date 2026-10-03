package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class CardTextAnalyzer(
    private val onLines: (List<OcrLine>, CardFingerprint?) -> Unit,
    private val wantsArt: () -> Boolean = { false },
) : ImageAnalysis.Analyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val visible = rotateRect(imageProxy.cropRect, imageProxy.width, imageProxy.height, rotation)
        val guide = GuideFrame.rectIn(
            width = visible.width().toFloat(),
            height = visible.height().toFloat(),
            left = visible.left.toFloat(),
            top = visible.top.toFloat(),
        )
        val art = if (wantsArt()) runCatching { fingerprint(imageProxy, rotation, guide) }.getOrNull() else null

        recognizer.process(InputImage.fromMediaImage(mediaImage, rotation))
            .addOnSuccessListener { text ->
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                    val box = line.boundingBox ?: return@mapNotNull null
                    toGuideSpace(line.text, box, guide)
                }
                onLines(lines, art)
            }
            .addOnFailureListener { onLines(emptyList(), null) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = recognizer.close()

    private fun fingerprint(imageProxy: ImageProxy, rotation: Int, guide: RectF): CardFingerprint {
        val raw = imageProxy.toBitmap()
        val upright = if (rotation == 0) raw else
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(rotation.toFloat()) }, false)
                .also { raw.recycle() }
        val left = guide.left.toInt().coerceIn(0, upright.width - 1)
        val top = guide.top.toInt().coerceIn(0, upright.height - 1)
        val card = Bitmap.createBitmap(
            upright, left, top,
            guide.width().toInt().coerceAtMost(upright.width - left),
            guide.height().toInt().coerceAtMost(upright.height - top),
        )
        return CardFingerprint.of(card).also {
            card.recycle()
            upright.recycle()
        }
    }

    private fun toGuideSpace(text: String, box: Rect, guide: RectF): OcrLine? {
        val x = (box.exactCenterX() - guide.left) / guide.width()
        val y = (box.exactCenterY() - guide.top) / guide.height()
        val margin = 0.05f
        if (x < -margin || x > 1 + margin || y < -margin || y > 1 + margin) return null
        return OcrLine(text, x, y)
    }

    private fun rotateRect(rect: Rect, w: Int, h: Int, rotation: Int): Rect = when (rotation) {
        90 -> Rect(h - rect.bottom, rect.left, h - rect.top, rect.right)
        180 -> Rect(w - rect.right, h - rect.bottom, w - rect.left, h - rect.top)
        270 -> Rect(rect.top, w - rect.right, rect.bottom, w - rect.left)
        else -> Rect(rect)
    }
}
