package com.example.mtg.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.ui.components.LessButton
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.Finish
import com.example.mtg.ui.collection.NewContainerDialog
import com.example.mtg.ui.collection.icon
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPriceOrDash

internal object LastPlace {
    var id: String? = null

    fun validId(): String = id?.takeIf { CollectionStore.container(it) != null } ?: CollectionStore.MAIN_ID
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddToCollectionSheet(card: Card, defaultFinish: Finish, onDismiss: () -> Unit, onAdded: (String) -> Unit) {
    var placeId by remember { mutableStateOf(LastPlace.validId()) }
    var finish by remember { mutableStateOf(defaultFinish) }
    var condition by remember { mutableStateOf(Condition.NearMint) }
    var quantity by remember { mutableIntStateOf(1) }
    val price = card.price(finish)

    ActionSheet(onDismiss) {
        ActionSheetHeader(card.name, "${card.setName} · #${card.collectorNumber}") { m ->
            CardImage(card, m, foil = finish != Finish.NonFoil, elevation = 6.dp)
        }

        Label("Where")
        PlacePicker(selected = placeId, onSelect = { placeId = it })

        Label("Finish")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val finishes = listOf(Finish.NonFoil, Finish.Foil)
            finishes.forEachIndexed { i, option ->
                SegmentedButton(
                    selected = finish == option,
                    onClick = { finish = option },
                    shape = SegmentedButtonDefaults.itemShape(i, finishes.size),
                    label = { Text("${option.label} · ${formatPriceOrDash(card.price(option))}", maxLines = 1) },
                )
            }
        }

        Label("Condition")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Condition.entries.forEachIndexed { i, option ->
                SegmentedButton(
                    selected = condition == option,
                    onClick = { condition = option },
                    shape = SegmentedButtonDefaults.itemShape(i, Condition.entries.size),
                    label = { Text(option.short) },
                )
            }
        }

        Label("How many")
        Stepper(quantity, onChange = { quantity = it.coerceIn(1, 99) }, min = 1)

        Spacer(Modifier.height(20.dp))
        val place = CollectionStore.container(placeId) ?: CollectionStore.main
        Button(
            onClick = {
                val target = place
                CollectionStore.add(card, target.id, quantity, finish, condition)
                LastPlace.id = target.id
                onAdded("Added $quantity× ${card.name} to ${target.name}")
            },
            shapes = androidx.compose.material3.ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(
                "Add $quantity to ${place.name}" + (price?.let { " · ${formatPriceOrDash(it * quantity)}" } ?: ""),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacePicker(selected: String, onSelect: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    if (creating) NewContainerDialog(
        onDismiss = { creating = false },
        onCreate = { name, type ->
            creating = false
            onSelect(CollectionStore.createContainer(name, type).id)
        },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CollectionStore.containers.forEach { place: CardContainer ->
            FilterChip(
                selected = place.id == selected,
                onClick = { onSelect(place.id) },
                label = { Text(place.name) },
                leadingIcon = { Icon(painterResource(place.icon()), null, Modifier.size(18.dp)) },
            )
        }
        FilterChip(
            selected = false,
            onClick = { creating = true },
            label = { Text("New") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp)) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToDeckSheet(card: Card, onDismiss: () -> Unit) {
    ActionSheet(onDismiss) {
        ActionSheetHeader("Add to deck", card.name) { m -> CardImage(card, m, elevation = 6.dp) }
        val decks = DeckStore.decks
        if (decks.isEmpty()) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No decks yet. Make one on the Decks tab, then come back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            decks.forEachIndexed { i, deck ->
                val outer = 24.dp
                val inner = 4.dp
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) outer else inner, topEnd = if (i == 0) outer else inner,
                    bottomStart = if (i == decks.lastIndex) outer else inner, bottomEnd = if (i == decks.lastIndex) outer else inner,
                )
                val quantity = DeckStore.quantityIn(deck.id, card.id)
                Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(deck.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (deck.status == DeckStatus.Built) {
                                    CollectionStore.ownedQuantity(card.id).let { n -> if (n == 0) "Built · you don't own this card" else "Built · you own $n" }
                                } else "${deck.format.label} · ${deck.cards.sumOf { it.quantity }} cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val max = DeckStore.maxQuantity(deck.id, card)
                        Stepper(quantity, onChange = { DeckStore.setQuantity(deck.id, card, it.coerceIn(0, max)) }, min = 0, max = max)
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 4.dp),
    )
}

@Composable
internal fun Stepper(value: Int, onChange: (Int) -> Unit, min: Int, max: Int = Int.MAX_VALUE, onDelete: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onDelete == null) {
            FilledTonalIconButton(onClick = { onChange(value - 1) }, enabled = value > min) {
                Icon(painterResource(R.drawable.ic_remove), "Fewer")
            }
        } else {
            val deletes = value <= 1
            LessButton(deletes, enabled = value > 0) { if (deletes) onDelete() else onChange(value - 1) }
        }
        Text("$value", style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { onChange(value + 1) }, enabled = value < max) {
            Icon(painterResource(R.drawable.ic_add), "More")
        }
    }
}
