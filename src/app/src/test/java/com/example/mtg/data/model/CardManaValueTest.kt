package com.example.mtg.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CardManaValueTest {

    private fun card(cost: String) = Card(
        id = cost, name = cost, typeLine = "Creature", manaCost = cost, colorIdentity = emptyList(),
        rarity = Rarity.Common, setCode = "TST", setName = "Test", collectorNumber = "1", artist = "",
        imageNormal = null, imageArtCrop = null, priceEur = null, priceEurFoil = null,
    )

    @Test fun empty() = assertEquals(0, card("").manaValue)
    @Test fun generic() = assertEquals(1, card("{1}").manaValue)
    @Test fun mixed() = assertEquals(4, card("{2}{B}{B}").manaValue)
    @Test fun multiDigit() = assertEquals(12, card("{11}{U}").manaValue)
    @Test fun xCountsAsZero() = assertEquals(2, card("{X}{R}{R}").manaValue)
    @Test fun hybridTakesLargerHalf() = assertEquals(2, card("{2/W}").manaValue)
    @Test fun colorHybrid() = assertEquals(2, card("{W/U}{W/U}").manaValue)
    @Test fun phyrexian() = assertEquals(1, card("{G/P}").manaValue)
}
