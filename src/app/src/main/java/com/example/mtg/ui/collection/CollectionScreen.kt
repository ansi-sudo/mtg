package com.example.mtg.ui.collection

import com.example.mtg.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.sharedCardElement
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import com.example.mtg.ui.components.ValueSummaryCard
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.theme.MTGTheme

@Composable
fun CollectionScreen(
    onContainerClick: (CardContainer) -> Unit,
    onCardClick: (Card, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var creating by remember { mutableStateOf(false) }
    if (creating) NewContainerDialog(
        onDismiss = { creating = false },
        onCreate = { name, type ->
            creating = false
            CollectionStore.createContainer(name, type)
        },
    )
    Box(modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Collection", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${CollectionStore.totalCards} cards",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            ValueSummaryCard(CollectionStore.totalValue, CollectionStore.valueHistory, Modifier.padding(bottom = 16.dp))
            if (CollectionStore.copies.isNotEmpty()) {
                SectionTitle("Recently added")
                CardRow(CollectionStore.recentlyAdded.take(10), "recent", onCardClick)
                SectionTitle("Most valuable")
                CardRow(CollectionStore.mostValuable.take(10), "valuable", onCardClick)
            }
            SectionTitle("Places")
        }
        items(CollectionStore.containers, key = { it.id }) { container ->
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onContainerClick(container) }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(container.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${container.type.label} · ${CollectionStore.containerCount(container.id)} cards · " +
                            formatPrice(CollectionStore.containerValue(container.id)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    FloatingActionButton(
        onClick = { creating = true },
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    ) { Icon(painterResource(R.drawable.ic_add), contentDescription = "New place") }
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    MTGTheme { CollectionScreen(onContainerClick = {}, onCardClick = { _, _ -> }) }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
}

// LazyRow and not the M3 carousel: the carousel's masking breaks the shared element flight
@Composable
private fun CardRow(copies: List<OwnedCopy>, prefix: String, onCardClick: (Card, String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 16.dp)) {
        items(copies, key = { "$prefix-${it.card.id}-${it.containerId}-${it.finish}-${it.condition}-${it.language}" }) { copy ->
            val key = "$prefix-${copy.card.id}-${copy.containerId}-${copy.finish}-${copy.condition}-${copy.language}"
            Column(Modifier.width(96.dp).clickable { onCardClick(copy.card, key) }) {
                CardImage(copy.card, Modifier.sharedCardElement(key))
                Text(
                    formatPriceOrDash(if (copy.finish == com.example.mtg.data.model.Finish.NonFoil) copy.card.priceEur else copy.card.priceEurFoil),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
