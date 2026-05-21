package com.example.mtg.ui.life

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.R
import com.example.mtg.data.life.LifeEvent
import com.example.mtg.data.life.LifeGame
import com.example.mtg.data.life.LifePlayer
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

val PlayerColors = listOf(
    Color(0xFFB23A48),
    Color(0xFF1F6FB2),
    Color(0xFF2E7D4F),
    Color(0xFF6A4BB0),
    Color(0xFFC0700F),
    Color(0xFF14837F),
    Color(0xFFAD3F7C),
    Color(0xFF4F5B6B),
    Color(0xFFD84315),
    Color(0xFF8D7B10),
    Color(0xFF558B2F),
    Color(0xFF3949AB),
    Color(0xFF8E24AA),
    Color(0xFF795548),
    Color(0xFF7B1F3A),
    Color(0xFF263859),
)

fun playerColor(index: Int): Color = PlayerColors[index.mod(PlayerColors.size)]

sealed interface PanelOverlay {
    data class Spotlight(val chosen: Boolean) : PanelOverlay
}

fun Modifier.rotateLayout(degrees: Int): Modifier = when (degrees.mod(360)) {
    0 -> this
    90, 270 -> this.layout { measurable, constraints ->
        val placeable = measurable.measure(
            Constraints(
                minWidth = constraints.minHeight, maxWidth = constraints.maxHeight,
                minHeight = constraints.minWidth, maxHeight = constraints.maxWidth,
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.placeWithLayer((placeable.height - placeable.width) / 2, (placeable.width - placeable.height) / 2) {
                rotationZ = degrees.toFloat()
            }
        }
    }
    else -> this.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.placeWithLayer(0, 0) { rotationZ = degrees.toFloat() } }
    }
}

class PlayerActions(
    val onLife: (Int) -> Unit,
    val onRename: (String) -> Unit,
    val onRecolor: (Int) -> Unit,
    val onToggleConcede: () -> Unit,
    val onDrain: (Int) -> Unit,
    val onEachOpponentLoses: (Int) -> Unit,
    val onToggleFlip: () -> Unit,
)

private const val LOW_LIFE = 5

@Composable
fun PlayerPanel(
    player: LifePlayer,
    game: LifeGame,
    overlay: PanelOverlay?,
    actions: PlayerActions,
    onDismissOverlay: () -> Unit = {},
    entranceDelay: Long = 0,
    modifier: Modifier = Modifier,
) {
    var showSettings by rememberSaveable(player.id) { mutableStateOf(false) }
    val out = game.outReason(player) != null
    val base = playerColor(player.color)
    val low = !out && player.life in 1..LOW_LIFE
    val target = when {
        out -> lerp(base, Color(0xFF242424), 0.7f)
        low -> lerp(base, Color.Black, 0.12f + (LOW_LIFE - player.life) * 0.06f)
        else -> base
    }
    val background by animateColorAsState(target, tween(600), label = "panel")
    val turn by animateFloatAsState(if (showSettings) 180f else 0f, tween(420, easing = FastOutSlowInEasing), label = "turn")
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(entranceDelay)
        entrance.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 240f))
    }
    val density = LocalDensity.current.density

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = turn
                    cameraDistance = 16f * density
                    translationY = (1f - entrance.value) * size.height * 0.45f
                    alpha = entrance.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(background),
        ) {
            if (turn <= 90f) {
                if (out) OutStripes()
                LifeView(player, game, actions, onOpenSettings = { showSettings = true })
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    SettingsView(player = player, actions = actions, onClose = { showSettings = false })
                }
            }
            if (overlay is PanelOverlay.Spotlight) PanelOverlayView(overlay, onDismissOverlay)
        }
    }
}

@Composable
private fun OutStripes() {
    Canvas(Modifier.fillMaxSize()) {
        val gap = 26.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(Color.White.copy(alpha = 0.06f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 9.dp.toPx(), cap = StrokeCap.Round)
            x += gap
        }
    }
}

