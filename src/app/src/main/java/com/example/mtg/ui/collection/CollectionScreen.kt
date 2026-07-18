package com.example.mtg.ui.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.model.OwnedPrinting
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.ContainerType
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.CardShape
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.sharedCardElement
import com.example.mtg.ui.theme.MTGTheme

data class ContainerSummary(val container: CardContainer, val cardCount: Int, val value: Double, val cover: Card?)

data class CollectionUiState(
    val totalCards: Int,
    val containers: List<ContainerSummary>,
)

fun collectionState() = CollectionUiState(
    totalCards = CollectionStore.totalCards,
    containers = CollectionStore.containers.map {
        ContainerSummary(it, CollectionStore.containerCount(it.id), CollectionStore.containerValue(it.id), CollectionStore.coverOf(it.id))
    },
)

@Composable
fun CollectionScreen(
    state: CollectionUiState,
    onContainerClick: (CardContainer) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    onSearch: () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 88.dp),
    ) {
        item {
            Row(
                Modifier.statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Collection", style = MaterialTheme.typography.titleLarge)
                    val places = state.containers.count { !it.container.isMain }
                    Text(
                        "${state.totalCards} card${if (state.totalCards == 1) "" else "s"}" +
                            if (places > 0) " · $places place${if (places == 1) "" else "s"}" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSearch) { Icon(painterResource(R.drawable.ic_search), "Search cards") }
            }
        }
        if (state.totalCards == 0) {
            item {
                EmptyHint("No cards yet. Scan cards, or find them in Search and tap \"Add to collection\". They go into your main collection; binders and boxes are optional.")
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
        items(state.containers.chunked(2)) { row ->
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { summary ->
                    ContainerTile(summary, Modifier.weight(1f)) { onContainerClick(summary.container) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

    }
}

@Composable
private fun EmptyHint(text: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
internal fun RecentCarousel(
    cards: List<OwnedPrinting>,
    onCardClick: (Card, String, Finish?) -> Unit,
    keyPrefix: String = "recent",
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.fillMaxWidth().height(207.dp),
    ) {
        items(cards, key = { "${it.card.id}-${it.finish}" }) { owned ->
            val key = "$keyPrefix-${owned.card.id}-${owned.finish}"
            CardImage(
                card = owned.card,
                foil = owned.foil,
                modifier = Modifier
                    .width(148.dp)
                    .sharedCardElement(key)
                    .clip(CardShape)
                    .clickable { onCardClick(owned.card, key, owned.finish) },
            )
        }
    }
}

@Composable
private fun ContainerTile(summary: ContainerSummary, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(150.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        val cover = summary.cover
        if (cover != null) {
            CardArt(cover, Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer)) {
                Icon(
                    painterResource(summary.container.icon()),
                    null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                )
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))
            )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                if (summary.container.isMain) "DEFAULT" else summary.container.type.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
            )
            Text(
                summary.container.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${summary.cardCount} card${if (summary.cardCount == 1) "" else "s"} · ${formatPrice(summary.value)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
internal fun ValuableRow(copy: OwnedPrinting, keyPrefix: String = "valuable", onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardImage(
            copy.card,
            foil = copy.foil,
            modifier = Modifier.width(52.dp).sharedCardElement("$keyPrefix-${copy.card.id}-${copy.finish}"),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(copy.card.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${copy.card.setName} · ${copy.finish.label}" + if (copy.quantity > 1) " · ${copy.quantity}×" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            formatPrice(copy.price ?: 0.0),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun CollectionScreenPreview() {
    MTGTheme(dynamicColor = false) {
        Surface {
            val copies = PreviewData.copies
            CollectionScreen(
                CollectionUiState(
                    totalCards = copies.sumOf { it.quantity },
                    containers = listOf(ContainerSummary(PreviewData.container, 5, copies.sumOf { it.value }, PreviewData.creature)),
                ),
                onContainerClick = {},
            )
        }
    }
}
