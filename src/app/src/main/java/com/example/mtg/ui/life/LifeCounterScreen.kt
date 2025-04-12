package com.example.mtg.ui.life

import com.example.mtg.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.data.life.LifeGame
import com.example.mtg.data.life.LifeGameStore
import com.example.mtg.data.life.LifePlayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Life counter. 2 players face each other (top one upside down). More players sit on the
 * long sides of the phone, turned towards their edge; with an odd count one player gets
 * the short top edge. Players go round the table clockwise. Settings button in the middle.
 */

val PlayerColors = listOf(
    Color(0xFF7C4DFF), Color(0xFFFF7043), Color(0xFF26A69A), Color(0xFFEC407A),
    Color(0xFF42A5F5), Color(0xFF9CCC65),
)

internal data class Seat(val player: Int, val rotation: Int)

// rows top to bottom; rotation = which way the panel faces (0 = normal, 180 = upside down)
internal fun seating(count: Int): List<List<Seat>> {
    if (count == 2) return listOf(listOf(Seat(0, 180)), listOf(Seat(1, 0)))
    val top = count % 2
    val rows = (count - top) / 2
    val sides = (0 until rows).map { r -> listOf(Seat(count - 1 - r, 90), Seat(top + r, 270)) }
    return if (top == 1) listOf(listOf(Seat(0, 180))) + sides else sides
}

// Like Modifier.rotate, but for 90/270 the child is measured with width and height swapped,
// so the text inside lays out for the rotated panel instead of being squashed.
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

@Composable
fun LifeCounterScreen() {
    val game = LifeGameStore.game
    // screen stays on while the counter is open
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var showSettings by remember { mutableStateOf(false) }
    var radialOpen by remember { mutableStateOf(false) }
    var hovered by remember { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf<LifePlayer?>(null) }
    editing?.let { player ->
        PlayerDialog(
            player = player,
            onDismiss = { editing = null },
            onSave = { name, color ->
                LifeGameStore.update { it.rename(player.id, name).recolor(player.id, color) }
                editing = null
            },
        )
    }
    val change: (Int, Int) -> Unit = { id, delta ->
        LifeGameStore.update { it.changeLife(id, delta, System.currentTimeMillis()) }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).padding(6.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            seating(game.players.size).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { seat ->
                        PlayerPanel(
                            game.players[seat.player], change, seat.rotation,
                            onEdit = { editing = game.players[seat.player] },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        CentreButtonWithRadial(
            open = radialOpen,
            hovered = hovered,
            actions = listOf(
                RadialAction("Undo", R.drawable.ic_undo) { LifeGameStore.undo() },
                RadialAction("Restart", R.drawable.ic_rotate_right) { LifeGameStore.update { it.restart() } },
                RadialAction("New game", R.drawable.ic_settings) { showSettings = true },
            ),
            onOpenChange = { radialOpen = it },
            onHover = { hovered = it },
            onMenu = { showSettings = true },
        )
    }

    if (showSettings) GameDialog(
        game = game,
        onDismiss = { showSettings = false },
        onStart = { players, life ->
            LifeGameStore.update { LifeGame.newGame(players, life, it) }
            showSettings = false
        },
    )
}

@Composable
private fun GameDialog(game: LifeGame, onDismiss: () -> Unit, onStart: (Int, Int) -> Unit) {
    var players by remember { mutableIntStateOf(game.players.size) }
    var life by remember { mutableIntStateOf(game.startingLife) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New game") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Players")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..6).forEach { n -> FilterChip(players == n, onClick = { players = n }, label = { Text("$n") }) }
                }
                Text("Starting life")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(20, 30, 40).forEach { n -> FilterChip(life == n, onClick = { life = n }, label = { Text("$n") }) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onStart(players, life) }) { Text("Start") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PlayerPanel(
    player: LifePlayer,
    onChange: (Int, Int) -> Unit,
    rotation: Int,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val out = player.outReason != null
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(if (out) Color.DarkGray else PlayerColors[player.color % PlayerColors.size]),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().rotateLayout(rotation), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxSize()) {
                RepeatArea(onStep = { onChange(player.id, -1) }, Modifier.weight(1f).fillMaxHeight())
                RepeatArea(onStep = { onChange(player.id, 1) }, Modifier.weight(1f).fillMaxHeight())
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    player.name,
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.clickable(onClick = onEdit).padding(8.dp),
                )
                Text(
                    player.life.toString(),
                    fontSize = 88.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

// Tap = one step. Hold = repeat, first slowly then faster.
@Composable
private fun RepeatArea(onStep: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.pointerInput(Unit) {
            coroutineScope {
                detectTapGestures(onPress = {
                    onStep()
                    val repeat = launch {
                        delay(450)
                        var interval = 180L
                        while (true) {
                            onStep()
                            delay(interval)
                            interval = (interval * 0.85).toLong().coerceAtLeast(60)
                        }
                    }
                    tryAwaitRelease()
                    repeat.cancel()
                })
            }
        }
    )
}

@Composable
private fun PlayerDialog(player: LifePlayer, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var name by remember { mutableStateOf(player.name) }
    var color by remember { mutableIntStateOf(player.color) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Player") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerColors.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(if (i == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = i }
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, color) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
