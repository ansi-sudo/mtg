package com.example.mtg.scanner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import com.example.mtg.ui.settings.SettingSwitch
import com.example.mtg.ui.settings.SwitchRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.Finish
import com.example.mtg.ui.card.LastPlace
import com.example.mtg.ui.card.PlacePicker
import com.example.mtg.ui.components.ActionSheet

private fun copiesToCollect(state: ScannerUiState, deck: Deck): Map<String, Int> {
    if (deck.status != DeckStatus.Built) return emptyMap()
    return state.session.groupBy { it.card.id }.mapValues { (id, entries) ->
        val wanted = DeckStore.quantityIn(deck.id, id) + entries.sumOf { it.quantity }
        (wanted - CollectionStore.ownedQuantity(id)).coerceAtLeast(0)
    }.filterValues { it > 0 }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CommitToDeckSheet(
    state: ScannerUiState,
    deck: Deck,
    onDismiss: () -> Unit,
    onCommit: (placeId: String?) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val built = deck.status == DeckStatus.Built
    val toCollect = remember(state, deck) { copiesToCollect(state, deck).values.sum() }
    var alsoCollect by remember { mutableStateOf(false) }
    var placeId by remember { mutableStateOf(LastPlace.validId()) }
    val collecting = toCollect > 0 || (!built && alsoCollect)

    ActionSheet(onDismiss) {
        Text("Add ${state.cardCount} to ${deck.name}", style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            when {
                toCollect > 0 -> "$toCollect of these aren't in your collection yet. A built deck only holds cards you own, so they're added to your collection too:"
                built -> "You own them all already, so only the deck changes."
                else -> "Only the deck changes, unless you add them to your collection as well."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        if (!built) {
            SettingSwitch(SwitchRow("Also add to my collection", "Every copy goes into a place as well", alsoCollect, { alsoCollect = it }))
            Spacer(Modifier.height(16.dp))
        }
        if (collecting) {
            PlacePicker(selected = placeId, onSelect = { placeId = it })
            Spacer(Modifier.height(20.dp))
        }
        Button(
            onClick = { onCommit(if (collecting) (CollectionStore.container(placeId) ?: CollectionStore.main).id else null) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Add to deck") }
    }
}

internal fun commitToDeck(state: ScannerUiState, deck: Deck, placeId: String?): Int {
    if (placeId != null) {
        LastPlace.id = placeId
        val missing = copiesToCollect(state, deck).toMutableMap()
        state.session.forEach { entry ->
            val copies = if (deck.status == DeckStatus.Built) {
                val left = missing[entry.card.id] ?: 0
                minOf(left, entry.quantity).also { missing[entry.card.id] = left - it }
            } else entry.quantity
            if (copies > 0) CollectionStore.add(
                card = entry.card.card,
                containerId = placeId,
                quantity = copies,
                finish = if (entry.foil) Finish.Foil else Finish.NonFoil,
                language = entry.card.lang.uppercase(),
            )
        }
    }
    val cards = state.session.groupBy { it.card.id }.map { (_, entries) -> entries.first().card.card to entries.sumOf { it.quantity } }
    return DeckStore.addCards(deck.id, cards)
}
