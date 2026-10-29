package com.example.mtg.ui.search

import com.example.mtg.data.settings.PriceSettings
import java.util.Currency
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.R
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.OwnedPrinting
import com.example.mtg.data.model.Rarity
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ManaSymbol
import java.io.Serializable

enum class ColorMatch(val label: String) { Any("Any of"), All("All of"), Exactly("Exactly") }

enum class CardType(val label: String) {
    Creature("Creature"), Instant("Instant"), Sorcery("Sorcery"), Artifact("Artifact"),
    Enchantment("Enchantment"), Planeswalker("Planeswalker"), Land("Land"), Battle("Battle"),
}

enum class PriceRange(private val limit: Int, private val under: Boolean, val matches: (Double) -> Boolean) {
    Under1(1, true, { it < 1 }), Under5(5, true, { it < 5 }),
    Under20(20, true, { it < 20 }), Over20(20, false, { it >= 20 });

    val label: String
        get() {
            val symbol = Currency.getInstance(PriceSettings.market.currency).symbol
            return if (under) "Under $symbol$limit" else "$symbol$limit+"
        }

    val query: String get() = PriceSettings.market.scryfallKey + (if (under) "<" else ">=") + limit
}

enum class FinishFilter(val label: String, val query: String, @DrawableRes val icon: Int) {
    NonFoil("Non-foil", "is:nonfoil", R.drawable.ic_style_filled), Foil("Foil", "is:foil", R.drawable.ic_auto_awesome),
}

enum class SearchSort(val label: String, private val rawQuery: String?, val compare: Comparator<OwnedPrinting>?) {
    Popular("Popular", null, null),
    Name("Name", "order:name", compareBy { it.card.name }),
    PriceHigh("Price ↓", "order:{price} direction:desc", compareByDescending { it.price ?: -1.0 }),
    PriceLow("Price ↑", "order:{price} direction:asc", compareBy { it.price ?: Double.MAX_VALUE }),
    Newest("Newest", "order:released direction:desc", null),
    ;

    val query: String? get() = rawQuery?.replace("{price}", PriceSettings.market.scryfallKey)
}

