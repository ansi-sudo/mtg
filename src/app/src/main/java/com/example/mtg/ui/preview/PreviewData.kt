package com.example.mtg.ui.preview

import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.model.Rarity

// Fake cards/decks for @Preview, no network and no stores needed.
internal object PreviewData {
    val creature = Card(
        id = "preview-creature",
        name = "Preview Dragon",
        typeLine = "Creature — Dragon",
        manaCost = "{3}{R}{R}",
        colorIdentity = listOf(MtgColor.Red),
        rarity = Rarity.Mythic,
        setCode = "pre",
        setName = "Preview Set",
        collectorNumber = "1",
        artist = "Preview Artist",
        imageNormal = null,
        imageArtCrop = null,
        priceEur = 12.5,
        priceEurFoil = 20.0,
    )

    val spell = creature.copy(
        id = "preview-spell",
        name = "Preview Bolt",
        typeLine = "Instant",
        manaCost = "{R}",
        rarity = Rarity.Common,
        collectorNumber = "2",
        priceEur = 0.5,
        priceEurFoil = null,
    )

    val container = CardContainer("preview-binder", "Main Binder", ContainerType.Binder)

    val copies = listOf(
        OwnedCopy(creature, 1, Finish.Foil, containerId = container.id),
        OwnedCopy(spell, 4, containerId = container.id),
    )

    val deck = Deck(
        id = "preview-deck",
        name = "Preview Deck",
        format = DeckFormat.Modern,
        cover = creature,
        colors = listOf(MtgColor.Red),
        cards = listOf(DeckCard(creature, 2), DeckCard(spell, 4)),
    )
}
