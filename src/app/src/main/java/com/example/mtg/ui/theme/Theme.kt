package com.example.mtg.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.mtg.data.settings.ThemeMode
import com.example.mtg.data.settings.ThemePalette
import com.example.mtg.data.settings.ThemeSettings

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/**
 * Wallpaper colors (Material You) or one of the mana palettes, light or dark.
 * [dynamicColor] = false (previews) uses the Island palette.
 *
 * Uses the M3 Expressive theme (alpha!): springy motion scheme, the new shapes and components.
 * If an alpha update breaks things, MaterialTheme still works as a fallback.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MTGTheme(
    palette: ThemePalette = ThemeSettings.palette,
    darkTheme: Boolean = ThemeSettings.mode.isDark(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val effective = if (!dynamicColor && palette == ThemePalette.Dynamic) ThemePalette.Blue else palette
    val colorScheme = if (effective == ThemePalette.Dynamic) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        seededColorScheme(effective, darkTheme)
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme.animated(),
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}

// switching palette or light/dark fades every color instead of jumping
@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = tween<Color>(durationMillis = 450)
    @Composable fun Color.a() = animateColorAsState(this, spec, label = "scheme").value
    return copy(
        primary = primary.a(), onPrimary = onPrimary.a(),
        primaryContainer = primaryContainer.a(), onPrimaryContainer = onPrimaryContainer.a(),
        inversePrimary = inversePrimary.a(),
        secondary = secondary.a(), onSecondary = onSecondary.a(),
        secondaryContainer = secondaryContainer.a(), onSecondaryContainer = onSecondaryContainer.a(),
        tertiary = tertiary.a(), onTertiary = onTertiary.a(),
        tertiaryContainer = tertiaryContainer.a(), onTertiaryContainer = onTertiaryContainer.a(),
        background = background.a(), onBackground = onBackground.a(),
        surface = surface.a(), onSurface = onSurface.a(),
        surfaceVariant = surfaceVariant.a(), onSurfaceVariant = onSurfaceVariant.a(),
        surfaceTint = surfaceTint.a(),
        inverseSurface = inverseSurface.a(), inverseOnSurface = inverseOnSurface.a(),
        error = error.a(), onError = onError.a(),
        errorContainer = errorContainer.a(), onErrorContainer = onErrorContainer.a(),
        outline = outline.a(), outlineVariant = outlineVariant.a(),
        surfaceBright = surfaceBright.a(), surfaceDim = surfaceDim.a(),
        surfaceContainer = surfaceContainer.a(), surfaceContainerHigh = surfaceContainerHigh.a(),
        surfaceContainerHighest = surfaceContainerHighest.a(), surfaceContainerLow = surfaceContainerLow.a(),
        surfaceContainerLowest = surfaceContainerLowest.a(),
    )
}
