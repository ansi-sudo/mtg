package com.example.mtg.ui.card

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.example.mtg.R
import com.example.mtg.data.scryfall.ArtRelease
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import com.example.mtg.ui.components.CARD_ASPECT_RATIO
import com.example.mtg.ui.components.CardShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ArtViewer(imageUrl: String, title: String, subtitle: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val scope = rememberCoroutineScope()
        val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        val fast = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) { appear.animateTo(1f, spatial) }

        val zoom = remember { Animatable(1f) }
        var pan by remember { mutableStateOf(Offset.Zero) }
        val rotation = remember { Animatable(0f) }
        var multiTouch by remember { mutableStateOf(false) }
        val dismissY = remember { Animatable(0f) }
        var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(1, 1)) }
        var chrome by remember { mutableStateOf(true) }
        val fade = (abs(dismissY.value) / (size.height * 0.4f)).coerceIn(0f, 1f)

        fun close() = scope.launch {
            appear.animateTo(0f, fast)
            onDismiss()
        }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = appear.value }
                .background(Color.Black.copy(alpha = 1f - fade))
                .pointerInput(Unit) { size = this.size }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        multiTouch = false
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Final)
                            if (e.changes.count { it.pressed } > 1) multiTouch = true
                        } while (e.changes.any { it.pressed })
                        scope.launch { rotation.animateTo(nearestQuarterTurn(rotation.value), spatial) }
                        if (zoom.value <= 1.01f) {
                            if (!multiTouch && abs(dismissY.value) > this.size.height * 0.15f) close()
                            else scope.launch { dismissY.animateTo(0f, spatial) }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { chrome = !chrome },
                        onDoubleTap = { at ->
                            scope.launch {
                                if (zoom.value > 1.01f) {
                                    pan = Offset.Zero
                                    zoom.animateTo(1f, spatial)
                                } else {
                                    val center = Offset(this@pointerInput.size.width / 2f, this@pointerInput.size.height / 2f)
                                    pan = (center - at) * 1.5f
                                    zoom.animateTo(2.5f, spatial)
                                }
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, panChange, zoomChange, rotationChange ->
                        if (rotationChange != 0f) scope.launch { rotation.snapTo(rotation.value + rotationChange) }
                        val z = (zoom.value * zoomChange).coerceIn(1f, 5f)
                        scope.launch { zoom.snapTo(z) }
                        if (z > 1.01f) {
                            val maxX = this.size.width * (z - 1f) / 2f
                            val maxY = this.size.height * (z - 1f) / 2f
                            pan = Offset(
                                (pan.x + panChange.x).coerceIn(-maxX, maxX),
                                (pan.y + panChange.y).coerceIn(-maxY, maxY),
                            )
                        } else {
                            pan = Offset.Zero
                            if (!multiTouch) scope.launch { dismissY.snapTo(dismissY.value + panChange.y) }
                        }
                    }
                },
        ) {
            if (!LocalInspectionMode.current) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 72.dp)
                        .graphicsLayer {
                            val grow = 0.92f + 0.08f * appear.value
                            val scale = zoom.value * grow * rotatedFit(this.size, rotation.value)
                            scaleX = scale
                            scaleY = scale
                            rotationZ = rotation.value
                            translationX = pan.x
                            translationY = pan.y + dismissY.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f / CARD_ASPECT_RATIO).clip(CardShape)) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "$title, $subtitle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().quarterTurnClockwise(),
                        )
                    }
                }
            }

            val chromeAlpha = if (chrome) (1f - fade * 2f).coerceAtLeast(0f) else 0f
            FilledTonalIconButton(
                onClick = { close() },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White,
                ),
                enabled = chromeAlpha > 0f,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp)
                    .graphicsLayer { alpha = chromeAlpha },
            ) { Icon(painterResource(R.drawable.ic_close), "Close") }

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha }
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
    }
}

private fun nearestQuarterTurn(degrees: Float): Float = (degrees / 90f).roundToInt() * 90f

private fun rotatedFit(area: Size, degrees: Float): Float {
    val width = min(area.width, area.height / CARD_ASPECT_RATIO)
    val height = width * CARD_ASPECT_RATIO
    if (width <= 0f) return 1f
    val radians = Math.toRadians(degrees.toDouble())
    val cosine = abs(cos(radians)).toFloat()
    val sine = abs(sin(radians)).toFloat()
    return min(
        area.width / (width * cosine + height * sine),
        area.height / (width * sine + height * cosine),
    )
}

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArtPreviewTile(art: ArtRelease, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        if (pressed) 16.dp else 28.dp,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "artTileCorner",
    )
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "artTileScale",
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier
            .fillMaxWidth()
            .height(156.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (!LocalInspectionMode.current) {
                Box(Modifier.align(Alignment.Center).requiredSize(maxWidth, maxWidth * CARD_ASPECT_RATIO)) {
                    AsyncImage(
                        model = art.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().quarterTurnClockwise(),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.35f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.75f),
                        )
                    )
            )
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "View art",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_open_in_full), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
