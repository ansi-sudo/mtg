package com.example.mtg.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.ThemeMode
import com.example.mtg.data.settings.ThemePalette
import com.example.mtg.data.settings.TabTransition
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.settings.ThemeSettings
import com.example.mtg.ui.components.ManaSymbol
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.components.SubPage
import com.example.mtg.ui.theme.MTGTheme
import com.example.mtg.ui.theme.isDark
import com.example.mtg.ui.theme.seededColorScheme
import com.example.mtg.ui.theme.wallpaperColorScheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAppearanceClick: () -> Unit,
    onSectionClick: (PageSection) -> Unit,
    onScanningClick: () -> Unit,
    onPricesClick: () -> Unit,
) {
    SubPage(title = "Settings", onBack = onBack) {
        Label("General")
        SegmentedGroup(
            listOf(
                SegmentedEntry(
                    "Appearance",
                    "${ThemeSettings.mode.label} mode · ${ThemeSettings.palette.label} colours",
                    R.drawable.ic_palette,
                    onClick = onAppearanceClick,
                ),
                SegmentedEntry(
                    "Prices",
                    "${PriceSettings.market.label} · ${PriceSettings.market.currency}",
                    R.drawable.ic_trending_up,
                    onClick = onPricesClick,
                ),
                SegmentedEntry(
                    "Scanning",
                    "${ScanSettings.defaultMode.label} by default",
                    R.drawable.ic_document_scanner,
                    onClick = onScanningClick,
                ),
            ),
        )
        Spacer(Modifier.height(4.dp))
        Label("Pages")
        SegmentedGroup(
            PageSection.entries.map { section ->
                SegmentedEntry(section.title, null, section.icon, onClick = { onSectionClick(section) })
            },
        )
    }
}

@Composable
fun AppearanceSettingsScreen(onBack: () -> Unit) {
    SubPage(title = "Appearance", onBack = onBack) {
        ThemePreview()
        Spacer(Modifier.height(4.dp))
        Label("Mode")
        ModeButtons(ThemeSettings.mode, ThemeSettings::chooseMode)
        Spacer(Modifier.height(4.dp))
        Label("Colours")
        PaletteGrid(ThemeSettings.palette, ThemeSettings.mode.isDark(), ThemeSettings::choosePalette)
        Spacer(Modifier.height(4.dp))
        Label("Page transitions")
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

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemePreview() {
    val c = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = c.surfaceContainer, modifier = Modifier.fillMaxWidth().height(176.dp)) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 36.dp, y = (-36).dp)
                    .size(150.dp)
                    .rotate(12f)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
            ) { Surface(color = c.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxSize()) {} }

            Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(96.dp).height(120.dp), contentAlignment = Alignment.Center) {
                    MiniCard(c.tertiaryContainer, Modifier.rotate(-14f).offset(x = (-14).dp))
                    MiniCard(c.secondaryContainer, Modifier.rotate(12f).offset(x = 14.dp))
                    MiniCard(c.primary, Modifier) {
                        Icon(painterResource(R.drawable.ic_style_filled), null, tint = c.onPrimary, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Atraxa Superfriends", style = MaterialTheme.typography.titleMediumEmphasized, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Commander", c.secondaryContainer, c.onSecondaryContainer)
                        Chip("Built", c.tertiaryContainer, c.onTertiaryContainer)
                    }
                    Surface(shape = CircleShape, color = c.primary, contentColor = c.onPrimary) {
                        Text("Open deck", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCard(color: Color, modifier: Modifier, content: @Composable () -> Unit = {}) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color,
        shadowElevation = 2.dp,
        modifier = modifier.width(70.dp).height(98.dp),
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}

@Composable
private fun Chip(text: String, container: Color, content: Color) {
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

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
                modifier = Modifier.weight(1f).height(ButtonDefaults.MediumContainerHeight).semantics { role = Role.RadioButton },
            ) {
                Icon(painterResource(if (checked) R.drawable.ic_check else icon), null, Modifier.size(ButtonDefaults.MediumIconSize))
                Spacer(Modifier.width(8.dp))
                Text(m.label, maxLines = 1)
            }
        }
    }
}

private fun manaOf(p: ThemePalette): String? = when (p) {
    ThemePalette.Dynamic -> null
    ThemePalette.White -> "W"
    ThemePalette.Blue -> "U"
    ThemePalette.Black -> "B"
    ThemePalette.Red -> "R"
    ThemePalette.Green -> "G"
}

private fun subtitleOf(p: ThemePalette): String = when (p) {
    ThemePalette.Dynamic -> "Material You"
    ThemePalette.White -> "White"
    ThemePalette.Blue -> "Blue"
    ThemePalette.Black -> "Black"
    ThemePalette.Red -> "Red"
    ThemePalette.Green -> "Green"
}

@Composable
private fun schemeFor(palette: ThemePalette, dark: Boolean): ColorScheme =
    if (palette == ThemePalette.Dynamic) {
        val context = LocalContext.current
        wallpaperColorScheme(context, dark)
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaletteTile(palette: ThemePalette, scheme: ColorScheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val corner by animateDpAsState(if (selected) 32.dp else 16.dp, MaterialTheme.motionScheme.defaultSpatialSpec())
    val turn by animateFloatAsState(if (selected) 45f else 0f, MaterialTheme.motionScheme.slowSpatialSpec())
    val grow by animateFloatAsState(if (selected) 1.08f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec())
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, MaterialTheme.motionScheme.defaultSpatialSpec())
    val shape = RoundedCornerShape(corner)
    Surface(
        onClick = onClick,
        shape = shape,
        color = scheme.surfaceContainerHigh,
        modifier = modifier
            .height(132.dp)
            .then(if (ring > 0.5.dp) Modifier.border(ring, scheme.primary, shape) else Modifier)
            .semantics { this.selected = selected; role = Role.RadioButton },
    ) {
        Box(Modifier.fillMaxSize().padding(14.dp)) {
            Swatch(scheme, Modifier.align(Alignment.TopStart).size(56.dp).scale(grow).rotate(turn))
            AnimatedVisibility(selected, Modifier.align(Alignment.TopEnd), enter = scaleIn(), exit = scaleOut()) {
                Box(
                    Modifier.size(28.dp).clip(MaterialShapes.Cookie4Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(color = scheme.primary, modifier = Modifier.fillMaxSize()) {}
                    Icon(painterResource(R.drawable.ic_check), null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                }
            }
            Row(Modifier.align(Alignment.BottomStart), verticalAlignment = Alignment.CenterVertically) {
                val mana = manaOf(palette)
                if (mana != null) ManaSymbol(mana, size = 20.dp)
                else Icon(painterResource(R.drawable.ic_palette), null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(palette.label, style = MaterialTheme.typography.titleSmallEmphasized, color = scheme.onSurface, maxLines = 1)
                    Text(subtitleOf(palette), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Swatch(scheme: ColorScheme, modifier: Modifier) {
    val primaryIsLight = scheme.primary.luminance() > 0.4f
    val midTertiary = lerp(scheme.tertiary, if (primaryIsLight) Color.Black else Color.White, 0.4f)
    Canvas(modifier) {
        val s = Size(size.minDimension, size.minDimension)
        drawArc(scheme.primary, 180f, 180f, useCenter = true, size = s)
        drawArc(scheme.secondaryContainer, 90f, 90f, useCenter = true, size = s)
        drawArc(midTertiary, 0f, 90f, useCenter = true, size = s)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsPreview() {
    MTGTheme(dynamicColor = false) { AppearanceSettingsScreen(onBack = {}) }
}
