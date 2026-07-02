package com.example.mtg.ui.decks

import com.example.mtg.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.example.mtg.data.tags.DeckTags
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.example.mtg.data.model.DeckLegality
import com.example.mtg.data.model.legality
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.ColorIdentity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DecksScreen(onDeckClick: (Deck) -> Unit, onNewDeck: () -> Unit) {
    val tab = DeckStore.shownStatus.ordinal
    var tagFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val inTab = DeckStore.decks.filter { (it.status ?: DeckStatus.Built) == DeckStore.shownStatus }
    val allTags = inTab.flatMap { DeckTags.of(it.id) }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    if (tagFilter != null && allTags.none { it.equals(tagFilter, ignoreCase = true) }) tagFilter = null
    val shown = inTab.filter { deck -> tagFilter == null || DeckTags.of(deck.id).any { it.equals(tagFilter, ignoreCase = true) } }
    var editingTags by remember { mutableStateOf<Deck?>(null) }
    editingTags?.let { TagEditorSheet(it, onDismiss = { editingTags = null }) }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Decks", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
        item {
            PrimaryTabRow(selectedTabIndex = tab, modifier = Modifier.padding(bottom = 16.dp)) {
                DeckStatus.entries.forEachIndexed { i, s ->
                    Tab(selected = tab == i, onClick = { DeckStore.shownStatus = s }, text = { Text(if (s == DeckStatus.Built) "Built" else "Dream decks") })
                }
            }
        }
        if (allTags.isNotEmpty()) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                items(allTags) { tag ->
                    val selected = tag.equals(tagFilter, ignoreCase = true)
                    FilterChip(selected = selected, onClick = { tagFilter = if (selected) null else tag }, label = { Text(tag) })
                }
            }
        }
        if (shown.isEmpty()) item {
            Text(
                if (tab == 0) "No built decks yet." else "No dream decks yet. Plan one with New deck.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        items(shown, key = { it.id }) { deck ->
            val total = deck.cards.sumOf { it.quantity }
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .combinedClickable(onClick = { onDeckClick(deck) }, onLongClick = { editingTags = deck }, onLongClickLabel = "Edit tags")
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        deck.cover?.let { CardImage(it, Modifier.height(88.dp)) }
                        LegalityBadge(deck, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp))
                    }
                    Column(Modifier.padding(start = 16.dp).weight(1f)) {
                        Text(deck.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${deck.format.label} · ${DeckStore.ownedCount(deck)}/$total owned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ColorIdentity(deck.colors, Modifier.padding(top = 6.dp))
                        val tags = DeckTags.of(deck.id)
                        if (tags.isNotEmpty()) {
                            Text(
                                tags.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        if (deck.status == DeckStatus.Dream && total > 0) {
                            LinearWavyProgressIndicator(
                                progress = { DeckStore.ownedCount(deck).toFloat() / total },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    ExtendedFloatingActionButton(
        onClick = onNewDeck,
        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
        text = { Text("New deck") },
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    )
    }
}

/** Small badge on the cover: a cookie with a check when the deck is legal in its format, red X when not. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LegalityBadge(deck: Deck, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val legal = when (deck.legality()) {
        DeckLegality.Unknown -> return
        DeckLegality.Legal -> true
        is DeckLegality.NotLegal -> false
    }
    val shape = if (legal) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(if (legal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (legal) R.drawable.ic_check else R.drawable.ic_close),
            contentDescription = if (legal) "Legal" else "Not legal",
            tint = if (legal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TagEditorSheet(deck: Deck, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.imePadding().padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            Text("Tags", style = MaterialTheme.typography.titleLarge)
            Text(deck.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TagEditor(
                current = DeckTags.of(deck.id),
                onAdd = { DeckTags.add(deck.id, it) },
                onRemove = { DeckTags.remove(deck.id, it) },
            )
        }
    }
}

// chips for the current tags (tap = remove) + a field to add one
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagEditor(current: List<String>, onAdd: (String) -> Unit, onRemove: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    fun addInput() {
        if (input.isNotBlank()) onAdd(input.trim())
        input = ""
    }

    if (current.isNotEmpty()) {
        FlowRow(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            current.forEach { tag ->
                InputChip(
                    selected = true,
                    onClick = { onRemove(tag) },
                    label = { Text(tag) },
                    trailingIcon = {
                        Icon(painterResource(R.drawable.ic_close), "Remove $tag", Modifier.size(18.dp))
                    },
                )
            }
        }
    }

    OutlinedTextField(
        value = input,
        onValueChange = { input = it.take(30) },
        label = { Text("New tag") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { addInput() }),
        trailingIcon = {
            IconButton(onClick = { addInput() }, enabled = input.isNotBlank()) {
                Icon(painterResource(R.drawable.ic_add), "Add tag")
            }
        },
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
}

internal fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    return RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 0) outer else inner,
        bottomStart = if (index == count - 1) outer else inner,
        bottomEnd = if (index == count - 1) outer else inner,
    )
}
