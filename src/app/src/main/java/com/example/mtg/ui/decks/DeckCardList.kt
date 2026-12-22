package com.example.mtg.ui.decks

import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.aspectRatio
import com.example.mtg.ui.components.CARD_ASPECT_RATIO
import com.example.mtg.ui.components.sidewaysBounds
import com.example.mtg.data.model.Finish
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.mtg.ui.components.fullWidthItem
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.CardShape
import com.example.mtg.ui.components.sharedCardElement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.Card
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.data.model.DeckCard
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.ManaCost
import com.example.mtg.ui.components.formatPrice
import kotlinx.coroutines.delay
import android.os.SystemClock


internal class EntranceGate(private val openUntil: () -> Long) {
    fun shouldPlay(): Boolean = SystemClock.uptimeMillis() < openUntil()
}

internal val LocalPlayEntrance = staticCompositionLocalOf { EntranceGate { Long.MAX_VALUE } }

internal const val EntranceWindowMs = 700L

internal enum class CardLayout { List, Grid }

internal fun sectionColors(index: Int, c: ColorScheme): Pair<Color, Color> = when (index % 3) {
    0 -> c.primary to c.onPrimary
    1 -> c.tertiary to c.onTertiary
    else -> c.secondary to c.onSecondary
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CardsHeader(count: Int, layout: CardLayout, onAdd: () -> Unit, onLayout: (CardLayout) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 24.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Cards", style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            "$count",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
        )
        FilledTonalIconButton(onClick = onAdd, modifier = Modifier.padding(end = 8.dp)) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = "Add cards")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            listOf(CardLayout.List to R.drawable.ic_view_list, CardLayout.Grid to R.drawable.ic_grid_view)
                .forEachIndexed { i, (option, icon) ->
                    ToggleButton(
                        checked = layout == option,
                        onCheckedChange = { onLayout(option) },
                        shapes = if (i == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        modifier = Modifier.semantics { role = Role.RadioButton; contentDescription = option.name },
                    ) {
                        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
        }
    }
}

internal fun LazyGridScope.typeSectionListItems(
    title: String,
    index: Int,
    cards: List<DeckCard>,
    deckId: String,
    needed: (DeckCard) -> Int,
    onCardClick: (Card, String) -> Unit,
    onCardLongClick: (DeckCard) -> Unit,
) {
    spacedItem("list-head-$title") { SectionHeader(title, index, cards, Modifier.padding(top = 20.dp)) }
    cards.forEachIndexed { i, dc ->
        fullWidthItem("list-$title-${dc.card.id}") {
            val c = MaterialTheme.colorScheme
            val (badge, onBadge) = sectionColors(index, c)
            CardRow(
                dc = dc,
                shape = segmentShape(i, cards.size),
                need = needed(dc),
                badge = badge,
                onBadge = onBadge,
                delayMs = staggerDelay(index * 2 + i, stepMs = 45L),
                onClick = { onCardClick(dc.card, "list-$deckId-${dc.card.id}") },
                onLongClick = { onCardLongClick(dc) },
                modifier = Modifier.padding(top = if (i == 0) 0.dp else 2.dp),
            )
        }
    }
}

internal val ItemGap = 14.dp

internal fun LazyGridScope.spacedItem(key: String, content: @Composable () -> Unit) {
    fullWidthItem(key) { Box(Modifier.padding(top = ItemGap)) { content() } }
}

