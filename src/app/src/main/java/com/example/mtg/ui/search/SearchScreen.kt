package com.example.mtg.ui.search

import com.example.mtg.data.settings.PriceSettings
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mtg.R
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.OwnedPrinting
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.ManaSymbol
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.fullWidthItem

@Composable
fun SearchScreen(
    owned: List<OwnedPrinting>,
    ownedQuantity: (String, Boolean) -> Int,
    onCardClick: (card: Card, sharedKey: String, finish: Finish?) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SearchViewModel = viewModel(),
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable { mutableStateOf(SearchFilters.default()) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    if (showFilters) SearchFilterSheet(filters, onChange = { filters = it }, onDismiss = { showFilters = false })
    val ownedOnly = filters.ownedOnly

    val filterParts = filters.toQuery()
    val online = query.isNotBlank() || filterParts.isNotEmpty()
    val sortPart = filters.sort.query?.takeIf { !ownedOnly }
    val fullQuery = if (online) (listOf(query.trim()) + filterParts + listOfNotNull(sortPart)).filter { it.isNotEmpty() }.joinToString(" ") else ""
    val ownedNames = remember(owned) { owned.mapTo(mutableSetOf()) { it.card.name } }
    LaunchedEffect(fullQuery, ownedOnly, ownedNames) { viewModel.search(fullQuery, if (ownedOnly) ownedNames else null) }

    val showingOwned = ownedOnly || !online
    val mine = when {
        !online -> owned.filter(filters::matchesPrinting)
        ownedOnly -> viewModel.results.mapTo(mutableSetOf()) { it.name }
            .let { names -> owned.filter { it.card.name in names && filters.matchesPrinting(it) } }
        else -> emptyList()
    }.let { list -> filters.sort.compare?.let(list::sortedWith) ?: list }
    fun tile(o: OwnedPrinting) = CardGridItem(
        card = o.card,
        key = "search-${o.card.id}-${o.finish}",
        count = o.quantity,
        countDescription = "You own ${o.quantity}${if (o.foil) " foil" else ""}",
        caption = formatPriceOrDash(o.price),
        foil = o.foil,
        finish = o.finish,
    )
    val gridItems = if (showingOwned) {
        mine.map(::tile)
    } else {
        viewModel.results.flatMap { card ->
            val count = ownedQuantity(card.id, false)
            val foilCount = ownedQuantity(card.id, true)
            listOfNotNull(
                CardGridItem(card, "search-${card.id}", count, "You own $count", formatPriceOrDash(card.price(Finish.NonFoil)), finish = Finish.NonFoil),
                if (foilCount > 0) CardGridItem(
                    card, "search-${card.id}-foil", foilCount, "You own $foilCount foil",
                    formatPriceOrDash(card.price(Finish.Foil)), foil = true, finish = Finish.Foil,
                ) else null,
            )
        }
    }
    val shownCount = if (showingOwned) mine.size else viewModel.results.size

    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 12
        }
    }
    LaunchedEffect(nearEnd, viewModel.results.size) { if (nearEnd && online) viewModel.loadMore() }

    Column(Modifier.fillMaxSize()) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(48.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "Search cards",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(painterResource(R.drawable.ic_close), "Clear", Modifier.size(20.dp)) }
                }
                FilterButton(filters.activeCount) { showFilters = true }
            }
        }

        Box(Modifier.fillMaxWidth()) {
            if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }

        CardGrid(
            items = gridItems,
            onClick = { onCardClick(it.card, it.key, it.finish) },
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 88.dp,
            ),
            header = {
                fullWidthItem("filters") {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(selected = ownedOnly, onClick = { filters = filters.copy(ownedOnly = !ownedOnly) }, label = { Text("Owned") })
                        MtgColor.entries.forEach { color ->
                            FilterChip(
                                selected = color in filters.colors,
                                onClick = { filters = filters.copy(colors = if (color in filters.colors) filters.colors - color else filters.colors + color) },
                                label = { ManaSymbol(color.symbol.toString(), size = 20.dp) },
                            )
                        }
                    }
                }
                fullWidthItem("count") {
                    Text(
                        when {
                            viewModel.error != null && online -> viewModel.error!!
                            !online && owned.isEmpty() -> "Type to search every Magic card. Cards you own will show here."
                            !online -> "Your cards ($shownCount)"
                            viewModel.loading && shownCount == 0 -> "Searching…"
                            ownedOnly -> if (shownCount == 1) "1 of your cards" else "$shownCount of your cards"
                            else -> "${viewModel.total} results · ${PriceSettings.market.label} prices"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (viewModel.error != null && online) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun FilterButton(active: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (active > 0) Badge { Text("$active") } }) {
            Icon(
                painterResource(R.drawable.ic_tune),
                if (active > 0) "Filters, $active on" else "Filters",
                Modifier.size(20.dp),
                tint = if (active > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
