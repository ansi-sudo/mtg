package com.example.mtg.ui.home

import com.example.mtg.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.settings.PageSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.ValueSummaryCard
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.sharedCardElement

/*
 * Start page: what the collection is worth and what changed lately.
 * The collection tab is now just the places.
 */

@Composable
fun HomeScreen(
    onCardClick: (Card, String) -> Unit,
    onOpenCollection: () -> Unit,
    onOpenDecks: () -> Unit,
    onDeckClick: (Deck) -> Unit,
    onLifeCounter: () -> Unit,
) {
    // dream decks closest to done first
    val inProgress = DeckStore.decks
        .filter { it.status == DeckStatus.Dream && it.cards.isNotEmpty() }
        .sortedByDescending { DeckStore.ownedCount(it).toFloat() / it.cards.sumOf { c -> c.quantity } }
        .take(3)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { HomeTopBar(onLifeCounter) }
        if (PageSettings.homeValueSummary.value) item {
            ValueSummaryCard(
                CollectionStore.totalValue,
                CollectionStore.valueHistory,
                Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
        }
        if (PageSettings.homeStats.value) item {
            val cards = CollectionStore.totalCards
            val places = CollectionStore.containers.size
            val decks = DeckStore.decks.size
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile(cards, if (cards == 1) "Card" else "Cards", onOpenCollection, Modifier.weight(1f))
                StatTile(places, if (places == 1) "Place" else "Places", onOpenCollection, Modifier.weight(1f))
                StatTile(decks, if (decks == 1) "Deck" else "Decks", onOpenDecks, Modifier.weight(1f))
            }
        }
        if (PageSettings.homeRecentlyAdded.value && CollectionStore.copies.isNotEmpty()) {
            item { SectionHeader("Recently added", "See all", onOpenCollection) }
            item { CardRow(CollectionStore.recentlyAdded.take(12), "home-recent", onCardClick) }
        }
        if (PageSettings.homeDecksInProgress.value && inProgress.isNotEmpty()) {
            item { SectionHeader("Decks in progress", "All decks", onOpenDecks) }
            inProgress.forEachIndexed { i, deck ->
                item(key = "progress-${deck.id}") {
                    DeckProgressRow(
                        deck,
                        segmentShape(i, inProgress.size),
                        Modifier.padding(horizontal = 16.dp, vertical = 1.dp),
                    ) { onDeckClick(deck) }
                }
            }
        }
        if (PageSettings.homeMostValuable.value && CollectionStore.copies.isNotEmpty()) {
            item { SectionHeader("Most valuable", "See all", onOpenCollection) }
            item { CardRow(CollectionStore.mostValuable.take(12), "home-valuable", onCardClick) }
        }
    }
}

@Composable
private fun HomeTopBar(onLifeCounter: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(onClick = onLifeCounter, modifier = Modifier.size(40.dp)) {
            Icon(painterResource(R.drawable.ic_swords), contentDescription = "Life counter", modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatTile(value: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("$value", style = MaterialTheme.typography.titleLargeEmphasized)
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val big = 24.dp
    val small = 6.dp
    return RoundedCornerShape(
        topStart = if (index == 0) big else small, topEnd = if (index == 0) big else small,
        bottomStart = if (index == count - 1) big else small, bottomEnd = if (index == count - 1) big else small,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckProgressRow(deck: Deck, shape: RoundedCornerShape, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val total = deck.cards.sumOf { it.quantity }
    val owned = DeckStore.ownedCount(deck)
    Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            deck.cover?.let { CardImage(it, Modifier.width(48.dp)) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(deck.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$owned of $total owned · ${formatPrice(DeckStore.missingCost(deck))} to go",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearWavyProgressIndicator(
                    progress = { owned.toFloat() / total },
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action) }
    }
}

// LazyRow and not the M3 carousel: the carousel's masking breaks the shared element flight
@Composable
private fun CardRow(copies: List<OwnedCopy>, prefix: String, onCardClick: (Card, String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        items(copies, key = { "$prefix-${it.card.id}-${it.containerId}-${it.finish}-${it.condition}-${it.language}" }) { copy ->
            val key = "$prefix-${copy.card.id}-${copy.containerId}-${copy.finish}-${copy.condition}-${copy.language}"
            Column(Modifier.width(96.dp).clickable { onCardClick(copy.card, key) }) {
                CardImage(copy.card, Modifier.sharedCardElement(key), foil = copy.finish != Finish.NonFoil)
                Text(
                    formatPriceOrDash(if (copy.finish == Finish.NonFoil) copy.card.priceEur else copy.card.priceEurFoil),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
