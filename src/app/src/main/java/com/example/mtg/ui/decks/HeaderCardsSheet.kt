package com.example.mtg.ui.decks

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.ui.components.CARD_ASPECT_RATIO
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.CardShape

private const val LEFT = 0
private const val MIDDLE = 1
private const val RIGHT = 2
private val SlotNames = listOf("Left", "Middle", "Right")

private enum class HeaderSource(val label: String) { Deck("This deck"), Collection("Collection") }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HeaderCardsSheet(summary: DeckSummary, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val deck = summary.deck
    val commander = commanderOf(deck)
    val sides = fanCards(summary, fillIn = commander == null)
    val slots = listOf(sides[0], commander ?: deck.cover, sides[1])
    var selected by rememberSaveable { mutableIntStateOf(if (commander != null) LEFT else MIDDLE) }
    var source by rememberSaveable { mutableStateOf(HeaderSource.Deck) }
    var query by rememberSaveable { mutableStateOf("") }

    val deckCards = remember(deck) { deck.cards.map { it.card }.distinctBy { it.id } }
    val printings = CollectionStore.ownedPrintings
    val owned = remember(printings) { printings.map { it.card }.distinctBy { it.id }.sortedBy { it.name } }
    val pool = if (source == HeaderSource.Deck) deckCards else owned
    val shown = query.trim().let { q -> if (q.isEmpty()) pool else pool.filter { it.name.contains(q, ignoreCase = true) } }

    fun save(next: List<Card?>) = DeckStore.setHeader(deck.id, next[LEFT], next[MIDDLE], next[RIGHT])
    fun locked(slot: Int) = slot == MIDDLE && commander != null
    fun nextSlot(from: Int): Int {
        val order = listOf(LEFT, MIDDLE, RIGHT).filterNot(::locked)
        return order[(order.indexOf(from) + 1) % order.size]
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxHeight(0.92f),
        ) {
            item(key = "intro", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Header cards", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 8.dp))
                    Text(
                        if (commander != null) "Shown beside your commander in the Decks list."
                        else "Shown at the top of the deck page and in the Decks list.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp),
                    )
                    HeaderFan(
                        slots = slots,
                        selected = selected,
                        locked = ::locked,
                        missing = summary.missingCardIds,
                        onSelect = { selected = it },
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    SlotButtons(selected, ::locked, commanderLabel = commander != null, onSelect = { selected = it })
                    Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.Center) {
                        if (commander != null && slots[selected] != null) {
                            TextButton(onClick = { save(slots.toMutableList().apply { this[selected] = null }) }) {
                                Icon(painterResource(R.drawable.ic_remove), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Leave empty")
                            }
                        }
                        if (deck.fanLeft != null || deck.fanRight != null) {
                            TextButton(onClick = { DeckStore.setHeader(deck.id, null, null, null) }) {
                                Icon(painterResource(R.drawable.ic_auto_awesome), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick for me")
                            }
                        }
                    }
                }
            }

            stickyHeader(key = "find") {
                Column(Modifier.fillMaxWidth().background(BottomSheetDefaults.ContainerColor).padding(top = 4.dp, bottom = 2.dp)) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        HeaderSource.entries.forEachIndexed { i, s ->
                            SegmentedButton(
                                selected = source == s,
                                onClick = { source = s },
                                shape = SegmentedButtonDefaults.itemShape(i, HeaderSource.entries.size),
                                label = { SegmentLabel(s.label, if (s == HeaderSource.Deck) deckCards.size else owned.size, selected = source == s) },
                                icon = {},
                            )
                        }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Find a card for the ${SlotNames[selected].lowercase()}") },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = "Clear",
                                    modifier = Modifier.clip(CircleShape).clickable { query = "" }.padding(8.dp),
                                )
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                    )
                }
            }

            if (shown.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        when {
                            query.isNotBlank() -> "No cards called \"${query.trim()}\""
                            source == HeaderSource.Deck -> "This deck has no cards yet."
                            else -> "You don't own any cards yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
            items(shown, key = { it.id }) { card ->
                ChoiceTile(
                    card = card,
                    inSelected = slots[selected]?.id == card.id,
                    usedIn = slots.indices.filter { slots[it]?.id == card.id && !locked(it) },
                    dimmed = source == HeaderSource.Deck && card.id in summary.missingCardIds,
                    onClick = {
                        save(slots.toMutableList().apply { this[selected] = card })
                        selected = nextSlot(selected)
                    },
                )
            }
        }
    }
}

@Composable
private fun HeaderFan(
    slots: List<Card?>,
    selected: Int,
    locked: (Int) -> Boolean,
    missing: Set<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
        listOf(LEFT, RIGHT, MIDDLE).forEach { slot ->
            val side = when (slot) {
                LEFT -> -1f
                RIGHT -> 1f
                else -> 0f
            }
            val lift by animateFloatAsState(
                if (selected == slot) 1f else 0f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                label = "lift",
            )
            FanSlot(
                card = slots[slot],
                width = if (slot == MIDDLE) 92.dp else 80.dp,
                selected = selected == slot,
                dimmed = slots[slot]?.id in missing,
                onClick = if (locked(slot)) null else ({ onSelect(slot) }),
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = side * 12f * (1f - lift * 0.4f)
                    translationX = side * 64.dp.toPx()
                    translationY = -10.dp.toPx() * lift
                    val s = 1f + 0.06f * lift
                    scaleX = s
                    scaleY = s
                },
            )
        }
    }
}

@Composable
private fun FanSlot(card: Card?, width: Dp, selected: Boolean, dimmed: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val tap = if (onClick != null) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier
    Box(modifier.width(width).border(ring, c.primary, CardShape).padding(ring).then(tap)) {
        if (card != null) {
            CardImage(card, Modifier.fillMaxWidth(), dimmed = dimmed, elevation = 6.dp, turned = false)
        } else {
            Box(
                Modifier.fillMaxWidth().aspectRatio(CARD_ASPECT_RATIO).clip(CardShape).background(c.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = c.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SlotButtons(selected: Int, locked: (Int) -> Boolean, commanderLabel: Boolean, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        SlotNames.forEachIndexed { i, name ->
            ToggleButton(
                checked = selected == i,
                onCheckedChange = { onSelect(i) },
                enabled = !locked(i),
                shapes = when (i) {
                    LEFT -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    RIGHT -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (i == MIDDLE && commanderLabel) "Commander" else name, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ChoiceTile(card: Card, inSelected: Boolean, usedIn: List<Int>, dimmed: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val ring by animateDpAsState(if (inSelected) 3.dp else 0.dp, label = "ring")
    Box(Modifier.border(ring, c.primary, CardShape).padding(ring).clip(CardShape).clickable(onClick = onClick)) {
        CardImage(card, Modifier.fillMaxWidth(), dimmed = dimmed, turned = false)
        if (usedIn.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = c.primary,
                contentColor = c.onPrimary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            ) {
                Row(Modifier.padding(start = 6.dp, end = 10.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (usedIn.size == SlotNames.size) "All" else usedIn.joinToString(" · ") { SlotNames[it] },
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
