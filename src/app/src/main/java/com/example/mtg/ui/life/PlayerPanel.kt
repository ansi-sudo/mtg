package com.example.mtg.ui.life

import com.example.mtg.R
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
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
internal fun PlayerPanel(
    player: LifePlayer,
    onChange: (Int, Int) -> Unit,
    rotation: Int,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    first: Boolean = false,
) {
    val out = player.outReason != null
    val ring by animateDpAsState(if (first) 6.dp else 0.dp, label = "firstRing")
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(if (out) Color.DarkGray else playerColor(player.color))
            .border(ring, Color.White, RoundedCornerShape(24.dp)),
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
                if (first) Text("Goes first", color = Color.White, style = MaterialTheme.typography.labelLarge)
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
internal fun PlayerDialog(player: LifePlayer, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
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
