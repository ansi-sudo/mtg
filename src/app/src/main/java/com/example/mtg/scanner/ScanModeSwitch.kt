package com.example.mtg.scanner

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.ScanMode

private val SegmentWidth = 112.dp
private val SegmentHeight = 44.dp
private val SwipeDistance = 56.dp

@Composable
internal fun ScanModeSwitch(mode: ScanMode, onSelect: (ScanMode) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val position by animateFloatAsState(
        targetValue = mode.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "mode",
    )
    Box(
        modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .graphicsLayer { translationX = position * SegmentWidth.toPx() }
                .width(SegmentWidth)
                .height(SegmentHeight)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        Row(Modifier.selectableGroup()) {
            ScanMode.entries.forEach { option ->
                ScanModeSegment(option, selected = option == mode) {
                    if (option != mode) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(option)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanModeSegment(mode: ScanMode, selected: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (selected) MaterialTheme.colorScheme.onPrimary else Color.White, label = "tint")
    Row(
        modifier = Modifier
            .width(SegmentWidth)
            .height(SegmentHeight)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(mode.switchIcon()), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(mode.label, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}

@DrawableRes
private fun ScanMode.switchIcon(): Int = when (this) {
    ScanMode.Quick -> R.drawable.ic_document_scanner
    ScanMode.Bulk -> R.drawable.ic_style
}

internal fun Modifier.swipeBetweenScanModes(enabled: Boolean, onSelect: (ScanMode) -> Unit): Modifier = composed {
    val select by rememberUpdatedState(onSelect)
    val haptics = LocalHapticFeedback.current
    if (!enabled) return@composed Modifier
    pointerInput(Unit) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                if (kotlin.math.abs(dragged) >= SwipeDistance.toPx()) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    select(if (dragged < 0) ScanMode.Bulk else ScanMode.Quick)
                }
            },
        ) { _, amount -> dragged += amount }
    }
}
