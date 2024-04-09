package com.example.mtg.ui.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.CardContainer
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.theme.MTGTheme

@Composable
fun CollectionScreen(onContainerClick: (CardContainer) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        item {
            Text("Collection", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${CollectionStore.totalCards} cards",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        items(CollectionStore.containers, key = { it.id }) { container ->
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onContainerClick(container) }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(container.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${container.type.label} · ${CollectionStore.containerCount(container.id)} cards · " +
                            formatPrice(CollectionStore.containerValue(container.id)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    MTGTheme { CollectionScreen(onContainerClick = {}) }
}
