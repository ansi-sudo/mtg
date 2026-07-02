package com.example.mtg.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.PriceMarket

@Composable
fun MarketLogo(market: PriceMarket, height: Dp, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    when (market) {
        PriceMarket.Cardmarket -> Icon(
            painterResource(R.drawable.logo_cardmarket),
            contentDescription = market.label,
            tint = color,
            modifier = modifier.height(height).width(height * 6.65f),
        )
        PriceMarket.TcgPlayer -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            val markHeight = height * 1.35f
            Image(
                painterResource(R.drawable.logo_tcgplayer_mark),
                contentDescription = null,
                modifier = Modifier.height(markHeight).width(markHeight * (32f / 24f)),
            )
            Spacer(Modifier.width(height * 0.35f))
            Text(
                "TCGplayer",
                color = color,
                fontWeight = FontWeight.Black,
                fontSize = with(LocalDensity.current) { (height * 1.15f).toSp() },
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CurrencyPill(market: PriceMarket, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = c.surfaceContainerHighest, contentColor = c.onSurfaceVariant, modifier = modifier) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(market.flag, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.size(6.dp))
            Text(market.currency, style = MaterialTheme.typography.labelLarge)
        }
    }
}
