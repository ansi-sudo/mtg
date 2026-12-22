package com.example.mtg.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.ui.components.SubPage

enum class PageSection(val title: String, @param:DrawableRes val icon: Int) {
    Home("Home", R.drawable.ic_home),
    Search("Search", R.drawable.ic_search),
    Decks("Decks", R.drawable.ic_playing_cards),
    Cards("Card display", R.drawable.ic_style),
}

@Composable
fun PageSettingsScreen(section: PageSection, onBack: () -> Unit) {
    SubPage(title = section.title, onBack = onBack) {
        val rows = when (section) {
            PageSection.Home -> listOf(
                SwitchRow("Value summary", "Total value and its 30-day chart", PageSettings.homeValueSummary),
                SwitchRow("Cards, places and decks", "The three count tiles", PageSettings.homeStats),
                SwitchRow("Recently added", "The newest cards in your collection", PageSettings.homeRecentlyAdded),
                SwitchRow("Decks in progress", "Dream decks closest to finished", PageSettings.homeDecksInProgress),
                SwitchRow("Most valuable", "Your three most valuable cards", PageSettings.homeMostValuable),
            )
            PageSection.Search -> listOf(
                SwitchRow("Start with your cards", "Open with Owned on instead of every Magic card", PageSettings.searchOwnedFirst),
            )
            PageSection.Decks -> listOf(
                SwitchRow("Mana curve", "The chart of cards per mana value", PageSettings.deckManaCurve),
                SwitchRow("Section prices", "What each card type is worth, next to its heading", PageSettings.deckSectionPrices),
            )
            PageSection.Cards -> emptyList()
        }
        if (section == PageSection.Cards) {
            PageGroup("Double-sided cards", R.drawable.ic_swap_horiz) {
                listOf(SwitchRow("Show the back first", "Card grids show the back of double-sided cards; the seal turns them", PageSettings.cardsShowBack))
            }
            PageGroup("Sideways cards", R.drawable.ic_rotate_right) {
                listOf(
                    SwitchRow("Turn to landscape", "Card grids turn split cards, Rooms, Battles and planes sideways to read them; off shows them upright as pictured", PageSettings.sidewaysLandscape),
                    SwitchRow("Turn on the card page", "The card page turns these cards sideways to read them; off keeps them upright as pictured", PageSettings.cardPageLandscape),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { i, row -> SettingSwitch(row, i, rows.size) }
            }
        }
    }
}

internal class SwitchRow(
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit,
) {
    constructor(title: String, subtitle: String, toggle: PageSettings.Toggle) : this(title, subtitle, toggle.value, toggle::set)
}

@Composable
internal fun GroupHeading(title: String, @DrawableRes icon: Int) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.padding(start = 4.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = c.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = c.primary)
    }
}

@Composable
internal fun PageGroup(title: String, @DrawableRes icon: Int, rows: () -> List<SwitchRow>) {
    Column {
        GroupHeading(title, icon)
        val list = rows()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            list.forEachIndexed { i, row -> SettingSwitch(row, i, list.size) }
        }
    }
}

@Composable
internal fun SettingSwitch(row: SwitchRow, index: Int = 0, count: Int = 1) {
    val c = MaterialTheme.colorScheme
    val big = 24.dp
    val small = 6.dp
    val shape = RoundedCornerShape(
        topStart = if (index == 0) big else small, topEnd = if (index == 0) big else small,
        bottomStart = if (index == count - 1) big else small, bottomEnd = if (index == count - 1) big else small,
    )
    val on = row.checked
    Surface(
        shape = shape,
        color = c.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = on, role = Role.Switch, onValueChange = row.onChange),
    ) {
        Row(
            Modifier
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium, color = c.onSurface)
                Text(row.subtitle, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
            Spacer(Modifier.width(16.dp))
            Switch(
                checked = on,
                onCheckedChange = null,
                thumbContent = if (on) {
                    { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(SwitchDefaults.IconSize)) }
                } else null,
            )
        }
    }
}
