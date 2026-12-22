package com.example.mtg.scanner

import com.example.mtg.ui.components.turnedSideways
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.mtg.R
import com.example.mtg.ui.components.formatPrice

internal val FoilColors = listOf(
    Color(0xFFFF9AA2), Color(0xFFFFDAC1), Color(0xFFE2F0CB),
    Color(0xFFB5EAD7), Color(0xFFC7CEEA), Color(0xFFF1C6E7),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SessionSheet(
    state: ScannerUiState,
    destination: String?,
    onChangeQuantity: (key: String, delta: Int) -> Unit,
    onSwitchFinish: (key: String, all: Boolean) -> Unit,
    onClear: () -> Unit,
    onAddToCollection: () -> Unit,
    onAddTestCards: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
            .animateContentSize(),
    ) {
        TrayHeader(
            state = state,
            destination = destination,
            onClear = onClear,
            onAddToCollection = onAddToCollection,
            onAddTestCards = onAddTestCards,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        if (state.session.isEmpty()) {
            EmptyTray()
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (foil in listOf(false, true)) {
                    val entries = state.session.filter { it.foil == foil }
                    if (entries.isEmpty()) continue
                    item(key = "header-$foil") {
                        SectionHeader(foil = foil, entries = entries, modifier = Modifier.animateItem())
                    }
                    items(entries, key = { it.key }) { entry ->
                        SessionRow(
                            entry = entry,
                            onChangeQuantity = { onChangeQuantity(entry.key, it) },
                            onSwitchFinish = { all -> onSwitchFinish(entry.key, all) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrayHeader(
    state: ScannerUiState,
    destination: String?,
    onClear: () -> Unit,
    onAddToCollection: () -> Unit,
    onAddTestCards: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val empty = state.session.isEmpty()
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row {
                RollingNumber(
                    value = state.cardCount,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    if (state.cardCount == 1) " card" else " cards",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            val message = scanMessage(state)
            val hint = when {
                message != null -> message
                !empty -> null
                destination != null -> "Scanning into $destination"
                else -> "Scanned cards wait here until you add them"
            }
            if (hint == null) {
                TrayFacts(state)
            } else {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (empty && onAddTestCards != null) {
            TextButton(onClick = onAddTestCards) { Text("Add test cards") }
        }
        if (!empty) {
            IconButton(onClick = onClear) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = "Clear tray",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = onAddToCollection,
                contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add ${state.cardCount}")
            }
        }
    }
}

@Composable
private fun TrayFacts(state: ScannerUiState) {
    val foilCount = state.session.filter { it.foil }.sumOf { it.quantity }
    val toCheck = state.session.count { !it.exactPrinting }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val dot = @Composable { Text(" · ", style = MaterialTheme.typography.labelLarge, color = muted) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            formatPrice(state.totalValue),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
        if (foilCount > 0) {
            dot()
            Box(
                Modifier.size(10.dp).clip(CircleShape).background(Brush.linearGradient(FoilColors)),
            )
            Spacer(Modifier.width(4.dp))
            Text("$foilCount foil", style = MaterialTheme.typography.labelLarge, color = muted, maxLines = 1)
        }
        if (toCheck > 0) {
            dot()
            Text(
                "$toCheck to check",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun RollingNumber(value: Int, style: TextStyle, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                (slideOutVertically { if (up) -it else it } + fadeOut()) using
                SizeTransform(clip = false)
        },
        label = "count",
        modifier = modifier,
    ) { n ->
        Text("$n", style = style)
    }
}

@Composable
private fun SectionHeader(foil: Boolean, entries: List<SessionEntry>, modifier: Modifier = Modifier) {
    val count = entries.sumOf { it.quantity }
    val value = entries.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (foil) {
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(Brush.linearGradient(FoilColors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_auto_awesome),
                    contentDescription = null,
                    tint = Color(0xFF3A3150),
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (foil) "Foil" else "Non-foil",
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = " · $count card${if (count == 1) "" else "s"}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatPrice(value),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyTray() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_document_scanner),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(Modifier.weight(1f)) {
                Text("Hold a card inside the frame", style = MaterialTheme.typography.titleSmall)
                Text(
                    "It's added automatically, with a buzz. Turn on Foil first when scanning foils.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SessionRow(
    entry: SessionEntry,
    onChangeQuantity: (Int) -> Unit,
    onSwitchFinish: (all: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = entry.card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.width(52.dp).heightIn(min = 72.dp).clip(RoundedCornerShape(4.dp))) {
                AsyncImage(
                    model = card.imageSmall,
                    contentDescription = card.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(52.dp)
                        .heightIn(min = 72.dp, max = 72.dp)
                        .turnedSideways(card.card.sideways)
                        .clip(RoundedCornerShape(3.dp)),
                )
                if (entry.foil) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .turnedSideways(card.card.sideways)
                            .background(Brush.linearGradient(FoilColors.map { it.copy(alpha = 0.35f) })),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.frontName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${card.setCode.uppercase()} · #${card.collectorNumber} · ${card.lang.uppercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    FinishChip(foil = entry.foil, onSwitch = onSwitchFinish)
                    if (!entry.exactPrinting) {
                        Text(
                            "Check set",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = entry.unitPrice?.let { formatPrice(it * entry.quantity) } ?: "No price",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (entry.unitPrice == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                QuantityStepper(entry.quantity, onChangeQuantity)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinishChip(foil: Boolean, onSwitch: (all: Boolean) -> Unit) {
    val shape = CircleShape
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .clip(shape)
            .then(
                if (foil) Modifier.background(Brush.horizontalGradient(FoilColors), shape)
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            )
            .combinedClickable(
                onClickLabel = if (foil) "Move one to non-foil" else "Move one to foil",
                onLongClickLabel = if (foil) "Move all to non-foil" else "Move all to foil",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwitch(true)
                },
                onClick = { onSwitch(false) },
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (foil) {
            Icon(
                painterResource(R.drawable.ic_auto_awesome),
                contentDescription = null,
                tint = Color(0xFF3A3150),
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            if (foil) "Foil" else "Non-foil",
            style = MaterialTheme.typography.labelMedium,
            color = if (foil) Color(0xFF3A3150) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(-1) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    painterResource(if (quantity == 1) R.drawable.ic_delete else R.drawable.ic_remove),
                    contentDescription = if (quantity == 1) "Remove" else "One less",
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                "$quantity",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            IconButton(onClick = { onChange(+1) }, modifier = Modifier.size(32.dp)) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "One more", modifier = Modifier.size(16.dp))
            }
        }
    }
}

private fun scanMessage(state: ScannerUiState): String? {
    val choice = state.choices.firstOrNull()
    if (choice != null) return "Which ${choice.cards.first().frontName} is it?"
    return when (val status = state.status) {
        ScanStatus.Searching, is ScanStatus.Found -> null
        ScanStatus.CutOff -> "Get the whole card in the frame"
        ScanStatus.Waiting -> "Waiting for internet"
        ScanStatus.Captured -> "Got it. Next card"
        is ScanStatus.Added -> "Added ${status.card.frontName}"
        is ScanStatus.Missed -> "Couldn't place ${status.name ?: "that card"}. Try it again"
        is ScanStatus.Error -> status.message
    }
}