data class SearchFilters(
    val ownedOnly: Boolean = true,
    val colors: Set<MtgColor> = emptySet(),
    val colorless: Boolean = false,
    val colorMatch: ColorMatch = ColorMatch.Any,
    val types: Set<CardType> = emptySet(),
    val rarities: Set<Rarity> = emptySet(),
    val manaValues: Set<Int> = emptySet(),
    val format: DeckFormat? = null,
    val price: PriceRange? = null,
    val finish: FinishFilter? = null,
    val sort: SearchSort = SearchSort.Popular,
) : Serializable {
    fun toQuery(): List<String> = buildList {
        val letters = colors.sortedBy { it.ordinal }.joinToString("") { it.symbol.lowercase() }
        when {
            colors.isEmpty() && colorless -> add("c:c")
            colors.isEmpty() -> {}
            colorMatch == ColorMatch.Any ->
                add((colors.sortedBy { it.ordinal }.map { "c:${it.symbol.lowercase()}" } + if (colorless) listOf("c:c") else emptyList()).joinToString(" or ", "(", ")"))
            colorMatch == ColorMatch.All -> add("c>=$letters")
            colorMatch == ColorMatch.Exactly -> add("c=$letters")
        }
        anyOf(types.sortedBy { it.ordinal }.map { "t:${it.name.lowercase()}" })
        anyOf(rarities.sortedBy { it.ordinal }.map { "r:${it.name.lowercase()}" })
        anyOf(manaValues.sorted().map { if (it >= MAX_MV) "mv>=$MAX_MV" else "mv=$it" })
        format?.let { add("f:${it.name.lowercase()}") }
        price?.let { add(it.query) }
        if (!ownedOnly) finish?.let { add(it.query) }
    }

    fun matchesPrinting(owned: OwnedPrinting): Boolean =
        (rarities.isEmpty() || owned.card.rarity in rarities) && (price == null || owned.price?.let(price.matches) == true) &&
            (finish == null || owned.foil == (finish == FinishFilter.Foil))

    val activeCount: Int
        get() = listOf(
            colors.isNotEmpty() || colorless, types.isNotEmpty(), rarities.isNotEmpty(),
            manaValues.isNotEmpty(), format != null, price != null, finish != null, sort != SearchSort.Popular, ownedOnly != PageSettings.searchOwnedFirst.value,
        ).count { it }

    private fun MutableList<String>.anyOf(parts: List<String>) {
        if (parts.size == 1) add(parts[0]) else if (parts.isNotEmpty()) add(parts.joinToString(" or ", "(", ")"))
    }

    companion object {
        const val MAX_MV = 7

        fun default() = SearchFilters(ownedOnly = PageSettings.searchOwnedFirst.value)
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchFilterSheet(filters: SearchFilters, onChange: (SearchFilters) -> Unit, onDismiss: () -> Unit) {
    ActionSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Filters", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.weight(1f))
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Only cards I own", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Off searches every Magic card",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = filters.ownedOnly, onCheckedChange = { onChange(filters.copy(ownedOnly = it)) })
            }

            SheetLabel("Colour")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MtgColor.entries.forEach { color ->
                    FilterChip(
                        selected = color in filters.colors,
                        onClick = { onChange(filters.copy(colors = filters.colors.toggle(color))) },
                        label = { ManaSymbol(color.symbol.toString(), size = 20.dp) },
                    )
                }
                FilterChip(
                    selected = filters.colorless,
                    onClick = { onChange(filters.copy(colorless = !filters.colorless)) },
                    label = { ManaSymbol("C", size = 20.dp) },
                )
            }
            if (filters.colors.size > 1) {
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ColorMatch.entries.forEachIndexed { i, match ->
                        SegmentedButton(
                            selected = filters.colorMatch == match,
                            onClick = { onChange(filters.copy(colorMatch = match)) },
                            shape = SegmentedButtonDefaults.itemShape(i, ColorMatch.entries.size),
                            label = { Text(match.label) },
                        )
                    }
                }
            }

            SheetLabel("Type")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardType.entries.forEach { type ->
                    FilterChip(
                        selected = type in filters.types,
                        onClick = { onChange(filters.copy(types = filters.types.toggle(type))) },
                        label = { Text(type.label) },
                    )
                }
            }

            SheetLabel("Rarity")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Rarity.Common, Rarity.Uncommon, Rarity.Rare, Rarity.Mythic).forEach { r ->
                    FilterChip(
                        selected = r in filters.rarities,
                        onClick = { onChange(filters.copy(rarities = filters.rarities.toggle(r))) },
                        label = { Text(r.label) },
                    )
                }
            }

            SheetLabel("Mana value")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..SearchFilters.MAX_MV).forEach { mv ->
                    FilterChip(
                        selected = mv in filters.manaValues,
                        onClick = { onChange(filters.copy(manaValues = filters.manaValues.toggle(mv))) },
                        label = { Text(if (mv == SearchFilters.MAX_MV) "$mv+" else "$mv") },
                    )
                }
            }

            SheetLabel("Legal in")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckFormat.entries.forEach { f ->
                    FilterChip(
                        selected = filters.format == f,
                        onClick = { onChange(filters.copy(format = if (filters.format == f) null else f)) },
                        label = { Text(f.label) },
                    )
                }
            }

            SheetLabel("Finish")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FinishFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filters.finish == option,
                        onClick = { onChange(filters.copy(finish = if (filters.finish == option) null else option)) },
                        label = { Text(option.label) },
                        leadingIcon = { Icon(painterResource(option.icon), null, Modifier.size(18.dp)) },
                    )
                }
            }

            SheetLabel("Price")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceRange.entries.forEach { p ->
                    FilterChip(
                        selected = filters.price == p,
                        onClick = { onChange(filters.copy(price = if (filters.price == p) null else p)) },
                        label = { Text(p.label) },
                    )
                }
            }

            SheetLabel("Sort by")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchSort.entries.forEach { s ->
                    FilterChip(
                        selected = filters.sort == s,
                        onClick = { onChange(filters.copy(sort = s)) },
                        label = { Text(s.label) },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onChange(SearchFilters.default()) },
                    enabled = filters != SearchFilters.default(),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_close), null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Reset")
                }
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) { Text("Show results") }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp),
    )
}
