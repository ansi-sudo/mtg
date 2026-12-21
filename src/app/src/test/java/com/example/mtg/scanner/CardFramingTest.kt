package com.example.mtg.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardFramingTest {

    private fun line(text: String, left: Float, right: Float, y: Float) = OcrLine(text, (left + right) / 2, y, left, right)

    private fun card(dx: Float = 0f, dy: Float = 0f, scale: Float = 1f) = listOf(
        line("Goldspan Dragon", 0.08f, 0.50f, 0.065f),
        line("Legendary Creature - Dragon", 0.08f, 0.60f, 0.59f),
        line("Whenever Goldspan Dragon attacks or becomes", 0.09f, 0.91f, 0.67f),
    ).map {
        fun x(v: Float) = 0.5f + (v - 0.5f) * scale + dx
        line(it.text, x(it.left), x(it.right), 0.5f + (it.y - 0.5f) * scale + dy)
    }

    @Test
    fun `a card in the frame is whole, also when not quite lined up`() {
        for (c in listOf(card(), card(dx = 0.05f), card(dx = -0.05f), card(dy = 0.04f), card(dy = -0.04f), card(scale = 0.8f))) {
            assertEquals(Framing.Whole, CardFraming.of(c))
        }
    }

    @Test
    fun `a card sticking out on any side is cut off`() {
        for (c in listOf(card(dx = 0.15f), card(dx = -0.15f), card(dy = 0.12f), card(dy = -0.06f), card(scale = 1.2f))) {
            assertEquals(Framing.CutOff, CardFraming.of(c))
        }
    }

    @Test
    fun `text of the next card over doesn't matter`() {
        assertEquals(Framing.Whole, CardFraming.of(card() + line("Bolt", 0.99f, 1.08f, 0.07f)))
    }

    @Test
    fun `centred text or a missing title is unclear`() {
        assertEquals(Framing.Unclear, CardFraming.of(listOf(line("Opt", 0.4f, 0.6f, 0.07f), line("Instant", 0.4f, 0.6f, 0.59f))))
        assertEquals(Framing.Unclear, CardFraming.of(listOf(line("Basic Land - Forest", 0.1f, 0.5f, 0.88f))))
    }

    @Test
    fun `a card is still when its text stays in place`() {
        assertTrue(CardFraming.isStill(card(), card(dx = 0.01f)))
        assertFalse(CardFraming.isStill(card(), card(dy = 0.05f)))
    }
}
