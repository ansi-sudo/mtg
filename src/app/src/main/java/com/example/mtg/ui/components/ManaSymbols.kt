package com.example.mtg.ui.components
import android.graphics.PointF
import android.graphics.Bitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import android.graphics.Typeface
import android.graphics.Rect
import android.graphics.Paint

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.example.mtg.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtg.data.model.MtgColor

private fun manaIcon(symbol: String): Int? = when (symbol) {
    "W" -> R.drawable.ic_mana_w
    "U" -> R.drawable.ic_mana_u
    "B" -> R.drawable.ic_mana_b
    "R" -> R.drawable.ic_mana_r
    "G" -> R.drawable.ic_mana_g
    "C" -> R.drawable.ic_mana_c
    else -> null
}

private val SymbolRing = Color.Black.copy(alpha = 0.4f)

private fun ringWidth(size: Dp): Dp = (size * 0.05f).coerceAtLeast(0.75.dp)

val MinManaSymbolSize = 16.dp

private fun manaGlyph(symbol: String): Int? = when (symbol) {
    "W" -> R.drawable.ic_mana_w_glyph
    "U" -> R.drawable.ic_mana_u_glyph
    "B" -> R.drawable.ic_mana_b_glyph
    "R" -> R.drawable.ic_mana_r_glyph
    "G" -> R.drawable.ic_mana_g_glyph
    "C" -> R.drawable.ic_mana_c_glyph
    else -> null
}

private fun glyphColor(symbol: String): Color = when (symbol) {
    "W" -> Color(0xFFF8F6D8)
    "U" -> Color(0xFF8EC3EE)
    "B" -> Color(0xFFCAC5C0)
    "R" -> Color(0xFFF08A63)
    "G" -> Color(0xFF8FCB9B)
    else -> Color(0xFFCAC5C0)
}

private val GenericManaColor = Color(0xFFCAC5C0)

@Composable
fun ManaSymbol(symbol: String, modifier: Modifier = Modifier, size: Dp = 18.dp, glyphOnly: Boolean = false) {
    val glyph = manaGlyph(symbol)
    if (glyphOnly && glyph != null) {
        Icon(
            painterResource(glyph),
            contentDescription = symbolName(symbol),
            tint = glyphColor(symbol),
            modifier = modifier.size(size),
        )
        return
    }
    val icon = manaIcon(symbol)
    if (icon != null) {
        Image(
            painterResource(icon),
            contentDescription = symbolName(symbol),
            modifier = modifier
                .size(size)
                .border(ringWidth(size), SymbolRing, CircleShape),
        )
        return
    }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; color = GenericManaInk } }
    Box(
        modifier
            .size(size)
            .background(GenericManaColor, CircleShape)
            .border(ringWidth(size), SymbolRing, CircleShape)
            .semantics { contentDescription = symbol }
            .drawBehind {
                paint.textSize = (size.value * 0.62f).sp.toPx()
                val c = opticalCenter(symbol)
                val scale = paint.textSize / OPTICAL_TEXT_SIZE
                drawContext.canvas.nativeCanvas.drawText(symbol, center.x - c.x * scale, center.y - c.y * scale, paint)
            },
    )
}

private val GenericManaInk = android.graphics.Color.rgb(0x0D, 0x0F, 0x0F)

private const val OPTICAL_TEXT_SIZE = 100f
private val opticalCenters = HashMap<String, PointF>()

private fun opticalCenter(symbol: String): PointF = opticalCenters.getOrPut(symbol) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textSize = OPTICAL_TEXT_SIZE }
    val bounds = Rect()
    paint.getTextBounds(symbol, 0, symbol.length, bounds)
    if (bounds.isEmpty) return@getOrPut PointF(bounds.exactCenterX(), bounds.exactCenterY())
    val bitmap = Bitmap.createBitmap(bounds.width(), bounds.height(), Bitmap.Config.ALPHA_8)
    android.graphics.Canvas(bitmap).drawText(symbol, -bounds.left.toFloat(), -bounds.top.toFloat(), paint)
    var total = 0.0
    var sumX = 0.0
    var sumY = 0.0
    val row = IntArray(bitmap.width)
    for (y in 0 until bitmap.height) {
        bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
        for (x in row.indices) {
            val ink = (row[x] ushr 24) / 255.0
            total += ink
            sumX += ink * (x + 0.5)
            sumY += ink * (y + 0.5)
        }
    }
    bitmap.recycle()
    if (total == 0.0) return@getOrPut PointF(bounds.exactCenterX(), bounds.exactCenterY())
    val centroidX = bounds.left + (sumX / total).toFloat()
    val centroidY = bounds.top + (sumY / total).toFloat()
    PointF((bounds.exactCenterX() + centroidX) / 2f, (bounds.exactCenterY() + centroidY) / 2f)
}

private fun symbolName(symbol: String): String = when (symbol) {
    "W" -> "White"
    "U" -> "Blue"
    "B" -> "Black"
    "R" -> "Red"
    "G" -> "Green"
    else -> "Colorless"
}

@Composable
fun ManaCost(cost: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val symbols = Regex("""\{([^}]+)\}""").findAll(cost).map { it.groupValues[1] }.toList()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        symbols.forEach { ManaSymbol(it.substringBefore('/'), size = size) }
    }
}

@Composable
fun ColorIdentity(colors: List<MtgColor>, modifier: Modifier = Modifier, size: Dp = 16.dp, glyphOnly: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (colors.isEmpty()) ManaSymbol("C", size = size, glyphOnly = glyphOnly)
        colors.forEach { ManaSymbol(it.symbol.toString(), size = size, glyphOnly = glyphOnly) }
    }
}
