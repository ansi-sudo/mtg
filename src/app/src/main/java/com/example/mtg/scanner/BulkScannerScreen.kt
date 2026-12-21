package com.example.mtg.scanner

import android.content.pm.ApplicationInfo
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mtg.R

@Composable
internal fun BulkScanner(viewModel: ScannerViewModel, onQuickScan: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.resetStatus() }
    val flash = rememberScanFeedback(viewModel.events)
    val context = LocalContext.current
    val isDebuggable = remember { context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }

    BulkScanSheetHost(state = state, onChoose = viewModel::choose) {
        BulkTrayHost(
            state = state,
            onChangeQuantity = viewModel::changeQuantity,
            onSwitchFinish = viewModel::switchFinish,
            onAddTestCards = viewModel::addTestCards.takeIf { isDebuggable },
        ) { peekHeight ->
            BulkGuideOverlay(highlight = state.status is ScanStatus.Added, foil = false, flash = flash, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                ScannedCount(state.cardCount)
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val frameBottom = with(LocalDensity.current) {
                    GuideFrame.rectIn(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()).bottom.toDp()
                }
                val controlsHeight = 52.dp
                val top = maxOf(frameBottom + 12.dp, (frameBottom + maxHeight - peekHeight) / 2 - controlsHeight / 2)
                Row(
                    modifier = Modifier.fillMaxWidth().offset(y = top),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    BulkCameraToggle(
                        label = "Torch",
                        icon = R.drawable.ic_flashlight_on,
                        on = state.torchOn,
                        onClick = viewModel::toggleTorch,
                    )
                    BulkCameraToggle(
                        label = "Quick scan",
                        icon = R.drawable.ic_document_scanner,
                        on = false,
                        onClick = onQuickScan,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannedCount(count: Int) {
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .height(44.dp)
            .padding(horizontal = 18.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Icon(painterResource(R.drawable.ic_style), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            RollingNumber(count, style = MaterialTheme.typography.titleMedium)
            Text(if (count == 1) " card" else " cards", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun BulkCameraToggle(
    label: String?,
    @DrawableRes icon: Int,
    on: Boolean,
    onClick: () -> Unit,
    contentDescription: String? = label,
    onBrush: Brush? = null,
    onContent: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val shape = CircleShape
    val onColor = MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = shape, color = Color.Transparent) {
        Row(
            modifier = Modifier
                .background(
                    brush = if (on) onBrush ?: SolidColor(onColor) else SolidColor(Color.Black.copy(alpha = 0.45f)),
                    shape = shape,
                )
                .border(1.dp, if (on) Color.Transparent else Color.White.copy(alpha = 0.35f), shape)
                .height(52.dp)
                .padding(horizontal = if (label == null) 14.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = if (on) onContent else Color.White
            Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
            if (label != null) {
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
            }
        }
    }
}

@Composable
private fun BulkGuideOverlay(highlight: Boolean, foil: Boolean, flash: ScanFlash, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val outline: Brush = when {
        highlight -> SolidColor(primary)
        foil -> Brush.sweepGradient(FoilColors + FoilColors.first())
        else -> SolidColor(Color.White)
    }
    Canvas(modifier) {
        val glow = flash.glow.value
        val rect = GuideFrame.rectIn(size.width, size.height)
        val corner = CornerRadius(rect.width() * 0.045f)
        val topLeft = Offset(rect.left, rect.top)
        val guideSize = Size(rect.width(), rect.height())

        val hole = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    rect.left, rect.top, rect.right, rect.bottom, corner
                )
            )
        }
        clipPath(hole, clipOp = ClipOp.Difference) {
            drawRect(Color.Black.copy(alpha = 0.45f))
        }
        if (glow > 0f) {
            drawRoundRect(primary.copy(alpha = 0.35f * glow), topLeft, guideSize, corner)
            val spread = 10.dp.toPx() * glow
            drawRoundRect(
                color = primary.copy(alpha = 0.5f * glow),
                topLeft = Offset(rect.left - spread / 2, rect.top - spread / 2),
                size = Size(rect.width() + spread, rect.height() + spread),
                cornerRadius = CornerRadius(corner.x + spread / 2),
                style = Stroke(width = spread),
            )
        }
        drawRoundRect(
            brush = outline,
            topLeft = topLeft,
            size = guideSize,
            cornerRadius = corner,
            style = Stroke(width = (if (highlight || foil) 4.dp.toPx() else 2.dp.toPx()) + 2.dp.toPx() * glow),
        )

        val tickAlpha = (glow / 0.35f).coerceIn(0f, 1f)
        if (tickAlpha > 0f) {
            val c = Offset(rect.centerX(), rect.centerY())
            val r = 36.dp.toPx() * flash.pop.value
            drawCircle(primary.copy(alpha = tickAlpha), radius = r, center = c)
            val tick = Path().apply {
                moveTo(c.x - 0.42f * r, c.y + 0.02f * r)
                lineTo(c.x - 0.12f * r, c.y + 0.32f * r)
                lineTo(c.x + 0.45f * r, c.y - 0.28f * r)
            }
            drawPath(
                tick,
                onPrimary.copy(alpha = tickAlpha),
                style = Stroke(width = 0.16f * r, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
