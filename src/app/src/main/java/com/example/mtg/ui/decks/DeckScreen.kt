package com.example.mtg.ui.decks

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
import androidx.compose.material3.ExperimentalMaterial3Api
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
    val deck = DeckStore.deck(deckId) ?: return
    val sections = deck.cards.groupBy { sectionOf(it.card) }
        .toList()
        .sortedBy { (section, _) -> TypeSections.indexOf(section).let { if (it < 0) 99 else it } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(deck.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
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
                ManaCurve(deck.cards)
            }
            sections.forEach { (section, cards) ->
                item(key = section) {
                    Text(
                        "$section (${cards.sumOf { it.quantity }})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                    )
                }
                items(cards, key = { section + it.card.id }) { dc ->
                    val missing = DeckStore.owned(dc) < dc.quantity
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
                            if (missing) Text("missing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                        ManaCost(dc.card.manaCost, size = 16.dp)
                    }
                }
            }
        }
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
