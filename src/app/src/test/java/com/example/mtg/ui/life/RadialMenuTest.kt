package com.example.mtg.ui.life

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class RadialMenuTest {
    @Test
    fun aFlickFacesTheSideItPointsTo() {
        assertEquals(0, sideOf(Offset(10f, 200f), twoPlayers = false))
        assertEquals(180, sideOf(Offset(-10f, -200f), twoPlayers = false))
        assertEquals(270, sideOf(Offset(200f, 40f), twoPlayers = false))
        assertEquals(90, sideOf(Offset(-200f, -40f), twoPlayers = false))
    }

    @Test
    fun withTwoPlayersOnlyTheEndsCount() {
        assertEquals(0, sideOf(Offset(200f, 10f), twoPlayers = true))
        assertEquals(180, sideOf(Offset(-200f, -10f), twoPlayers = true))
    }
}
