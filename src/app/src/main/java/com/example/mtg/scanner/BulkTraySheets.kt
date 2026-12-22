package com.example.mtg.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Finish
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.ui.card.LastPlace
import com.example.mtg.ui.card.PlacePicker
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.decks.segmentShape
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScannedCardSheet(
    entries: List<SessionEntry>,
    onSetQuantity: (foil: Boolean, quantity: Int) -> Unit,
    onConfirm: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val card = entries.first().card
    val total = entries.sumOf { it.quantity }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val removeSmoothly: () -> Unit = {
        scope.launch {
            sheet.hide()
            onRemove()
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            ActionSheetHeader(card.frontName, "${card.setName} · #${card.collectorNumber} · ${card.lang.uppercase()}") { m ->
                CardImage(card.card, m, foil = entries.all { it.foil }, elevation = 6.dp)
            }
            if (entries.any { !it.exactPrinting }) CheckPrintingBanner(onConfirm)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(Finish.NonFoil, Finish.Foil).forEachIndexed { index, finish ->
                    val foil = finish == Finish.Foil
                    val quantity = entries.firstOrNull { it.foil == foil }?.quantity ?: 0
                    Surface(
                        shape = segmentShape(index, 2),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(finish.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    formatPriceOrDash(card.card.price(finish)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            CopyStepper(
                                quantity = quantity,
                                removesCard = quantity == 1 && total == 1,
                                onChange = { onSetQuantity(foil, it) },
                                onRemove = removeSmoothly,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyStepper(quantity: Int, removesCard: Boolean, onChange: (Int) -> Unit, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LessButton(removesCard, enabled = quantity > 0) { if (removesCard) onRemove() else onChange(quantity - 1) }
        Text("$quantity", style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
        FilledTonalIconButton(onClick = { onChange(quantity + 1) }) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "More")
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LessButton(removes: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (removes) c.errorContainer else c.secondaryContainer,
        motion.defaultEffectsSpec(),
        label = "container",
    )
    val content by animateColorAsState(
        if (removes) c.onErrorContainer else c.onSecondaryContainer,
        motion.defaultEffectsSpec(),
        label = "content",
    )
    val corner by animateDpAsState(if (removes) 12.dp else 20.dp, motion.defaultSpatialSpec(), label = "corner")
    val wiggle = remember { Animatable(0f) }
    var removedBefore by remember { mutableStateOf(removes) }
    LaunchedEffect(removes) {
        val appeared = removes && !removedBefore
        removedBefore = removes
        if (appeared) {
            for (angle in listOf(-18f, 14f, -9f, 5f, 0f)) wiggle.animateTo(angle, tween(70))
        } else {
            wiggle.snapTo(0f)
        }
    }
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, contentColor = content),
    ) {
        AnimatedContent(
            targetState = removes,
            transitionSpec = {
                (scaleIn(motion.defaultSpatialSpec()) + fadeIn()) togetherWith (scaleOut() + fadeOut())
            },
            label = "less",
        ) { bin ->
            Icon(
                painterResource(if (bin) R.drawable.ic_delete else R.drawable.ic_remove),
                contentDescription = if (bin) "Remove card" else "Fewer",
                modifier = Modifier.graphicsLayer { rotationZ = if (bin) wiggle.value else 0f },
            )
        }
    }
}

@Composable
private fun CheckPrintingBanner(onConfirm: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = c.errorContainer,
        contentColor = c.onErrorContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Check that this is the right set.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onConfirm) { Text("It's right", color = c.onErrorContainer) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BulkCommitSheet(state: ScannerUiState, onDismiss: () -> Unit, onCommit: (placeId: String) -> Unit) {
    var placeId by remember { mutableStateOf(LastPlace.validId()) }
    ActionSheet(onDismiss) {
        Text("Add ${cardsLabel(state.cardCount)}", style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            "${formatPrice(state.totalValue)} on ${PriceSettings.market.label}. Added as near mint, with foils as marked.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        PlacePicker(selected = placeId, onSelect = { placeId = it })
        Spacer(Modifier.height(20.dp))
        val place = CollectionStore.container(placeId) ?: CollectionStore.main
        Button(onClick = { onCommit(place.id) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Add to ${place.name}", maxLines = 1)
        }
    }
}

internal fun commitToPlace(state: ScannerUiState, placeId: String): String {
    val place = CollectionStore.container(placeId) ?: CollectionStore.main
    LastPlace.id = place.id
    state.session.forEach { entry ->
        CollectionStore.add(
            card = entry.card.card,
            containerId = place.id,
            quantity = entry.quantity,
            finish = if (entry.foil) Finish.Foil else Finish.NonFoil,
            language = entry.card.lang.uppercase(),
        )
    }
    return "Added ${cardsLabel(state.cardCount)} to ${place.name}"
}
