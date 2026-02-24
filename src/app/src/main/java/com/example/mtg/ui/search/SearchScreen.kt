package com.example.mtg.ui.search

import com.example.mtg.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.formatPriceOrDash

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchScreen(onCardClick: (Card, String) -> Unit, viewModel: SearchViewModel = viewModel()) {
    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 12
        }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) viewModel.loadMore() }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        OutlinedTextField(
            value = viewModel.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Search cards") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
        when {
            viewModel.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }
            viewModel.error != null -> Text(
                "Couldn't search: ${viewModel.error}",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp),
            )
            else -> CardGrid(
                // nothing typed = your own cards
                items = (if (viewModel.query.isBlank()) CollectionStore.copies.map { it.card }.distinctBy { it.id } else viewModel.results).map { card ->
                    CardGridItem(
                        card = card,
                        key = "search-${card.id}",
                        count = CollectionStore.copiesOf(card.id).sumOf { it.quantity },
                        caption = formatPriceOrDash(card.priceEur),
                    )
                },
                onClick = { onCardClick(it.card, it.key) },
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                state = gridState,
            )
        }
    }
}
