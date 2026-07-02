package com.example.mtg.ui.search

import com.example.mtg.data.model.Finish
import com.example.mtg.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.fullWidthItem

@Composable
fun SearchScreen(onCardClick: (Card, String) -> Unit, viewModel: SearchViewModel = viewModel()) {
    var query by rememberSaveable { mutableStateOf("") }
    var filters by rememberSaveable { mutableStateOf(SearchFilters.default()) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    if (showFilters) SearchFilterSheet(filters, onChange = { filters = it }, onDismiss = { showFilters = false })

    val filterParts = filters.toQuery()
    val online = query.isNotBlank() || filterParts.isNotEmpty()
    val fullQuery = if (online) (listOf(query.trim()) + filterParts).filter { it.isNotEmpty() }.joinToString(" ") else ""
    val ownedNames = CollectionStore.copies.mapTo(mutableSetOf()) { it.card.name }
    LaunchedEffect(fullQuery, filters.ownedOnly) { viewModel.search(fullQuery, if (filters.ownedOnly) ownedNames else null) }

    // nothing typed and no filters = your own cards
    val cards = if (online) viewModel.results else CollectionStore.copies.map { it.card }.distinctBy { it.id }

    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 12
        }
    }
    LaunchedEffect(nearEnd, viewModel.results.size) { if (nearEnd && online) viewModel.loadMore() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search cards") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = { FilterButton(filters.activeCount) { showFilters = true } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
        Box(Modifier.fillMaxWidth()) {
            if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }
        CardGrid(
            items = cards.map { card ->
                CardGridItem(
                    card = card,
                    key = "search-${card.id}",
                    count = CollectionStore.copiesOf(card.id).sumOf { it.quantity },
                    caption = formatPriceOrDash(card.price(Finish.NonFoil)),
                )
            },
            onClick = { onCardClick(it.card, it.key) },
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            state = gridState,
            header = {
                if (viewModel.error != null && online) fullWidthItem("error") {
                    Text(viewModel.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp))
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
