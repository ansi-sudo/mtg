package com.example.mtg.ui.components

import java.text.NumberFormat
import java.util.Currency

// Cardmarket prices are always EUR. Format with the phone's locale so it's "12,50 €" in
// Germany and "€12.50" in English.
private val euroFormat: NumberFormat = NumberFormat.getCurrencyInstance().apply {
    currency = Currency.getInstance("EUR")
}

fun formatPrice(value: Double): String = euroFormat.format(value)

fun formatPriceOrDash(value: Double?): String = value?.let(::formatPrice) ?: "—"
