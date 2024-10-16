package com.example.mtg.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.mtg.data.model.MtgColor

// Fallback brand palette (only used if dynamic color is turned off).
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Mana colors, picked by eye from the printed symbols.
object ManaColors {
    val White = Color(0xFFF8F1D8)
    val Blue = Color(0xFF3E8ED0)
    val Black = Color(0xFF3B3533)
    val Red = Color(0xFFE2553F)
    val Green = Color(0xFF2E9A5C)
    val Colorless = Color(0xFFBDB6B0)
    val Gold = Color(0xFFD8B54A)

    fun of(color: MtgColor): Color = when (color) {
        MtgColor.White -> White
        MtgColor.Blue -> Blue
        MtgColor.Black -> Black
        MtgColor.Red -> Red
        MtgColor.Green -> Green
    }

    fun onColor(color: Color): Color = if (color == White || color == Colorless || color == Gold) Color(0xFF1D1B1A) else Color.White

    fun identityGradient(identity: List<MtgColor>): List<Color> = when (identity.size) {
        0 -> listOf(Colorless, Color(0xFF8E8780))
        1 -> listOf(of(identity[0]), of(identity[0]).copy(alpha = 0.7f))
        else -> identity.map(::of)
    }
}
