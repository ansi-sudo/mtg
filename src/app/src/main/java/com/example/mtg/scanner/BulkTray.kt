package com.example.mtg.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.settings.SwipeAction
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.FoilSheen
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.decks.segmentShape
import kotlinx.coroutines.launch

private val HandleHeight = 48.dp
private val HeaderHeight = 68.dp
private const val SHEET_HEIGHT_FRACTION = 0.75f
private const val FINISH_FADE_MILLIS = 200
private val FoilInk = Color(0xFF231A3B)
private val FoilTagColors = listOf(Color(0xFFFF7A8A), Color(0xFFFFB347), Color(0xFFFFE45C), Color(0xFF5EE0A0), Color(0xFF6FB7FF), Color(0xFFD38BFF))

private enum class TraySort(val label: String) { Newest("Newest"), Price("Price"), Name("Name") }

private enum class TrayFilter { All, Foil, Check }

private class ScannedGroup(val entries: List<SessionEntry>) {
    val card = entries.first().card
    val foils = entries.filter { it.foil }.sumOf { it.quantity }
    val nonFoils = entries.filterNot { it.foil }.sumOf { it.quantity }
    val needsCheck = entries.any { !it.exactPrinting }
    val value: Double? =
        if (entries.all { it.unitPrice == null }) null else entries.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
    val keys: Set<String> get() = entries.map { it.key }.toSet()

    fun removeOneKey(): String = entries.firstOrNull { !it.foil }?.key ?: entries.first().key

