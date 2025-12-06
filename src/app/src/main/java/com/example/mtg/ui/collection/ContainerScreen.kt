package com.example.mtg.ui.collection

import com.example.mtg.R
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.fullWidthItem
import com.example.mtg.ui.components.formatPriceOrDash

enum class CardSort(val label: String) { Value("Value"), Name("Name"), Set("Set"), Color("Color") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContainerScreen(containerId: String, onCardClick: (Card, String) -> Unit, onBack: () -> Unit) {
    val current = CollectionStore.container(containerId)
    var shown by remember { mutableStateOf(current) }
    if (current != null) shown = current
    val container = shown ?: return
    var sort by rememberSaveable { mutableStateOf(CardSort.Value) }
    val copies = CollectionStore.copiesIn(containerId).let { copies ->
        when (sort) {
            CardSort.Value -> copies.sortedByDescending { it.value / it.quantity }
            CardSort.Name -> copies.sortedBy { it.card.name }
            CardSort.Set -> copies.sortedBy { it.card.setName }
            // colorless last
            CardSort.Color -> copies.sortedBy { it.card.colorIdentity.firstOrNull()?.ordinal ?: 9 }
        }
    }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (renaming) RenameDialog(
        title = "Rename place",
        current = container.name,
        onDismiss = { renaming = false },
        onRename = {
            CollectionStore.renameContainer(container.id, it)
            renaming = false
        },
    )
    if (deleting) ConfirmDeleteDialog(
        title = "Delete ${container.name}?",
        message = "The ${CollectionStore.containerCount(container.id)} cards in it are removed from your collection too.",
        onDismiss = { deleting = false },
        onDelete = {
            deleting = false
            onBack()
            CollectionStore.deleteContainer(container.id)
        },
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(container.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; renaming = true })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = true })
                    }
                },
            )
        }
    ) { padding ->
        CardGrid(
            items = copies.map { copy ->
                CardGridItem(
                    card = copy.card,
                    key = "place-$containerId-${copy.card.id}-${copy.finish}-${copy.condition}-${copy.language}",
                    count = copy.quantity,
                    caption = formatPriceOrDash(if (copy.finish == Finish.NonFoil) copy.card.priceEur else copy.card.priceEurFoil),
                    foil = copy.finish != Finish.NonFoil,
                )
            },
            onClick = { onCardClick(it.card, it.key) },
            modifier = Modifier.padding(padding),
            header = {
                fullWidthItem("sort") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardSort.entries.forEach { option ->
                            FilterChip(selected = sort == option, onClick = { sort = option }, label = { Text(option.label) })
                        }
                    }
                }
            },
        )
    }
}
