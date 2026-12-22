package com.example.mtg.ui.decks
import com.example.mtg.ui.components.rememberSheetHandOff
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.scale

import com.example.mtg.ui.components.sharedCardElement
import com.example.mtg.ui.components.ManaSymbol
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.SolidColor
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.ui.theme.ManaColors
import com.example.mtg.ui.components.CardImage
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.Morph
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.example.mtg.data.model.Deck
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.settings.PageSettings
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import android.os.SystemClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import android.content.Intent
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.ToggleButtonDefaults
import com.example.mtg.ui.components.ActionSwitch
import com.example.mtg.ui.components.ActionChevron
import com.example.mtg.ui.components.ActionSheetRow
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.DeckCard
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.data.tags.DeckTags
import com.example.mtg.ui.components.CardGrid
import com.example.mtg.ui.components.CardGridItem
import com.example.mtg.ui.components.CardGridTile
import com.example.mtg.ui.components.ColorIdentity
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.fullWidthItem
import com.example.mtg.ui.theme.MTGTheme

private val ArtHeight = 250.dp

private enum class CardFilter(val label: String) { All("All"), Owned("Owned"), Missing("Missing") }

private val TypeSections = listOf(
    "Creature" to "Creatures",
    "Planeswalker" to "Planeswalkers",
    "Battle" to "Battles",
    "Instant" to "Instants",
    "Sorcery" to "Sorceries",
    "Artifact" to "Artifacts",
    "Enchantment" to "Enchantments",
    "Land" to "Lands",
)

private const val CommanderSection = "Commander"

