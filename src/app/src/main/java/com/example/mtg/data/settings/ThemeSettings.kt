package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemePalette(val label: String) {
    Dynamic("Wallpaper"),
    White("Plains"),
    Blue("Island"),
    Black("Swamp"),
    Red("Mountain"),
    Green("Forest"),
}

enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

// Compose state backed by SharedPreferences. TODO DataStore?
object ThemeSettings {
    private const val PREFS = "theme_settings"
    private const val KEY_PALETTE = "palette"
    private const val KEY_MODE = "mode"

    private var prefs: SharedPreferences? = null

    var palette by mutableStateOf(ThemePalette.Dynamic)
        private set
    var mode by mutableStateOf(ThemeMode.System)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        palette = p.getString(KEY_PALETTE, null)
            ?.let { name -> ThemePalette.entries.firstOrNull { it.name == name } } ?: ThemePalette.Dynamic
        mode = p.getString(KEY_MODE, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.System
    }

    fun choosePalette(value: ThemePalette) {
        palette = value
        prefs?.edit()?.putString(KEY_PALETTE, value.name)?.apply()
    }

    fun chooseMode(value: ThemeMode) {
        mode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
    }
}
