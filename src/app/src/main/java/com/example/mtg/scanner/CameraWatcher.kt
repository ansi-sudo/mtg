package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

class CameraWatcher(private val onFrame: (Snapshot?) -> Unit) : ImageAnalysis.Analyzer {

    private val reader = CardReader()
    private val main = Handler(Looper.getMainLooper())

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val (card, guide) = imageProxy.use { cropToGuide(it) }
            val snapshot = reader.snapshot(card, guide)
            if (snapshot == null) card.recycle()
            main.post { onFrame(snapshot) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            Log.w("Scanner", "Couldn't read a frame", e)
            main.post { onFrame(null) }
        }
    }

    fun close() = reader.close()

    private fun cropToGuide(image: ImageProxy): Pair<Bitmap, RectF> {
        val rotation = image.imageInfo.rotationDegrees
        val sideways = rotation % 180 != 0
        val uprightW = if (sideways) image.height else image.width
        val uprightH = if (sideways) image.width else image.height
        val visible = rotateRect(image.cropRect, image.width, image.height, rotation)
        val guide = GuideFrame.rectIn(
            width = visible.width().toFloat(),
            height = visible.height().toFloat(),
            left = visible.left.toFloat(),
            top = visible.top.toFloat(),
        )
        val margin = CardReader.MARGIN * guide.width()
        val area = Rect(
            (guide.left - margin).toInt().coerceAtLeast(0), (guide.top - margin).toInt().coerceAtLeast(0),
            (guide.right + margin).toInt().coerceAtMost(uprightW), (guide.bottom + margin).toInt().coerceAtMost(uprightH),
        )
        val inRaw = rotateRect(area, uprightW, uprightH, (360 - rotation) % 360)
        val raw = image.toBitmap()
        val turn = Matrix().apply { postRotate(rotation.toFloat()) }
        val card = Bitmap.createBitmap(raw, inRaw.left, inRaw.top, inRaw.width(), inRaw.height(), turn, false)
        if (card !== raw) raw.recycle()
        guide.offset(-area.left.toFloat(), -area.top.toFloat())
        return card to guide
    }

    private fun rotateRect(rect: Rect, w: Int, h: Int, rotation: Int): Rect = when (rotation) {
        90 -> Rect(h - rect.bottom, rect.left, h - rect.top, rect.right)
        180 -> Rect(w - rect.right, h - rect.bottom, w - rect.left, h - rect.top)
        270 -> Rect(rect.top, w - rect.right, rect.bottom, w - rect.left)
        else -> Rect(rect)
    }
}
