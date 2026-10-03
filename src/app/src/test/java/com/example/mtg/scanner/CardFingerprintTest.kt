package com.example.mtg.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardFingerprintTest {

    private val n = CardFingerprint.W * CardFingerprint.H

    private fun gradient(dark: Int, light: Int, flip: Boolean = false) = IntArray(n) { i ->
        val t = (if (flip) n - 1 - i else i).toFloat() / (n - 1)
        val v = (dark + (light - dark) * t).toInt()
        (0xFF shl 24) or (v shl 16) or ((v / 2) shl 8) or (255 - v)
    }

    @Test
    fun `same picture under different lighting matches`() {
        val bright = CardFingerprint.fromPixels(gradient(40, 250))
        val dim = CardFingerprint.fromPixels(gradient(10, 120))
        assertEquals(0f, bright.distance(dim), 0.02f)
    }

    @Test
    fun `different picture is far away`() {
        val a = CardFingerprint.fromPixels(gradient(40, 250))
        val b = CardFingerprint.fromPixels(gradient(40, 250, flip = true))
        assertTrue(a.distance(b) > 1.5f)
    }
}
