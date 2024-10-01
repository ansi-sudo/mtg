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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import androidx.compose.ui.text.style.TextAlign
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.Finish
import com.example.mtg.ui.collection.NewContainerDialog
import com.example.mtg.ui.components.formatPriceOrDash

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddToCollectionSheet(card: Card, onDismiss: () -> Unit, onAdded: (String) -> Unit) {
    var placeId by remember { mutableStateOf(CollectionStore.containers.firstOrNull()?.id) }
    var finish by remember { mutableStateOf(Finish.NonFoil) }
    var condition by remember { mutableStateOf(Condition.NearMint) }
    var quantity by remember { mutableIntStateOf(1) }
    var creating by remember { mutableStateOf(false) }

    if (creating) NewContainerDialog(
        onDismiss = { creating = false },
        onCreate = { name, type ->
            creating = false
            placeId = CollectionStore.createContainer(name, type).id
        },
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(card.name, style = MaterialTheme.typography.titleLarge)
            Text("${card.setName} · #${card.collectorNumber}", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Label("Where")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollectionStore.containers.forEach { place ->
                    FilterChip(selected = place.id == placeId, onClick = { placeId = place.id }, label = { Text(place.name) })
                }
                FilterChip(
                    selected = false,
                    onClick = { creating = true },
                    label = { Text("New") },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                )
            }

            Label("Finish")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val finishes = listOf(Finish.NonFoil, Finish.Foil)
                finishes.forEachIndexed { i, option ->
                    val price = if (option == Finish.NonFoil) card.priceEur else card.priceEurFoil
                    SegmentedButton(
                        selected = finish == option,
                        onClick = { finish = option },
                        shape = SegmentedButtonDefaults.itemShape(i, finishes.size),
                        label = { Text("${option.label} · ${formatPriceOrDash(price)}", maxLines = 1) },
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { if (quantity > 1) quantity-- }) { Text("−") }
                Text("$quantity", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
                FilledTonalIconButton(onClick = { if (quantity < 99) quantity++ }) { Text("+") }
            }

            Spacer(Modifier.height(20.dp))
            val place = placeId?.let(CollectionStore::container)
            Button(
                enabled = place != null,
                onClick = {
                    place ?: return@Button
                    CollectionStore.add(card, place.id, quantity, finish, condition)
                    onAdded("Added $quantity× ${card.name} to ${place.name}")
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(if (place != null) "Add $quantity to ${place.name}" else "Pick a place first")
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
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

/** −/+ per deck. Changes apply right away, there's no save button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToDeckSheet(card: Card, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Add to deck", style = MaterialTheme.typography.titleLarge)
            if (DeckStore.decks.isEmpty()) {
                Text("No decks yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
            }
            DeckStore.decks.forEach { deck ->
                val count = DeckStore.quantityIn(deck.id, card.id)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(deck.name, style = MaterialTheme.typography.titleMedium)
                        Text(deck.format.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalIconButton(enabled = count > 0, onClick = { DeckStore.setQuantity(deck.id, card, count - 1) }) { Text("−") }
                    Text("$count", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                    FilledTonalIconButton(onClick = { DeckStore.setQuantity(deck.id, card, count + 1) }) { Text("+") }
                }
            }
        }
    }
}
