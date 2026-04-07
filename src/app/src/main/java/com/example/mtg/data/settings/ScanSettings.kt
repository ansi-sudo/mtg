package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// TODO: default scanner mode goes here too once bulk scanning exists
object ScanSettings {
    private const val PREFS = "scan_settings"
    private const val KEY_SOUND = "scan_sound"
    private const val KEY_VIBRATE = "scan_vibrate"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        sound = p.getBoolean(KEY_SOUND, true)
        vibrate = p.getBoolean(KEY_VIBRATE, true)
    }

    var sound by mutableStateOf(true)
        private set

    var vibrate by mutableStateOf(true)
        private set

    fun chooseSound(on: Boolean) {
        sound = on
        prefs?.edit()?.putBoolean(KEY_SOUND, on)?.apply()
    }

    fun chooseVibrate(on: Boolean) {
        vibrate = on
        prefs?.edit()?.putBoolean(KEY_VIBRATE, on)?.apply()
    }
}