private fun sectionOf(card: Card): String {
    val types = card.typeLine.substringBefore("—").substringBefore("//")
    return TypeSections.firstOrNull { (type, _) -> type in types }?.second ?: "Other"
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeckScreen(
    summary: DeckSummary,
    ownedQuantity: (String) -> Int,
    onBack: () -> Unit,
    onCardClick: (card: Card, sharedKey: String) -> Unit,
    onDelete: () -> Unit = {},
    onOpenDeck: (String) -> Unit = {},
    onScanCards: () -> Unit = {},
) {
    val deck = summary.deck
    var filter by rememberSaveable { mutableStateOf(CardFilter.All) }
    val layout = if (PageSettings.deckGridView.value) CardLayout.Grid else CardLayout.List
    var editingTags by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var pickingCommander by remember { mutableStateOf(false) }
    var pickingHeader by remember { mutableStateOf(false) }
    var editingCardId by remember { mutableStateOf<String?>(null) }
    var movingCardId by remember { mutableStateOf<String?>(null) }
    var addingCards by remember { mutableStateOf(false) }
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun tell(message: String, undo: (() -> Unit)? = null) {
        scope.launch {
            snackbars.currentSnackbarData?.dismiss()
            val result = snackbars.showSnackbar(message, actionLabel = if (undo != null) "Undo" else null, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }
    val context = LocalContext.current
    val gridState = rememberLazyGridState()

    val built = deck.status == DeckStatus.Built
    val isMissing = { dc: DeckCard -> ownedQuantity(dc.card.id) < dc.quantity }
    val missingCount = deck.cards.count(isMissing)
    val shown = deck.cards.filter {
        when (if (built) CardFilter.All else filter) {
            CardFilter.All -> true
            CardFilter.Owned -> !isMissing(it)
            CardFilter.Missing -> isMissing(it)
        }
    }
    val sections = shown.groupBy { if (it.card.id == deck.commander?.id) CommanderSection else sectionOf(it.card) }
        .toList()
        .sortedBy { (title, _) ->
            if (title == CommanderSection) -1
            else TypeSections.indexOfFirst { it.second == title }.let { if (it < 0) Int.MAX_VALUE else it }
        }

    val heroPx = with(LocalDensity.current) { (ArtHeight + 120.dp).toPx() }
    val collapsed by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > heroPx }
    }

    var entered by rememberSaveable(deck.id) { mutableStateOf(false) }
    var entranceUntil by remember {
        mutableLongStateOf(if (entered) 0L else SystemClock.uptimeMillis() + EntranceWindowMs)
    }
    LaunchedEffect(Unit) { entered = true }
    val entranceGate = remember { EntranceGate { entranceUntil } }

    CompositionLocalProvider(LocalPlayEntrance provides entranceGate) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            CardGrid(
                state = gridState,
                items = emptyList(),
                onClick = {},
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                verticalSpacing = 0.dp,
                header = {
                    fullWidthItem("hero") { DeckHero(summary) }

                    if (deck.cards.isEmpty()) {
                        spacedItem("empty") { EmptyDeck(onAdd = { addingCards = true }, onScan = onScanCards) }
                        return@CardGrid
                    }

                    spacedItem("stats") { DeckStats(summary) }
                    if (summary.showsProgress) spacedItem("progress") { DreamProgress(summary) }
                    if (PageSettings.deckManaCurve.value) spacedItem("curve") { ManaCurve(deck, onCardClick) }
                    spacedItem("cards-header") { CardsHeader(shown.sumOf { it.quantity }, layout, onAdd = { addingCards = true }) { PageSettings.deckGridView.set(it == CardLayout.Grid); entranceUntil = SystemClock.uptimeMillis() + EntranceWindowMs } }
                    if (!built && missingCount > 0) {
                        spacedItem("filter") {
                            FilterButtons(
                                filter = filter,
                                counts = mapOf(
                                    CardFilter.All to deck.cards.size,
                                    CardFilter.Owned to deck.cards.size - missingCount,
                                    CardFilter.Missing to missingCount,
                                ),
                                onChange = { filter = it },
                            )
                        }
                    }

                    if (layout == CardLayout.List) {
                        sections.forEachIndexed { index, (title, cards) ->
                            typeSectionListItems(
                                title = title,
                                index = index,
                                cards = cards,
                                deckId = deck.id,
                                needed = { dc -> if (built) 0 else (dc.quantity - ownedQuantity(dc.card.id)).coerceAtLeast(0) },
                                onCardClick = onCardClick,
                                onCardLongClick = { editingCardId = it.card.id },
                            )
                        }
                        return@CardGrid
                    }

                    var order = 0
                    sections.forEachIndexed { index, (title, cards) ->
                        spacedItem("grid-head-$title") { SectionHeader(title, index, cards, Modifier.padding(top = 16.dp)) }
                        cards.forEach { dc ->
                            val key = "deck-${deck.id}-${dc.card.id}"
                            val myOrder = order++
                            item(key = "grid-$title-${dc.card.id}") {
                                GridCardTile(
                                    dc = dc,
                                    sectionIndex = index,
                                    order = myOrder,
                                    need = if (built) 0 else (dc.quantity - ownedQuantity(dc.card.id)).coerceAtLeast(0),
                                    sharedKey = key,
                                    onClick = { onCardClick(dc.card, key) },
                                    onLongClick = { editingCardId = dc.card.id },
                                    modifier = Modifier
                                        .animateItem(fadeInSpec = null, fadeOutSpec = null)
                                        .padding(top = ItemGap),
                                )
                            }
                        }
                    }
                },
            )

            DeckTopBar(title = deck.name, collapsed = collapsed, onBack = onBack, onMore = { menuOpen = true })

            SnackbarHost(
                snackbars,
                Modifier.align(Alignment.BottomCenter).padding(WindowInsets.navigationBars.asPaddingValues()),
            )
        }

        if (menuOpen) DeckActionsSheet(
            summary = summary,
            onDismiss = { menuOpen = false },
            onRename = { menuOpen = false; renaming = true },
            onEditTags = { menuOpen = false; editingTags = true },
            onSetStatus = { DeckStore.setStatus(deck.id, it) },
            onShare = { menuOpen = false; shareDeck(context, deck) },
            onDuplicate = { menuOpen = false; onOpenDeck(DeckStore.duplicate(deck.id).id) },
            onAddCards = { menuOpen = false; addingCards = true },
            onScanCards = { menuOpen = false; onScanCards() },
            onPickCommander = { menuOpen = false; pickingCommander = true },
            onPickHeader = { menuOpen = false; pickingHeader = true },
            onDelete = { menuOpen = false; confirmingDelete = true },
        )
    }

    if (editingTags) TagEditorSheet(deck, onDismiss = { editingTags = false })
    if (pickingCommander) CommanderPickerSheet(deck, onDismiss = { pickingCommander = false })
    if (pickingHeader) HeaderCardsSheet(summary, onDismiss = { pickingHeader = false })
    if (addingCards) AddCardsSheet(deck, onDismiss = { addingCards = false })
    editingCardId?.let { id -> deck.cards.firstOrNull { it.card.id == id } }?.let { dc ->
        DeckCardSheet(
            deck = deck,
            card = dc.card,
            onDismiss = { editingCardId = null },
            onOpen = { editingCardId = null; onCardClick(dc.card, "deck-${deck.id}-${dc.card.id}") },
            onMove = { editingCardId = null; movingCardId = dc.card.id },
            onPickHeader = { editingCardId = null; pickingHeader = true },
            onRemove = {
                editingCardId = null
                DeckStore.removeCard(deck.id, dc.card)?.let { removal ->
                    tell("Removed ${dc.card.name}") { DeckStore.undo(removal) }
                }
            },
        )
    }
    movingCardId?.let { id -> deck.cards.firstOrNull { it.card.id == id } }?.let { dc ->
        MoveCardSheet(
            deck = deck,
            card = dc.card,
            onDismiss = { movingCardId = null },
            onMoved = { target, moved ->
                movingCardId = null
                tell(if (moved == 1) "Moved ${dc.card.name} to ${target.name}" else "Moved $moved × ${dc.card.name} to ${target.name}")
            },
        )
    }
    if (renaming) RenameDialog(
        current = deck.name,
        onDismiss = { renaming = false },
        onRename = { DeckStore.rename(deck.id, it); renaming = false },
    )
    if (confirmingDelete) DeleteDialog(
        name = deck.name,
        onDismiss = { confirmingDelete = false },
        onDelete = { confirmingDelete = false; onDelete() },
    )
}

