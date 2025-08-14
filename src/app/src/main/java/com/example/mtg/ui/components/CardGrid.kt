package com.example.mtg.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.theme.MTGTheme
import com.example.mtg.R
import com.example.mtg.data.model.Card

/**
 * One tile in a card grid. [key] must be unique in the grid; it's also the shared element key.
 * [count] > 0 shows a "x N" pill (how many you own), [caption] goes under the card (price).
 */
data class CardGridItem(
    val card: Card,
    val key: String,
    val count: Int = 0,
    val caption: String? = null,
    val foil: Boolean = false,
)

@Composable
fun CardGrid(
    items: List<CardGridItem>,
    onClick: (CardGridItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    header: (LazyGridScope.() -> Unit)? = null,
    footer: (LazyGridScope.() -> Unit)? = null,
    state: LazyGridState = rememberLazyGridState(),
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        state = state,
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header?.invoke(this)
        items(items, key = { it.key }) { item -> CardGridTile(item, onClick = { onClick(item) }) }
        footer?.invoke(this)
    }
}

@Composable
fun CardGridTile(item: CardGridItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(onClick = onClick)) {
        CardImage(card = item.card, modifier = Modifier.fillMaxWidth().sharedCardElement(item.key), foil = item.foil)
        if (item.caption != null || item.count > 0) {
            Row(Modifier.padding(top = 4.dp, start = 2.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.caption.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.count > 0) CountPill(item.count)
            }
        }
    }
}

fun LazyGridScope.fullWidthItem(key: String? = null, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun CountPill(count: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(Modifier.padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_playing_cards_filled), null, Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CardGridPreview() {
    MTGTheme(dynamicColor = false) {
        CardGrid(
            items = listOf(
                CardGridItem(PreviewData.creature, "a", count = 1, caption = "12,50 €", foil = true),
                CardGridItem(PreviewData.spell, "b", count = 4, caption = "0,50 €"),
            ),
            onClick = {},
        )
    }
}