private enum class PanelPress { Tap, Hold, Dial, Cancelled }

private enum class DeltaPhase { None, Running, Settled }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LifeView(player: LifePlayer, game: LifeGame, actions: PlayerActions, onOpenSettings: () -> Unit) {
    val view = LocalView.current
    val density = LocalDensity.current
    val life by rememberUpdatedState(player.life)
    val onLife by rememberUpdatedState(actions.onLife)
    var pressed by remember { mutableIntStateOf(0) }
    var touchAt by remember { mutableStateOf(Offset.Unspecified) }
    var touchTime by remember { mutableLongStateOf(0L) }
    val ripple = remember { Animatable(1f) }
    var rippleAt by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()

    fun change(delta: Int, at: Offset) {
        val before = life
        onLife(delta)
        touchAt = at
        touchTime = System.currentTimeMillis()
        lifeHaptic(view, before, before + delta)
    }

    val last = game.history.lastOrNull()?.takeIf { it.playerId == player.id }
    var phase by remember { mutableStateOf(DeltaPhase.None) }
    var shown by remember { mutableStateOf<LifeEvent?>(null) }
    LaunchedEffect(last) {
        if (last == null) { phase = DeltaPhase.None; return@LaunchedEffect }
        val age = System.currentTimeMillis() - last.at
        if (age > LifeGame.MERGE_WINDOW_MS + SETTLED_MS) return@LaunchedEffect
        shown = last
        if (age < LifeGame.MERGE_WINDOW_MS) {
            phase = DeltaPhase.Running
            delay(LifeGame.MERGE_WINDOW_MS - age)
        }
        phase = DeltaPhase.Settled
        delay(SETTLED_MS)
        phase = DeltaPhase.None
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                val step = 28.dp.toPx()
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val sign = if (down.position.x < size.width / 2f) -1 else 1
                        pressed = sign
                        val press = withTimeoutOrNull(HOLD_MS) {
                            while (true) {
                                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull PanelPress.Cancelled
                                if (c.isConsumed) return@withTimeoutOrNull PanelPress.Cancelled
                                if (!c.pressed) return@withTimeoutOrNull PanelPress.Tap
                                if (abs(c.position.y - down.position.y) > slop) return@withTimeoutOrNull PanelPress.Dial
                            }
                            @Suppress("UNREACHABLE_CODE") PanelPress.Cancelled
                        } ?: PanelPress.Hold
                        when (press) {
                            PanelPress.Cancelled -> Unit
                            PanelPress.Tap -> {
                                change(sign, down.position)
                                rippleAt = down.position
                                launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(420)) }
                            }
                            PanelPress.Hold -> {
                                var held = 0
                                val repeat = launch {
                                    var ticks = 0
                                    while (true) {
                                        val amount = if (ticks < 4) 1 else 5 - abs(held) % 5
                                        held += sign * amount
                                        change(sign * amount, down.position)
                                        ticks++
                                        delay(if (ticks <= 4) 170L else 330L)
                                    }
                                }
                                while (true) {
                                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (c.isConsumed || !c.pressed) break
                                }
                                repeat.cancel()
                            }
                            PanelPress.Dial -> {
                                var anchor = down.position.y
                                while (true) {
                                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (c.isConsumed || !c.pressed) break
                                    c.consume()
                                    val steps = ((anchor - c.position.y) / step).toInt()
                                    if (steps != 0) {
                                        anchor -= steps * step
                                        change(steps, c.position)
                                    } else {
                                        touchAt = c.position
                                    }
                                }
                            }
                        }
                        pressed = 0
                    }
                }
            }
            .semantics(mergeDescendants = false) { contentDescription = "${player.name}, ${player.life} life. Left half loses life, right half gains." },
    ) {
        Row(Modifier.fillMaxSize()) {
            for (sign in listOf(-1, 1)) {
                val highlight by animateFloatAsState(if (pressed == sign) 0.1f else 0f, label = "press")
                Box(
                    Modifier.weight(1f).fillMaxHeight().background(Color.White.copy(alpha = highlight)),
                    contentAlignment = if (sign < 0) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Text(
                        if (sign < 0) "−" else "+",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val p = ripple.value
            if (p < 1f) drawCircle(Color.White.copy(alpha = 0.22f * (1f - p)), radius = 24.dp.toPx() + p * 90.dp.toPx(), center = rippleAt)
        }

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            LifeTotal(player, game, settled = shown.takeIf { phase == DeltaPhase.Settled }, modifier = Modifier.weight(1f))
            OutPill(player, game, actions)
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    player.name,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (game.outReason(player) != null) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClickLabel = "Settings",
                            onLongClickLabel = "Turn this side round",
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                actions.onToggleFlip()
                            },
                            onClick = onOpenSettings,
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(painterResource(R.drawable.ic_tune), contentDescription = "Settings for ${player.name}")
                }
            }
        }

        val fromFinger = touchAt != Offset.Unspecified && shown != null && abs(shown!!.at - touchTime) < 800
        DeltaBubble(
            delta = shown?.delta ?: 0,
            visible = phase == DeltaPhase.Running,
            at = if (fromFinger) touchAt else null,
            lift = with(density) { 56.dp.toPx() },
        )
    }
}

