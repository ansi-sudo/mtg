package com.example.mtg.ui.decks

import com.example.mtg.data.model.Finish
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import com.example.mtg.R
import com.example.mtg.data.model.Card
import androidx.compose.ui.semantics.contentDescription
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckLegality
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.model.legality
import com.example.mtg.data.tags.DeckTags
import com.example.mtg.data.settings.PageSettings
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.InputChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.CardShape
import com.example.mtg.ui.components.CARD_ASPECT_RATIO
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import com.example.mtg.ui.components.ColorIdentity
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.fullWidthItem
import com.example.mtg.ui.theme.MTGTheme
import com.example.mtg.ui.theme.ManaColors

data class DeckSummary(
    val deck: Deck,
    val owned: Int,
    val total: Int,
    val missingCost: Double,
    val missingCardIds: Set<String> = emptySet(),
    val value: Double = 0.0,
) {
    val progress: Float get() = if (total == 0) 0f else owned.toFloat() / total
    val missing: Int get() = total - owned
    val canBuild: Boolean get() = total > 0 && missing == 0
    val kind: DeckStatus get() = deck.status ?: if (canBuild) DeckStatus.Built else DeckStatus.Dream
    val isBuilt: Boolean get() = kind == DeckStatus.Built
    val isConcept: Boolean get() = kind == DeckStatus.Concept
    val showsProgress: Boolean get() = kind == DeckStatus.Dream
    val isNew: Boolean get() = total == 0
}

internal fun cardCount(n: Int) = if (n == 1) "1 card" else "$n cards"

fun summarize(deck: Deck, ownedQuantity: (String) -> Int): DeckSummary {
    var owned = 0
    var missingCost = 0.0
    val missingIds = mutableSetOf<String>()
    deck.cards.forEach { dc ->
        val have = minOf(ownedQuantity(dc.card.id), dc.quantity)
        owned += have
        missingCost += (dc.quantity - have) * (dc.card.price(Finish.NonFoil) ?: 0.0)
        if (have < dc.quantity) missingIds += dc.card.id
    }
    val value = deck.cards.sumOf { it.quantity * (it.card.price(Finish.NonFoil) ?: 0.0) }
    return DeckSummary(deck, owned, deck.cards.sumOf { it.quantity }, missingCost, missingIds, value)
}

enum class DeckCardStyle {
    Banner,
    PopOut,
    Compact,
}

val DefaultDeckCardStyle = DeckCardStyle.Banner

@Composable
fun DecksScreen(
    decks: List<DeckSummary>,
    onDeckClick: (Deck) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    cardStyle: DeckCardStyle = DefaultDeckCardStyle,
) {
    val gridView = PageSettings.decksGridView.value
    val tabs = listOf(
        "Built" to decks.filter { it.kind == DeckStatus.Built },
        "Concept" to decks.filter { it.kind == DeckStatus.Concept },
        "In progress" to decks.filter { it.kind == DeckStatus.Dream },
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    var tagDeck by remember { mutableStateOf<Deck?>(null) }
    tagDeck?.let { TagEditorSheet(it, onDismiss = { tagDeck = null }) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Decks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { PageSettings.decksGridView.set(!gridView) }) {
                Icon(
                    painterResource(if (gridView) R.drawable.ic_view_list else R.drawable.ic_grid_view),
                    contentDescription = if (gridView) "Show as list" else "Show as grid",
                )
            }
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
            tabs.forEachIndexed { index, (title, group) ->
                SegmentedButton(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                    label = { SegmentLabel(title, group.size, selected = pagerState.currentPage == index) },
                    icon = {},
                )
            }
        }
        HorizontalPager(pagerState, Modifier.fillMaxWidth().weight(1f)) { page ->
            val group = tabs[page].second
            if (group.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        when (page) {
                            0 -> "No finished decks yet. Decks move here once you own every card."
                            1 -> "No concept decks yet. A concept deck is an idea made from cards you already own."
                            else -> "Every deck is complete."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                DeckCollection(
                    group, gridView, cardStyle, onDeckClick,
                    onEditTags = { tagDeck = it },
                    bottomPadding = contentPadding.calculateBottomPadding(),
                )
            }
        }
    }
}

@Composable
private fun DeckCollection(
    decks: List<DeckSummary>,
    gridView: Boolean,
    cardStyle: DeckCardStyle,
    onDeckClick: (Deck) -> Unit,
    onEditTags: (Deck) -> Unit,
    bottomPadding: Dp,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (gridView) 2 else 1),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPadding + 88.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(
            when {
                gridView -> 20.dp
                cardStyle == DeckCardStyle.Banner -> 12.dp
                cardStyle == DeckCardStyle.PopOut -> 8.dp
                else -> 2.dp
            }
        ),
    ) {
        itemsIndexed(decks, key = { _, it -> it.deck.id }) { index, summary ->
            val itemModifier = Modifier.animateItem()
            val onClick = { onDeckClick(summary.deck) }
            when {
                gridView -> DeckGridItem(summary, itemModifier, onClick)
                cardStyle == DeckCardStyle.Banner ->
                    BannerDeckCard(summary, itemModifier, onEditTags = { onEditTags(summary.deck) }, onClick = onClick)
                cardStyle == DeckCardStyle.PopOut -> PopOutDeckCard(summary, itemModifier, onClick)
                else -> DeckListItem(summary, segmentShape(index, decks.size), itemModifier, onClick)
            }
        }
    }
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

