package com.example.mtg.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mtg.data.AppData
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.db.ValueSnapshotEntity
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.Finish
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class SeedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                seed()
                Log.i(TAG, "done")
            } catch (e: Exception) {
                Log.e(TAG, "failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun seed() {
        while (!AppData.loaded) delay(50)

        val names = (places.flatMap { p -> p.cards.map { it.name } } + decks.flatMap { d -> d.cards.map { it.first } }).distinct()
        val cards = withContext(Dispatchers.IO) { ScryfallClient().cardsByNames(names) }
            .associateBy { it.name.lowercase() }
        fun card(name: String): Card? = cards[name.lowercase()]
            ?: cards.values.firstOrNull { it.name.substringBefore(" // ").equals(name, ignoreCase = true) }
        val missing = names.filter { card(it) == null }
        if (cards.isEmpty()) error("Scryfall returned no cards (is the emulator online?)")
        if (missing.isNotEmpty()) Log.w(TAG, "Not found on Scryfall: $missing")

        val placeNames = places.map { it.name }.toSet()
        CollectionStore.containers.filter { it.name in placeNames }.forEach { CollectionStore.deleteContainer(it.id) }
        val deckNames = decks.map { it.name }.toSet()
        DeckStore.decks.filter { it.name in deckNames }.forEach { DeckStore.delete(it.id) }

        val random = Random(42)
        for (place in places) {
            val container = CollectionStore.createContainer(place.name, place.type)
            for (entry in place.cards) {
                val c = card(entry.name) ?: continue
                val foil = entry.foil && c.priceEurFoil != null
                CollectionStore.add(
                    card = c,
                    containerId = container.id,
                    quantity = entry.quantity,
                    finish = if (foil) Finish.Foil else Finish.NonFoil,
                    condition = when (random.nextInt(10)) {
                        in 0..5 -> Condition.NearMint
                        6, 7 -> Condition.LightlyPlayed
                        8 -> Condition.ModeratelyPlayed
                        else -> Condition.HeavilyPlayed
                    },
                    language = if (random.nextInt(8) == 0) listOf("DE", "JA", "FR").random(random) else "EN",
                )
            }
        }

        for (sample in decks) {
            val deck = DeckStore.create(sample.name, sample.format, sample.status, sample.tags)
            for ((name, quantity) in sample.cards) {
                card(name)?.let { card ->
                    if (sample.status == DeckStatus.Built) {
                        val missing = quantity - CollectionStore.ownedQuantity(card.id)
                        if (missing > 0) CollectionStore.add(card, CollectionStore.MAIN_ID, missing)
                    }
                    DeckStore.setQuantity(deck.id, card, quantity)
                }
            }
            sample.commander?.let(::card)?.let { DeckStore.setCommander(deck.id, it) }
        }

        val today = CollectionStore.today()
        val end = CollectionStore.totalValue
        var value = end * 0.8
        for (day in today - 29 until today) {
            val point = value
            AppData.write { upsertSnapshot(ValueSnapshotEntity(day, point)) }
            value += (end - value) / (today - day) + end * random.nextDouble(-0.02, 0.025)
        }
        CollectionStore.recordValue()

        val flushed = CompletableDeferred<Unit>()
        AppData.write { flushed.complete(Unit) }
        flushed.await()
        delay(500)
        Log.i(TAG, "${CollectionStore.totalCards} cards in ${CollectionStore.containers.size} places, ${DeckStore.decks.size} decks")
    }

    private class Entry(val name: String, val quantity: Int = 1, val foil: Boolean = false)
    private class Place(val name: String, val type: ContainerType, val cards: List<Entry>)
    private class SampleDeck(
        val name: String,
        val format: DeckFormat,
        val status: DeckStatus,
        val tags: List<String>,
        val cards: List<Pair<String, Int>>,
        val commander: String? = null,
    )

    private companion object {
        const val TAG = "MtgSeed"

        val places = listOf(
            Place(
                "Commander staples", ContainerType.Binder,
                listOf(
                    Entry("Sol Ring", 3), Entry("Arcane Signet", 2), Entry("Command Tower", 4), Entry("Exotic Orchard", 2),
                    Entry("Fellwar Stone"), Entry("Mind Stone", 2), Entry("Swiftfoot Boots", foil = true), Entry("Lightning Greaves"),
                    Entry("Cultivate", 3), Entry("Kodama's Reach", 2), Entry("Rhystic Study", foil = true), Entry("Smothering Tithe"),
                    Entry("Cyclonic Rift"), Entry("Demonic Tutor"), Entry("Vampiric Tutor"), Entry("Beast Within", 2),
                    Entry("Chaos Warp"), Entry("Eternal Witness", foil = true), Entry("Swords to Plowshares", 2),
                    Entry("Counterspell", 3), Entry("Brainstorm", 2), Entry("Ponder", 2), Entry("Dark Ritual"),
                    Entry("Birds of Paradise", foil = true), Entry("Llanowar Elves", 2), Entry("Doubling Season"),
                ),
            ),
            Place(
                "Rares", ContainerType.Binder,
                listOf(
                    Entry("Ragavan, Nimble Pilferer"), Entry("The One Ring", foil = true), Entry("Sheoldred, the Apocalypse"),
                    Entry("Orcish Bowmasters", 2), Entry("Atraxa, Grand Unifier"), Entry("Atraxa, Praetors' Voice", foil = true),
                    Entry("Teferi, Time Raveler"), Entry("Snapcaster Mage", 2), Entry("Tarmogoyf"), Entry("Liliana of the Veil"),
                    Entry("Jace, the Mind Sculptor"), Entry("Elesh Norn, Grand Cenobite"), Entry("Craterhoof Behemoth"),
                    Entry("Force of Will", foil = true), Entry("Thoughtseize", 2), Entry("Fatal Push", 3),
                    Entry("Delver of Secrets", 4), Entry("Brutal Cathar", 2), Entry("Valki, God of Lies"),
                    Entry("Sacred Foundry", 2), Entry("Inspiring Vantage", 2),
                    Entry("Invasion of Zendikar"),
                ),
            ),
            Place(
                "Bulk box", ContainerType.Box,
                listOf(
                    Entry("Grizzly Bears", 7), Entry("Shock", 6), Entry("Giant Growth", 5), Entry("Opt", 8), Entry("Duress", 4),
                    Entry("Divination", 6), Entry("Cancel", 5), Entry("Raging Goblin", 3), Entry("Elvish Mystic", 4),
                    Entry("Serra Angel", 2), Entry("Shivan Dragon"), Entry("Air Elemental", 2), Entry("Hill Giant", 4),
                    Entry("Wind Drake", 3), Entry("Mind Rot", 3), Entry("Naturalize", 2), Entry("Disenchant", 3),
                    Entry("Pacifism", 4), Entry("Forest", 20), Entry("Island", 18), Entry("Mountain", 16), Entry("Plains", 14),
                    Entry("Swamp", 12), Entry("Opt", 2, foil = true),
                ),
            ),
            Place(
                "Trades", ContainerType.TradeBinder,
                listOf(
                    Entry("Ugin, the Spirit Dragon"), Entry("Thalia, Guardian of Thraben", 2), Entry("Monastery Swiftspear", 4),
                    Entry("Goblin Guide", 3), Entry("Eidolon of the Great Revel", 2), Entry("Lava Spike", 4), Entry("Rift Bolt", 4),
                    Entry("Skewer the Critics", 4), Entry("Boros Charm", 3), Entry("Lightning Helix", 2, foil = true),
                    Entry("Lightning Bolt", 4), Entry("Searing Blaze", 2), Entry("Path to Exile", 2),
                ),
            ),
        )

        val decks = listOf(
            SampleDeck(
                "Boros Burn", DeckFormat.Modern, DeckStatus.Built, listOf("Aggro", "Burn"),
                listOf(
                    "Lightning Bolt" to 4, "Monastery Swiftspear" to 4, "Goblin Guide" to 4, "Eidolon of the Great Revel" to 4,
                    "Lava Spike" to 4, "Rift Bolt" to 4, "Skewer the Critics" to 4, "Boros Charm" to 4, "Lightning Helix" to 4,
                    "Searing Blaze" to 4, "Sacred Foundry" to 4, "Inspiring Vantage" to 4, "Mountain" to 12,
                ),
            ),
            SampleDeck(
                "Atraxa Superfriends", DeckFormat.Commander, DeckStatus.Concept, listOf("Planeswalkers", "Counters"),
                listOf(
                    "Atraxa, Praetors' Voice" to 1, "Doubling Season" to 1, "Sol Ring" to 1, "Arcane Signet" to 1,
                    "Command Tower" to 1, "Exotic Orchard" to 1, "Fellwar Stone" to 1, "Cultivate" to 1, "Kodama's Reach" to 1,
                    "Smothering Tithe" to 1, "Rhystic Study" to 1, "Swords to Plowshares" to 1, "Beast Within" to 1,
                    "Teferi, Time Raveler" to 1, "Jace, the Mind Sculptor" to 1, "Liliana of the Veil" to 1,
                    "Ugin, the Spirit Dragon" to 1, "Eternal Witness" to 1, "Birds of Paradise" to 1, "Counterspell" to 1,
                    "Forest" to 8, "Plains" to 7, "Island" to 7, "Swamp" to 6,
                ),
            ),
            SampleDeck(
                "Mono-U Faeries", DeckFormat.Pauper, DeckStatus.Dream, listOf("Tempo"),
                listOf(
                    "Delver of Secrets" to 4, "Spellstutter Sprite" to 4, "Ninja of the Deep Hours" to 4, "Augur of Bolas" to 4,
                    "Counterspell" to 4, "Brainstorm" to 4, "Ponder" to 4, "Preordain" to 4, "Gitaxian Probe" to 4,
                    "Mutagenic Growth" to 4, "Island" to 16,
                ),
            ),
            SampleDeck(
                "Mono-Green Stompy", DeckFormat.Pioneer, DeckStatus.Built, listOf("Aggro", "Budget"),
                listOf(
                    "Llanowar Elves" to 4, "Elvish Mystic" to 4, "Steel Leaf Champion" to 4, "Old-Growth Troll" to 4,
                    "Nissa, Who Shakes the World" to 4, "Giant Growth" to 4, "Grizzly Bears" to 4, "Forest" to 20,
                ),
            ),
            SampleDeck(
                "Krenko's Goblins", DeckFormat.Commander, DeckStatus.Built, listOf("Tokens", "Tribal"),
                listOf(
                    "Krenko, Mob Boss", "Goblin Chieftain", "Goblin King", "Goblin Warchief", "Goblin Matron",
                    "Goblin Recruiter", "Skirk Prospector", "Goblin Lackey", "Mogg War Marshal", "Goblin Instigator",
                    "Beetleback Chief", "Siege-Gang Commander", "Goblin Rabblemaster", "Legion Loyalist", "Goblin Ringleader",
                    "Conspicuous Snoop", "Krenko, Tin Street Kingpin", "Goblin Trashmaster", "Goblin Sharpshooter",
                    "Purphoros, God of the Forge", "Goblin Piledriver", "Muxus, Goblin Grandee", "Battle Cry Goblin",
                    "Foundry Street Denizen", "Weaselback Redcap", "Mogg Fanatic", "Goblin Wardriver", "Goblin Motivator",
                    "Goblin Guide", "Goblin Chainwhirler", "Pashalik Mons", "Ib Halfheart, Goblin Tactician",
                    "Hordeling Outburst", "Empty the Warrens", "Krenko's Command", "Dragon Fodder", "Lightning Bolt",
                    "Chaos Warp", "Blasphemous Act", "Vandalblast", "Abrade", "Faithless Looting", "Light Up the Stage",
                    "Reckless Impulse", "Jeska's Will", "Wheel of Misfortune", "Shock", "Goblin Bombardment",
                    "Impact Tremors", "Shared Animosity", "Outpost Siege", "Valakut Exploration", "Skullclamp",
                    "Coat of Arms", "Door of Destinies", "Throne of the God-Pharaoh", "Swiftfoot Boots", "Lightning Greaves",
                    "Sol Ring", "Arcane Signet", "Mind Stone", "Fellwar Stone", "Ruby Medallion", "Fire Diamond",
                    "Thought Vessel", "Wayfarer's Bauble", "Commander's Sphere", "Command Tower", "Castle Embereth",
                    "War Room", "Rogue's Passage", "Myriad Landscape", "Temple of the False God",
                ).map { it to 1 } + ("Mountain" to 26),
                commander = "Krenko, Mob Boss",
            ),
        )
    }
}
