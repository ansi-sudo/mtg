package com.example.mtg.ui.components

import com.example.mtg.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish

data class CardGridItem(
    val card: Card,
    val key: String,
    val count: Int = 0,
    val countDescription: String? = null,
    val caption: String? = null,
    val foil: Boolean = false,
    val dimmed: Boolean = false,
    val finish: Finish? = null,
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
    verticalSpacing: Dp = 14.dp,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        state = state,
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        header?.invoke(this)
        cardGridItems(items, onClick)
        footer?.invoke(this)
    }
}

@Composable
fun CardGridTile(item: CardGridItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().sharedCardElement(item.key)) {
            if (item.card.hasBack) FlippingTileImage(item) else CardImage(
                card = item.card,
                foil = item.foil,
                dimmed = item.dimmed,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (item.caption != null || item.count > 0 || item.foil) {
            Row(Modifier.padding(top = 4.dp, start = 2.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.caption.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.count > 0 || item.foil) CountPill(item.count, item.countDescription, item.foil)
            }
        }
    }
}

fun LazyGridScope.fullWidthItem(key: String? = null, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun BoxScope.FlippingTileImage(item: CardGridItem) {
    var flipped by rememberSaveable(item.key) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (flipped) 1f else 0f, FlipSpring, label = "tileFlip")
    val haptics = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().flipTurn({ turn }, shaded = !item.card.sideways)) {
        if (turn < 0.5f) {
            CardImage(item.card, Modifier.fillMaxWidth(), foil = item.foil, dimmed = item.dimmed)
        } else {
            CardBackImage(item.card, Modifier.fillMaxWidth().graphicsLayer { rotationY = 180f }, foil = item.foil)
        }
    }
    FlipSeal(
        turn = { turn },
        flipped = flipped,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            flipped = !flipped
        },
        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp),
    )
}

@Composable
private fun CountPill(count: Int, description: String?, foil: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (foil) c.tertiaryContainer else c.primaryContainer,
        contentColor = if (foil) c.onTertiaryContainer else c.onPrimaryContainer,
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = (description ?: if (count > 0) "$count" else "") + if (foil) ", foil" else ""
        },
    ) {
        Row(
            Modifier.padding(start = 6.dp, end = if (count > 0) 8.dp else 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(if (foil) R.drawable.ic_auto_awesome else R.drawable.ic_playing_cards_filled), null, Modifier.size(if (foil) 14.dp else 12.dp))
            if (count > 0) {
                Spacer(Modifier.width(3.dp))
                Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun LazyGridScope.cardGridItems(items: List<CardGridItem>, onClick: (CardGridItem) -> Unit) {
    items(items, key = { it.key }) { item -> CardGridTile(item, onClick = { onClick(item) }) }
}

fun LazyGridScope.cardGridSection(key: String, title: String, detail: String? = null) {
    fullWidthItem(key) {
        Row(Modifier.padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}
