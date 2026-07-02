package com.example.mtg.ui.decks

import com.example.mtg.data.model.Finish
import com.example.mtg.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.mtg.data.model.Deck
import com.example.mtg.data.tags.DeckTags
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.ui.collection.ConfirmDeleteDialog
import com.example.mtg.ui.collection.RenameDialog
import com.example.mtg.ui.components.ActionChevron
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.ActionSheetRow
import com.example.mtg.ui.components.CardImage
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckLegality
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.data.model.legality
import com.example.mtg.ui.components.ManaCost

/*
 * Deck page: header, then the cards grouped by type like most deckbuilders do.
 * A card goes in the first section its type line matches (so an artifact creature
 * is a creature). Missing cards (not owned in any printing) are faded.
 */

private val TypeSections = listOf("Creature", "Planeswalker", "Instant", "Sorcery", "Artifact", "Enchantment", "Battle", "Land")

private fun sectionOf(card: Card): String {
    val types = card.typeLine.substringBefore("—")
    return TypeSections.firstOrNull { it in types } ?: "Other"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeckScreen(deckId: String, onCardClick: (Card) -> Unit, onBack: () -> Unit) {
    // keep showing the deck while the page slides away after deleting it
    val current = DeckStore.deck(deckId)
    var shown by remember { mutableStateOf(current) }
    if (current != null) shown = current
    val deck = shown ?: return
    val sections = deck.cards.groupBy { sectionOf(it.card) }
        .toList()
        .sortedBy { (section, _) -> TypeSections.indexOf(section).let { if (it < 0) 99 else it } }
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var editingTags by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (menu) DeckActionsSheet(
        deck = deck,
        onDismiss = { menu = false },
        onRename = { menu = false; renaming = true },
        onEditTags = { menu = false; editingTags = true },
        onSetStatus = { menu = false; DeckStore.setStatus(deck.id, it) },
        onShare = {
            menu = false
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, DeckStore.exportText(deck)),
                    deck.name,
                )
            )
        },
        onDelete = { menu = false; deleting = true },
    )
    if (renaming) RenameDialog("Rename deck", deck.name, onDismiss = { renaming = false }) {
        DeckStore.rename(deck.id, it)
        renaming = false
    }
    if (editingTags) TagEditorSheet(deck, onDismiss = { editingTags = false })
    if (deleting) ConfirmDeleteDialog(
        title = "Delete ${deck.name}?",
        message = "The deck list is gone for good. Your cards stay in the collection.",
        onDismiss = { deleting = false },
        onDelete = {
            deleting = false
            onBack()
            DeckStore.delete(deck.id)
        },
    )
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(deck.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "More") }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp)) {
            item {
                val total = deck.cards.sumOf { it.quantity }
                val legal = when (val l = deck.legality()) {
                    DeckLegality.Legal -> "Legal"
                    DeckLegality.Unknown -> "Legality unknown"
                    is DeckLegality.NotLegal -> "Not legal (${l.problemCount} problems)"
                }
                Row {
                    Text(
                        "${deck.format.label} · $total cards · ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LegalityInfo(deck) {
                        Text(
                            legal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.dottedUnderline(MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }
                val owned = DeckStore.ownedCount(deck)
                Text(
                    "You own $owned of $total",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                if (deck.status == DeckStatus.Dream && total > 0) {
                    LinearWavyProgressIndicator(
                        progress = { owned.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    )
                    Text(
                        if (owned >= total) "You have everything, time to build it!"
                        else "About ${formatPrice(DeckStore.missingCost(deck))} to finish",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (PageSettings.deckManaCurve.value) ManaCurve(deck.cards)
            }
            sections.forEach { (section, cards) ->
                item(key = section) {
                    Row(Modifier.padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$section (${cards.sumOf { it.quantity }})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        if (PageSettings.deckSectionPrices.value) {
                            Text(
                                formatPrice(cards.sumOf { it.quantity * (it.card.price(Finish.NonFoil) ?: 0.0) }),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(cards, key = { section + it.card.id }) { dc ->
                    val have = DeckStore.owned(dc)
                    val missing = have < dc.quantity
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onCardClick(dc.card) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${dc.quantity}", modifier = Modifier.padding(end = 12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                dc.card.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (missing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            )
                            if (missing) Text(if (have == 0) "missing" else "own $have of ${dc.quantity}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        ManaCost(dc.card.manaCost, size = 16.dp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckActionsSheet(
    deck: Deck,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onSetStatus: (DeckStatus) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val built = (deck.status ?: DeckStatus.Built) == DeckStatus.Built
    val next = if (built) DeckStatus.Dream else DeckStatus.Built
    ActionSheet(onDismiss) {
        ActionSheetHeader(deck.name, "${deck.format.label} · ${deck.cards.sumOf { it.quantity }} cards") { m ->
            deck.cover?.let { CardImage(it, m) }
        }
        ActionSheetRow(0, 4, "Rename", null, R.drawable.ic_edit, MaterialShapes.Cookie9Sided, onRename, trailing = { ActionChevron() })
        ActionSheetRow(
            1, 4, "Tags", DeckTags.of(deck.id).joinToString(", ").ifEmpty { null }, R.drawable.ic_label,
            MaterialShapes.Clover4Leaf, onEditTags, trailing = { ActionChevron() },
        )
        ActionSheetRow(
            2, 4, if (built) "Move to dream decks" else "Mark as built", null, R.drawable.ic_style,
            MaterialShapes.Sunny, { onSetStatus(next) },
        )
        ActionSheetRow(3, 4, "Share list", null, R.drawable.ic_share, MaterialShapes.Pill, onShare)
        Spacer(Modifier.height(12.dp))
        ActionSheetRow(0, 1, "Delete deck", null, R.drawable.ic_delete, MaterialShapes.Cookie4Sided, onDelete, danger = true)
    }
}

// bars for mana value 0..7+, lands don't count
@Composable
private fun ManaCurve(cards: List<DeckCard>) {
    val counts = IntArray(8)
    cards.filter { "Land" !in it.card.typeLine }.forEach { counts[it.card.manaValue.coerceAtMost(7)] += it.quantity }
    val max = counts.max().coerceAtLeast(1)
    val bar = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(vertical = 12.dp)) {
        Text("Mana curve", style = MaterialTheme.typography.titleSmall)
        Row(
            Modifier.fillMaxWidth().height(96.dp).padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            counts.forEachIndexed { mv, count ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (count > 0) Text("$count", style = MaterialTheme.typography.labelSmall)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height((64f * count / max).dp)
                            .background(bar, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                    Text(if (mv == 7) "7+" else "$mv", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
