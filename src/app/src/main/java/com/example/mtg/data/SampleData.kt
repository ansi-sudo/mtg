package com.example.mtg.data

import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.model.Rarity

// Hardcoded cards so there's something to look at until Scryfall is hooked up.
// Prices are roughly what Cardmarket showed in March 2024.
object SampleData {
    private fun card(
        id: String, name: String, type: String, cost: String, colors: List<MtgColor>, rarity: Rarity,
        set: String, setName: String, number: String, artist: String, eur: Double?, foil: Double? = null,
    ) = Card(id, name, type, cost, colors, rarity, set, setName, number, artist, null, null, eur, foil)

    val sheoldred = card("s1", "Sheoldred, the Apocalypse", "Legendary Creature — Phyrexian Praetor", "{2}{B}{B}",
        listOf(MtgColor.Black), Rarity.Mythic, "dmu", "Dominaria United", "107", "Chris Rahn", 68.0, 85.0)
    val bolt = card("s2", "Lightning Bolt", "Instant", "{R}", listOf(MtgColor.Red), Rarity.Common,
        "2x2", "Double Masters 2022", "117", "Christopher Moeller", 1.2, 3.5)
    val wrenn = card("s3", "Wrenn and Six", "Legendary Planeswalker — Wrenn", "{R}{G}",
        listOf(MtgColor.Red, MtgColor.Green), Rarity.Mythic, "2x2", "Double Masters 2022", "276", "Chase Stone", 32.0, 45.0)
    val sol = card("s4", "Sol Ring", "Artifact", "{1}", emptyList(), Rarity.Uncommon,
        "c21", "Commander 2021", "263", "Mike Bierek", 1.0)
    val counterspell = card("s5", "Counterspell", "Instant", "{U}{U}", listOf(MtgColor.Blue), Rarity.Uncommon,
        "mh2", "Modern Horizons 2", "267", "Zack Stella", 0.8, 2.0)
    val swords = card("s6", "Swords to Plowshares", "Instant", "{W}", listOf(MtgColor.White), Rarity.Uncommon,
        "sta", "Strixhaven Mystical Archive", "10", "Terese Nielsen", 2.5, 6.0)
    val elesh = card("s7", "Elesh Norn, Mother of Machines", "Legendary Creature — Phyrexian Praetor", "{4}{W}",
        listOf(MtgColor.White), Rarity.Mythic, "one", "Phyrexia: All Will Be One", "10", "Martina Fačková", 22.0, 30.0)
    val llanowar = card("s8", "Llanowar Elves", "Creature — Elf Druid", "{G}", listOf(MtgColor.Green), Rarity.Common,
        "dmu", "Dominaria United", "168", "Chris Rahn", 0.2, 0.6)

    val binder = CardContainer("binder-1", "Main Binder", ContainerType.Binder)
    val box = CardContainer("box-1", "Bulk Box", ContainerType.Box)

    val copies = listOf(
        OwnedCopy(sheoldred, 1, containerId = binder.id),
        OwnedCopy(wrenn, 1, Finish.Foil, containerId = binder.id),
        OwnedCopy(elesh, 1, containerId = binder.id),
        OwnedCopy(swords, 2, containerId = binder.id),
        OwnedCopy(bolt, 4, containerId = box.id),
        OwnedCopy(sol, 3, containerId = box.id),
        OwnedCopy(counterspell, 2, containerId = box.id),
        OwnedCopy(llanowar, 7, containerId = box.id),
    )
}
