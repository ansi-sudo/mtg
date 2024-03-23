package com.example.mtg.ui.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.data.SampleData
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.theme.MTGTheme

@Composable
fun CollectionScreen(copies: List<OwnedCopy>, onCardClick: (Card) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(copies) { copy ->
            Column(Modifier.clickable { onCardClick(copy.card) }) {
                CardImage(copy.card)
                Text(
                    text = if (copy.quantity > 1) "${copy.quantity}x ${copy.card.name}" else copy.card.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CollectionScreenPreview() {
    MTGTheme { CollectionScreen(SampleData.copies, onCardClick = {}) }
}
