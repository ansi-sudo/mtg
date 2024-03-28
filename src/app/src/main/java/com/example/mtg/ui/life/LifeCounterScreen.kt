package com.example.mtg.ui.life

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Life counter, first try. Two players facing each other (top one is upside down so
 * the phone can lie flat between them). Tap the left half for -1, right half for +1.
 *
 * TODO: more players, starting life presets, undo
 */

private val PlayerColors = listOf(Color(0xFF7C4DFF), Color(0xFFFF7043))

@Composable
fun LifeCounterScreen() {
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        PlayerPanel(PlayerColors[0], Modifier.weight(1f).rotate(180f))
        PlayerPanel(PlayerColors[1], Modifier.weight(1f).padding(top = 8.dp))
    }
}

@Composable
private fun PlayerPanel(color: Color, modifier: Modifier = Modifier) {
    var life by rememberSaveable { mutableIntStateOf(20) }
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.fillMaxSize()) {
            RepeatArea(onStep = { life-- }, Modifier.weight(1f).fillMaxHeight())
            RepeatArea(onStep = { life++ }, Modifier.weight(1f).fillMaxHeight())
        }
        Text(
            life.toString(),
            style = MaterialTheme.typography.displayLarge,
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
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
