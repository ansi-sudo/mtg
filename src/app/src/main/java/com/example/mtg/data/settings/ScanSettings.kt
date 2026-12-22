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

enum class SwipeAction(val label: String) {
    SwitchFinish("Switch foil / non-foil"),
    AddOne("Add a copy"),
    RemoveOne("Remove one copy"),
    RemoveAll("Remove the card"),
    Nothing("Do nothing"),
}

object ScanSettings {
    private const val PREFS = "scan_settings"
    private const val KEY_MODE = "default_mode"
    private const val KEY_SOUND = "scan_sound"
    private const val KEY_VIBRATE = "scan_vibrate"
    private const val KEY_SWIPE_RIGHT = "swipe_right"
    private const val KEY_SWIPE_LEFT = "swipe_left"

    private const val KEY_AUTO_ADD = "auto_add_seconds"
    private const val DEFAULT_AUTO_ADD_SECONDS = 3f

    val autoAddRange = 1f..7.5f
    const val AUTO_ADD_STEP = 0.5f

    private var prefs: SharedPreferences? = null

    var autoAddSeconds by mutableStateOf(DEFAULT_AUTO_ADD_SECONDS)
        private set

    var defaultMode by mutableStateOf(ScanMode.Quick)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        defaultMode = p.getString(KEY_MODE, null)?.let { name -> ScanMode.entries.firstOrNull { it.name == name } } ?: ScanMode.Quick
        sound = p.getBoolean(KEY_SOUND, true)
        vibrate = p.getBoolean(KEY_VIBRATE, true)
        swipeRight = p.swipeAction(KEY_SWIPE_RIGHT, SwipeAction.SwitchFinish)
        swipeLeft = p.swipeAction(KEY_SWIPE_LEFT, SwipeAction.RemoveOne)
        autoAddSeconds = p.getFloat(KEY_AUTO_ADD, DEFAULT_AUTO_ADD_SECONDS).coerceIn(autoAddRange)
    }

    fun chooseAutoAddSeconds(seconds: Float) {
        autoAddSeconds = seconds.coerceIn(autoAddRange)
        prefs?.edit()?.putFloat(KEY_AUTO_ADD, autoAddSeconds)?.apply()
    }

    fun chooseDefaultMode(value: ScanMode) {
        defaultMode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
    }

    var sound by mutableStateOf(true)
        private set

    var vibrate by mutableStateOf(true)
        private set

    var swipeRight by mutableStateOf(SwipeAction.SwitchFinish)
        private set

    var swipeLeft by mutableStateOf(SwipeAction.RemoveOne)
        private set

    fun chooseSwipeRight(action: SwipeAction) {
        swipeRight = action
        prefs?.edit()?.putString(KEY_SWIPE_RIGHT, action.name)?.apply()
    }

    fun chooseSwipeLeft(action: SwipeAction) {
        swipeLeft = action
        prefs?.edit()?.putString(KEY_SWIPE_LEFT, action.name)?.apply()
    }

    private fun SharedPreferences.swipeAction(key: String, default: SwipeAction): SwipeAction {
        val name = getString(key, null)
        return SwipeAction.entries.firstOrNull { it.name == name } ?: default
    }

    fun chooseSound(on: Boolean) {
        sound = on
        prefs?.edit()?.putBoolean(KEY_SOUND, on)?.apply()
    }

    fun chooseVibrate(on: Boolean) {
        vibrate = on
        prefs?.edit()?.putBoolean(KEY_VIBRATE, on)?.apply()
    }
}
