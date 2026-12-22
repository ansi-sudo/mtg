package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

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

    val searchOwnedFirst = Toggle("search_owned_first", true)

    val deckManaCurve = Toggle("deck_mana_curve", true)
    val deckSectionPrices = Toggle("deck_section_prices", false)

    val decksGridView = Toggle("decks_grid_view", false)
    val deckGridView = Toggle("deck_grid_view", false)

    val cardsShowBack = Toggle("cards_show_back", false)

    val sidewaysLandscape = Toggle("sideways_landscape", false)
    val cardPageLandscape = Toggle("card_page_landscape", true)

    private val all = listOf(
        homeValueSummary, homeStats, homeRecentlyAdded, homeDecksInProgress, homeMostValuable,
        searchOwnedFirst, deckManaCurve, deckSectionPrices, decksGridView, deckGridView, cardsShowBack, sidewaysLandscape, cardPageLandscape,
    )

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        all.forEach { it.load(p) }
    }
}
