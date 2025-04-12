package com.example.mtg.ui.life

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Centre button of the life counter.
 *  - tap: opens the game menu
 *  - hold: actions pop out in a circle around the button, slide your finger onto one and let go.
 *    Let go anywhere else = nothing happens. Once open you can also just tap an action.
 *
 * Positions are offsets from the centre of the screen, first action straight up, then clockwise.
 */

internal class RadialAction(val label: String, @DrawableRes val icon: Int, val run: () -> Unit)

private val ButtonSize = 64.dp
private val ItemSize = 64.dp
private val ItemWidth = 112.dp
private val Radius = 112.dp
private val HitRadius = 44.dp

private fun angle(i: Int, count: Int) = -PI / 2 + 2 * PI * i / count

@Composable
internal fun BoxScope.CentreButtonWithRadial(
    open: Boolean,
    hovered: Int?,
    actions: List<RadialAction>,
    onOpenChange: (Boolean) -> Unit,
    onHover: (Int?) -> Unit,
    onMenu: () -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    val progress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "radial",
    )
    val centres = with(density) {
        actions.indices.map { i ->
            val a = angle(i, actions.size)
            Offset((Radius.toPx() * cos(a)).toFloat(), (Radius.toPx() * sin(a)).toFloat())
        }
    }
    val hitPx = with(density) { HitRadius.toPx() }

    fun choose(i: Int) {
        onOpenChange(false)
        onHover(null)
        actions[i].run()
    }

    if (progress > 0.01f) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    onOpenChange(false); onHover(null)
                },
        )
        actions.forEachIndexed { i, action ->
            RadialItem(
                action = action,
                highlighted = hovered == i,
                onClick = { choose(i) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        translationX = centres[i].x * progress
                        // the label hangs under the circle, shift so the circle is on the radius
                        translationY = centres[i].y * progress + (size.height - ItemSize.toPx()) / 2
                        scaleX = progress.coerceAtLeast(0f)
                        scaleY = progress.coerceAtLeast(0f)
                        alpha = progress.coerceIn(0f, 1f)
                    },
            )
        }
    }

    val currentOpen by rememberUpdatedState(open)
    val latestChoose by rememberUpdatedState<(Int) -> Unit>({ choose(it) })
    val latestOpenChange by rememberUpdatedState(onOpenChange)
    val latestHover by rememberUpdatedState(onHover)
    val latestMenu by rememberUpdatedState(onMenu)
    val latestCentres by rememberUpdatedState(centres)
    Box(
        Modifier
            .align(Alignment.Center)
            .size(ButtonSize)
            .background(scheme.primary, CircleShape)
            .border(3.dp, Color.Black, CircleShape)
            .pointerInput(actions.size) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // released before the long press timeout = tap
                    val tapped = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                            if (!change.pressed) {
                                change.consume()
                                return@withTimeoutOrNull true
                            }
                        }
                        @Suppress("UNREACHABLE_CODE") false
                    }
                    if (tapped == true) {
                        if (currentOpen) {
                            latestOpenChange(false); latestHover(null)
                        } else {
                            latestMenu()
                        }
                        return@awaitEachGesture
                    }
                    if (tapped == false) return@awaitEachGesture

                    latestOpenChange(true)
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    var over: Int? = null
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            over?.let { latestChoose(it) }
                            break
                        }
                        change.consume()
                        val at = change.position - middle
                        val now = latestCentres.indices.firstOrNull { (latestCentres[it] - at).getDistance() <= hitPx }
                        if (now != over) {
                            if (now != null) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            over = now
                            latestHover(now)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (open) R.drawable.ic_close else R.drawable.ic_more_horiz),
            contentDescription = "Menu",
            tint = scheme.onPrimary,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun RadialItem(action: RadialAction, highlighted: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val grow by animateFloatAsState(if (highlighted) 1.18f else 1f, label = "hover")
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.width(ItemWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(ItemSize)
                .graphicsLayer { scaleX = grow; scaleY = grow }
                .background(if (highlighted) scheme.primary else Color(0xFF1E1E1E), CircleShape)
                .border(2.dp, if (highlighted) scheme.primary else Color.White, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(action.icon),
                contentDescription = null,
                tint = if (highlighted) scheme.onPrimary else Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            action.label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}