    fun toggleKey(): String = entries.firstOrNull { it.foil }?.key ?: entries.first().key
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BulkTrayHost(
    state: ScannerUiState,
    viewModel: ScannerViewModel,
    onAddTestCards: (() -> Unit)?,
    content: @Composable (peekHeight: Dp) -> Unit,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val peekHeight = HandleHeight + HeaderHeight + bottomInset
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheet = scaffoldState.bottomSheetState
    val scope = rememberCoroutineScope()
    val open = sheet.targetValue == SheetValue.Expanded
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var committing by rememberSaveable { mutableStateOf(false) }
    val reviewing = open || editingId != null || committing

    LaunchedEffect(state.choices.isNotEmpty()) { if (state.choices.isNotEmpty()) sheet.partialExpand() }
    LaunchedEffect(reviewing) { viewModel.setReviewing(reviewing) }
    DisposableEffect(viewModel) { onDispose { viewModel.setReviewing(false) } }
    val hidden = state.session.isEmpty() && onAddTestCards == null
    LaunchedEffect(hidden) { if (hidden) sheet.partialExpand() }
    BackHandler(enabled = open) { scope.launch { sheet.partialExpand() } }

    fun snackbar(message: String, onUndo: (() -> Unit)? = null) {
        scope.launch {
            val host = scaffoldState.snackbarHostState
            host.currentSnackbarData?.dismiss()
            val result = host.showSnackbar(
                message = message,
                actionLabel = if (onUndo != null) "Undo" else null,
                duration = if (onUndo != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo?.invoke()
        }
    }

    fun remove(keys: Set<String>) {
        val removed = viewModel.remove(keys)
        val name = removed.firstOrNull()?.value?.card?.frontName ?: return
        snackbar("Removed $name") { viewModel.restore(removed) }
    }

    fun swipe(group: ScannedGroup, action: SwipeAction): Boolean {
        val name = group.card.frontName
        when (action) {
            SwipeAction.SwitchFinish -> viewModel.switchFinish(group.toggleKey(), all = false)
            SwipeAction.AddOne -> viewModel.changeQuantity(group.removeOneKey(), 1)
            SwipeAction.RemoveOne -> {
                if (group.foils + group.nonFoils == 1) return swipe(group, SwipeAction.RemoveAll)
                val removed = viewModel.removeOne(group.removeOneKey())
                snackbar("Removed one $name") { viewModel.restore(removed) }
            }
            SwipeAction.RemoveAll -> {
                remove(group.keys)
                return false
            }
            SwipeAction.Nothing -> {}
        }
        return true
    }

    fun clear() {
        val count = state.cardCount
        viewModel.discardSession()
        scope.launch { sheet.partialExpand() }
        snackbar("Cleared ${cardsLabel(count)}", viewModel::undoDiscard)
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = if (hidden) 0.dp else peekHeight,
        sheetShadowElevation = if (hidden) 0.dp else BottomSheetDefaults.Elevation,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        containerColor = Color.Transparent,
        sheetDragHandle = { BottomSheetDefaults.DragHandle() },
        sheetContent = {
            val sheetHeight = with(LocalDensity.current) {
                (LocalWindowInfo.current.containerSize.height * SHEET_HEIGHT_FRACTION).toDp()
            }
            val bodyAlpha by animateFloatAsState(if (open) 1f else 0f, label = "body")
            Column(Modifier.fillMaxWidth().height(sheetHeight)) {
                TrayHeader(
                    state = state,
                    onExpand = { scope.launch { sheet.expand() } },
                    onAdd = { committing = true },
                    onClear = ::clear,
                )
                Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { alpha = bodyAlpha }) {
                    if (state.session.isEmpty()) {
                        EmptyTray(onAddTestCards, Modifier.padding(bottom = bottomInset))
                    } else {
                        TrayBody(
                            session = state.session,
                            bottomInset = bottomInset,
                            onOpen = { editingId = it.card.id },
                            onSwipe = ::swipe,
                        )
                    }
                }
            }
        },
    ) { content(peekHeight) }

    val editing = state.session.filter { it.card.id == editingId }
    if (editing.isNotEmpty()) {
        ScannedCardSheet(
            entries = editing,
            onSetQuantity = { foil, quantity -> viewModel.setQuantity(editing.first().card.id, foil, quantity) },
            onConfirm = { viewModel.confirmPrinting(editing.first().card.id) },
            onRemove = {
                editingId = null
                remove(editing.map { it.key }.toSet())
            },
            onDismiss = { editingId = null },
        )
    } else if (editingId != null) {
        LaunchedEffect(editingId) { editingId = null }
    }

    if (committing && state.session.isNotEmpty()) {
        BulkCommitSheet(
            state = state,
            onDismiss = { committing = false },
            onCommit = { placeId ->
                committing = false
                val message = commitToPlace(state, placeId)
                viewModel.clearSession()
                scope.launch { sheet.partialExpand() }
                snackbar(message)
            },
        )
    }
}

internal fun cardsLabel(count: Int) = if (count == 1) "1 card" else "$count cards"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrayHeader(state: ScannerUiState, onExpand: () -> Unit, onAdd: () -> Unit, onClear: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val empty = state.session.isEmpty()
    Surface(onClick = onExpand, color = Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().height(HeaderHeight).padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                if (empty) {
                    Text("No cards yet", style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
                    Text("Put a card in the frame", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, maxLines = 1)
                } else {
                    Row {
                        RollingNumber(state.cardCount, MaterialTheme.typography.titleLargeEmphasized, Modifier.alignByBaseline().clipToBounds())
                        Text(
                            if (state.cardCount == 1) " card" else " cards",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                    Text(
                        formatPrice(state.totalValue),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.primary,
                        maxLines = 1,
                    )
                }
            }
            if (!empty) {
                Button(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Add")
                }
                OverflowMenu(state.cardCount, onClear)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OverflowMenu(cardCount: Int, onClear: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, shapes = IconButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "More options")
        }
        DropdownMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShapes(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onClear()
                    },
                    text = { Text("Clear list") },
                    shape = MenuDefaults.itemShape(0, 1).shape,
                    supportingText = { Text(cardsLabel(cardCount)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
                    colors = MenuDefaults.itemColors(),
                )
            }
        }
    }
}

@Composable
private fun TrayBody(
    session: List<SessionEntry>,
    bottomInset: Dp,
    onOpen: (ScannedGroup) -> Unit,
    onSwipe: (ScannedGroup, SwipeAction) -> Boolean,
) {
    var sort by rememberSaveable { mutableStateOf(TraySort.Newest) }
    var filter by rememberSaveable { mutableStateOf(TrayFilter.All) }
    val groups = session.groupBy { it.card.id }.values.map(::ScannedGroup)
    val foils = groups.sumOf { it.foils }
    val toCheck = groups.count { it.needsCheck }
    val active = when {
        filter == TrayFilter.Foil && foils == 0 -> TrayFilter.All
        filter == TrayFilter.Check && toCheck == 0 -> TrayFilter.All
        else -> filter
    }
    val filtered = when (active) {
        TrayFilter.All -> groups
        TrayFilter.Foil -> groups.filter { it.foils > 0 }
        TrayFilter.Check -> groups.filter { it.needsCheck }
    }
    val visible = when (sort) {
        TraySort.Newest -> filtered
        TraySort.Price -> filtered.sortedByDescending { it.value ?: 0.0 }
        TraySort.Name -> filtered.sortedBy { it.card.frontName }
    }
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.canScrollBackward } }
    LaunchedEffect(session.first().key, sort, active) {
        if (list.firstVisibleItemIndex <= 1) list.scrollToItem(0)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SortChip(sort) { sort = it }
            if (foils > 0) {
                TrayFilterChip("Foil · $foils", active == TrayFilter.Foil) {
                    filter = if (active == TrayFilter.Foil) TrayFilter.All else TrayFilter.Foil
                }
            }
            if (toCheck > 0) {
                TrayFilterChip("Check set · $toCheck", active == TrayFilter.Check) {
                    filter = if (active == TrayFilter.Check) TrayFilter.All else TrayFilter.Check
                }
            }
        }
        HorizontalDivider(color = if (scrolled) MaterialTheme.colorScheme.outlineVariant else Color.Transparent)
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(visible, key = { _, group -> group.card.id }) { index, group ->
                SwipeableCardRow(
                    group = group,
                    shape = segmentShape(index, visible.size),
                    onOpen = { onOpen(group) },
                    onSwipe = { onSwipe(group, it) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SortChip(sort: TraySort, onSort: (TraySort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(sort.label) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_sort), contentDescription = "Sort by", Modifier.size(18.dp)) },
            trailingIcon = { Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, Modifier.size(18.dp)) },
        )
        DropdownMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShapes(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                TraySort.entries.forEachIndexed { index, option ->
                    SelectableDropdownMenuItem(
                        selected = option == sort,
                        onClick = {
                            expanded = false
                            onSort(option)
                        },
                        text = { Text(option.label) },
                        shapes = MenuDefaults.itemShape(index, TraySort.entries.size),
                        selectedLeadingIcon = { Icon(painterResource(R.drawable.ic_check), contentDescription = null) },
                        colors = MenuDefaults.selectableItemColors(
                            containerColor = Color.Transparent,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(18.dp)) }
        } else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableCardRow(
    group: ScannedGroup,
    shape: Shape,
    onOpen: () -> Unit,
    onSwipe: (SwipeAction) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val swipe = rememberSwipeToDismissBoxState()
    val haptics = LocalHapticFeedback.current
    val right = ScanSettings.swipeRight
    val left = ScanSettings.swipeLeft
    val act by rememberUpdatedState(onSwipe)
    LaunchedEffect(swipe) {
        swipe.snapTo(SwipeToDismissBoxValue.Settled)
        snapshotFlow { swipe.settledValue }.collect { direction ->
            val action = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> ScanSettings.swipeRight
                SwipeToDismissBoxValue.EndToStart -> ScanSettings.swipeLeft
                SwipeToDismissBoxValue.Settled -> return@collect
            }
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            if (act(action)) swipe.reset()
        }
    }
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier,
        enableDismissFromStartToEnd = right != SwipeAction.Nothing,
        enableDismissFromEndToStart = left != SwipeAction.Nothing,
        backgroundContent = {
            when (swipe.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> SwipeBackground(right, group, shape, Alignment.CenterStart)
                SwipeToDismissBoxValue.EndToStart -> SwipeBackground(left, group, shape, Alignment.CenterEnd)
                SwipeToDismissBoxValue.Settled -> {}
            }
        },
    ) {
        ScannedCardRow(group, shape, onOpen)
    }
}

@Composable
private fun SwipeBackground(action: SwipeAction, group: ScannedGroup, shape: Shape, alignment: Alignment) {
    val c = MaterialTheme.colorScheme
    val lastCopy = group.foils + group.nonFoils == 1
    when (action) {
        SwipeAction.SwitchFinish -> SwitchFinishBackground(group.foils == 0, shape, alignment)
        SwipeAction.AddOne -> IconBackground(R.drawable.ic_add, "Add a copy", c.primaryContainer, c.onPrimaryContainer, shape, alignment)
        SwipeAction.RemoveOne -> IconBackground(
            if (lastCopy) R.drawable.ic_delete else R.drawable.ic_remove,
            if (lastCopy) "Remove" else "Remove one",
            c.errorContainer,
            c.onErrorContainer,
            shape,
            alignment,
        )
        SwipeAction.RemoveAll -> IconBackground(R.drawable.ic_delete, "Remove", c.errorContainer, c.onErrorContainer, shape, alignment)
        SwipeAction.Nothing -> {}
    }
}

@Composable
private fun IconBackground(icon: Int, label: String, container: Color, content: Color, shape: Shape, alignment: Alignment) {
    Box(
        Modifier.fillMaxSize().clip(shape).background(container).padding(horizontal = 24.dp),
        contentAlignment = alignment,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val iconFirst = alignment == Alignment.CenterStart
            if (iconFirst) Icon(painterResource(icon), contentDescription = null, tint = content)
            Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
            if (!iconFirst) Icon(painterResource(icon), contentDescription = null, tint = content)
        }
    }
}

