package com.example.mtg.ui.life

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.mtg.R
import com.example.mtg.data.life.LifeEvent
import com.example.mtg.data.life.LifeFormat
import com.example.mtg.data.life.LifeGame
import com.example.mtg.data.life.LifeGameStore
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal data class Seat(val player: Int, val rotation: Int)

internal fun seating(count: Int): List<List<Seat>> {
    if (count == 2) return listOf(listOf(Seat(0, 180)), listOf(Seat(1, 0)))
    val top = count % 2
    val rows = (count - top) / 2
    val sides = (0 until rows).map { r -> listOf(Seat(count - 1 - r, 90), Seat(top + r, 270)) }
    return if (top == 1) listOf(listOf(Seat(0, 180))) + sides else sides
}

private const val DIM_AFTER_MS = 3 * 60_000L
private val PalmSize = 140.dp

@Composable
fun LifeCounterScreen(onExit: () -> Unit, pickFirstOnStart: Boolean = false) {
    val game = LifeGameStore.game
    val scope = rememberCoroutineScope()
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var menuRotation by rememberSaveable { mutableIntStateOf(0) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var radialOpen by remember { mutableStateOf(false) }
    var radialHovered by remember { mutableStateOf<Int?>(null) }
    var overlays by remember { mutableStateOf<Map<Int, PanelOverlay>>(emptyMap()) }
    var overlayJob by remember { mutableStateOf<Job?>(null) }
    var notice by remember { mutableStateOf<Notice?>(null) }
    var dimmed by remember { mutableStateOf(false) }
    val lastTouch = remember { longArrayOf(System.currentTimeMillis()) }
    val now = { System.currentTimeMillis() }

    TableMode(dimmed)
    BackHandler(enabled = menuOpen) { menuOpen = false }

    fun say(text: String) { notice = Notice(text) }

    fun undo() {
        if (!LifeGameStore.canUndo) { say("Nothing to undo"); return }
        say(LifeGameStore.undo()?.let { "Undid $it" } ?: "Undid last change")
    }

    fun show(block: suspend () -> Unit) {
        overlayJob?.cancel()
        overlayJob = scope.launch {
            try { block() } finally { overlays = emptyMap() }
        }
    }

    fun pickFirstPlayer() = show {
        val ids = game.players.filter { game.outReason(it) == null }.map { it.id }
        val chosen = ids.random()
        val steps = ids.size * 3 + ids.indexOf(chosen)
        for (i in 0..steps) {
            overlays = mapOf(ids[i % ids.size] to PanelOverlay.Spotlight(chosen = false))
            delay(60L + i * i * 3L)
        }
        overlays = mapOf(chosen to PanelOverlay.Spotlight(chosen = true))
        delay(3_000)
    }

    var pickedOnStart by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (pickFirstOnStart && !pickedOnStart) {
            pickedOnStart = true
            delay(900)
            pickFirstPlayer()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            if (!dimmed && !menuOpen && overlays.isEmpty() && now() - lastTouch[0] > DIM_AFTER_MS) dimmed = true
        }
    }
    LaunchedEffect(notice) { if (notice != null) { delay(2_600); notice = null } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                val palm = PalmSize.toPx()
                awaitPointerEventScope {
                    var blocking = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        lastTouch[0] = System.currentTimeMillis()
                        if (dimmed && event.changes.any { it.changedToDown() }) {
                            dimmed = false
                            blocking = true
                        }
                        val big = event.motionEvent?.let { me -> (0 until me.pointerCount).any { me.getTouchMajor(it) > palm } } == true
                        if (event.changes.count { it.pressed } >= 3 || big) blocking = true
                        if (blocking) event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) blocking = false
                    }
                }
            }
            .padding(3.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            var order = 0
            seating(game.players.size).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    row.forEach { seat ->
                        val player = game.players[seat.player]
                        val id = player.id
                        PlayerPanel(
                            player = player,
                            game = game,
                            overlay = overlays[id],
                            actions = remember(id) {
                                PlayerActions(
                                    onLife = { d -> LifeGameStore.update { it.changeLife(id, d, now()) } },
                                    onRename = { name -> LifeGameStore.update { it.rename(id, name) } },
                                    onRecolor = { c -> LifeGameStore.update { it.recolor(id, c) } },
                                    onToggleConcede = { LifeGameStore.update { it.toggleConcede(id) } },
                                    onDrain = { n -> LifeGameStore.update { it.drain(id, n, now()) } },
                                    onEachOpponentLoses = { n -> LifeGameStore.update { it.eachOpponentLoses(id, n, now()) } },
                                    onToggleFlip = { LifeGameStore.update { it.toggleFlip(id) } },
                                )
                            },
                            onDismissOverlay = { overlayJob?.cancel() },
                            entranceDelay = 80L * order++,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(3.dp)
                                .rotateLayout(seat.rotation + if (player.flipped) 180 else 0),
                        )
                    }
                }
            }
        }

        if (locked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.18f))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown().consume()
                            say("Locked · hold the centre to unlock")
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    },
            )
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val centreX = maxWidth / 2
            val centreY = maxHeight / 2
            if (locked) {
                LockButton(centreX, centreY, onUnlock = { locked = false; say("Unlocked") })
            } else {
                CentreButtonWithRadial(
                    centreX = centreX,
                    centreY = centreY,
                    open = radialOpen,
                    hovered = radialHovered,
                    facing = menuRotation,
                    twoPlayers = game.players.size == 2,
                    actions = listOf(
                        RadialAction("Undo", R.drawable.ic_undo) { undo() },
                        RadialAction("Lock", R.drawable.ic_lock) { locked = true; say("Locked · hold the centre to unlock") },
                        RadialAction("Menu", R.drawable.ic_more_horiz) { menuOpen = true },
                        RadialAction("Who goes first", R.drawable.ic_first_player) { pickFirstPlayer() },
                    ),
                    onOpenChange = { radialOpen = it },
                    onHover = { radialHovered = it },
                    onMenu = { side -> side?.let { menuRotation = it }; menuOpen = true },
                )
            }
            NoticePills(notice, centreX, centreY)
        }

        AnimatedVisibility(visible = menuOpen, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close menu") { menuOpen = false },
                )
                Box(
                    Modifier.fillMaxSize().padding(12.dp).rotateLayout(menuRotation),
                    contentAlignment = Alignment.Center,
                ) {
                    LifeMenu(
                        game = game,
                        onClose = { menuOpen = false },
                        onRotate = { menuRotation = (menuRotation + if (game.players.size == 2) 180 else 90) % 360 },
                        onExit = { menuOpen = false; onExit() },
                        onUndo = { undo() },
                        onNewGame = { players, life, format -> LifeGameStore.update { LifeGame.newGame(players, life, it, format) } },
                        onPickFirstPlayer = { menuOpen = false; pickFirstPlayer() },
                        onChange = { change -> LifeGameStore.update(change) },
                        now = now,
                    )
                }
            }
        }

        val dim by animateFloatAsState(if (dimmed) 0.6f else 0f, tween(800), label = "dim")
        if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
    }
}

