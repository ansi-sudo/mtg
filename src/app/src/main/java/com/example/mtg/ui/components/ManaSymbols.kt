package com.example.mtg.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.R
import com.example.mtg.data.model.MtgColor

/*
 * Mana symbols. Colored ones are vector drawables traced from the Scryfall SVGs
 * (https://scryfall.com/docs/api/card-symbols). Generic/X costs are drawn as a grey
 * circle with the number. Hybrid ({W/U}) just shows the first half for now.
 */

private fun manaIcon(symbol: String): Int? = when (symbol) {
    "W" -> R.drawable.ic_mana_w
    "U" -> R.drawable.ic_mana_u
    "B" -> R.drawable.ic_mana_b
    "R" -> R.drawable.ic_mana_r
    "G" -> R.drawable.ic_mana_g
    "C" -> R.drawable.ic_mana_c
    else -> null
}

private val GenericManaColor = Color(0xFFCAC5C0)

@Composable
fun ManaSymbol(symbol: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val icon = manaIcon(symbol)
    if (icon != null) {
        Image(painterResource(icon), contentDescription = symbol, modifier = modifier.size(size))
        return
    }
    Box(
        modifier
            .size(size)
            .background(GenericManaColor, CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = Color(0xFF0D0F0F), fontSize = (size.value * 0.6f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ManaCost(cost: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val symbols = Regex("""\{([^}]+)\}""").findAll(cost).map { it.groupValues[1] }.toList()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        symbols.forEach { ManaSymbol(it.substringBefore('/'), size = size) }
    }
}

@Composable
fun ColorIdentity(colors: List<MtgColor>, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (colors.isEmpty()) ManaSymbol("C", size = size)
        colors.forEach { ManaSymbol(it.symbol.toString(), size = size) }
    }
}
