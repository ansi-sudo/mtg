package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What each page shows. Every toggle is its own Compose state + prefs key, so adding one is
 * one line here, one in [all] and a row in PageSettingsScreen.
 */
object PageSettings {
    private const val PREFS = "page_settings"
    private var prefs: SharedPreferences? = null

    class Toggle internal constructor(private val key: String, private val default: Boolean) {
        var value by mutableStateOf(default)
            private set

        fun set(on: Boolean) {
            value = on
            prefs?.edit()?.putBoolean(key, on)?.apply()
        }

        internal fun load(p: SharedPreferences) {
            value = p.getBoolean(key, default)
        }
    }

    val homeValueSummary = Toggle("home_value_summary", true)
    val homeStats = Toggle("home_stats", true)
    val homeRecentlyAdded = Toggle("home_recently_added", true)
    val homeDecksInProgress = Toggle("home_decks_in_progress", true)
    val homeMostValuable = Toggle("home_most_valuable", true)

    val deckManaCurve = Toggle("deck_mana_curve", true)
    val deckSectionPrices = Toggle("deck_section_prices", false)

    private val all = listOf(
        homeValueSummary, homeStats, homeRecentlyAdded, homeDecksInProgress, homeMostValuable,
        deckManaCurve, deckSectionPrices,
    )

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        all.forEach { it.load(p) }
    }
}
