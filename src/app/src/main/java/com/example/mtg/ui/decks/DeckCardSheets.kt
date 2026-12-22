package com.example.mtg.ui.decks

import com.example.mtg.ui.components.rememberSheetHandOff
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.Finish
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.ui.card.Stepper
import com.example.mtg.ui.components.ActionChevron
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.ActionSheetRow
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPrice
import kotlinx.coroutines.delay
import java.io.IOException

private fun groupShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 4.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

private fun ownedLine(owned: Int): String = if (owned == 0) "You don't own it" else "You own $owned"

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun DeckCardSheet(
    deck: Deck,
    card: Card,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onPickHeader: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val quantity = DeckStore.quantityIn(deck.id, card.id)
    val owned = CollectionStore.ownedQuantity(card.id)
    val max = DeckStore.maxQuantity(deck.id, card)
    val price = card.price(Finish.NonFoil)
    val isCover = deck.cover?.id == card.id
    val isCommander = deck.commander?.id == card.id
    val canLead = deck.format == DeckFormat.Commander && card.canBeCommander()
    val otherDecks = DeckStore.decks.any { it.id != deck.id }

    val handOff = rememberSheetHandOff(onDismiss)
    ActionSheet(onDismiss, handOff.state) {
        ActionSheetHeader(
            card.name,
            listOfNotNull(ownedLine(owned), price?.let { "${formatPrice(it)} each" }).joinToString(" · "),
        ) { m -> CardImage(card, m, elevation = 6.dp) }

        Surface(shape = RoundedCornerShape(28.dp), color = c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Copies in deck", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            deck.status == DeckStatus.Built && quantity >= max -> "Built · you own $owned"
                            price != null -> "${formatPrice(price * quantity)} in total"
                            else -> deck.name
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
                Stepper(quantity, onChange = { DeckStore.setQuantity(deck.id, card, it.coerceIn(1, max)) }, min = 1, max = max, onDelete = handOff.then(onRemove))
            }
        }
        Spacer(Modifier.height(12.dp))

        val commanderDeck = deck.format == DeckFormat.Commander
        val rows = 2 + (if (!commanderDeck || canLead) 1 else 0) + (if (otherDecks) 1 else 0)
        var i = 0
        ActionSheetRow(i++, rows, "Open card", "Prices, printings and your copies", R.drawable.ic_open_in_full, MaterialShapes.Cookie9Sided, handOff.then(onOpen), trailing = { ActionChevron() })
        if (!commanderDeck) ActionSheetRow(
            i++, rows, "Use as cover", if (isCover) "This is the deck's cover" else "Show its art on the deck",
            R.drawable.ic_image, MaterialShapes.Clover4Leaf, { DeckStore.setCover(deck.id, card) }, selected = isCover,
        )
        if (canLead) ActionSheetRow(
            i++, rows, "Commander", if (isCommander) "Leads this deck" else "Make it lead the deck",
            R.drawable.ic_crown, MaterialShapes.Gem, { DeckStore.setCommander(deck.id, if (isCommander) null else card) },
            selected = isCommander,
        )
        ActionSheetRow(
            i++, rows, "Header cards", if (deck.fanLeft == null && deck.fanRight == null) "Chosen for you" else "Picked by you",
            R.drawable.ic_image, MaterialShapes.Cookie7Sided, handOff.then(onPickHeader), trailing = { ActionChevron() },
        )
        if (otherDecks) ActionSheetRow(
            i++, rows, "Move to another deck", null, R.drawable.ic_swap_horiz, MaterialShapes.Pill, handOff.then(onMove),
            trailing = { ActionChevron() },
        )
        Spacer(Modifier.height(12.dp))
        ActionSheetRow(0, 1, "Remove from deck", null, R.drawable.ic_delete, MaterialShapes.Cookie4Sided, handOff.then(onRemove), danger = true)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MoveCardSheet(deck: Deck, card: Card, onDismiss: () -> Unit, onMoved: (Deck, Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val quantity = DeckStore.quantityIn(deck.id, card.id)
    var copies by remember { mutableStateOf(quantity) }
    val targets = DeckStore.decks.filter { it.id != deck.id }

    ActionSheet(onDismiss) {
        ActionSheetHeader("Move to deck", card.name) { m -> CardImage(card, m, elevation = 6.dp) }
        if (quantity > 1) {
            Surface(shape = RoundedCornerShape(28.dp), color = c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Copies to move", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Stepper(copies, onChange = { copies = it.coerceIn(1, quantity) }, min = 1, max = quantity)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            targets.forEachIndexed { i, target ->
                val room = DeckStore.maxQuantity(target.id, card) - DeckStore.quantityIn(target.id, card.id)
                val full = room <= 0
                Surface(
                    onClick = { onMoved(target, DeckStore.moveCard(deck.id, target.id, card, copies)) },
                    enabled = !full,
                    shape = groupShape(i, targets.size),
                    color = c.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                target.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (full) c.onSurface.copy(alpha = 0.38f) else c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                when {
                                    full -> "Built · no spare copy you own"
                                    target.status == DeckStatus.Built && room < copies -> "Built · room for $room"
                                    else -> DeckStore.quantityIn(target.id, card.id).let { n ->
                                        if (n > 0) "${target.format.label} · has $n already" else target.format.label
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onSurfaceVariant,
                            )
                        }
                        Icon(painterResource((target.status ?: DeckStatus.Dream).icon(filled = false)), contentDescription = null, tint = c.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddCardsSheet(deck: Deck, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Card>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val scryfall = remember { ScryfallClient() }
    val built = deck.status == DeckStatus.Built

    LaunchedEffect(query) {
        val q = query.trim()
        problem = null
        if (q.length < 2) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        delay(350)
        searching = true
        results = try {
            scryfall.search("game:paper ${deck.format.searchFilter()}$q").cards.take(20)
        } catch (e: IOException) {
            problem = "Couldn't search. Are you online?"
            emptyList()
        }
        searching = false
    }

    ActionSheet(onDismiss) {
        Text("Add cards", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 8.dp))
        Text(
            "Cards legal in ${deck.format.label}." + if (built) " A built deck only holds cards you own." else "",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 16.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Card name, e.g. Sol Ring") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
        problem?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = c.error, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        }
        Column(Modifier.heightIn(min = 240.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (searching) {
                LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp).size(40.dp))
            } else {
                results.forEachIndexed { i, card -> AddCardRow(deck, card, groupShape(i, results.size)) }
                if (results.isEmpty() && query.trim().length >= 2 && problem == null) {
                    Text(
                        "Nothing found for \"${query.trim()}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

private fun DeckFormat.searchFilter(): String = "f:${name.lowercase()} "

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddCardRow(deck: Deck, card: Card, shape: RoundedCornerShape) {
    val c = MaterialTheme.colorScheme
    val quantity = DeckStore.quantityIn(deck.id, card.id)
    val max = DeckStore.maxQuantity(deck.id, card)
    val owned = CollectionStore.ownedQuantity(card.id)
    Surface(shape = shape, color = if (quantity > 0) c.secondaryContainer else c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 64.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CardArt(card, Modifier.width(56.dp).height(42.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(card.name, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(card.typeLine.substringBefore(" —"), if (owned > 0) "own $owned" else null).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Stepper(quantity, onChange = { DeckStore.setQuantity(deck.id, card, it.coerceIn(0, max)) }, min = 0, max = max, onDelete = { DeckStore.setQuantity(deck.id, card, 0) })
        }
    }
}
