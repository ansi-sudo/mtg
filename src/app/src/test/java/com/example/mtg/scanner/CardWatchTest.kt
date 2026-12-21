package com.example.mtg.scanner

import com.example.mtg.scanner.CardWatch.Seen
import org.junit.Assert.assertEquals
import org.junit.Test

class CardWatchTest {

    private val watch = CardWatch()
    private var now = 0L

    private fun see(name: String?, after: Long = 100L): Seen {
        now += after
        return watch.see(name?.let { CardText(name = it) }, now)
    }

    @Test
    fun `a card that stays is one card, also when misread for a frame`() {
        assertEquals(Seen.NewCard, see("Lightning Bolt"))
        assertEquals(Seen.SameCard, see("Lightnlng Bolt"))
        assertEquals(Seen.Unclear, see("Llqhfn Bxx"))
        assertEquals(Seen.SameCard, see("Lightning Bolt"))
        assertEquals(Seen.Unclear, see("Llqhfn Bxx"))
    }

    @Test
    fun `another card on top is new after two frames`() {
        see("Lightning Bolt")
        assertEquals(Seen.Unclear, see("Forest"))
        assertEquals(Seen.NewCard, see("Forest"))
        assertEquals(Seen.SameCard, see("Forest"))
    }

    @Test
    fun `the same card counts again once it has been away`() {
        see("Forest")
        assertEquals(Seen.Unclear, see(null))
        assertEquals(Seen.SameCard, see("Forest"))
        assertEquals(Seen.Gone, see(null, after = 600L))
        assertEquals(Seen.Unclear, see(null))
        assertEquals(Seen.NewCard, see("Forest"))
    }
}