private fun Modifier.bleed(horizontal: Dp) = layout { measurable, constraints ->
    val extra = (horizontal * 2).roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckHero(summary: DeckSummary) {
    val deck = summary.deck
    val c = MaterialTheme.colorScheme
    val surface = c.surface
    val commander = remember(deck) { commanderOf(deck) }
    val fan = remember(deck) { if (commander != null) emptyList() else fanCards(summary) }

    val gate = LocalPlayEntrance.current
    val play = remember { gate.shouldPlay() }
    val open = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!play) return@LaunchedEffect
        delay(150)
        open.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
    }
    val ambient = rememberInfiniteTransition(label = "hero")
    val float by ambient.animateFloat(-4f, 4f, infiniteRepeatable(tween(3_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")

    Box(Modifier.bleed(16.dp).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(ArtHeight)) {
            DeckArt(deck, Modifier.fillMaxSize())
            if (deck.cards.isNotEmpty()) {
                val wash = ManaColors.identityGradient(deck.colors).map { it.copy(alpha = 0.32f) }
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(if (wash.size > 1) wash else wash + wash)))
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.5f),
                        0.3f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to surface,
                    )
                )
            )
        }

        Column(
            Modifier.fillMaxWidth().padding(top = ArtHeight - 130.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(if (commander != null) 224.dp else 196.dp), contentAlignment = Alignment.TopCenter) {
                fan.forEachIndexed { i, card ->
                    if (card == null) return@forEachIndexed
                    val side = if (i == 0) -1f else 1f
                    CardImage(
                        card,
                        dimmed = card.id in summary.missingCardIds,
                        elevation = 8.dp,
                        modifier = Modifier
                            .padding(top = 18.dp)
                            .width(112.dp)
                            .graphicsLayer {
                                val t = open.value
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                rotationZ = side * 14f * t
                                translationX = side * 58f * t * density
                                translationY = (-side * float * 0.5f) * density
                                alpha = t.coerceIn(0f, 1f)
                            },
                    )
                }
                val heroCard = Modifier.graphicsLayer {
                    val s = 0.85f + 0.15f * open.value
                    scaleX = s
                    scaleY = s
                    translationY = float * density
                }
                if (commander != null) {
                    CardImage(
                        commander,
                        dimmed = commander.id in summary.missingCardIds,
                        elevation = 18.dp,
                        modifier = heroCard.width(156.dp),
                    )
                } else {
                    DeckCover(summary, heroCard.width(128.dp), elevation = 18.dp)
                }
            }

            if (deck.cards.isNotEmpty()) ColorIdentity(deck.colors, size = 22.dp, modifier = Modifier.padding(top = 14.dp))
            Text(
                deck.name,
                style = MaterialTheme.typography.headlineLargeEmphasized,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
            DeckMetaLine(summary)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckMetaLine(summary: DeckSummary) {
    val c = MaterialTheme.colorScheme
    val deck = summary.deck
    val kind = summary.kind
    val (label, icon) = when {
        kind == DeckStatus.Concept -> (if (summary.canBuild) "Concept · buildable" else "Concept") to kind.icon(filled = true)
        kind == DeckStatus.Dream && deck.status == null -> "In progress" to R.drawable.ic_style
        else -> kind.label to kind.icon(filled = true)
    }
    val accent = statusColors(kind).accent
    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LegalityInfo(deck) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    deck.format.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.dottedUnderline(c.outline),
                )
                Spacer(Modifier.width(5.dp))
                LegalityIcon(deck, size = 16.dp)
            }
        }
        Text("·", style = MaterialTheme.typography.titleSmall, color = c.outline, modifier = Modifier.padding(horizontal = 10.dp))
        Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.titleSmallEmphasized, color = accent)
    }
}

