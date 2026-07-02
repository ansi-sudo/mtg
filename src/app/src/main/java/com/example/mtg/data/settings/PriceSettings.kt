package com.example.mtg.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class PriceMarket(
    val label: String,
    val currency: String,
    val flag: String,
    val scryfallKey: String,
) {
    Cardmarket("Cardmarket", "EUR", "🇪🇺", "eur"),
    TcgPlayer("TCGplayer", "USD", "🇺🇸", "usd"),
}

object PriceSettings {
    private const val PREFS = "price_settings"
    private const val KEY_MARKET = "market"
    private var prefs: SharedPreferences? = null

    var market by mutableStateOf(PriceMarket.Cardmarket)
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        market = p.getString(KEY_MARKET, null)?.let { name -> PriceMarket.entries.firstOrNull { it.name == name } }
            ?: PriceMarket.Cardmarket
    }

    fun chooseMarket(value: PriceMarket) {
        market = value
        prefs?.edit()?.putString(KEY_MARKET, value.name)?.apply()
    }
}
