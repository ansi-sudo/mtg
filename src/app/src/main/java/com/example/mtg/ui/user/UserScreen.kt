package com.example.mtg.ui.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.theme.MTGTheme

@Composable
fun UserScreen(
    contentPadding: PaddingValues = PaddingValues(),
    onSettingsClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
) {
    val groups = listOf(
        listOf(
            SegmentedEntry("Settings", "Appearance, pages, prices, scanning", R.drawable.ic_settings, onClick = onSettingsClick),
        ),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = contentPadding.calculateBottomPadding() + 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "User",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            IconButton(onClick = onAboutClick) {
                Icon(painterResource(R.drawable.ic_info), contentDescription = "About")
            }
        }
        groups.forEach { SegmentedGroup(it) }
        Text(
            "Card data and images provided by Scryfall. Magic: The Gathering is © Wizards of the Coast. " +
                "This app is unofficial Fan Content and is not approved or endorsed by Wizards.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun UserPreview() {
    MTGTheme(dynamicColor = false) { Surface { UserScreen() } }
}