@Composable
private fun DeckTopBar(title: String, collapsed: Boolean, onBack: () -> Unit, onMore: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val solid by animateFloatAsState(if (collapsed) 1f else 0f, effects, label = "topBar")
    val iconColor by animateColorAsState(if (collapsed) c.onSurface else Color.White, label = "topBarIcon")
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surfaceContainer.copy(alpha = solid))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopBarButton(R.drawable.ic_arrow_back, "Back", iconColor, 1f - solid, onBack)
        Text(
            title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .graphicsLayer {
                    alpha = solid
                    translationY = (1f - solid) * 12f * density
                },
        )
        TopBarButton(R.drawable.ic_more_vert, "More options", iconColor, 1f - solid, onMore)
    }
}

@Composable
private fun TopBarButton(icon: Int, description: String, tint: Color, scrim: Float, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.32f * scrim)),
    ) {
        Icon(painterResource(icon), description, tint = tint)
    }
}

@Composable
private fun countUp(target: Float): Float {
    val gate = LocalPlayEntrance.current
    val play = remember { gate.shouldPlay() }
    val value = remember { Animatable(if (play) 0f else target) }
    LaunchedEffect(target) { value.animateTo(target, tween(900, easing = FastOutSlowInEasing)) }
    return value.value
}

private fun manaColorOf(card: Card): Color = when (card.colorIdentity.size) {
    0 -> ManaColors.Colorless
    1 -> ManaColors.of(card.colorIdentity[0])
    else -> ManaColors.Gold
}