private const val SETTLED_MS = 5_000L

private fun lifeHaptic(view: View, before: Int, after: Int) {
    val effect = when {
        before > 0 && after <= 0 -> HapticFeedbackConstants.REJECT
        after % 5 == 0 -> HapticFeedbackConstants.CONFIRM
        else -> HapticFeedbackConstants.CLOCK_TICK
    }
    view.performHapticFeedback(effect)
}

@Composable
private fun DeltaBubble(delta: Int, visible: Boolean, at: Offset?, lift: Float) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val x = ((at?.x ?: (w / 2f)) - size.width / 2f).roundToInt().coerceIn(0, (w - size.width).coerceAtLeast(0))
        val y = ((at?.y ?: (h * 0.22f)) - lift - size.height / 2f).roundToInt().coerceIn(0, (h - size.height).coerceAtLeast(0))
        AnimatedVisibility(
            visible = visible && delta != 0,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(300)) + scaleOut(targetScale = 0.9f),
            modifier = Modifier.offset { IntOffset(x, y) }.onSizeChanged { size = it },
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.35f), contentColor = Color.White) {
                Text(
                    signed(delta),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private fun signed(n: Int) = if (n > 0) "+$n" else "−${-n}"

@Composable
private fun LifeTotal(player: LifePlayer, game: LifeGame, settled: LifeEvent?, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(player.life) }
    LaunchedEffect(player.life) {
        if (player.life == previous) return@LaunchedEffect
        val up = player.life > previous
        previous = player.life
        pop.snapTo(if (up) 1.07f else 0.94f)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 700f))
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp, start = 56.dp, end = 56.dp)) {
        val text = player.life.toString()
        val byWidth = maxWidth / (0.62f * maxOf(text.length, 2))
        val size = with(LocalDensity.current) { minOf((maxHeight - 24.dp) * 0.82f, byWidth).toSp() }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = player.life,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically { if (up) -it / 3 else it / 3 } + fadeIn()) togetherWith
                        (slideOutVertically { if (up) it / 3 else -it / 3 } + fadeOut()) using SizeTransform(clip = false)
                },
                modifier = Modifier.weight(1f, fill = false).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                label = "life",
            ) { life ->
                Text(
                    "$life",
                    fontSize = size,
                    lineHeight = size,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = if (game.outReason(player) != null) 0.5f else 1f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(visible = settled != null, enter = fadeIn(), exit = fadeOut(tween(700))) {
                    Text(
                        settled?.let { "${signed(it.delta)} just now" }.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OutPill(player: LifePlayer, game: LifeGame, actions: PlayerActions) {
    val reason = game.outReason(player) ?: return
    Surface(
        onClick = { if (player.conceded) actions.onToggleConcede() },
        enabled = player.conceded,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.5f),
        contentColor = Color.White,
    ) {
        Text(
            if (player.conceded) "Conceded · tap to rejoin" else "$reason · + brings them back",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

private const val HOLD_MS = 420L

@Composable
private fun SettingsView(player: LifePlayer, actions: PlayerActions, onClose: () -> Unit) {
    var renaming by remember { mutableStateOf(false) }
    if (renaming) RenameDialog(player.name, onDismiss = { renaming = false }, onRename = { renaming = false; actions.onRename(it) })

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Drain 1", "Each opponent loses 1, you gain that much", Modifier.weight(1f)) { actions.onDrain(1) }
                ActionButton("Opponents −1", "Each opponent loses 1", Modifier.weight(1f)) { actions.onEachOpponentLoses(1) }
            }
            ColourPicker(selected = player.color.mod(PlayerColors.size), onSelect = actions.onRecolor)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { renaming = true },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.2f),
                contentColor = Color.White,
                modifier = Modifier.weight(1f).semantics { contentDescription = "Rename ${player.name}" },
            ) {
                Row(Modifier.padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        player.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(16.dp))
                }
            }
            ToggleChip(if (player.conceded) "Conceded" else "Concede", R.drawable.ic_close, player.conceded, actions.onToggleConcede)
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = Color.White,
                contentColor = Color.Black,
                modifier = Modifier.size(42.dp).semantics { contentDescription = "Done" },
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp)) }
            }
        }
    }
}

