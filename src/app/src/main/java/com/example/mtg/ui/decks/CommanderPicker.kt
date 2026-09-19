package com.example.mtg.ui.decks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.CardArt
import kotlinx.coroutines.delay
import java.io.IOException

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CommanderPickerSheet(deck: Deck, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val inDeck = remember(deck) { deck.cards.map { it.card }.filter { it.canBeCommander() } }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Card>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val scryfall = remember { ScryfallClient() }

    LaunchedEffect(query) {
        val q = query.trim()
        problem = null
        if (q.length < 2) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        delay(350)
        searching = true
        results = try {
            scryfall.search("is:commander game:paper $q").cards.take(12)
        } catch (e: IOException) {
            problem = "Couldn't search. Are you online?"
            emptyList()
        }
        searching = false
    }

    fun pick(card: Card) {
        if (DeckStore.setCommander(deck.id, card)) onDismiss()
        else problem = "You don't own ${card.name}. A built deck only holds cards you own."
    }

    ActionSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Commander", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 8.dp))
            Text(
                "Leads the deck and sets its colours.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 16.dp),
            )

            if (inDeck.isNotEmpty()) {
                PickerHeading("In this deck")
                inDeck.forEachIndexed { i, card ->
                    CommanderRow(card, i, inDeck.size, chosen = deck.commander?.id == card.id, onClick = { pick(card) })
                }
                Spacer16()
            }

            PickerHeading("Find a commander")
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Name, e.g. Atraxa") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            if (deck.status == DeckStatus.Built) {
                Text(
                    "This is a built deck, so only cards you own can lead it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )
            }
            problem?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = c.error, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
            }
            if (searching) {
                LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(40.dp))
            } else {
                results.forEachIndexed { i, card ->
                    CommanderRow(card, i, results.size, chosen = deck.commander?.id == card.id, onClick = { pick(card) })
                }
                if (results.isEmpty() && query.trim().length >= 2 && problem == null) {
                    Text(
                        "No commanders called \"${query.trim()}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            if (deck.commander != null) {
                TextButton(
                    onClick = { DeckStore.setCommander(deck.id, null); onDismiss() },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
                ) { Text("Don't use a commander") }
            }
        }
    }
}

@Composable
private fun PickerHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun Spacer16() = androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CommanderRow(card: Card, index: Int, count: Int, chosen: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val outer = 24.dp
    val inner = 4.dp
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(
            topStart = if (index == 0) outer else inner, topEnd = if (index == 0) outer else inner,
            bottomStart = if (index == count - 1) outer else inner, bottomEnd = if (index == count - 1) outer else inner,
        ),
        color = if (chosen) c.tertiaryContainer else c.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardArt(card, Modifier.width(64.dp).height(48.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f)) {
                Text(card.name, style = MaterialTheme.typography.titleSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    card.typeLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (chosen) Icon(painterResource(R.drawable.ic_crown), contentDescription = "Commander", tint = c.onTertiaryContainer)
        }
    }
}
