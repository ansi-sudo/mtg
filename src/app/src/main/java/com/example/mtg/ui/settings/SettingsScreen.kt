package com.example.mtg.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ToggleButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.settings.TabTransition
import com.example.mtg.data.settings.ThemeMode
import com.example.mtg.data.settings.ThemePalette
import com.example.mtg.data.settings.ThemeSettings
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.components.SubPage
import com.example.mtg.ui.components.SubPageSection
import com.example.mtg.ui.components.ManaSymbol
import com.example.mtg.ui.theme.isDark
import com.example.mtg.ui.theme.seededColorScheme
import com.example.mtg.ui.theme.wallpaperColorScheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onPages: () -> Unit = {}, onScanning: () -> Unit = {}, onPrices: () -> Unit = {}) {
    val dark = ThemeSettings.mode.isDark()
    SubPage("Settings", onBack) {
        SegmentedGroup(
            listOf(
                SegmentedEntry("Pages", "What each page shows", R.drawable.ic_home, onClick = onPages),
                SegmentedEntry("Prices", "${PriceSettings.market.label} · ${PriceSettings.market.currency}", R.drawable.ic_trending_up, onClick = onPrices),
                SegmentedEntry("Scanning", "${ScanSettings.defaultMode.label} by default", R.drawable.ic_document_scanner, onClick = onScanning),
            ),
        )
        SubPageSection("Mode")
        ModeButtons(ThemeSettings.mode, ThemeSettings::chooseMode)
        SubPageSection("Colors")
        PaletteGrid(ThemeSettings.palette, dark, ThemeSettings::choosePalette)
        SubPageSection("Page transitions")
        TabTransitionList(ThemeSettings.tabTransition, ThemeSettings::chooseTabTransition)
    }
}

@Composable
private fun TabTransitionList(selected: TabTransition, onSelect: (TabTransition) -> Unit) {
    SegmentedGroup(
        TabTransition.entries.map { t ->
            SegmentedEntry(
                title = t.label,
                subtitle = t.description,
                icon = when (t) {
                    TabTransition.Shuffle -> R.drawable.ic_style
                    TabTransition.Deal -> R.drawable.ic_playing_cards
                    TabTransition.Slide -> R.drawable.ic_swap_horiz
                    TabTransition.Fade -> R.drawable.ic_auto_awesome
                    TabTransition.None -> R.drawable.ic_close
                },
                onClick = { onSelect(t) },
                trailingIcon = if (t == selected) R.drawable.ic_check else null,
            )
        },
    )
}

// connected button group, the expressive replacement for segmented buttons
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModeButtons(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val options = listOf(
        ThemeMode.System to R.drawable.ic_brightness_auto,
        ThemeMode.Light to R.drawable.ic_light_mode,
        ThemeMode.Dark to R.drawable.ic_dark_mode,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, (m, icon) ->
            val checked = mode == m
            ToggleButton(
                checked = checked,
                onCheckedChange = { onChange(m) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) {
                Icon(painterResource(if (checked) R.drawable.ic_check else icon), null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(m.label, maxLines = 1)
            }
        }
    }
}


private fun manaOf(palette: ThemePalette): String? = when (palette) {
    ThemePalette.Dynamic -> null
    ThemePalette.White -> "W"
    ThemePalette.Blue -> "U"
    ThemePalette.Black -> "B"
    ThemePalette.Red -> "R"
    ThemePalette.Green -> "G"
}

@Composable
private fun schemeFor(palette: ThemePalette, dark: Boolean): ColorScheme =
    if (palette == ThemePalette.Dynamic) {
        wallpaperColorScheme(LocalContext.current, dark)
    } else seededColorScheme(palette, dark)

@Composable
private fun PaletteGrid(selected: ThemePalette, dark: Boolean, onSelect: (ThemePalette) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemePalette.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { p ->
                    PaletteTile(p, schemeFor(p, dark), p == selected, { onSelect(p) }, Modifier.weight(1f))
                }
            }
        }
    }
}

// each tile is drawn in its own palette so you see it before picking it
@Composable
private fun PaletteTile(palette: ThemePalette, scheme: ColorScheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(if (selected) 28.dp else 16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = scheme.surfaceContainerHigh,
        modifier = modifier
            .height(120.dp)
            .then(if (selected) Modifier.border(3.dp, scheme.primary, shape) else Modifier),
    ) {
        Box(Modifier.fillMaxSize().padding(14.dp)) {
            Swatch(scheme, Modifier.align(Alignment.TopStart).size(52.dp))
            if (selected) Icon(
                painterResource(R.drawable.ic_check), null, tint = scheme.primary,
                modifier = Modifier.align(Alignment.TopEnd),
            )
            Row(Modifier.align(Alignment.BottomStart), verticalAlignment = Alignment.CenterVertically) {
                val mana = manaOf(palette)
                if (mana != null) ManaSymbol(mana, size = 20.dp)
                else Icon(painterResource(R.drawable.ic_palette), null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(palette.label, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Swatch(scheme: ColorScheme, modifier: Modifier) {
    Canvas(modifier) {
        val s = Size(size.minDimension, size.minDimension)
        drawArc(scheme.primary, 180f, 180f, useCenter = true, size = s)
        drawArc(scheme.secondaryContainer, 90f, 90f, useCenter = true, size = s)
        drawArc(scheme.tertiary, 0f, 90f, useCenter = true, size = s)
    }
}
