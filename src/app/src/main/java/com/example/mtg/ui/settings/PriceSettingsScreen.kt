package com.example.mtg.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.PriceMarket
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.ui.components.CurrencyPill
import com.example.mtg.ui.components.MarketLogo
import com.example.mtg.ui.components.SubPage
import com.example.mtg.ui.decks.segmentShape

@Composable
fun PriceSettingsScreen(onBack: () -> Unit) {
    SubPage(title = "Prices", onBack = onBack) {
        Column {
            GroupHeading("Market", R.drawable.ic_trending_up)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PriceMarket.entries.forEachIndexed { i, market ->
                    MarketRow(market, selected = market == PriceSettings.market, index = i, count = PriceMarket.entries.size) {
                        PriceSettings.chooseMarket(market)
                    }
                }
            }
            Text(
                "Prices, totals and the card page's shop button all follow this. Both come from Scryfall and " +
                    "update daily. Card Kingdom isn't offered: Scryfall doesn't carry its prices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
            )
        }
    }
}

@Composable
private fun MarketRow(market: PriceMarket, selected: Boolean, index: Int, count: Int, onSelect: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = segmentShape(index, count),
        color = if (selected) c.secondaryContainer else c.surfaceContainer,
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Row(Modifier.padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
            MarketLogo(market, height = 16.dp, color = c.onSurface)
            Spacer(Modifier.weight(1f).width(12.dp))
            CurrencyPill(market)
        }
    }
}
