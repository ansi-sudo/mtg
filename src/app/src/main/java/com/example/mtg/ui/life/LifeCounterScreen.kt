package com.example.mtg.ui.life

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.R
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

internal data class Seat(val player: Int, val rotation: Int)

// rows top to bottom; rotation = which way the panel faces (0 = normal, 180 = upside down)
internal fun seating(count: Int): List<List<Seat>> {
    if (count == 2) return listOf(listOf(Seat(0, 180)), listOf(Seat(1, 0)))
    val top = count % 2
    val rows = (count - top) / 2
    val sides = (0 until rows).map { r -> listOf(Seat(count - 1 - r, 90), Seat(top + r, 270)) }
    return if (top == 1) listOf(listOf(Seat(0, 180))) + sides else sides
}

@Composable
fun LifeCounterScreen(pickFirstOnStart: Boolean = false, onNewGame: () -> Unit = {}) {
    val game = LifeGameStore.game
    // screen stays on while the counter is open
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var radialOpen by remember { mutableStateOf(false) }
    var hovered by remember { mutableStateOf<Int?>(null) }
    var firstPlayer by remember { mutableStateOf<Int?>(null) }
    var pickedOnStart by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (pickFirstOnStart && !pickedOnStart) {
            pickedOnStart = true
            firstPlayer = game.players.random().id
        }
    }
    // the ring goes away by itself after a few seconds
    LaunchedEffect(firstPlayer) {
        if (firstPlayer != null) {
            delay(4000)
            firstPlayer = null
        }
    }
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
                            first = firstPlayer == game.players[seat.player].id,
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
                RadialAction("New game", R.drawable.ic_settings) { onNewGame() },
                RadialAction("Who starts?", R.drawable.ic_first_player) { firstPlayer = game.players.random().id },
            ),
            onOpenChange = { radialOpen = it },
            onHover = { hovered = it },
            onMenu = onNewGame,
        )
    }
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
