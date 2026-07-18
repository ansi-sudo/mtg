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
import android.content.Intent
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.ui.components.ActionChevron
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.ActionSheetRow
import com.example.mtg.ui.components.CardImage
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.theme.MTGTheme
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
fun CardDetailScreen(card: Card, sharedKey: String, onBack: () -> Unit, initialFinish: Finish? = null) {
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
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    if (menu) CardActionsSheet(
        card = card,
        onDismiss = { menu = false },
        onAddToDeck = { menu = false; toDeck = true },
        onMarket = card.marketUrl()?.let { url -> { menu = false; uriHandler.openUri(url) } },
        onShare = {
            menu = false
            val text = "${card.name} (${card.setCode.uppercase()}) https://scryfall.com/card/${card.setCode}/${card.collectorNumber}"
            context.startActivity(
                Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)
            )
        },
    )
    if (adding) AddToCollectionSheet(
        card = card,
        defaultFinish = initialFinish ?: CollectionStore.copies.firstOrNull { it.card.id == card.id }?.finish ?: Finish.NonFoil,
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
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "More") }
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
            DetailLine("Price", formatPriceOrDash(card.price(Finish.NonFoil)))
            if (card.hasFoil) card.price(Finish.Foil)?.let { DetailLine("Foil", formatPrice(it)) }
            if (art != null) {
                // only shown when an Art Series card exists
                OutlinedButton(onClick = { viewingArt = true }) {
                    Icon(painterResource(R.drawable.ic_open_in_full), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View art")
                }
            }
            WhereItIs(card)
            Spacer(Modifier.height(88.dp)) // room for the fab
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardActionsSheet(
    card: Card,
    onDismiss: () -> Unit,
    onAddToDeck: () -> Unit,
    onMarket: (() -> Unit)?,
    onShare: () -> Unit,
) {
    val count = if (onMarket != null) 3 else 2
    ActionSheet(onDismiss) {
        ActionSheetHeader(card.name, "${card.setName} · #${card.collectorNumber} · ${card.rarity.label}") { m ->
            CardImage(card, m)
        }
        ActionSheetRow(0, count, "Add to deck", null, R.drawable.ic_playing_cards, MaterialShapes.Cookie9Sided, onAddToDeck, trailing = { ActionChevron() })
        if (onMarket != null) {
            ActionSheetRow(1, count, PriceSettings.market.label, card.price(Finish.NonFoil)?.let { "From ${formatPrice(it)}" }, R.drawable.ic_open_in_new, MaterialShapes.Clover4Leaf, onMarket)
        }
        ActionSheetRow(count - 1, count, "Share", null, R.drawable.ic_share, MaterialShapes.Pill, onShare)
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

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun CardDetailPreview() {
    MTGTheme(dynamicColor = false) {
        CardDetailScreen(card = PreviewData.creature, sharedKey = "", onBack = {})
    }
}