internal fun staggerDelay(position: Int, stepMs: Long): Long = position.coerceAtMost(10) * stepMs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardRow(
    dc: DeckCard,
    shape: RoundedCornerShape,
    need: Int,
    badge: Color,
    onBadge: Color,
    delayMs: Long,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val card = dc.card
    val gate = LocalPlayEntrance.current
    val play = remember { gate.shouldPlay() }
    val enter = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!play) return@LaunchedEffect
        delay(delayMs)
        enter.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
    }
    val missing = need > 0

    val haptics = LocalHapticFeedback.current
    Surface(
        shape = shape,
        color = c.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                translationY = 24.dp.toPx() * (1f - enter.value)
            }
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() },
                onLongClickLabel = "Edit card",
            ),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CardArt(
                card,
                Modifier
                    .width(72.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .graphicsLayer { alpha = if (missing) 0.45f else 1f },
            )
            Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
                    .graphicsLayer { alpha = if (missing) 0.6f else 1f },
            ) {
                Text(card.name, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    card.typeLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (card.manaCost.isNotBlank()) ManaCost(card.manaCost, size = 16.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (dc.quantity > 1) {
                        Surface(shape = CircleShape, color = badge) {
                            Text(
                                "×${dc.quantity}",
                                style = MaterialTheme.typography.labelSmall,
                                color = onBadge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (missing) {
                        Surface(shape = CircleShape, color = c.errorContainer) {
                            Text(
                                "Need $need",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SectionHeader(title: String, index: Int, cards: List<DeckCard>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val (badge, onBadge) = sectionColors(index, c)
    val value = cards.sumOf { (it.card.price(Finish.NonFoil) ?: 0.0) * it.quantity }
    Column(modifier) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(badge),
                contentAlignment = Alignment.Center,
            ) {
                Text("${cards.sumOf { it.quantity }}", style = MaterialTheme.typography.labelLargeEmphasized, color = onBadge)
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            if (value > 0 && PageSettings.deckSectionPrices.value) {
                Surface(shape = CircleShape, color = c.surfaceContainerHigh) {
                    Text(
                        formatPrice(value),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GridCardTile(
    dc: DeckCard,
    sectionIndex: Int,
    order: Int,
    need: Int,
    sharedKey: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val (badge, onBadge) = sectionColors(sectionIndex, c)
    val gate = LocalPlayEntrance.current
    val play = remember { gate.shouldPlay() }
    val enter = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!play) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        delay(staggerDelay(order, stepMs = 50L))
        enter.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.94f else 1f, MaterialTheme.motionScheme.fastSpatialSpec())
    val haptics = LocalHapticFeedback.current
    val tilt = if (order % 2 == 0) -5f else 5f
    val copies = dc.quantity.coerceAtMost(3)

    Column(
        modifier.graphicsLayer {
            val s = (0.8f + 0.2f * enter.value) * press
            scaleX = s; scaleY = s
            rotationZ = tilt * (1f - enter.value)
            alpha = enter.value.coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val edge = badge.copy(alpha = 0.6f)
        Box(
            Modifier
                .padding(top = if (copies > 1) 6.dp else 0.dp, end = if (copies > 1) 6.dp else 0.dp)
                .drawBehind {
                    if (copies < 2) return@drawBehind
                    val area = if (dc.card.sideways) sidewaysBounds(size) else size.toRect()
                    val outline = CardShape.createOutline(area.size, layoutDirection, this)
                    val stroke = Stroke(1.dp.toPx())
                    val step = 3.dp.toPx()
                    for (k in (copies - 1) downTo 1) {
                        withTransform({
                            translate(left = area.left + step * k, top = area.top - step * k)
                            rotate(3f * k, pivot = Offset(area.width / 2, area.height / 2))
                        }) {
                            drawOutline(outline, CardBackColor)
                            drawOutline(outline, edge, style = stroke)
                        }
                    }
                },
        ) {
            CardImage(
                dc.card,
                dimmed = need > 0,
                elevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedCardElement(sharedKey)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                        onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() },
                        onLongClickLabel = "Edit card",
                    ),
            )
            if (dc.quantity > 1) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().aspectRatio(if (dc.card.sideways) 1f / CARD_ASPECT_RATIO else CARD_ASPECT_RATIO)) {
                        Surface(
                            shape = CircleShape,
                            color = badge,
                            shadowElevation = 2.dp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
                        ) {
                            Text(
                                "×${dc.quantity}",
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = onBadge,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(top = 6.dp).height(22.dp), contentAlignment = Alignment.Center) {
            if (need > 0) {
                Surface(shape = CircleShape, color = c.errorContainer) {
                    Text(
                        "Need $need",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            } else {
                dc.card.price(Finish.NonFoil)?.let {
                    Text(formatPrice(it), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

private val CardBackColor = Color(0xFF171513)
