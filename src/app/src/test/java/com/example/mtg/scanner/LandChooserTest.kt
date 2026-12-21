package com.example.mtg.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LandChooserTest {

    private fun plains(set: String, number: String, year: Int, art: String = "field", gold: Boolean = false) =
        LandPrinting("$set/$number", "Plains", set, number, "Nils Hamm", year, art, hasBadge = true, goldBorder = gold)

    private val m15 = plains("m15", "251", 2014)
    private val c15 = plains("c15", "324", 2015)
    private val m14 = plains("m14", "232", 2013)
    private val other = plains("dsk", "277", 2024, art = "house")
    private val all = listOf(m15, c15, m14, other)

    private fun frame(vararg badges: Float, art: List<Float> = listOf(0.95f, 0.95f, 0.95f, 0.2f)) =
        LandScores("Plains", badges, art.toFloatArray())

    @Test
    fun `the badge decides between sets with the same art`() {
        val verdict = LandChooser.decide(all, listOf(frame(0.88f, 0.35f, 0.5f, 0.3f)), emptyList())
        assertEquals(m15, (verdict as LandVerdict.Sure).printing)
        assertTrue(verdict.exact)
    }

    @Test
    fun `look-alike badges wait for the small print`() {
        val close = frame(0.85f, 0.3f, 0.72f, 0.3f)
        val verdict = LandChooser.decide(all, listOf(close), emptyList())
        assertEquals(setOf(m15, m14), (verdict as LandVerdict.Unsure).printings.toSet())
        val read = CardText(setCode = "m15", collectorNumber = "251", year = 2014)
        assertEquals(m15, (LandChooser.decide(all, listOf(close, close), listOf(read)) as LandVerdict.Sure).printing)
    }

    @Test
    fun `small print that disagrees stops a hasty choice, and wins in the end`() {
        val leaning = frame(0.70f, 0.3f, 0.84f, 0.3f)
        val read = CardText(setCode = "m15", collectorNumber = "251", year = 2014)
        assertTrue(LandChooser.decide(all, listOf(leaning), listOf(read)) is LandVerdict.Unsure)
        val verdict = LandChooser.decide(all, List(4) { leaning }, List(4) { read })
        assertEquals(m15, (verdict as LandVerdict.Sure).printing)
    }

    @Test
    fun `art that isn't in the pack is unknown`() {
        val nothing = frame(0.8f, 0.3f, 0.3f, 0.3f, art = listOf(0.4f, 0.3f, 0.3f, 0.5f))
        assertEquals(LandVerdict.Unknown, LandChooser.decide(all, listOf(nothing), emptyList()))
    }

    @Test
    fun `twins in one set give the regular one, to check`() {
        val foil = plains("m15", "251★", 2014)
        val verdict = LandChooser.decide(listOf(m15, foil), listOf(frame(0.8f, 0.8f, art = listOf(0.9f, 0.9f))), emptyList()) as LandVerdict.Sure
        assertEquals(m15, verdict.printing)
        assertEquals(false, verdict.exact)
    }

    @Test
    fun `another land on top is noticed even when it isn't clear which`() {
        val m14OrM15 = frame(0.84f, 0.4f, 0.82f, 0.3f)
        assertTrue(LandChooser.isOther(all, m14OrM15, LandChooser.lookOf(c15)))
        assertEquals(false, LandChooser.isOther(all, m14OrM15, LandChooser.lookOf(m14)))
    }
}
