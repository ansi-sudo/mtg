package com.example.mtg.ui.user

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.components.SubPage
import com.example.mtg.ui.components.SubPageSection
import com.example.mtg.ui.theme.MTGTheme

private const val SCRYFALL_URL = "https://scryfall.com"
private const val CARDMARKET_URL = "https://www.cardmarket.com/en/Magic"
private const val TCGPLAYER_URL = "https://www.tcgplayer.com/search/magic/product"
private const val FAN_CONTENT_POLICY_URL = "https://company.wizards.com/en/legal/fancontentpolicy"

private val libraries = listOf(
    "Jetpack Compose, AndroidX, CameraX, Room" to "Apache License 2.0",
    "Kotlin and kotlinx.coroutines" to "Apache License 2.0",
    "Coil and OkHttp" to "Apache License 2.0",
    "Material Symbols icons" to "Apache License 2.0",
    "ML Kit text recognition" to "ML Kit Terms of Service",
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
        }
    }

    SubPage(title = "About", onBack = onBack) {
        AppHeader()

        SubPageSection("Card data")
        SegmentedGroup(
            listOf(
                SegmentedEntry(
                    "Scryfall",
                    "Card data, images and set symbols",
                    R.drawable.ic_search,
                    onClick = { open(SCRYFALL_URL) },
                    trailingIcon = R.drawable.ic_open_in_new,
                ),
                SegmentedEntry(
                    "Cardmarket",
                    "Prices in euros, updated daily via Scryfall",
                    R.drawable.ic_trending_up,
                    onClick = { open(CARDMARKET_URL) },
                    trailingIcon = R.drawable.ic_open_in_new,
                ),
                SegmentedEntry(
                    "TCGplayer",
                    "Prices in US dollars, updated daily via Scryfall",
                    R.drawable.ic_trending_up,
                    onClick = { open(TCGPLAYER_URL) },
                    trailingIcon = R.drawable.ic_open_in_new,
                ),
            ),
        )
        Note("Prices are for reference only and may differ from what a card actually sells for.")

        SubPageSection("Privacy")
        Note(
            "The camera is read on your phone; frames are never uploaded. Your collection, places and decks " +
                "are stored only on this device. The app goes online only to ask Scryfall about cards: what " +
                "the scanner read (name, set, number), what you search for, and the cards you keep, for daily prices."
        )

        SubPageSection("Legal")
        Note(
            "This app is unofficial Fan Content permitted under the Fan Content Policy. Not approved or " +
                "endorsed by Wizards. Portions of the materials used, including mana symbols and card images, " +
                "are property of Wizards of the Coast. ©Wizards of the Coast LLC."
        )
        SegmentedGroup(
            listOf(
                SegmentedEntry(
                    "Fan Content Policy",
                    "Wizards of the Coast",
                    R.drawable.ic_book_2,
                    onClick = { open(FAN_CONTENT_POLICY_URL) },
                    trailingIcon = R.drawable.ic_open_in_new,
                ),
            ),
        )

        SubPageSection("Libraries")
        SegmentedGroup(
            libraries.map { (name, licence) ->
                SegmentedEntry(name, licence, R.drawable.ic_label)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppHeader() {
    val context = LocalContext.current
    val version = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "Version ${info.versionName} (${info.longVersionCode})"
        }.getOrDefault("")
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .size(88.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_playing_cards_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (version.isNotEmpty()) {
                Text(version, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "Scan a stack of cards in a minute, know what it's worth, and know where every copy lives.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun AboutPreview() {
    MTGTheme(dynamicColor = false) { AboutScreen(onBack = {}) }
}
