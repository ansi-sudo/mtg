package com.example.mtg.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.formatPriceOrDash

/**
 * The "tray": everything scanned this session, newest first. Nothing goes into the
 * collection until you press Add, so mistakes can be fixed first.
 */
@Composable
fun SessionSheet(
    state: ScannerUiState,
    onQuantity: (String, Int) -> Unit,
    onClear: () -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 2.dp,
    ) {
        Column(Modifier.padding(top = 16.dp)) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${state.cardCount} cards", style = MaterialTheme.typography.titleMedium)
                    Text(formatPrice(state.totalValue), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.session.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("Clear") }
                    Button(onClick = onCommit) { Text("Add ${state.cardCount}") }
                }
            }
            LazyColumn(Modifier.heightIn(max = 280.dp)) {
                items(state.session, key = { it.key }) { entry ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(entry.card.imageSmall, contentDescription = null, modifier = Modifier.size(36.dp, 50.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.card.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (if (entry.foil) "Foil · " else "") +
                                    "${entry.card.setCode.uppercase()} #${entry.card.collectorNumber} · ${formatPriceOrDash(entry.unitPrice)}" +
                                    if (entry.exactPrinting) "" else " · check printing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onQuantity(entry.key, -1) }) { Text("−") }
                        Text("${entry.quantity}")
                        IconButton(onClick = { onQuantity(entry.key, 1) }) { Text("+") }
                    }
                }
            }
        }
    }
}
