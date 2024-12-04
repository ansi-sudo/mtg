package com.example.mtg.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import kotlin.math.abs

// Total value + change over the stored history (up to 30 days, one value per day).
@Composable
fun ValueSummaryCard(
    totalValue: Double,
    history: List<Double>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val hasTrend = history.size >= 2 && history.first() > 0
    val change = if (hasTrend) (history.last() - history.first()) / history.first() * 100 else 0.0
    val up = change >= 0
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Collection value",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Text(
                    formatPrice(totalValue),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (!hasTrend) {
                    Text(
                        "Cardmarket prices · trend starts tomorrow",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(if (up) R.drawable.ic_trending_up else R.drawable.ic_trending_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${if (up) "+" else "−"}${"%.1f".format(abs(change))}% over ${history.size} days",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Sparkline(
                values = history,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(120.dp).height(56.dp),
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            content = content,
        )
    }
}