@Composable
private fun CompletionStatus(summary: DeckSummary, modifier: Modifier = Modifier) {
    if (summary.showsProgress) {
        Text(
            if (summary.isNew) "Just started" else "${summary.missing} missing · ${formatPrice(summary.missingCost)}",
            style = MaterialTheme.typography.labelLarge,
            color = statusColors(summary.kind).accent,
            modifier = modifier,
        )
    }
}

internal data class StatusColors(val accent: Color, val onAccent: Color, val container: Color, val onContainer: Color)

@Composable
internal fun statusColors(status: DeckStatus): StatusColors {
    val c = MaterialTheme.colorScheme
    return when (status) {
        DeckStatus.Built -> StatusColors(c.primary, c.onPrimary, c.primaryContainer, c.onPrimaryContainer)
        DeckStatus.Concept -> StatusColors(c.secondary, c.onSecondary, c.secondaryContainer, c.onSecondaryContainer)
        DeckStatus.Dream -> StatusColors(c.tertiary, c.onTertiary, c.tertiaryContainer, c.onTertiaryContainer)
    }
}

internal fun DeckStatus.icon(filled: Boolean): Int = when (this) {
    DeckStatus.Built -> if (filled) R.drawable.ic_style_filled else R.drawable.ic_style
    DeckStatus.Concept -> if (filled) R.drawable.ic_lightbulb_filled else R.drawable.ic_lightbulb
    DeckStatus.Dream -> if (filled) R.drawable.ic_favorite_filled else R.drawable.ic_favorite
}

@Composable
private fun DeckListItem(summary: DeckSummary, shape: RoundedCornerShape, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DeckCover(summary, Modifier.width(56.dp), elevation = 2.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    summary.deck.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (summary.deck.cards.isNotEmpty()) {
                        ColorIdentity(summary.deck.colors, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        "${summary.deck.format.label} · ${cardCount(summary.total)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CompletionStatus(summary, Modifier.padding(top = 6.dp))
            }
        }
    }
}

internal fun fanCards(summary: DeckSummary, fillIn: Boolean = true): List<Card?> {
    val deck = summary.deck
    val picked = listOf(deck.fanLeft, deck.fanRight)
    if (!fillIn) return picked
    val taken = setOfNotNull(deck.cover?.id, deck.commander?.id, deck.fanLeft?.id, deck.fanRight?.id)
    val auto = deck.cards.map { it.card }
        .filter { it.id !in taken }
        .sortedWith(compareByDescending<Card> { it.id in summary.missingCardIds }.thenByDescending { it.price(Finish.NonFoil) ?: 0.0 })
        .iterator()
    return picked.map { it ?: if (auto.hasNext()) auto.next() else null }
}

@Composable
internal fun DeckCover(summary: DeckSummary, modifier: Modifier = Modifier, elevation: Dp = 0.dp) {
    val card = summary.deck.cover
    if (card != null) {
        CardImage(card, modifier, dimmed = card.id in summary.missingCardIds, elevation = elevation)
    } else {
        Box(
            modifier
                .aspectRatio(CARD_ASPECT_RATIO)
                .shadow(elevation, CardShape, clip = false)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CardShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_style),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(0.4f).aspectRatio(1f),
            )
        }
    }
}

@Composable
internal fun DeckArt(deck: Deck, modifier: Modifier = Modifier) {
    val cover = deck.cover
    if (cover != null) {
        CardArt(cover, modifier)
    } else {
        Box(
            modifier.background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
                )
            )
        )
    }
}

private fun identityWash(deck: Deck, alpha: Float = 0.35f): Brush {
    val wash = ManaColors.identityGradient(deck.colors).map { it.copy(alpha = alpha) }
    return Brush.linearGradient(if (wash.size > 1) wash else wash + wash)
}

