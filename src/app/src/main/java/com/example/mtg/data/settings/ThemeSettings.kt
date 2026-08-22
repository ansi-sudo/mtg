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

enum class TabTransition(val label: String, val description: String) {
    Shuffle("Card shuffle", "Pages swing past each other on an arc"),
    Deal("Card deal", "The new page slides over the old one, which sinks back"),
    Slide("Slide", "Both pages shift a little sideways and fade"),
    Fade("Fade", "The old page fades out, then the new one fades in"),
    None("None", "Switch instantly"),
}

object ThemeSettings {
    private const val PREFS = "theme_settings"
    private const val KEY_PALETTE = "palette"
    private const val KEY_MODE = "mode"
    private const val KEY_TAB_TRANSITION = "tab_transition"

    private var prefs: SharedPreferences? = null

    var palette by mutableStateOf(ThemePalette.Dynamic)
        private set
    var mode by mutableStateOf(ThemeMode.System)
        private set
    var tabTransition by mutableStateOf(TabTransition.Shuffle)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        palette = p.getString(KEY_PALETTE, null)
            ?.let { name -> ThemePalette.entries.firstOrNull { it.name == name } } ?: ThemePalette.Dynamic
        mode = p.getString(KEY_MODE, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.System
        tabTransition = p.getString(KEY_TAB_TRANSITION, null)
            ?.let { name -> TabTransition.entries.firstOrNull { it.name == name } } ?: TabTransition.Shuffle
    }

    fun choosePalette(value: ThemePalette) {
        palette = value
        prefs?.edit()?.putString(KEY_PALETTE, value.name)?.apply()
    }

    fun chooseMode(value: ThemeMode) {
        mode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
    }

    fun chooseTabTransition(value: TabTransition) {
        tabTransition = value
        prefs?.edit()?.putString(KEY_TAB_TRANSITION, value.name)?.apply()
    }
}
