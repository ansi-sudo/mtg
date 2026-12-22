package com.example.mtg.scanner

import com.example.mtg.ui.components.turnedSideways
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.mtg.data.scryfall.ScryfallCard

@Composable
internal fun BulkScanSheetHost(
    state: ScannerUiState,
    onChoose: (Choice, ScryfallCard?) -> Unit,
    content: @Composable () -> Unit,
) {
    val choice = state.choices.firstOrNull()
    var lastChoice by remember { mutableStateOf<Choice?>(null) }
    if (choice != null) lastChoice = choice

    Box(Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(
            visible = choice != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            lastChoice?.let { shown ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.navigationBarsPadding()) {
                        BulkScanSheetHeader(shown, waiting = (state.choices.size - 1).coerceAtLeast(0))
                        BulkPrintingPicker(shown, onChoose)
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkScanSheetHeader(choice: Choice, waiting: Int) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp)) {
        Text(
            "Which ${choice.cards.first().frontName} is it?",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${choice.cards.size} possible printings" + if (waiting > 0) " · $waiting more waiting" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BulkPrintingPicker(choice: Choice, onChoose: (Choice, ScryfallCard?) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(choice.cards, key = { it.id }) { card ->
                Surface(
                    onClick = { onChoose(choice, card) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(Modifier.width(148.dp).padding(8.dp)) {
                        AsyncImage(
                            model = card.imageNormal,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().aspectRatio(GuideFrame.CARD_ASPECT).turnedSideways(card.card.sideways).clip(RoundedCornerShape(7.dp)),
                        )
                        Text(
                            card.setName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Text(
                            "${card.setCode.uppercase()} #${card.collectorNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = { onChoose(choice, null) },
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).height(48.dp),
        ) { Text("Skip this card") }
    }
}
