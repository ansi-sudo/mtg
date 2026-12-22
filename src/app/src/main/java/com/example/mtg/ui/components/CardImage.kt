package com.example.mtg.ui.components
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.mtg.data.model.Card
import com.example.mtg.ui.theme.ManaColors

const val CARD_ASPECT_RATIO = 63f / 88f

val CardShape = RoundedCornerShape(percent = 5)

fun Modifier.turnedSideways(active: Boolean): Modifier {
    if (!active) return this
    return layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else (width / CARD_ASPECT_RATIO).roundToInt()
        val long = minOf(width, (height / CARD_ASPECT_RATIO).roundToInt())
        val short = (long * CARD_ASPECT_RATIO).roundToInt()
        val placeable = measurable.measure(Constraints.fixed(short, long))
        layout(width, height) {
            placeable.placeWithLayer((width - short) / 2, (height - long) / 2) { rotationZ = 90f }
        }
    }
}

fun Modifier.turnedSideways(angle: () -> Float): Modifier = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else (width / CARD_ASPECT_RATIO).roundToInt()
    val long = minOf(width, (height / CARD_ASPECT_RATIO).roundToInt())
    val short = (long * CARD_ASPECT_RATIO).roundToInt()
    val degrees = angle()
    val f = (kotlin.math.abs(degrees) / 90f).coerceIn(0f, 1f)
    val w = lerp(width, short, f)
    val h = lerp(height, long, f)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(width, height) {
        placeable.placeWithLayer((width - w) / 2, (height - h) / 2) { rotationZ = degrees }
    }
}

private fun restAngle(card: Card, index: Int, frontTurned: Boolean): Float {
    val front = Math.floorMod(index, 2) == 0
    return if (front) (if (frontTurned) 90f else 0f) else (if (card.sidewaysBack) 90f else 0f)
}

fun sidewaysAngle(card: Card, rotation: Float, frontTurned: Boolean = card.sideways): Float {
    val index = Math.round(rotation / 180f)
    val offset = rotation - 180f * index
    val rest = restAngle(card, index, frontTurned)
    if (offset >= 0f) return rest
    val entry = -restAngle(card, index - 1, frontTurned)
    val t = ((offset + 90f) / 90f).coerceIn(0f, 1f)
    return entry + (rest - entry) * t * t * (3f - 2f * t)
}

fun sidewaysFraction(card: Card, rotation: Float): Float =
    (kotlin.math.abs(sidewaysAngle(card, rotation)) / 90f).coerceIn(0f, 1f)

fun sidewaysBounds(size: Size): Rect {
    val width = minOf(size.width, size.height / CARD_ASPECT_RATIO)
    val height = width * CARD_ASPECT_RATIO
    return Rect(Offset((size.width - width) / 2, (size.height - height) / 2), Size(width, height))
}

fun Modifier.collapsedSideways(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val collapsed = (placeable.width * CARD_ASPECT_RATIO).roundToInt()
    val height = lerp(placeable.height, collapsed, fraction())
    layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
}

