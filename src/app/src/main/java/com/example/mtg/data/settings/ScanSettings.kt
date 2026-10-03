package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ScanMode(val label: String, val description: String) {
    Quick("Quick scan", "Opens the page of the card you scan"),
    Bulk("Bulk scan", "Collects cards in a tray, then adds them all at once"),
}

object ScanSettings {
    private const val PREFS = "scan_settings"
    private const val KEY_MODE = "default_mode"
    private const val KEY_HOLD_MENU = "hold_opens_menu"
    private const val KEY_TAP_MENU = "tap_opens_menu"
    private const val KEY_SOUND = "scan_sound"
    private const val KEY_VIBRATE = "scan_vibrate"

    private var prefs: SharedPreferences? = null

    var defaultMode by mutableStateOf(ScanMode.Quick)
        private set

    var holdOpensMenu by mutableStateOf(true)
        private set

    var tapOpensMenu by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        defaultMode = p.getString(KEY_MODE, null)?.let { name -> ScanMode.entries.firstOrNull { it.name == name } } ?: ScanMode.Quick
        holdOpensMenu = p.getBoolean(KEY_HOLD_MENU, true)
        tapOpensMenu = p.getBoolean(KEY_TAP_MENU, false)
        sound = p.getBoolean(KEY_SOUND, true)
        vibrate = p.getBoolean(KEY_VIBRATE, true)
    }

    fun chooseDefaultMode(value: ScanMode) {
        defaultMode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
    }

    fun chooseHoldOpensMenu(on: Boolean) {
        holdOpensMenu = on
        prefs?.edit()?.putBoolean(KEY_HOLD_MENU, on)?.apply()
    }

    fun chooseTapOpensMenu(on: Boolean) {
        tapOpensMenu = on
        prefs?.edit()?.putBoolean(KEY_TAP_MENU, on)?.apply()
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
