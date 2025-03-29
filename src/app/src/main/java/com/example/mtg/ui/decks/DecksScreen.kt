package com.example.mtg.ui.decks

import com.example.mtg.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.example.mtg.data.model.DeckLegality
import com.example.mtg.data.model.legality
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DecksScreen(onDeckClick: (Deck) -> Unit, onNewDeck: () -> Unit) {
    val tab = DeckStore.shownStatus.ordinal
    val shown = DeckStore.decks.filter { (it.status ?: DeckStatus.Built) == DeckStore.shownStatus }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Decks", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
        item {
            PrimaryTabRow(selectedTabIndex = tab, modifier = Modifier.padding(bottom = 16.dp)) {
                DeckStatus.entries.forEachIndexed { i, s ->
                    Tab(selected = tab == i, onClick = { DeckStore.shownStatus = s }, text = { Text(if (s == DeckStatus.Built) "Built" else "Dream decks") })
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
                    Box {
                        deck.cover?.let { CardImage(it, Modifier.height(88.dp)) }
                        LegalityBadge(deck, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp))
                    }
                    Column(Modifier.padding(start = 16.dp).weight(1f)) {
                        Text(deck.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${deck.format.label} · ${DeckStore.ownedCount(deck)}/$total owned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ColorIdentity(deck.colors, Modifier.padding(top = 6.dp))
                        if (deck.status == DeckStatus.Dream && total > 0) {
                            LinearWavyProgressIndicator(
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

/** Small badge on the cover: a cookie with a check when the deck is legal in its format, red X when not. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LegalityBadge(deck: Deck, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val legal = when (deck.legality()) {
        DeckLegality.Unknown -> return
        DeckLegality.Legal -> true
        is DeckLegality.NotLegal -> false
    }
    val shape = if (legal) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(if (legal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (legal) R.drawable.ic_check else R.drawable.ic_close),
            contentDescription = if (legal) "Legal" else "Not legal",
            tint = if (legal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}
