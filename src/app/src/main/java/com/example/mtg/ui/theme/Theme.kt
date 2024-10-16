package com.example.mtg.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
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
 */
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