@Composable
private fun ColourPicker(selected: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 6.dp
        val perRow = 8
        val size = ((maxWidth - gap * (perRow - 1)) / perRow).coerceAtMost(36.dp)
        Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(gap)) {
            PlayerColors.indices.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { i ->
                        val isSelected = i == selected
                        Box(
                            Modifier
                                .size(size)
                                .clip(CircleShape)
                                .background(PlayerColors[i])
                                .border(if (isSelected) 3.dp else 1.5.dp, Color.White.copy(alpha = if (isSelected) 1f else 0.6f), CircleShape)
                                .clickable(onClickLabel = "Use this colour") { onSelect(i) }
                                .semantics { contentDescription = if (isSelected) "Colour ${i + 1}, selected" else "Colour ${i + 1}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(size * 0.55f), tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleChip(label: String, icon: Int, on: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (on) Color.White else Color.Black.copy(alpha = 0.2f),
        contentColor = if (on) Color.Black else Color.White,
    ) {
        Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun ActionButton(label: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val view = LocalView.current
    Surface(
        onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.2f),
        contentColor = Color.White,
        modifier = modifier.height(44.dp).semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Player name") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(LifeGame.MAX_NAME_LENGTH) },
                singleLine = true,
                label = { Text("Name") },
            )
        },
        confirmButton = { TextButton(onClick = { onRename(name) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PanelOverlayView(overlay: PanelOverlay?, onDismiss: () -> Unit) {
    when (overlay) {
        null -> Unit
        is PanelOverlay.Spotlight -> {
            val land = remember(overlay.chosen) { Animatable(if (overlay.chosen) 0f else 1f) }
            LaunchedEffect(overlay.chosen) { if (overlay.chosen) land.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 380f)) }
            val border = if (overlay.chosen) (8f + (1f - land.value.coerceIn(0f, 1f)) * 10f) else 5f
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(onClickLabel = "Dismiss", onClick = onDismiss)
                    .border(border.dp, Color.White, RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = if (overlay.chosen) 0.1f else 0.18f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (overlay.chosen) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        contentColor = Color.Black,
                        modifier = Modifier
                            .padding(bottom = 20.dp)
                            .graphicsLayer {
                                scaleX = land.value
                                scaleY = land.value
                                translationY = (1f - land.value) * 60.dp.toPx()
                            },
                    ) {
                        Text(
                            "Goes first",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