private data class Notice(val text: String, val id: Long = System.nanoTime())

@Composable
private fun NoticePills(notice: Notice?, centreX: Dp, centreY: Dp) {
    for (top in listOf(false, true)) {
        AnimatedVisibility(
            visible = notice != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .offset(y = if (top) centreY - 76.dp else centreY + 44.dp)
                .fillMaxWidth()
                .height(32.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.graphicsLayer { rotationZ = if (top) 180f else 0f },
                ) {
                    Text(
                        notice?.text.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TableMode(dimmed: Boolean) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = false
            window?.let { it.attributes = it.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE } }
        }
    }
    LaunchedEffect(dimmed) {
        val window = view.context.findActivity()?.window ?: return@LaunchedEffect
        window.attributes = window.attributes.apply {
            screenBrightness = if (dimmed) 0.05f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun LifeMenu(
    game: LifeGame,
    onClose: () -> Unit,
    onRotate: () -> Unit,
    onExit: () -> Unit,
    onUndo: () -> Unit,
    onNewGame: (players: Int, startingLife: Int, format: LifeFormat) -> Unit,
    onPickFirstPlayer: () -> Unit,
    onChange: ((LifeGame) -> LifeGame) -> Unit,
    now: () -> Long,
) {
    var pending by remember { mutableStateOf<Triple<Int, Int, LifeFormat>?>(null) }
    var customLife by remember { mutableStateOf(false) }

    fun startGame(players: Int, life: Int, format: LifeFormat = game.format) {
        if (game.inProgress) pending = Triple(players, life, format) else onNewGame(players, life, format)
    }

    if (customLife) CustomLifeDialog(
        current = game.startingLife,
        onDismiss = { customLife = false },
        onSet = { customLife = false; startGame(game.players.size, it) },
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight(),
    ) {
        Box {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Life counter", style = MaterialTheme.typography.titleLarge)
                            Text(game.format.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onRotate) { Icon(painterResource(R.drawable.ic_rotate_right), "Turn the menu to face the next side") }
                        TextButton(onClick = onExit) { Text("Leave") }
                        IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_close), "Close menu") }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(onClick = onUndo, enabled = LifeGameStore.canUndo, modifier = Modifier.weight(1f).height(52.dp)) {
                            Icon(painterResource(R.drawable.ic_undo), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Undo")
                        }
                        Button(
                            onClick = { startGame(game.players.size, game.startingLife) },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) { Text("New game") }
                    }
                }

                item { MenuLabel("Table") }
                item {
                    StepperRow("Everyone's life", onChange = { d -> onChange { it.changeEveryone(d, now()) } }, modifier = Modifier.padding(horizontal = 24.dp))
                }
                item {
                    OutlinedButton(onClick = onPickFirstPlayer, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) { Text("Who goes first?") }
                }

                item { MenuLabel("Format") }
                item {
                    FormatPicker(
                        selected = game.format,
                        onSelect = { if (it != game.format) startGame(it.players, it.startingLife, it) },
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }

                item { MenuLabel("Players") }
                item {
                    ChoiceRow(
                        options = (LifeGame.MIN_PLAYERS..LifeGame.MAX_PLAYERS).map { it.toString() to it },
                        selected = game.players.size,
                        onSelect = { startGame(it, game.startingLife) },
                    )
                }

                item { MenuLabel("Starting life") }
                item {
                    val presets = listOf(20, 30, 40)
                    ChoiceRow(
                        options = presets.map { it.toString() to it } + ((if (game.startingLife in presets) "Other" else "${game.startingLife}") to -1),
                        selected = if (game.startingLife in presets) game.startingLife else -1,
                        onSelect = { if (it == -1) customLife = true else startGame(game.players.size, it) },
                    )
                }

                item { MenuLabel("History") }
                if (game.history.isEmpty()) {
                    item {
                        Text(
                            "Nothing yet. Life changes show up here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                } else {
                    items(game.history.asReversed()) { event -> HistoryRow(event, game) }
                }
            }

            pending?.let { (players, life, format) ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Start a new game?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Life totals and the history are reset. Names and colours stay.", style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { pending = null }) { Text("Cancel") }
                            Button(onClick = { pending = null; onNewGame(players, life, format) }) { Text("New game") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(label: String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedIconButton(onClick = { onChange(-1) }) { Icon(painterResource(R.drawable.ic_remove), "$label minus 1") }
        Spacer(Modifier.width(8.dp))
        OutlinedIconButton(onClick = { onChange(1) }) { Icon(painterResource(R.drawable.ic_add), "$label plus 1") }
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChoiceRow(options: List<Pair<String, Int>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { i, (label, value) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { if (value != selected || value == -1) onSelect(value) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) { Text(label, maxLines = 1) }
        }
    }
}

private val timeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun HistoryRow(event: LifeEvent, game: LifeGame) {
    val player = game.player(event.playerId) ?: return
    val sign = if (event.delta > 0) "+" else "−"
    val amount = "$sign${kotlin.math.abs(event.delta)}"
    val what = "$amount life → ${event.valueAfter}"
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(playerColor(player.color), CircleShape))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(player.name, style = MaterialTheme.typography.titleSmall)
                Text(what, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                Instant.ofEpochMilli(event.at).atZone(ZoneId.systemDefault()).format(timeFormat),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(Modifier.padding(start = 48.dp, end = 24.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
internal fun CustomLifeDialog(current: Int, onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current.toString()) }
    val value = text.toIntOrNull()?.takeIf { it in 1..999 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Starting life") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit).take(3) },
                singleLine = true,
                label = { Text("Life") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton(onClick = { value?.let(onSet) }, enabled = value != null) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