@Composable
private fun SwitchFinishBackground(toFoil: Boolean, shape: Shape, alignment: Alignment) {
    val c = MaterialTheme.colorScheme
    val spec = tween<Color>(FINISH_FADE_MILLIS)
    val container by animateColorAsState(if (toFoil) c.tertiaryContainer else c.secondaryContainer, spec, label = "container")
    val content by animateColorAsState(if (toFoil) c.onTertiaryContainer else c.onSecondaryContainer, spec, label = "content")
    Box(
        Modifier.fillMaxSize().clip(shape).background(container).padding(horizontal = 24.dp),
        contentAlignment = alignment,
    ) {
        AnimatedContent(
            targetState = toFoil,
            transitionSpec = {
                val from = if (targetState) -1 else 1
                (slideInVertically(tween(FINISH_FADE_MILLIS)) { it * from } + fadeIn(tween(FINISH_FADE_MILLIS))) togetherWith
                    (slideOutVertically(tween(FINISH_FADE_MILLIS)) { -it * from } + fadeOut(tween(FINISH_FADE_MILLIS))) using
                    SizeTransform(clip = false)
            },
            label = "finish",
        ) { foil ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(if (foil) R.drawable.ic_auto_awesome else R.drawable.ic_style), contentDescription = null, tint = content)
                Text(if (foil) "Make one foil" else "Make one non-foil", style = MaterialTheme.typography.labelLarge, color = content)
            }
        }
    }
}

