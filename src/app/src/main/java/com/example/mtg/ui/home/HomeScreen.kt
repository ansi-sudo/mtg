package com.example.mtg.ui.home
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.model.OwnedPrinting
import com.example.mtg.data.model.Finish
import com.example.mtg.ui.collection.RecentCarousel
import com.example.mtg.ui.collection.ValuableRow
import com.example.mtg.ui.components.SectionHeader
import com.example.mtg.ui.components.ValueSummaryCard
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.decks.DeckCover
import com.example.mtg.ui.decks.DeckSummary
import com.example.mtg.ui.decks.segmentShape
import com.example.mtg.ui.decks.statusColors
import com.example.mtg.ui.decks.summarize
import com.example.mtg.ui.theme.MTGTheme

data class HomeUiState(
    val totalValue: Double,
    val totalCards: Int,
    val placeCount: Int,
    val deckCount: Int,
    val valueHistory: List<Double>,
    val recentlyAdded: List<OwnedPrinting>,
    val decksInProgress: List<DeckSummary>,
    val mostValuable: List<OwnedPrinting>,
)

fun homeState(): HomeUiState {
    val decks = DeckStore.decks.map { summarize(it, CollectionStore::ownedQuantity) }
    return HomeUiState(
        totalValue = CollectionStore.totalValue,
        totalCards = CollectionStore.totalCards,
        placeCount = CollectionStore.userContainers.size,
        deckCount = decks.size,
        valueHistory = CollectionStore.valueHistory,
        recentlyAdded = CollectionStore.recentlyAdded.take(12),
        decksInProgress = decks.filter { it.kind == DeckStatus.Dream }.sortedByDescending { it.progress }.take(3),
        mostValuable = CollectionStore.mostValuable.take(3),
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onCardClick: (card: Card, sharedKey: String, finish: Finish?) -> Unit,
    onDeckClick: (Deck) -> Unit,
    onOpenCollection: () -> Unit,
    onOpenDecks: () -> Unit,
    onLifeCounter: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 88.dp),
    ) {
        item { HomeTopBar(onLifeCounter) }
        if (PageSettings.homeValueSummary.value) item {
            ValueSummaryCard(
                totalValue = state.totalValue,
                history = state.valueHistory,
                onClick = onOpenCollection,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
        }
        if (PageSettings.homeStats.value) item {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, top = if (PageSettings.homeValueSummary.value) 12.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile(state.totalCards, if (state.totalCards == 1) "Card" else "Cards", onOpenCollection, Modifier.weight(1f))
                StatTile(state.placeCount, if (state.placeCount == 1) "Place" else "Places", onOpenCollection, Modifier.weight(1f))
                StatTile(state.deckCount, if (state.deckCount == 1) "Deck" else "Decks", onOpenDecks, Modifier.weight(1f))
            }
        }

        if (PageSettings.homeRecentlyAdded.value && state.recentlyAdded.isNotEmpty()) {
            item { SectionHeader("Recently added", action = "See all", onAction = onOpenCollection) }
            item { RecentCarousel(state.recentlyAdded, onCardClick, keyPrefix = "home-recent") }
        }

        if (PageSettings.homeDecksInProgress.value && state.decksInProgress.isNotEmpty()) {
            item { SectionHeader("Decks in progress", action = "All decks", onAction = onOpenDecks) }
            itemsIndexed(state.decksInProgress, key = { _, s -> s.deck.id }) { i, summary ->
                DeckProgressRow(
                    summary,
                    segmentShape(i, state.decksInProgress.size),
                    Modifier.padding(horizontal = 16.dp, vertical = 1.dp),
                ) { onDeckClick(summary.deck) }
            }
        }

        if (PageSettings.homeMostValuable.value && state.mostValuable.isNotEmpty()) {
            item { SectionHeader("Most valuable", action = "See all", onAction = onOpenCollection) }
            items(state.mostValuable, key = { "${it.card.id}-${it.finish}" }) { copy ->
                ValuableRow(
                    copy,
                    onClick = { onCardClick(copy.card, "home-valuable-${copy.card.id}-${copy.finish}", copy.finish) },
                    keyPrefix = "home-valuable",
                )
            }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckProgressRow(summary: DeckSummary, shape: RoundedCornerShape, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sc = statusColors(summary.kind)
    Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DeckCover(summary, Modifier.width(48.dp), elevation = 2.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(summary.deck.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (summary.isNew) "Just started" else "${summary.owned} of ${summary.total} owned · ${formatPrice(summary.missingCost)} to go",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearWavyProgressIndicator(
                    progress = { summary.progress },
                    color = sc.accent,
                    trackColor = sc.accent.copy(alpha = 0.2f),
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun HomeEmptyPreview() {
    MTGTheme(dynamicColor = false) {
        Surface {
            HomeScreen(
                state = HomeUiState(0.0, 0, 0, 0, emptyList(), emptyList(), emptyList(), emptyList()),
                onCardClick = { _, _, _ -> }, onDeckClick = {}, onOpenCollection = {}, onOpenDecks = {},
                onLifeCounter = {},
            )
        }
    }
}
