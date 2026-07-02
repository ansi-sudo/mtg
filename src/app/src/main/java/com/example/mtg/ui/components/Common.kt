package com.example.mtg.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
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

/*
 * Shared element "card flies from the grid to the card page".
 * NavHost sits inside a SharedTransitionLayout; each destination provides its
 * AnimatedVisibilityScope. Grid tile and card page use the same key, which is passed
 * along in the route (a card can be in several grids at once, so the id alone isn't enough).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCardElement(key: String): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@sharedCardElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
        )
    }
}
