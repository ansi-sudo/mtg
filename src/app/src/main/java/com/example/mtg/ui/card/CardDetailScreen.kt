package com.example.mtg.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.data.scryfall.ArtLookup
import com.example.mtg.data.scryfall.ArtRelease
import java.io.IOException
import com.example.mtg.ui.components.FlippableCardImage
import com.example.mtg.ui.components.ManaCost
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.sharedCardElement
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(card: Card, sharedKey: String, onBack: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var toDeck by remember { mutableStateOf(false) }
    var viewingArt by remember { mutableStateOf(false) }
    var art by remember { mutableStateOf<ArtRelease?>(null) }
    LaunchedEffect(card.id) {
        art = try {
            ArtLookup.find(card)
        } catch (e: IOException) {
            null
        }
    }
    art?.let { a ->
        if (viewingArt) ArtViewer(
            a.imageUrl,
            card.name,
            "${a.setName} #${a.collectorNumber} · ${a.artist ?: card.artist}",
            onDismiss = { viewingArt = false },
        )
    }
    if (toDeck) ToDeckSheet(card, onDismiss = { toDeck = false })
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    if (adding) AddToCollectionSheet(
        card = card,
        onDismiss = { adding = false },
        onAdded = { message ->
            adding = false
            scope.launch { snackbar.showSnackbar(message) }
        },
    )
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text("Add") },
            )
        },
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlippableCardImage(card, Modifier.fillMaxWidth().padding(horizontal = 24.dp).sharedCardElement(sharedKey))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                ManaCost(card.manaCost)
            }
            Text(card.typeLine, style = MaterialTheme.typography.bodyLarge)
            DetailLine("Set", "${card.setName} (${card.setCode.uppercase()}) #${card.collectorNumber}")
            DetailLine("Rarity", card.rarity.label)
            DetailLine("Artist", card.artist)
            DetailLine("Price", formatPriceOrDash(card.priceEur))
            card.priceEurFoil?.let { DetailLine("Foil", formatPrice(it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { toDeck = true }) { Text("Add to deck") }
                if (art != null) {
                    // only shown when an Art Series card exists
                    OutlinedButton(onClick = { viewingArt = true }) {
                        Icon(painterResource(R.drawable.ic_open_in_full), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Art")
                    }
                }
                card.cardmarketUrl?.let { url ->
                    OutlinedButton(onClick = { uriHandler.openUri(url) }) { Text("Cardmarket") }
                }
            }
            WhereItIs(card)
            Spacer(Modifier.height(88.dp)) // room for the fab
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.3f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.7f))
    }
}

// "Where is it?" - one line per place + finish/condition stack
@Composable
private fun WhereItIs(card: Card) {
    val copies = CollectionStore.copiesOf(card.id)
    Text("In your collection", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
    if (copies.isEmpty()) {
        Text("You don't own this printing yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    copies.forEach { copy ->
        val place = CollectionStore.container(copy.containerId)?.name ?: "?"
        val finish = if (copy.finish == Finish.NonFoil) "" else " · ${copy.finish.label}"
        DetailLine("${copy.quantity}×", "$place · ${copy.condition.short}$finish")
    }
}
