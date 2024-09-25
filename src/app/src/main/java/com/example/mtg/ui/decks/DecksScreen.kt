package com.example.mtg.ui.decks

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Deck
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.ColorIdentity

@Composable
fun DecksScreen(onDeckClick: (Deck) -> Unit, onNewDeck: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Decks", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 16.dp))
        }
        items(DeckStore.decks, key = { it.id }) { deck ->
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
                    }
                }
            }
        }
    }
    ExtendedFloatingActionButton(
        onClick = onNewDeck,
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text("New deck") },
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    )
    }
}
