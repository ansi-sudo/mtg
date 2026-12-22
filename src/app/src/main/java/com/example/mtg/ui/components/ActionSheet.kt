package com.example.mtg.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.example.mtg.R
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ActionSheet(onDismiss, rememberModalBottomSheetState(skipPartiallyExpanded = true), content)
}

@ExperimentalMaterial3Api
@Composable
internal fun ActionSheet(
    onDismiss: () -> Unit,
    sheetState: SheetState,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp), content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
internal class SheetHandOff(val state: SheetState, private val hide: (() -> Unit) -> Unit) {
    fun then(action: () -> Unit): () -> Unit = { hide(action) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberSheetHandOff(onDismiss: () -> Unit): SheetHandOff {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    return remember(state) {
        SheetHandOff(state) { action ->
            if (state.isVisible) scope.launch { state.hide() }.invokeOnCompletion { dismiss(); action() }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActionSheetHeader(title: String, subtitle: String, leading: @Composable (Modifier) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading(Modifier.width(52.dp).graphicsLayer { rotationZ = -6f })
        Column(Modifier.padding(start = 18.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
internal fun ActionChevron() {
    Icon(
        painterResource(R.drawable.ic_expand_more),
        null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.graphicsLayer { rotationZ = -90f },
    )
}

@Composable
internal fun ActionSwitch(checked: Boolean, thumbIcon: Int, onToggle: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = { onToggle() },
        thumbContent = if (checked) {
            { Icon(painterResource(thumbIcon), null, Modifier.size(SwitchDefaults.IconSize)) }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onTertiary,
            checkedTrackColor = c.tertiary,
            checkedIconColor = c.tertiary,
        ),
    )
}

internal class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cubics = morph.asCubics(progress)
        if (cubics.isNotEmpty()) {
            path.moveTo(cubics[0].anchor0X * size.width, cubics[0].anchor0Y * size.height)
            for (k in cubics) {
                path.cubicTo(
                    k.control0X * size.width, k.control0Y * size.height,
                    k.control1X * size.width, k.control1Y * size.height,
                    k.anchor1X * size.width, k.anchor1Y * size.height,
                )
            }
            path.close()
        }
        return Outline.Generic(path)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActionSheetRow(
    index: Int,
    count: Int,
    title: String,
    supporting: String?,
    icon: Int,
    shape: RoundedPolygon,
    onClick: () -> Unit,
    selected: Boolean = false,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val morph = remember(shape) { Morph(MaterialShapes.Circle, shape) }

    val order = if (danger) count + 5 else index
    val enter = remember { Animatable(0f) }
    val enterSpec = motion.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        delay(40L * order.coerceAtMost(6))
        enter.animateTo(1f, enterSpec)
    }

    val morphProgress by animateFloatAsState(if (pressed || selected) 1f else 0f, motion.defaultSpatialSpec(), label = "morph")
    val spin by animateFloatAsState(if (pressed || selected) 90f else 0f, motion.defaultSpatialSpec(), label = "spin")
    val inner by animateDpAsState(if (pressed) 28.dp else 4.dp, motion.fastSpatialSpec(), label = "corner")
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, motion.fastSpatialSpec(), label = "squish")
    val rowColor by animateColorAsState(
        if (selected) c.tertiaryContainer else c.surfaceContainerHigh,
        motion.defaultEffectsSpec(),
        label = "row",
    )
    val iconBg by animateColorAsState(
        when {
            selected -> c.tertiary
            danger -> c.errorContainer
            else -> c.secondaryContainer
        },
        motion.defaultEffectsSpec(),
        label = "iconBg",
    )
    val iconFg = when {
        selected -> c.onTertiary
        danger -> c.onErrorContainer
        else -> c.onSecondaryContainer
    }
    val titleColor = when {
        danger -> c.error
        selected -> c.onTertiaryContainer
        else -> c.onSurface
    }

    val outer = 28.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
        color = rowColor,
        interactionSource = interaction,
        modifier = Modifier
            .padding(bottom = 2.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val p = enter.value
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 24.dp.toPx()
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(start = 14.dp, end = 18.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .graphicsLayer { rotationZ = spin }
                    .background(iconBg, MorphShape(morph, morphProgress)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = -spin },
                )
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = titleColor)
                if (supporting != null) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) c.onTertiaryContainer.copy(alpha = 0.8f) else c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}
