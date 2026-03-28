package com.example.mtg.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/*
 * What you feel/hear/see when a card is added: a double click vibration, a short beep (only
 * when the ringer is on) and the guide frame glowing with a tick popping in the middle.
 * A miss gets a reject haptic. Holding the phone over a stack you don't want to look at the screen.
 */

internal class ScanFlash {
    val glow = Animatable(0f)
    val pop = Animatable(0f)
}

@Composable
internal fun rememberScanFeedback(events: Flow<ScanEvent>): ScanFlash {
    val context = LocalContext.current
    val view = LocalView.current
    val flash = remember { ScanFlash() }
    val tones = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70) }.getOrNull() }
    DisposableEffect(tones) { onDispose { tones?.release() } }

    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                ScanEvent.Added -> {
                    buzz(context) ?: view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    if (ringerOn(context)) tones?.startTone(ToneGenerator.TONE_PROP_ACK, 150)
                    launch {
                        flash.glow.snapTo(1f)
                        flash.glow.animateTo(0f, tween(durationMillis = 900))
                    }
                    launch {
                        flash.pop.snapTo(0.4f)
                        flash.pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                    }
                }
                ScanEvent.Failed -> view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            }
        }
    }
    return flash
}

private fun buzz(context: Context): Unit? {
    val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return null
    if (!vibrator.hasVibrator()) return null
    val effect = if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
        VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f)
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f, 70)
            .compose()
    } else {
        VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
    }
    vibrator.vibrate(effect)
    return Unit
}

private fun ringerOn(context: Context): Boolean =
    context.getSystemService(AudioManager::class.java)?.ringerMode == AudioManager.RINGER_MODE_NORMAL