@Composable
private fun BannerDeckCard(
    summary: DeckSummary,
    modifier: Modifier = Modifier,
    onEditTags: () -> Unit = {},
    onClick: () -> Unit,
) {
    val deck = summary.deck
    val bannerHeight = 132.dp
    val thumbWidth = 72.dp
    val tags = DeckTags.of(deck.id)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .combinedClickable(onClick = onClick, onLongClick = onEditTags, onLongClickLabel = "Edit tags"),
    ) {
        Box {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(bannerHeight)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    DeckArt(deck, Modifier.fillMaxSize())
                    if (deck.cards.isNotEmpty()) Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    ) {
                        ColorIdentity(
                            deck.colors,
                            size = 22.dp,
                            glyphOnly = true,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
                Column(
                    Modifier
                        .padding(start = 20.dp + thumbWidth + 14.dp, end = 16.dp, top = 8.dp)
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        deck.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        FormatPill(deck, MaterialTheme.colorScheme.secondaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            cardCount(summary.total),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!summary.showsProgress) {
                    if (tags.isNotEmpty()) {
                        DeckTagRow(tags, onEditTags, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp))
                    } else {
                        Spacer(Modifier.height(18.dp))
                    }
                } else if (summary.isNew) {
                    Text(
                        "Just started. Add cards to start building.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
                    )
                } else Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${summary.owned} of ${summary.total} owned",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${formatPrice(summary.missingCost)} to finish",
                                style = MaterialTheme.typography.titleMedium,
                                color = statusColors(summary.kind).accent,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { summary.progress },
                            color = statusColors(summary.kind).accent,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(6.dp),
                        )
                }
            }
            DeckCover(
                summary,
                Modifier.padding(start = 20.dp, top = bannerHeight - 52.dp).width(thumbWidth),
                elevation = 8.dp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeckTagRow(tags: List<String>, onEditTags: () -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.forEach { tag ->
            Surface(
                onClick = onEditTags,
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
internal fun FormatPill(deck: Deck, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = color, modifier = modifier) {
        Row(
            Modifier.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(deck.format.label, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(4.dp))
            LegalityIcon(deck, size = 18.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LegalityIcon(deck: Deck, size: Dp = 20.dp) {
    val legality = remember(deck) { deck.legality() }
    val legal = when (legality) {
        DeckLegality.Unknown -> return
        DeckLegality.Legal -> true
        is DeckLegality.NotLegal -> false
    }
    val description = when (legality) {
        is DeckLegality.NotLegal -> {
            val n = legality.problemCount
            "Not ${deck.format.label} legal: $n card${if (n == 1) "" else "s"} not allowed"
        }
        else -> "${deck.format.label} legal"
    }
    val shape = if (legal) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(if (legal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (legal) R.drawable.ic_check else R.drawable.ic_close),
            contentDescription = null,
            tint = if (legal) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TagEditorSheet(deck: Deck, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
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

@Composable
private fun PopOutDeckCard(summary: DeckSummary, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val deck = summary.deck
    val popOut = 28.dp
    Box(modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().padding(top = popOut).height(168.dp),
        ) {
            Column(Modifier.padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 156.dp)) {
                if (deck.cards.isNotEmpty()) ColorIdentity(deck.colors, size = 20.dp)
                Text(
                    deck.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(deck.format.label)
                    when {
                        !summary.showsProgress -> Pill(formatPrice(summary.value))
                        summary.isNew -> Pill("New")
                        else -> Pill("${summary.missing} missing")
                    }
                }
            }
        }
        DeckCover(
            summary,
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp)
                .width(124.dp)
                .rotate(6f)
                .clickable(interactionSource = null, indication = null, onClick = onClick),
            elevation = 12.dp,
        )
    }
}

@Composable
private fun Pill(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun DeckGridItem(summary: DeckSummary, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val deck = summary.deck
    val behind = fanCards(summary)
    fun isMissing(card: Card) = card.id in summary.missingCardIds

    Column(modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .background(identityWash(deck)),
            contentAlignment = Alignment.Center,
        ) {
            behind.getOrNull(0)?.let {
                CardImage(it, Modifier.fillMaxWidth(0.42f).offset(x = (-30).dp, y = 4.dp).rotate(-12f), dimmed = isMissing(it), elevation = 3.dp)
            }
            behind.getOrNull(1)?.let {
                CardImage(it, Modifier.fillMaxWidth(0.42f).offset(x = 30.dp, y = 4.dp).rotate(12f), dimmed = isMissing(it), elevation = 3.dp)
            }
            DeckCover(summary, Modifier.fillMaxWidth(0.46f), elevation = 8.dp)
            FormatPill(
                deck,
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }
        Text(
            deck.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
        )
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (deck.cards.isNotEmpty()) ColorIdentity(deck.colors, size = 16.dp)
            if (!summary.showsProgress) {
                if (deck.cards.isNotEmpty()) Spacer(Modifier.width(6.dp))
                Text(
                    if (deck.cards.isNotEmpty()) "· ${cardCount(summary.total)}" else cardCount(summary.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        CompletionStatus(summary, Modifier.padding(horizontal = 4.dp))
    }
}

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun DecksPreview() {
    MTGTheme(dynamicColor = false) {
        Surface { DecksScreen(listOf(summarize(PreviewData.deck) { 0 }), onDeckClick = {}) }
    }
}


@Composable
internal fun SegmentLabel(title: String, count: Int, selected: Boolean) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = CircleShape,
            color = if (selected) c.primary else c.surfaceContainerHighest,
            contentColor = if (selected) c.onPrimary else c.onSurfaceVariant,
        ) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp).widthIn(min = 8.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
