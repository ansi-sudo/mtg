package com.example.mtg.scanner

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPrice

private const val LONGEST_FRAME_MILLIS = 64L
private val ButtonHeight = 56.dp
private val PanelWidth = 340.dp
private const val SCRIM_ALPHA = 0.7f

@Composable
internal fun PendingScanCard(
    pending: PendingScan?,
    paused: Boolean,
    onAdd: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = pending,
        modifier = modifier,
        contentKey = { it?.id },
        contentAlignment = Alignment.Center,
        transitionSpec = {
            (scaleIn(initialScale = 0.85f) + fadeIn()) togetherWith
                (scaleOut(targetScale = 0.85f) + fadeOut()) using SizeTransform(clip = false)
        },
        label = "pending",
    ) { shown ->
        if (shown == null) {
            Spacer(Modifier.fillMaxSize())
        } else {
            val current = shown.id == pending?.id
            PendingContent(
                entry = shown.entry,
                running = current && !paused,
                onAdd = { if (current) onAdd() },
                onSkip = { if (current) onSkip() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PendingContent(entry: SessionEntry, running: Boolean, onAdd: () -> Unit, onSkip: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var progress by remember { mutableFloatStateOf(0f) }
    val add by rememberUpdatedState(onAdd)

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (progress < 1f) {
            withFrameMillis { now ->
                progress = (progress + (now - last).coerceAtMost(LONGEST_FRAME_MILLIS) / (ScanSettings.autoAddSeconds * 1_000f)).coerceAtMost(1f)
                last = now
            }
        }
        add()
    }

    Box(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 72.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = PanelWidth).fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = c.surfaceContainerHigh,
            shadowElevation = 16.dp,
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    CardImage(entry.card.card, foil = entry.foil, elevation = 8.dp)
                }
                PendingDetails(entry, Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(
                        onClick = onSkip,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(ButtonHeight),
                    ) {
                        Icon(painterResource(R.drawable.ic_close), contentDescription = "Don't add")
                    }
                    FillingAddButton(progress = { progress }, onClick = onAdd, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PendingDetails(entry: SessionEntry, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val card = entry.card
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(card.frontName, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${card.setName} · #${card.collectorNumber}" + if (card.lang == "en") "" else " · ${card.lang.uppercase()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(shape = CircleShape, color = c.secondaryContainer, contentColor = c.onSecondaryContainer) {
                Text(
                    entry.unitPrice?.let { formatPrice(it) } ?: "—",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    maxLines = 1,
                )
            }
        }
        if (entry.foil || !entry.exactPrinting) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.foil) Tag("Foil", R.drawable.ic_auto_awesome, Brush.horizontalGradient(FoilColors), Color(0xFF3A3150))
                if (!entry.exactPrinting) Tag("Check set", R.drawable.ic_info, SolidColor(c.errorContainer), c.onErrorContainer)
            }
        }
    }
}

@Composable
private fun Tag(label: String, @DrawableRes icon: Int, fill: Brush, content: Color) {
    Row(
        Modifier.height(24.dp).background(fill, CircleShape).padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

@Composable
private fun FillingAddButton(progress: () -> Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val fill = c.primary
    Surface(onClick = onClick, modifier = modifier, shape = CircleShape, color = c.primaryContainer) {
        Box(
            Modifier
                .height(ButtonHeight)
                .drawBehind { drawRect(fill, size = Size(size.width * progress(), size.height)) },
        ) {
            AddLabel(c.onPrimaryContainer)
            AddLabel(
                c.onPrimary,
                Modifier
                    .drawWithContent { clipRect(right = size.width * progress()) { this@drawWithContent.drawContent() } }
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun AddLabel(color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(ButtonHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text("Add", style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1)
    }
}

@Composable
internal fun PendingScanOverlay(viewModel: ScannerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shown = state.pending != null
    val scrim by animateFloatAsState(if (shown) SCRIM_ALPHA else 0f, label = "scrim")
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = scrim) }
            .then(if (shown) Modifier.pointerInput(Unit) { detectTapGestures() } else Modifier),
    )
    PendingScanCard(
        pending = state.pending,
        paused = state.choices.isNotEmpty(),
        onAdd = viewModel::addPending,
        onSkip = viewModel::dismissPending,
        modifier = Modifier.fillMaxSize(),
    )
}
