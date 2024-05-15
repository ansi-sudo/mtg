package com.example.mtg.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** One line of recognized text. x/y = center, 0..1 relative to the (upright) image. */
data class OcrLine(val text: String, val x: Float, val y: Float)

/*
 * Runs ML Kit text recognition on camera frames (on-device, latin script only for now).
 * CameraX drops frames while we're busy (STRATEGY_KEEP_ONLY_LATEST), so no queue builds up.
 * The proxy MUST be closed when ML Kit is done, otherwise no new frames arrive.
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
        // width/height of the image as ML Kit sees it (after rotation)
        val w = if (rotation % 180 == 0) imageProxy.width else imageProxy.height
        val h = if (rotation % 180 == 0) imageProxy.height else imageProxy.width
        recognizer.process(InputImage.fromMediaImage(mediaImage, rotation))
            .addOnSuccessListener { text ->
                val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                    val box = line.boundingBox ?: return@mapNotNull null
                    OcrLine(line.text, box.exactCenterX() / w, box.exactCenterY() / h)
                }
                onLines(lines)
            }
            .addOnFailureListener { onLines(emptyList()) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = recognizer.close()
}
