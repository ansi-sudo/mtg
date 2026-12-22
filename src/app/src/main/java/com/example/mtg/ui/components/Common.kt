package com.example.mtg.ui.components

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import coil3.compose.rememberAsyncImagePainter
import com.example.mtg.data.model.Card
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Currency
import com.example.mtg.data.settings.PriceMarket
import com.example.mtg.data.settings.PriceSettings

fun formatPrice(value: Double, market: PriceMarket = PriceSettings.market): String =
    currencyFormats.getOrPut(market) {
        NumberFormat.getCurrencyInstance().apply { currency = Currency.getInstance(market.currency) }
    }.format(value)
private val currencyFormats = mutableMapOf<PriceMarket, NumberFormat>()
fun formatPriceOrDash(value: Double?): String = value?.let(::formatPrice) ?: "—"

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0 } ?: 1.0
        val stroke = 3.dp.toPx()
        val points = values.mapIndexed { i, v ->
            Offset(
                x = size.width * i / (values.size - 1),
                y = stroke + (size.height - 2 * stroke) * (1f - ((v - min) / range).toFloat()),
            )
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.25f), Color.Transparent)))
        drawPath(line, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = stroke * 1.6f, center = points.last())
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

const val CARD_FLIGHT_MILLIS = 300
val CardFlightEasing = FastOutSlowInEasing

const val SCAN_KEY_PREFIX = "scan-"
const val SCAN_FLIGHT_MILLIS = 500
private const val SCAN_FADE_MILLIS = 350
private val ScanFlightEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun cardFlight(key: String) =
    if (key.startsWith(SCAN_KEY_PREFIX)) tween<Rect>(SCAN_FLIGHT_MILLIS, easing = ScanFlightEasing)
    else tween<Rect>(CARD_FLIGHT_MILLIS, easing = CardFlightEasing)

object OpenCard {
    var key by mutableStateOf<String?>(null)
}

object UprightCards {
    val keys = mutableStateSetOf<String>()
    var opened by mutableStateOf<String?>(null)
}

object LandscapeCards {
    val keys = mutableStateSetOf<String>()
    var opened by mutableStateOf<String?>(null)
}

object FaceDownCards {
    val byKey = mutableStateMapOf<String, Card>()
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCardElement(key: String, arrivalTurn: Boolean = true): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedVisibilityScope.current ?: return this
    val config = remember(animatedScope) {
        object : SharedTransitionScope.SharedContentConfig {
            override val SharedTransitionScope.SharedContentState.isEnabled: Boolean
                get() = animatedScope.transition.run { isRunning || currentState != targetState }
        }
    }
    val shared = with(sharedScope) {
        this@sharedCardElement.sharedElement(
            sharedContentState = rememberSharedContentState(key, config),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ -> cardFlight(key) },
        )
    }
    if (key.startsWith(SCAN_KEY_PREFIX)) return shared.fadeInOnArrival(animatedScope)
    if (!arrivalTurn) return shared

    val faceDown = FaceDownCards.byKey[key]
    val turn by animatedScope.transition.animateFloat(
        transitionSpec = { tween(CARD_FLIGHT_MILLIS, easing = CardFlightEasing) },
        label = "arrival turn",
    ) { state -> if (state != EnterExitState.Visible && faceDown != null) 180f else 0f }
    if (faceDown == null && turn == 0f) return shared

    val back = rememberAsyncImagePainter(faceDown?.imageBack ?: CARD_BACK_URL)
    return shared
        .graphicsLayer {
            rotationY = turn
            cameraDistance = 16f * density
        }
        .drawWithContent {
            if (turn <= 90f || faceDown == null) {
                drawContent()
            } else {
                val angle = sidewaysAngle(faceDown, turn, faceDown.sideways && key !in UprightCards.keys)
                val fraction = (kotlin.math.abs(angle) / 90f).coerceIn(0f, 1f)
                val long = minOf(size.width, size.height / CARD_ASPECT_RATIO)
                val short = long * CARD_ASPECT_RATIO
                val face = Size(
                    size.width + (short - size.width) * fraction,
                    size.height + (long - size.height) * fraction,
                )
                val origin = Offset((size.width - face.width) / 2, (size.height - face.height) / 2)
                val corner = CornerRadius(minOf(face.width, face.height) * 0.05f)
                scale(-1f, 1f) {
                    rotate(angle) {
                        translate(origin.x, origin.y) {
                            clipPath(Path().apply { addRoundRect(RoundRect(face.toRect(), corner)) }) {
                                drawRect(Color(0xFF171513))
                                with(back) { draw(face) }
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun Modifier.fadeInOnArrival(scope: AnimatedVisibilityScope): Modifier {
    val shown by scope.transition.animateFloat(
        transitionSpec = { tween(SCAN_FADE_MILLIS, easing = LinearEasing) },
        label = "arrival fade",
    ) { state -> if (state == EnterExitState.PreEnter) 0f else 1f }
    return graphicsLayer {
        alpha = shown
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}
