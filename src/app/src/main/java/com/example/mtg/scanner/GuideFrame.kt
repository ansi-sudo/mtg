package com.example.mtg.scanner

import android.graphics.RectF

/**
 * Where the card should be held: a card-shaped frame, centered a bit above the middle.
 * Shared by the overlay (screen pixels) and the analyzer (image pixels) so text positions
 * can be expressed relative to the card (0,0 = top left corner of the card).
 */
object GuideFrame {
    const val CARD_ASPECT = 63f / 88f
    private const val WIDTH_FRACTION = 0.78f
    private const val CENTER_Y_FRACTION = 0.40f

    fun rectIn(width: Float, height: Float, left: Float = 0f, top: Float = 0f): RectF {
        var w = width * WIDTH_FRACTION
        var h = w / CARD_ASPECT
        val maxH = height * 0.75f
        if (h > maxH) { h = maxH; w = h * CARD_ASPECT }
        val cx = left + width / 2f
        val cy = top + height * CENTER_Y_FRACTION
        return RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }
}
