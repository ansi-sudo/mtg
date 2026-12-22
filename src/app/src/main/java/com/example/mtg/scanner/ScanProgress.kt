package com.example.mtg.scanner

import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private const val WAITING_AT = 0.92f
private const val FILL_MILLIS = 2_500
private const val FINISH_MILLIS = 350

@Composable
internal fun rememberScanProgress(scanning: Boolean, done: Boolean = false): () -> Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(scanning, done) {
        when {
            done -> progress.animateTo(1f, tween(FINISH_MILLIS))
            scanning -> progress.animateTo(WAITING_AT, tween(FILL_MILLIS, easing = LinearOutSlowInEasing))
            else -> progress.snapTo(0f)
        }
    }
    return { progress.value }
}

internal fun DrawScope.drawScanProgress(frame: RectF, corner: Float, progress: Float, color: Color) {
    if (progress <= 0f) return
    val outline = outlineFromTop(frame, corner)
    val measure = PathMeasure().apply { setPath(outline, false) }
    val filled = Path()
    measure.getSegment(0f, measure.length * progress.coerceAtMost(1f), filled, true)
    drawPath(filled, color, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
}

private fun outlineFromTop(frame: RectF, corner: Float): Path {
    val round = Size(corner * 2, corner * 2)
    fun cornerAt(x: Float, y: Float) = Rect(Offset(x, y), round)
    return Path().apply {
        moveTo(frame.centerX(), frame.top)
        arcTo(cornerAt(frame.right - round.width, frame.top), 270f, 90f, false)
        arcTo(cornerAt(frame.right - round.width, frame.bottom - round.height), 0f, 90f, false)
        arcTo(cornerAt(frame.left, frame.bottom - round.height), 90f, 90f, false)
        arcTo(cornerAt(frame.left, frame.top), 180f, 90f, false)
        lineTo(frame.centerX(), frame.top)
    }
}
