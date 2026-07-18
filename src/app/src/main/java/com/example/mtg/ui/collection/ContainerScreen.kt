package com.example.mtg.ui.collection

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.remember
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.cardGridItems
import com.example.mtg.ui.components.cardGridSection
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.fullWidthItem
import com.example.mtg.ui.theme.MTGTheme

enum class CardSort(val label: String) { Value("Value"), Name("Name"), Set("Set"), Color("Color") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContainerScreen(
    container: CardContainer,
    copies: List<OwnedCopy>,
    onBack: () -> Unit,
    onCardClick: (card: Card, sharedKey: String, finish: Finish?) -> Unit,
    onRename: (String) -> Unit = {},
    onDelete: () -> Unit = {},
) {
    var sort by rememberSaveable { mutableStateOf(CardSort.Value) }
    var menuOpen by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    if (renaming) RenameDialog("Rename ${container.type.label.lowercase()}", container.name, { renaming = false }) {
        renaming = false
        onRename(it)
    }
    if (deleting) ConfirmDeleteDialog(
        title = "Delete ${container.name}?",
        message = "This removes the ${container.type.label.lowercase()} and the ${copies.sumOf { it.quantity }} cards in it from your collection.",
        onDismiss = { deleting = false },
        onDelete = { deleting = false; onDelete() },
    )
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val sorted = when (sort) {
        CardSort.Value -> copies.sortedByDescending { it.value }
        CardSort.Name -> copies.sortedBy { it.card.name }
        CardSort.Set -> copies.sortedBy { it.card.setName }
        CardSort.Color -> copies.sortedBy { it.card.colorIdentity.firstOrNull()?.ordinal ?: 9 }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(container.name)
                        Text(
                            copies.sumOf { it.quantity }.let { n -> "$n card${if (n == 1) "" else "s"}" } + " · ${formatPrice(copies.sumOf { it.value })}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
                },
                actions = {
                    if (!container.isMain) Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(painterResource(R.drawable.ic_more_vert), "More options") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_edit), null) },
                                onClick = { menuOpen = false; renaming = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_delete), null) },
                                onClick = { menuOpen = false; deleting = true },
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        fun tile(copy: OwnedCopy) = CardGridItem(
            card = copy.card,
            key = "container-${copy.card.id}-${copy.finish}-${copy.condition}",
            count = if (copy.quantity > 1) copy.quantity else 0,
            countDescription = "${copy.quantity} copies",
            caption = formatPrice(copy.card.price(copy.finish) ?: 0.0),
            foil = copy.finish != Finish.NonFoil,
            finish = copy.finish,
        )
        val (foils, nonFoils) = sorted.partition { it.finish != Finish.NonFoil }
        val both = foils.isNotEmpty() && nonFoils.isNotEmpty()
        fun summary(group: List<OwnedCopy>) = group.sumOf { it.quantity }.let { n -> "$n card${if (n == 1) "" else "s"}" } +
            " · ${formatPrice(group.sumOf { it.value })}"
        val open = { item: CardGridItem -> onCardClick(item.card, item.key, item.finish) }
        CardGrid(
            items = (if (nonFoils.isEmpty()) foils else nonFoils).map(::tile),
            onClick = open,
            footer = if (both) {
                {
                    cardGridSection("foil-title", "Foil", summary(foils))
                    cardGridItems(foils.map(::tile), open)
                }
            } else null,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 4.dp,
                bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            header = {
                fullWidthItem("sort") {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CardSort.entries.forEach { option ->
                            FilterChip(
                                selected = sort == option,
                                onClick = { sort = option },
                                label = { Text(option.label) },
                            )
                        }
                    }
                }
                if (both) cardGridSection("nonfoil-title", "Non-foil", summary(nonFoils))
                if (copies.isEmpty()) {
                    fullWidthItem("empty") {
                        Text(
                            "Nothing in here yet. Open a card (from Search or the scanner) and tap \"Add to collection\" to put it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ContainerScreenPreview() {
    MTGTheme(dynamicColor = false) {
        ContainerScreen(
            container = PreviewData.container,
            copies = PreviewData.copies,
            onBack = {},
            onCardClick = { _, _, _ -> },
        )
    }
}
