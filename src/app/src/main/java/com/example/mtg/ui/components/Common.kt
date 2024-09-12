package com.example.mtg.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import java.text.NumberFormat
import java.util.Currency

// Cardmarket prices are always EUR. Format with the phone's locale so it's "12,50 €" in
// Germany and "€12.50" in English.
private val euroFormat: NumberFormat = NumberFormat.getCurrencyInstance().apply {
    currency = Currency.getInstance("EUR")
}

fun formatPrice(value: Double): String = euroFormat.format(value)

fun formatPriceOrDash(value: Double?): String = value?.let(::formatPrice) ?: "—"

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
            state = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
        )
    }
}
