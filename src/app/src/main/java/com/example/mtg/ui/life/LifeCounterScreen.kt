package com.example.mtg.ui.life

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.data.life.LifeGame
import com.example.mtg.data.life.LifePlayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Life counter. 2 players face each other (top one upside down). 3-4 players sit on the
 * long sides: left column turned 90° one way, right column the other way, so everyone
 * reads their own number. Settings button in the middle.
 *
 * TODO: remember the game when leaving, undo, 5-6 players
 */

val PlayerColors = listOf(
    Color(0xFF7C4DFF), Color(0xFFFF7043), Color(0xFF26A69A), Color(0xFFEC407A),
    Color(0xFF42A5F5), Color(0xFF9CCC65),
)

@Composable
fun LifeCounterScreen() {
    var game by remember { mutableStateOf(LifeGame.newGame(2, 20)) }
    // every change pushes the previous game, undo pops it. Quick taps on the same player
    // still undo one step at a time, which is a bit annoying but fine for now
    val undo = remember { ArrayDeque<LifeGame>() }
    var showSettings by remember { mutableStateOf(false) }
    val change: (Int, Int) -> Unit = { id, delta ->
        undo.addLast(game)
        if (undo.size > 200) undo.removeFirst()
        game = game.changeLife(id, delta, System.currentTimeMillis())
    }

    Box(Modifier.fillMaxSize().background(Color.Black).padding(6.dp)) {
        val players = game.players
        if (players.size == 2) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayerPanel(players[0], change, rotation = 180f, modifier = Modifier.weight(1f))
                PlayerPanel(players[1], change, rotation = 0f, modifier = Modifier.weight(1f))
            }
        } else {
            // odd player out gets the bottom row
            val left = players.filterIndexed { i, _ -> i % 2 == 0 }
            val right = players.filterIndexed { i, _ -> i % 2 == 1 }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    left.forEach { PlayerPanel(it, change, rotation = 90f, modifier = Modifier.weight(1f)) }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    right.forEach { PlayerPanel(it, change, rotation = -90f, modifier = Modifier.weight(1f)) }
                }
            }
        }
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledIconButton(
                onClick = { undo.removeLastOrNull()?.let { game = it } },
                modifier = Modifier.size(56.dp),
            ) { Icon(Icons.Filled.Refresh, contentDescription = "Undo") }
            FilledIconButton(
                onClick = { showSettings = true },
                modifier = Modifier.size(56.dp),
            ) { Icon(Icons.Filled.Settings, contentDescription = "Game settings") }
        }
    }

    if (showSettings) GameDialog(
        game = game,
        onDismiss = { showSettings = false },
        onStart = { players, life ->
            undo.addLast(game)
            game = LifeGame.newGame(players, life, game)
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
                    (2..4).forEach { n -> FilterChip(players == n, onClick = { players = n }, label = { Text("$n") }) }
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
private fun PlayerPanel(player: LifePlayer, onChange: (Int, Int) -> Unit, rotation: Float, modifier: Modifier = Modifier) {
    val out = player.outReason != null
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(if (out) Color.DarkGray else PlayerColors[player.color % PlayerColors.size]),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().rotate(rotation), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxSize()) {
                RepeatArea(onStep = { onChange(player.id, -1) }, Modifier.weight(1f).fillMaxHeight())
                RepeatArea(onStep = { onChange(player.id, 1) }, Modifier.weight(1f).fillMaxHeight())
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(player.name, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.titleMedium)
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