private val ColorBuckets: List<Pair<String, Color>> = listOf(
    "W" to ManaColors.White, "U" to ManaColors.Blue, "B" to ManaColors.Black,
    "R" to ManaColors.Red, "G" to ManaColors.Green, "M" to ManaColors.Gold, "C" to ManaColors.Colorless,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckStats(summary: DeckSummary) {
    val c = MaterialTheme.colorScheme
    val spells = summary.deck.cards.filter { "Land" !in it.card.typeLine }
    val average = if (spells.isEmpty()) 0f
    else spells.sumOf { it.card.manaValue * it.quantity }.toFloat() / spells.sumOf { it.quantity }

    val format = summary.deck.format
    Row(Modifier.padding(top = 20.dp).fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(
            value = "${countUp(summary.total.toFloat()).roundToInt()}",
            of = "/${format.deckSize}",
            label = if (format == DeckFormat.Commander) "Cards" else "Cards · min ${format.deckSize}",
            container = c.secondaryContainer,
            content = c.onSecondaryContainer,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                Modifier.size(36.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(c.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_style_filled), null, tint = c.onSecondary, modifier = Modifier.size(18.dp))
            }
        }
        StatTile(
            value = "%.1f".format(countUp(average)),
            label = "Avg mana value",
            container = c.tertiaryContainer,
            content = c.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                Modifier.size(36.dp).clip(MaterialShapes.Clover4Leaf.toShape()).background(c.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_mana_c_glyph), null, tint = c.onTertiary, modifier = Modifier.size(22.dp))
            }
        }
    }
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DreamProgress(summary: DeckSummary) {
    val sc = statusColors(summary.kind)
    val progress = countUp(summary.progress)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = sc.container,
        contentColor = sc.onContainer,
        modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.displaySmallEmphasized)
                Column(Modifier.padding(start = 12.dp, bottom = 6.dp).weight(1f)) {
                    Text("${summary.owned} of ${cardCount(summary.total)} owned", style = MaterialTheme.typography.titleSmallEmphasized)
                    Text(
                        when {
                            summary.missing > 0 -> "${summary.missing} to go · ${formatPrice(summary.missingCost)}"
                            summary.isConcept -> "Buildable from your collection"
                            else -> "Ready to build"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = sc.onContainer.copy(alpha = 0.75f),
                    )
                }
                Box(
                    Modifier.padding(bottom = 6.dp).size(36.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(sc.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(summary.kind.icon(filled = true)), null, tint = sc.onAccent, modifier = Modifier.size(18.dp))
                }
            }
            LinearWavyProgressIndicator(
                progress = { progress },
                color = sc.accent,
                trackColor = sc.onContainer.copy(alpha = 0.15f),
                modifier = Modifier.padding(top = 14.dp).fillMaxWidth().height(14.dp),
            )
        }
    }
}
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatTile(
    value: String,
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier,
    of: String? = null,
    badge: @Composable () -> Unit,
) {
    Surface(shape = RoundedCornerShape(24.dp), color = container, contentColor = content, modifier = modifier.fillMaxHeight()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            badge()
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    buildAnnotatedString {
                        append(value)
                        if (of != null) withStyle(SpanStyle(color = content.copy(alpha = 0.55f))) { append(of) }
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                )
                Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f), maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ManaCurve(deck: Deck, onCardClick: (Card, String) -> Unit) {
    val spells = deck.cards.filter { "Land" !in it.card.typeLine }
    if (spells.isEmpty()) return
    val buckets = (0..7).map { mv -> spells.filter { it.card.manaValue.coerceAtMost(7) == mv } }
    val counts = buckets.map { b -> b.sumOf { it.quantity } }
    val max = counts.max().coerceAtLeast(1)
    val c = MaterialTheme.colorScheme
    var selected by rememberSaveable(deck.id) { mutableStateOf<Int?>(null) }

    val gate = LocalPlayEntrance.current
    val play = remember { gate.shouldPlay() }
    val reveal = remember { Animatable(if (play) 0f else 1f) }
    val rise = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!play) return@LaunchedEffect
        delay(150)
        launch { reveal.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
        rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
    }
    val pick = (0..7).map { mv ->
        animateFloatAsState(if (selected == mv) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec()).value
    }
    val measurer = rememberTextMeasurer()
    val countStyle = MaterialTheme.typography.labelMedium.copy(color = c.onSurfaceVariant)
    val pickedStyle = MaterialTheme.typography.labelLargeEmphasized.copy(color = c.onPrimary)

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = c.surfaceContainer,
        modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 20.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Mana curve", style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    "${cardCount(spells.sumOf { it.quantity })} without lands · tap a point",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            }

            Canvas(
                Modifier
                    .padding(top = 12.dp, start = 8.dp, end = 8.dp)
                    .fillMaxWidth()
                    .height(168.dp)
                    .pointerInput(counts) {
                        detectTapGestures { pos ->
                            val mv = (pos.x / (size.width / 8f)).toInt().coerceIn(0, 7)
                            selected = if (selected == mv || counts[mv] == 0) null else mv
                        }
                    },
            ) {
                val col = size.width / 8f
                val labelH = measurer.measure("0", countStyle).size.height
                val top = labelH + 14.dp.toPx()
                val bottom = size.height - 10.dp.toPx()
                val span = bottom - top
                fun x(mv: Float) = (mv + 0.5f) * col
                val points = counts.mapIndexed { mv, n -> Offset(x(mv.toFloat()), bottom - span * (n.toFloat() / max) * rise.value) }

                for (i in 0..3) {
                    val y = bottom - span * i / 3f
                    drawLine(c.outlineVariant.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                pick.forEachIndexed { mv, p ->
                    if (p > 0.01f) drawRoundRect(
                        c.primary.copy(alpha = 0.10f * p),
                        topLeft = Offset(mv * col + 4.dp.toPx(), 0f),
                        size = Size(col - 8.dp.toPx(), size.height),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                    )
                }

                val line = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) {
                        val a = points[i - 1]; val b = points[i]
                        val mid = (a.x + b.x) / 2f
                        cubicTo(mid, a.y, mid, b.y, b.x, b.y)
                    }
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(points.last().x, bottom)
                    lineTo(points.first().x, bottom)
                    close()
                }
                clipRect(right = size.width * reveal.value) {
                    drawPath(area, Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.45f), c.tertiary.copy(alpha = 0.05f)), startY = top, endY = bottom))
                    drawPath(
                        line,
                        Brush.horizontalGradient(listOf(c.tertiary, c.primary)),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                points.forEachIndexed { mv, p ->
                    val n = counts[mv]
                    val shown = (reveal.value * 8f - mv).coerceIn(0f, 1f)
                    if (n == 0) {
                        drawCircle(c.outlineVariant, radius = 3.dp.toPx() * shown, center = p)
                        return@forEachIndexed
                    }
                    val r = (6.dp.toPx() + 8.dp.toPx() * pick[mv]) * shown
                    drawCircle(c.surfaceContainer, radius = r + 3.dp.toPx() * shown, center = p)
                    drawCircle(c.primary, radius = r, center = p)
                    drawCircle(c.surfaceContainer, radius = (r - 3.dp.toPx()) * (1f - pick[mv]), center = p)
                    if (pick[mv] > 0.5f) {
                        val t = measurer.measure("$n", pickedStyle)
                        drawText(t, topLeft = Offset(p.x - t.size.width / 2f, p.y - t.size.height / 2f), alpha = (pick[mv] - 0.5f) * 2f)
                    } else {
                        val t = measurer.measure("$n", countStyle)
                        drawText(t, topLeft = Offset(p.x - t.size.width / 2f, p.y - r - 6.dp.toPx() - t.size.height), alpha = shown * (1f - pick[mv] * 2f).coerceIn(0f, 1f))
                    }
                }
            }

            Row(Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp).fillMaxWidth()) {
                (0..7).forEach { mv ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        ManaSymbol(
                            if (mv == 7) "7+" else "$mv",
                            size = 22.dp,
                            modifier = Modifier.graphicsLayer {
                                val s = 1f + 0.25f * pick[mv]
                                scaleX = s; scaleY = s
                                translationY = -4.dp.toPx() * pick[mv]
                            },
                        )
                    }
                }
            }

            val motion = MaterialTheme.motionScheme
            val fadeInSpec = motion.defaultEffectsSpec<Float>()
            val fadeOutSpec = motion.fastEffectsSpec<Float>()
            val sizeSpec = motion.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (fadeIn(fadeInSpec) + expandVertically(sizeSpec)).togetherWith(fadeOut(fadeOutSpec) + shrinkVertically(sizeSpec))
                },
                label = "curve-detail",
                modifier = Modifier.padding(top = 16.dp),
            ) { mv ->
                if (mv == null) {
                    Box(Modifier.padding(horizontal = 20.dp)) { ColorLegend(spells) }
                } else {
                    Column {
                        Text(
                            "${if (mv == 7) "7+" else "$mv"} mana · ${cardCount(counts[mv])}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.primary,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Row(
                            Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            buckets[mv].forEach { dc ->
                                val key = "curve-${deck.id}-${dc.card.id}"
                                CardImage(
                                    dc.card,
                                    elevation = 2.dp,
                                    modifier = Modifier
                                        .width(76.dp)
                                        .sharedCardElement(key)
                                        .clickable { onCardClick(dc.card, key) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorLegend(spells: List<DeckCard>) {
    val c = MaterialTheme.colorScheme
    val byColor = spells.groupBy { manaColorOf(it.card) }.mapValues { (_, l) -> l.sumOf { it.quantity } }
    val present = ColorBuckets.filter { (byColor[it.second] ?: 0) > 0 }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            present.forEach { (_, color) -> Box(Modifier.weight(byColor.getValue(color).toFloat()).fillMaxHeight().background(color)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            present.forEach { (symbol, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (symbol) {
                        "M" -> Box(Modifier.size(18.dp).clip(CircleShape).background(color))
                        "C" -> ManaSymbol("C", size = 18.dp)
                        else -> ManaSymbol(symbol, size = 18.dp)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("${byColor.getValue(color)}", style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterButtons(filter: CardFilter, counts: Map<CardFilter, Int>, onChange: (CardFilter) -> Unit) {
    val options = CardFilter.entries
    Row(
        Modifier.padding(top = 6.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { i, option ->
            ToggleButton(
                checked = filter == option,
                onCheckedChange = { onChange(option) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },

                contentPadding = ButtonDefaults.ContentPadding,
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) {
                Text("${option.label} ${counts[option] ?: 0}", maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyDeck(onAdd: () -> Unit, onScan: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(96.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(c.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_style), contentDescription = null, tint = c.onPrimaryContainer, modifier = Modifier.size(40.dp))
        }
        Text("No cards yet", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.padding(top = 20.dp))
        Text(
            "Search for cards or scan them in.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAdd) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add cards", modifier = Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(onClick = onScan) {
                Icon(painterResource(R.drawable.ic_document_scanner), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Scan", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DeckActionsSheet(
    summary: DeckSummary,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onEditTags: () -> Unit,
    onSetStatus: (DeckStatus) -> Unit,
    onShare: () -> Unit,
    onDuplicate: () -> Unit,
    onAddCards: () -> Unit,
    onScanCards: () -> Unit,
    onPickCommander: () -> Unit,
    onPickHeader: () -> Unit,
    onDelete: () -> Unit,
) {
    val deck = summary.deck
    val tags = DeckTags.of(deck.id)
    val kind = summary.kind
    val handOff = rememberSheetHandOff(onDismiss)
    ActionSheet(onDismiss, handOff.state) {
        ActionSheetHeader(deck.name, "${deck.format.label} · ${cardCount(summary.total)}") { m ->
            DeckCover(summary, m, elevation = 6.dp)
        }
        ActionSheetRow(0, 5, "Rename", null, R.drawable.ic_edit, MaterialShapes.Cookie9Sided, handOff.then(onRename), trailing = { ActionChevron() })
        ActionSheetRow(
            1, 5, "Tags", if (tags.isEmpty()) "None yet" else tags.joinToString(" · "), R.drawable.ic_label,
            MaterialShapes.Clover4Leaf, handOff.then(onEditTags), trailing = { ActionChevron() },
        )
        val next = DeckStatus.entries[(kind.ordinal + 1) % DeckStatus.entries.size]
        ActionSheetRow(
            2, 5, kind.label,
            when (kind) {
                DeckStatus.Built -> "Ready to play"
                DeckStatus.Concept -> if (summary.canBuild) "Buildable" else "${summary.missing} not owned"
                DeckStatus.Dream -> "Saving up"
            },
            kind.icon(filled = false),
            MaterialShapes.Sunny, { onSetStatus(next) },
            trailing = { DeckTypeButtons(kind, onSetStatus) },
        )
        ActionSheetRow(3, 5, "Share", null, R.drawable.ic_share, MaterialShapes.Pill, handOff.then(onShare))
        ActionSheetRow(4, 5, "Duplicate", null, R.drawable.ic_content_copy, MaterialShapes.Cookie6Sided, handOff.then(onDuplicate))
        Spacer(Modifier.height(12.dp))
        val commanderFormat = deck.format == DeckFormat.Commander
        val addCount = if (commanderFormat) 4 else 3
        ActionSheetRow(
            0, addCount, "Add cards", "Search for cards to put in", R.drawable.ic_add,
            MaterialShapes.Clover8Leaf, handOff.then(onAddCards), trailing = { ActionChevron() },
        )
        ActionSheetRow(
            1, addCount, "Scan cards", "Add cards to this deck by scanning them", R.drawable.ic_document_scanner,
            MaterialShapes.Square, handOff.then(onScanCards), trailing = { ActionChevron() },
        )
        ActionSheetRow(
            2, addCount, "Header cards", headerSummary(deck), R.drawable.ic_image,
            MaterialShapes.Cookie7Sided, handOff.then(onPickHeader), trailing = { ActionChevron() },
        )
        if (commanderFormat) ActionSheetRow(
            3, addCount, "Commander", deck.commander?.name ?: "Not chosen yet", R.drawable.ic_crown,
            MaterialShapes.Gem, handOff.then(onPickCommander), trailing = { ActionChevron() },
        )
        Spacer(Modifier.height(12.dp))
        ActionSheetRow(0, 1, "Delete deck", null, R.drawable.ic_delete, MaterialShapes.Cookie4Sided, handOff.then(onDelete), danger = true)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckTypeButtons(kind: DeckStatus, onSetStatus: (DeckStatus) -> Unit) {
    val types = DeckStatus.entries
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        types.forEachIndexed { i, s ->
            val colors = statusColors(s)
            ToggleButton(
                checked = kind == s,
                onCheckedChange = { onSetStatus(s) },
                colors = ToggleButtonDefaults.colors(
                    checkedContainerColor = colors.accent,
                    checkedContentColor = colors.onAccent,
                ),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 44.dp, height = 40.dp).semantics { role = Role.RadioButton; contentDescription = s.label },
            ) {
                Icon(painterResource(s.icon(filled = kind == s)), contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_edit), contentDescription = null) },
        title = { Text("Rename deck") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                singleLine = true,
                label = { Text("Name") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onRename(name) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onRename(name) }, enabled = name.isNotBlank() && name.trim() != current) { Text("Rename") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DeleteDialog(name: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
        title = { Text("Delete $name?") },
        text = { Text("The deck and its tags will be removed. The cards stay in your collection.") },
        confirmButton = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun shareDeck(context: Context, deck: Deck) {
    val list = buildString {
        appendLine("${deck.name} (${deck.format.label})")
        appendLine()
        deck.cards.forEach { appendLine("${it.quantity} ${it.card.name}") }
    }.trimEnd()
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, deck.name)
        putExtra(Intent.EXTRA_TEXT, list)
    }
    context.startActivity(Intent.createChooser(send, "Share ${deck.name}"))
}

@Preview(showBackground = true)
@Composable
private fun DeckPreview() {
    MTGTheme(dynamicColor = false) {
        DeckScreen(
            summary = summarize(PreviewData.deck) { if (it == PreviewData.creature.id) 2 else 1 },
            ownedQuantity = { if (it == PreviewData.creature.id) 2 else 1 },
            onBack = {},
            onCardClick = { _, _ -> },
        )
    }
}

internal fun Card.canBeCommander() = "Legendary" in typeLine && "Creature" in typeLine

internal fun commanderOf(deck: Deck): Card? {
    if (deck.format != DeckFormat.Commander) return null
    return deck.commander
        ?: deck.cover?.takeIf { it.canBeCommander() }
        ?: deck.cards.firstOrNull { it.card.canBeCommander() }?.card
}

private fun headerSummary(deck: Deck): String =
    if (deck.fanLeft == null && deck.fanRight == null) "Chosen for you" else "Picked by you"