@Composable
private fun ScannedCardRow(group: ScannedGroup, shape: Shape, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val card = group.card
    Surface(onClick = onClick, shape = shape, color = c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 80.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScannedArt(group)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.frontName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${card.setCode.uppercase()} #${card.collectorNumber}" +
                            if (card.lang == "en") "" else " ${card.lang.uppercase()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (group.nonFoils > 0) FinishBadge(foil = false, count = group.nonFoils)
                    if (group.foils > 0) FinishBadge(foil = true, count = group.foils)
                    if (group.needsCheck) {
                        Icon(
                            painterResource(R.drawable.ic_info),
                            contentDescription = "Check set",
                            tint = c.error,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Text(
                group.value?.let { formatPrice(it) } ?: "—",
                style = MaterialTheme.typography.titleSmall,
                color = if (group.value == null) c.onSurfaceVariant else c.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FinishBadge(foil: Boolean, count: Int) {
    val c = MaterialTheme.colorScheme
    val content = if (foil) FoilInk else c.onPrimaryContainer
    val fill = if (foil) Brush.linearGradient(FoilTagColors) else SolidColor(c.primaryContainer)
    val description = "$count ${if (foil) "foil" else "non-foil"}"
    Row(
        Modifier
            .height(20.dp)
            .background(fill, RoundedCornerShape(6.dp))
            .padding(start = 4.dp, end = 6.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            painterResource(if (foil) R.drawable.ic_auto_awesome else R.drawable.ic_style_filled),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(12.dp),
        )
        Text("$count", style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
    }
}

@Composable
private fun ScannedArt(group: ScannedGroup) {
    Box(Modifier.width(72.dp).aspectRatio(626f / 457f).clip(RoundedCornerShape(8.dp))) {
        CardArt(group.card.card, Modifier.fillMaxSize())
        if (group.foils > 0) FoilSheen(Modifier.fillMaxSize())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyTray(onAddTestCards: (() -> Unit)?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(72.dp).background(c.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_document_scanner),
                contentDescription = null,
                tint = c.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("Nothing scanned yet", style = MaterialTheme.typography.titleMediumEmphasized)
        Text("Cards you scan show up here.", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        if (onAddTestCards != null) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onAddTestCards) { Text("Add test cards") }
        }
    }
}
