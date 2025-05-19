package com.example.mtg.ui.card

import com.example.mtg.R
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.example.mtg.ui.components.CARD_ASPECT_RATIO
import com.example.mtg.ui.components.CardShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

/*
 * Fullscreen art. Pinch to zoom (1x..5x), drag to pan while zoomed, double tap toggles 2.5x
 * around the tapped point, single tap hides the title/close button.
 *
 * Shows Art Series scans: the art is printed sideways on those, so the image gets turned
 * a quarter clockwise to be landscape.
 */
@Composable
fun ArtViewer(imageUrl: String, title: String, subtitle: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val scope = rememberCoroutineScope()
        val zoom = remember { Animatable(1f) }
        var pan by remember { mutableStateOf(Offset.Zero) }
        var chrome by remember { mutableStateOf(true) }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { chrome = !chrome },
                        onDoubleTap = { at ->
                            scope.launch {
                                if (zoom.value > 1.01f) {
                                    pan = Offset.Zero
                                    zoom.animateTo(1f, spring())
                                } else {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    pan = (center - at) * 1.5f
                                    zoom.animateTo(2.5f, spring())
                                }
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val z = (zoom.value * zoomChange).coerceIn(1f, 5f)
                        scope.launch { zoom.snapTo(z) }
                        if (z > 1.01f) {
                            val maxX = size.width * (z - 1f) / 2f
                            val maxY = size.height * (z - 1f) / 2f
                            pan = Offset(
                                (pan.x + panChange.x).coerceIn(-maxX, maxX),
                                (pan.y + panChange.y).coerceIn(-maxY, maxY),
                            )
                        } else {
                            pan = Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!LocalInspectionMode.current) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .aspectRatio(1f / CARD_ASPECT_RATIO)
                        .graphicsLayer {
                            scaleX = zoom.value
                            scaleY = zoom.value
                            translationX = pan.x
                            translationY = pan.y
                        }
                        .clip(CardShape),
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "$title, $subtitle",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().quarterTurnClockwise(),
                    )
                }
            }
            if (chrome) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
                ) { Icon(painterResource(R.drawable.ic_close), "Close", tint = Color.White) }
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

// lays the child out with swapped constraints and rotates it, so it takes the rotated size
internal fun Modifier.quarterTurnClockwise(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        Constraints(
            minWidth = constraints.minHeight, maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth, maxHeight = constraints.maxWidth,
        )
    )
    layout(placeable.height, placeable.width) {
        placeable.placeWithLayer(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) { rotationZ = 90f }
    }
}
