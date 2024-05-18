package com.example.mtg.scanner

import android.graphics.Rect
import android.graphics.RectF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** One line of recognized text. x/y = center, relative to the guide frame (0..1 = inside). */
data class OcrLine(val text: String, val x: Float, val y: Float)

/*
 * Runs ML Kit text recognition on camera frames (on-device, latin script only for now).
 * CameraX drops frames while we're busy (STRATEGY_KEEP_ONLY_LATEST), so no queue builds up.
 * The proxy MUST be closed when ML Kit is done, otherwise no new frames arrive.
 *
 * Coordinates: ML Kit boxes are in the rotated image. The preview only shows the crop rect
 * (FILL_CENTER), so the guide frame is placed inside the visible part, same as on screen.
 */
class CardTextAnalyzer(private val onLines: (List<OcrLine>) -> Unit) : ImageAnalysis.Analyzer {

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

        recognizer.process(InputImage.fromMediaImage(mediaImage, rotation))
            .addOnSuccessListener { text ->
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                    val box = line.boundingBox ?: return@mapNotNull null
                    toGuideSpace(line.text, box, guide)
                }
                onLines(lines)
            }
            .addOnFailureListener { onLines(emptyList()) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = recognizer.close()

    // drop text outside the frame (with a small margin, the card is never perfectly aligned)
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
