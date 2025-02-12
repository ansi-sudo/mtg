package com.example.mtg.ui.decks

import com.example.mtg.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.ColorIdentity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecksScreen(onDeckClick: (Deck) -> Unit, onNewDeck: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val shown = DeckStore.decks.filter { (it.status ?: DeckStatus.Built) == DeckStatus.entries[tab] }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Decks", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
        item {
            PrimaryTabRow(selectedTabIndex = tab, modifier = Modifier.padding(bottom = 16.dp)) {
                DeckStatus.entries.forEachIndexed { i, s ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(if (s == DeckStatus.Built) "Built" else "Dream decks") })
                }
            }
        }
        if (shown.isEmpty()) item {
            Text(
                if (tab == 0) "No built decks yet." else "No dream decks yet. Plan one with New deck.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        items(shown, key = { it.id }) { deck ->
            val total = deck.cards.sumOf { it.quantity }
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onDeckClick(deck) }
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    deck.cover?.let { CardImage(it, Modifier.height(88.dp)) }
                    Column(Modifier.padding(start = 16.dp).weight(1f)) {
                        Text(deck.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${deck.format.label} · ${DeckStore.ownedCount(deck)}/$total owned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ColorIdentity(deck.colors, Modifier.padding(top = 6.dp))
                        if (deck.status == DeckStatus.Dream && total > 0) {
                            LinearProgressIndicator(
                                progress = { DeckStore.ownedCount(deck).toFloat() / total },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    ExtendedFloatingActionButton(
        onClick = onNewDeck,
        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
        text = { Text("New deck") },
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    )
    }
}
