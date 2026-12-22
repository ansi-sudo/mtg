package com.example.mtg.scanner

import android.content.pm.ApplicationInfo
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mtg.R

@Composable
internal fun BulkScanner(viewModel: ScannerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.resetStatus() }
    rememberScanFeedback(viewModel.events)
    val context = LocalContext.current
    val isDebuggable = remember { context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }

    BulkScanSheetHost(state = state, onChoose = viewModel::choose) {
        BulkTrayHost(
            state = state,
            viewModel = viewModel,
            onAddTestCards = viewModel::addTestCards.takeIf { isDebuggable },
        ) { peekHeight ->
            BulkGuideOverlay(progress = rememberScanProgress(state.scanning && state.pending == null, done = state.completing), foil = state.foilMode, modifier = Modifier.fillMaxSize())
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
                        label = "Foil",
                        icon = R.drawable.ic_auto_awesome,
                        on = state.foilMode,
                        onClick = viewModel::toggleFoilMode,
                        onBrush = Brush.horizontalGradient(FoilColors),
                        onContent = Color(0xFF3A3150),
                    )
                    BulkCameraToggle(
                        label = "Torch",
                        icon = R.drawable.ic_flashlight_on,
                        on = state.torchOn,
                        onClick = viewModel::toggleTorch,
                    )
                }
            }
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
private fun BulkGuideOverlay(progress: () -> Float, foil: Boolean, modifier: Modifier = Modifier) {
    val outline: Brush = if (foil) Brush.sweepGradient(FoilColors + FoilColors.first()) else SolidColor(Color.White)
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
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
        drawRoundRect(
            brush = outline,
            topLeft = topLeft,
            size = guideSize,
            cornerRadius = corner,
            style = Stroke(width = if (foil) 4.dp.toPx() else 2.dp.toPx()),
        )
        drawScanProgress(rect, corner.x, progress(), primary)
    }
}