@Composable
fun CardImage(
    card: Card,
    modifier: Modifier = Modifier,
    foil: Boolean = false,
    dimmed: Boolean = false,
    elevation: Dp = 0.dp,
    sheenVisibility: () -> Float = { 1f },
    sidewaysAngle: (() -> Float)? = null,
    shade: (DrawScope.() -> Unit)? = null,
    turned: Boolean = card.sideways,
) {
    Box(
        modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .let { if (sidewaysAngle != null) it.turnedSideways(sidewaysAngle) else it.turnedSideways(turned) }
            .shadow(elevation, CardShape, clip = false)
            .clip(CardShape)
    ) {
        CardPlaceholder(card, Modifier.fillMaxSize())
        if (!LocalInspectionMode.current) {
            AsyncImage(
                model = card.imageNormal,
                contentDescription = card.name,
                contentScale = ContentScale.Crop,
                colorFilter = if (dimmed) GrayscaleFilter else null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (dimmed) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        if (foil) FoilSheen(Modifier.fillMaxSize(), sheenVisibility)
        if (shade != null) Box(Modifier.fillMaxSize().drawBehind(shade))
    }
}

@Composable
fun CardArt(card: Card, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(gradientFor(card))))
        if (!LocalInspectionMode.current) {
            AsyncImage(
                model = card.imageArtCrop,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CardPlaceholder(card: Card, modifier: Modifier) {
    Box(
        modifier
            .background(Color(0xFF171513))
            .padding(4.dp)
            .clip(RoundedCornerShape(percent = 4))
            .background(Brush.linearGradient(gradientFor(card)))
    ) {
        Column(Modifier.padding(8.dp)) {
            Text(
                text = card.name,
                color = ManaColors.onColor(gradientFor(card).first()),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun gradientFor(card: Card): List<Color> = when {
    card.colorIdentity.size > 2 -> listOf(ManaColors.Gold, ManaColors.Gold.copy(alpha = 0.7f))
    else -> ManaColors.identityGradient(card.colorIdentity)
}

@Composable
fun FoilSheen(modifier: Modifier = Modifier, visibility: () -> Float = { 1f }) {
    val transition = rememberInfiniteTransition(label = "foil")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "foilShift",
    )
    Box(
        modifier.drawWithContent {
            drawContent()
            val p = progress.value
            fun smooth(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
            val fade = smooth(p / 0.2f) * smooth((1f - p) / 0.2f)
            val shown = visibility() * fade
            if (shown <= 0.001f) return@drawWithContent
            val shift = 0.25f + 1.5f * p
            val w = size.width
            val h = size.height
            val start = Offset(w * shift - w, h * shift - h)
            val end = Offset(w * shift, h * shift)
            drawRect(
                brush = Brush.linearGradient(
                    0.0f to Color.Transparent,
                    0.35f to Color(0x33FF80C0),
                    0.45f to Color(0x4080E0FF),
                    0.55f to Color(0x40FFF080),
                    0.65f to Color(0x3380FFB0),
                    1.0f to Color.Transparent,
                    start = start,
                    end = end,
                ),
                alpha = shown,
                blendMode = BlendMode.Screen,
            )
        }
    )
}

private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

internal const val CARD_BACK_URL = "https://backs.scryfall.io/normal/0/a/0aeebaf5-8c7d-4636-9e82-8c27447861f7.jpg"

@Composable
fun CardBackImage(
    card: Card,
    modifier: Modifier = Modifier,
    foil: Boolean = false,
    elevation: Dp = 0.dp,
    sheenVisibility: () -> Float = { 1f },
    sidewaysAngle: (() -> Float)? = null,
    shade: (DrawScope.() -> Unit)? = null,
) {
    Box(
        modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .let { if (sidewaysAngle != null) it.turnedSideways(sidewaysAngle) else it.turnedSideways(card.sidewaysBack) }
            .shadow(elevation, CardShape, clip = false)
            .clip(CardShape)
    ) {
        if (card.imageBack != null) CardPlaceholder(card, Modifier.fillMaxSize()) else GenericCardBack(Modifier.fillMaxSize())
        if (!LocalInspectionMode.current) {
            AsyncImage(
                model = card.imageBack ?: CARD_BACK_URL,
                contentDescription = if (card.imageBack != null) "${card.name}, back face" else "Card back",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (foil && card.imageBack != null) FoilSheen(Modifier.fillMaxSize(), sheenVisibility)
        if (shade != null) Box(Modifier.fillMaxSize().drawBehind(shade))
    }
}

@Composable
private fun GenericCardBack(modifier: Modifier) {
    Box(
        modifier
            .background(Color(0xFF171513))
            .padding(6.dp)
            .clip(RoundedCornerShape(percent = 4))
            .background(Brush.radialGradient(listOf(Color(0xFF8A5A33), Color(0xFF4A2E1A))))
            .drawWithContent {
                drawContent()
                drawOval(
                    Brush.radialGradient(listOf(Color(0xFFB98A55), Color(0xFF6B4426))),
                    topLeft = Offset(size.width * 0.12f, size.height * 0.18f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.64f),
                )
            }
    )
}

@Composable
fun FlippableCardImage(
    card: Card,
    modifier: Modifier = Modifier,
    foil: Boolean = false,
    elevation: Dp = 0.dp,
    flightKey: String? = null,
    rotation: Animatable<Float, AnimationVector1D> = remember(card.id) { Animatable(0f) },
    sidewaysScale: () -> Float = { 1f },
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var width by remember { mutableIntStateOf(1) }
    var dragStart by remember { mutableFloatStateOf(0f) }
    val tracker = remember { VelocityTracker() }

    val landing = spring<Float>(dampingRatio = 0.55f, stiffness = 220f)
    fun settle(target: Float, velocity: Float = 0f) {
        scope.launch { rotation.animateTo(target, landing, initialVelocity = velocity) }
    }

    val side by remember { derivedStateOf { kotlin.math.floor((rotation.value + 90f) / 180f).toInt() } }
    var lastSide by remember { mutableIntStateOf(side) }
    LaunchedEffect(side) {
        if (side != lastSide) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        lastSide = side
    }

    if (flightKey != null) {
        val faceDown by remember { derivedStateOf { kotlin.math.round(rotation.targetValue / 180f).toInt() % 2 != 0 } }
        LaunchedEffect(faceDown, card) {
            if (faceDown) FaceDownCards.byKey[flightKey] = card else FaceDownCards.byKey.remove(flightKey)
        }
        DisposableEffect(flightKey) { onDispose { FaceDownCards.byKey.remove(flightKey) } }
    }

    Box(
        modifier
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(card.id) {
                detectTapGestures {
                    val next = kotlin.math.round(rotation.targetValue / 180f) * 180f + 180f
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    settle(next, 900f)
                }
            }
            .pointerInput(card.id) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        scope.launch { rotation.stop() }
                        dragStart = kotlin.math.round(rotation.value / 180f) * 180f
                        tracker.resetTracking()
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch { rotation.snapTo(rotation.value + dx / width * 180f) }
                    },
                    onDragEnd = {
                        val velocity = tracker.calculateVelocity().x / width * 180f
                        val moved = rotation.value - dragStart
                        val target = when {
                            velocity > 350f || (velocity > -350f && moved > 60f) -> dragStart + 180f
                            velocity < -350f || moved < -60f -> dragStart - 180f
                            else -> dragStart
                        }
                        settle(target, velocity.coerceIn(-2400f, 2400f))
                    },
                    onDragCancel = { settle(kotlin.math.round(rotation.value / 180f) * 180f) },
                )
            }
            .graphicsLayer {
                val r = rotation.value
                val edge = kotlin.math.abs(kotlin.math.sin(Math.toRadians(r.toDouble()))).toFloat()
                rotationY = r
                scaleX = 1f - 0.16f * edge
                scaleY = 1f - 0.16f * edge
                rotationZ = -1.5f * kotlin.math.sin(Math.toRadians(r.toDouble())).toFloat()
                cameraDistance = 16f * density
            }
    ) {
        val turned = ((rotation.value % 360f) + 360f) % 360f
        val shade: DrawScope.(Boolean) -> Unit = { mirrored -> drawFlipShade(rotation.value, foil, mirrored) }
        val turn = { sidewaysAngle(card, rotation.value) * sidewaysScale() }
        val sheen = {
            val edge = kotlin.math.abs(kotlin.math.sin(Math.toRadians(rotation.value.toDouble()))).toFloat()
            (1f - edge * 8f).coerceIn(0f, 1f)
        }
        if (turned in 90f..270f) {
            CardBackImage(card, Modifier.graphicsLayer { rotationY = 180f }, foil = foil, elevation = elevation, sheenVisibility = sheen, sidewaysAngle = turn, shade = { shade(true) })
        } else {
            CardImage(card, foil = foil, elevation = elevation, sheenVisibility = sheen, sidewaysAngle = turn, shade = { shade(false) })
        }
    }
}

private fun DrawScope.drawFlipShade(r: Float, foil: Boolean, mirrored: Boolean) {
    val edge = kotlin.math.abs(kotlin.math.sin(Math.toRadians(r.toDouble()))).toFloat()
    if (edge <= 0.01f) return
    val area = Rect(Offset.Zero, size)
    val corner = androidx.compose.ui.geometry.CornerRadius(area.minDimension * 0.05f)
    withTransform({ if (mirrored) scale(-1f, 1f, center) }) {
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.45f * edge * edge),
                        topLeft = area.topLeft,
                        size = area.size,
                        cornerRadius = corner,
                    )
                    val t = (((r % 180f) + 180f) % 180f) / 180f
                    val x = area.left + area.width * (1.4f - 1.8f * t)
                    val reach = area.width * if (foil) 0.5f else 0.35f
                    if (foil) {
                        val strength = (edge * 1.2f).coerceAtMost(0.38f)
                        val card = Path().apply { addRoundRect(RoundRect(area, corner)) }
                        clipPath(card) {
                            drawContext.canvas.saveLayer(area, Paint().apply { blendMode = BlendMode.Screen })
                            val pw = area.width * 1.6f
                            val ph = area.height * 1.2f
                            drawImage(
                                FoilNoise,
                                dstOffset = IntOffset(
                                    (area.center.x - pw / 2 + (0.5f - t) * area.width * 0.6f).toInt(),
                                    (area.center.y - ph / 2).toInt(),
                                ),
                                dstSize = IntSize(pw.toInt(), ph.toInt()),
                                alpha = strength,
                                filterQuality = FilterQuality.Low,
                            )
                            drawRect(
                                topLeft = area.topLeft,
                                size = area.size,
                                brush = Brush.horizontalGradient(
                                    0f to Color.White.copy(alpha = 0.45f),
                                    0.5f to Color.White,
                                    1f to Color.White.copy(alpha = 0.45f),
                                    startX = x - area.width,
                                    endX = x + area.width,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                            drawContext.canvas.restore()
                        }
                    } else {
                        drawRoundRect(
                            Brush.horizontalGradient(
                                0f to Color.Transparent,
                                0.5f to Color.White.copy(alpha = 0.28f * edge),
                                1f to Color.Transparent,
                                startX = x - reach,
                                endX = x + reach,
                            ),
                            topLeft = area.topLeft,
                            size = area.size,
                            cornerRadius = corner,
                            blendMode = BlendMode.Screen,
                        )
                    }
    }
}

private val FoilNoise: ImageBitmap by lazy {
    val w = 7
    val h = 9
    val random = java.util.Random(7)
    val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    for (y in 0 until h) for (x in 0 until w) {
        val hue = (x * 38f + y * 26f + random.nextFloat() * 50f) % 360f
        bitmap.setPixel(x, y, android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.45f, 1f)))
    }
    bitmap.asImageBitmap()
}
