package com.example.mtg.ui.life

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private enum class Press { Tap, Flick, Hold, Cancelled }

internal class RadialAction(val label: String, @param:DrawableRes val icon: Int, val run: () -> Unit)

private val ButtonSize = 64.dp
private val ItemSize = 64.dp
private val Radius = 112.dp
private val HitRadius = 44.dp
private val FlickDistance = 28.dp

private fun angle(i: Int, count: Int, facing: Int) = -PI / 2 + 2 * PI * i / count + facing * PI / 180

internal fun sideOf(v: Offset, twoPlayers: Boolean): Int = when {
    twoPlayers || abs(v.y) >= abs(v.x) -> if (v.y >= 0f) 0 else 180
    v.x > 0f -> 270
    else -> 90
}

@Composable
internal fun BoxScope.CentreButtonWithRadial(
    centreX: Dp,
    centreY: Dp,
    open: Boolean,
    hovered: Int?,
    facing: Int,
    twoPlayers: Boolean,
    actions: List<RadialAction>,
    onOpenChange: (Boolean) -> Unit,
    onHover: (Int?) -> Unit,
    onMenu: (facing: Int?) -> Unit,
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
            val a = angle(i, actions.size, facing)
            Offset((Radius.toPx() * cos(a)).toFloat(), (Radius.toPx() * sin(a)).toFloat())
        }
    }
    val hitPx = with(density) { HitRadius.toPx() }
    val flickPx = with(density) { FlickDistance.toPx() }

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
                    .align(Alignment.TopStart)
                    .offset(x = centreX - ItemWidth / 2, y = centreY - ItemSize / 2)
                    .graphicsLayer {
                        translationX = centres[i].x * progress
                        translationY = centres[i].y * progress
                        scaleX = progress.coerceAtLeast(0f)
                        scaleY = progress.coerceAtLeast(0f)
                        alpha = progress.coerceIn(0f, 1f)
                        rotationZ = facing.toFloat()
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, ItemSize.toPx() / 2 / size.height)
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
    val latestTwoPlayers by rememberUpdatedState(twoPlayers)
    Box(
        Modifier
            .align(Alignment.TopStart)
            .offset(x = centreX - ButtonSize / 2, y = centreY - ButtonSize / 2)
            .size(ButtonSize)
            .background(scheme.primary, CircleShape)
            .border(3.dp, Color.Black, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = "Life counter menu"
                onClick(label = "Open menu") { onMenu(null); true }
                onLongClick(label = "Quick actions") { onOpenChange(true); true }
            }
            .pointerInput(actions.size) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var travel = Offset.Zero
                    val press = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull Press.Cancelled
                            travel = change.position - down.position
                            if (!change.pressed) {
                                change.consume()
                                return@withTimeoutOrNull if (travel.getDistance() > flickPx) Press.Flick else Press.Tap
                            }
                        }
                        @Suppress("UNREACHABLE_CODE") Press.Cancelled
                    } ?: Press.Hold
                    when (press) {
                        Press.Cancelled -> return@awaitEachGesture
                        Press.Tap, Press.Flick -> {
                            if (currentOpen) {
                                latestOpenChange(false); latestHover(null)
                            } else if (press == Press.Flick) {
                                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                latestMenu(sideOf(travel, latestTwoPlayers))
                            } else {
                                latestMenu(null)
                            }
                            return@awaitEachGesture
                        }
                        Press.Hold -> Unit
                    }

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
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier.size(30.dp),
        )
    }
}

private val ItemWidth = 112.dp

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
                .clickable(onClickLabel = action.label, onClick = onClick),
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

private const val UNLOCK_MS = 900

@Composable
internal fun BoxScope.LockButton(centreX: Dp, centreY: Dp, onUnlock: () -> Unit) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val hold = remember { Animatable(0f) }
    val latestUnlock by rememberUpdatedState(onUnlock)
    Box(
        Modifier
            .align(Alignment.TopStart)
            .offset(x = centreX - ButtonSize / 2, y = centreY - ButtonSize / 2)
            .size(ButtonSize)
            .background(Color.Black, CircleShape)
            .border(3.dp, scheme.primary, CircleShape)
            .drawBehind {
                if (hold.value > 0f) drawArc(scheme.primary, -90f, 360f * hold.value, useCenter = true)
            }
            .semantics {
                role = Role.Button
                contentDescription = "Table locked"
                onLongClick(label = "Unlock") { onUnlock(); true }
            }
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val fill = launch {
                            hold.animateTo(1f, tween(UNLOCK_MS, easing = LinearEasing))
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            latestUnlock()
                        }
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        fill.cancel()
                        launch { hold.animateTo(0f, tween(200)) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = if (hold.value > 0.5f) scheme.onPrimary else Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}
