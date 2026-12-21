package com.example.mtg.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.decks.segmentShape
import kotlinx.coroutines.launch

private val TrayHandleHeight = 48.dp
private val TrayListMaxHeight = 520.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BulkTrayHost(
    state: ScannerUiState,
    onChangeQuantity: (key: String, delta: Int) -> Unit,
    onSwitchFinish: (key: String, all: Boolean) -> Unit,
    onAddTestCards: (() -> Unit)?,
    content: @Composable (peekHeight: Dp) -> Unit,
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val peekHeight = TrayHandleHeight + bottomInset
    val scaffoldState = rememberBottomSheetScaffoldState()
    val sheet = scaffoldState.bottomSheetState
    val scope = rememberCoroutineScope()
    val open = sheet.targetValue == SheetValue.Expanded
    val choosing = state.choices.isNotEmpty()

    LaunchedEffect(choosing) { if (choosing) sheet.partialExpand() }
    BackHandler(enabled = open) { scope.launch { sheet.partialExpand() } }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = peekHeight,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        containerColor = Color.Transparent,
        sheetDragHandle = null,
        sheetContent = {
            TrayHandle(open = open, onToggle = { scope.launch { if (open) sheet.partialExpand() else sheet.expand() } })
            if (state.session.isEmpty()) {
                EmptyBulkTray(onAddTestCards, Modifier.padding(bottom = bottomInset))
            } else {
                ScannedCards(state.session, onChangeQuantity, onSwitchFinish, bottomInset)
            }
        },
    ) { content(peekHeight) }
}

@Composable
private fun TrayHandle(open: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = if (open) "Close the list" else "Show the list", onClick = onToggle)
            .semantics { contentDescription = "Scanned cards" }
            .height(TrayHandleHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 4.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), CircleShape),
        )
    }
}

@Composable
private fun ScannedCards(
    session: List<SessionEntry>,
    onChangeQuantity: (key: String, delta: Int) -> Unit,
    onSwitchFinish: (key: String, all: Boolean) -> Unit,
    bottomInset: Dp,
) {
    val list = rememberLazyListState()
    LaunchedEffect(session.first().key) {
        if (list.firstVisibleItemIndex <= 1) list.animateScrollToItem(0)
    }
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxWidth().heightIn(max = TrayListMaxHeight),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(session, key = { _, entry -> entry.key }) { index, entry ->
            ScannedCardRow(
                entry = entry,
                shape = segmentShape(index, session.size),
                onChangeQuantity = { onChangeQuantity(entry.key, it) },
                onSwitchFinish = { all -> onSwitchFinish(entry.key, all) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScannedCardRow(
    entry: SessionEntry,
    shape: Shape,
    onChangeQuantity: (Int) -> Unit,
    onSwitchFinish: (all: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val card = entry.card
    Surface(shape = shape, color = c.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardImage(card.card, foil = entry.foil, modifier = Modifier.width(56.dp))
            Column(Modifier.weight(1f)) {
                Text(card.frontName, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${card.setCode.uppercase()} · #${card.collectorNumber} · ${card.lang.uppercase()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FinishPill(entry.foil, onSwitchFinish)
                    if (!entry.exactPrinting) CheckPill()
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    entry.unitPrice?.let { formatPrice(it * entry.quantity) } ?: "No price",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.unitPrice == null) c.onSurfaceVariant else c.primary,
                    maxLines = 1,
                )
                QuantityButtons(entry.quantity, onChangeQuantity)
            }
        }
    }
}

@Composable
private fun FinishPill(foil: Boolean, onSwitch: (all: Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val content = if (foil) c.onTertiaryContainer else c.onSecondaryContainer
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (foil) c.tertiaryContainer else c.secondaryContainer)
            .combinedClickable(
                onClickLabel = if (foil) "Move one to non-foil" else "Move one to foil",
                onLongClickLabel = if (foil) "Move all to non-foil" else "Move all to foil",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwitch(true)
                },
                onClick = { onSwitch(false) },
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painterResource(if (foil) R.drawable.ic_auto_awesome else R.drawable.ic_style_filled),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(14.dp),
        )
        Text(if (foil) "Foil" else "Non-foil", style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

@Composable
private fun CheckPill() {
    val c = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = c.errorContainer, contentColor = c.onErrorContainer) {
        Text(
            "Check set",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun QuantityButtons(quantity: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onChange(-1) }, modifier = Modifier.size(36.dp)) {
            Icon(
                painterResource(if (quantity == 1) R.drawable.ic_delete else R.drawable.ic_remove),
                contentDescription = if (quantity == 1) "Remove" else "One less",
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            "$quantity",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(32.dp),
        )
        FilledTonalIconButton(onClick = { onChange(1) }, modifier = Modifier.size(36.dp)) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "One more", modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EmptyBulkTray(onAddTestCards: (() -> Unit)?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = c.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Cards you scan show up here.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        if (onAddTestCards != null) TextButton(onClick = onAddTestCards) { Text("Add test cards") }
    }
}
