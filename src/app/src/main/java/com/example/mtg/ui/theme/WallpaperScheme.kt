package com.example.mtg.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.ColorRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces

fun wallpaperColorScheme(context: Context, dark: Boolean): ColorScheme =
    if (Build.MANUFACTURER.equals("samsung", ignoreCase = true)) tonalPaletteScheme(context, dark)
    else if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

internal fun tonalPaletteScheme(context: Context, dark: Boolean): ColorScheme {
    val a1 = SystemPalette(context, ACCENT1)
    val a2 = SystemPalette(context, ACCENT2)
    val a3 = SystemPalette(context, ACCENT3)
    val n1 = SystemPalette(context, NEUTRAL1)
    val n2 = SystemPalette(context, NEUTRAL2)
    return if (dark) darkColorScheme(
        primary = a1[80], onPrimary = a1[20], primaryContainer = a1[30], onPrimaryContainer = a1[90], inversePrimary = a1[40],
        secondary = a2[80], onSecondary = a2[20], secondaryContainer = a2[30], onSecondaryContainer = a2[90],
        tertiary = a3[80], onTertiary = a3[20], tertiaryContainer = a3[30], onTertiaryContainer = a3[90],
        background = n1[6], onBackground = n1[90], surface = n1[6], onSurface = n1[90],
        surfaceVariant = n2[30], onSurfaceVariant = n2[80], surfaceTint = a1[80],
        inverseSurface = n1[90], inverseOnSurface = n1[20], outline = n2[60], outlineVariant = n2[30],
        surfaceBright = n1[24], surfaceDim = n1[6],
        surfaceContainerLowest = n1[4], surfaceContainerLow = n1[10], surfaceContainer = n1[12],
        surfaceContainerHigh = n1[17], surfaceContainerHighest = n1[22],
    ) else lightColorScheme(
        primary = a1[40], onPrimary = a1[100], primaryContainer = a1[90], onPrimaryContainer = a1[10], inversePrimary = a1[80],
        secondary = a2[40], onSecondary = a2[100], secondaryContainer = a2[90], onSecondaryContainer = a2[10],
        tertiary = a3[40], onTertiary = a3[100], tertiaryContainer = a3[90], onTertiaryContainer = a3[10],
        background = n1[98], onBackground = n1[10], surface = n1[98], onSurface = n1[10],
        surfaceVariant = n2[90], onSurfaceVariant = n2[30], surfaceTint = a1[40],
        inverseSurface = n1[20], inverseOnSurface = n1[95], outline = n2[50], outlineVariant = n2[80],
        surfaceBright = n1[98], surfaceDim = n1[87],
        surfaceContainerLowest = n1[100], surfaceContainerLow = n1[96], surfaceContainer = n1[94],
        surfaceContainerHigh = n1[92], surfaceContainerHighest = n1[90],
    )
}

private class SystemPalette(context: Context, private val ids: IntArray) {
    private val colors = ids.map { Color(context.getColor(it)) }

    operator fun get(tone: Int): Color {
        val i = TONES.indexOf(tone)
        if (i >= 0) return colors[i]
        val nearest = TONES.indices.minBy { kotlin.math.abs(TONES[it] - tone) }
        return colors[nearest].withLightness(tone.toFloat())
    }
}

private fun Color.withLightness(l: Float): Color {
    val lab = convert(ColorSpaces.CieLab)
    return Color(l, lab.green, lab.blue, alpha, ColorSpaces.CieLab).convert(ColorSpaces.Srgb)
}

private val TONES = intArrayOf(100, 99, 95, 90, 80, 70, 60, 50, 40, 30, 20, 10, 0)

private fun ids(@ColorRes vararg ids: Int) = ids

private val ACCENT1 = ids(
    android.R.color.system_accent1_0, android.R.color.system_accent1_10, android.R.color.system_accent1_50,
    android.R.color.system_accent1_100, android.R.color.system_accent1_200, android.R.color.system_accent1_300,
    android.R.color.system_accent1_400, android.R.color.system_accent1_500, android.R.color.system_accent1_600,
    android.R.color.system_accent1_700, android.R.color.system_accent1_800, android.R.color.system_accent1_900,
    android.R.color.system_accent1_1000,
)
private val ACCENT2 = ids(
    android.R.color.system_accent2_0, android.R.color.system_accent2_10, android.R.color.system_accent2_50,
    android.R.color.system_accent2_100, android.R.color.system_accent2_200, android.R.color.system_accent2_300,
    android.R.color.system_accent2_400, android.R.color.system_accent2_500, android.R.color.system_accent2_600,
    android.R.color.system_accent2_700, android.R.color.system_accent2_800, android.R.color.system_accent2_900,
    android.R.color.system_accent2_1000,
)
private val ACCENT3 = ids(
    android.R.color.system_accent3_0, android.R.color.system_accent3_10, android.R.color.system_accent3_50,
    android.R.color.system_accent3_100, android.R.color.system_accent3_200, android.R.color.system_accent3_300,
    android.R.color.system_accent3_400, android.R.color.system_accent3_500, android.R.color.system_accent3_600,
    android.R.color.system_accent3_700, android.R.color.system_accent3_800, android.R.color.system_accent3_900,
    android.R.color.system_accent3_1000,
)
private val NEUTRAL1 = ids(
    android.R.color.system_neutral1_0, android.R.color.system_neutral1_10, android.R.color.system_neutral1_50,
    android.R.color.system_neutral1_100, android.R.color.system_neutral1_200, android.R.color.system_neutral1_300,
    android.R.color.system_neutral1_400, android.R.color.system_neutral1_500, android.R.color.system_neutral1_600,
    android.R.color.system_neutral1_700, android.R.color.system_neutral1_800, android.R.color.system_neutral1_900,
    android.R.color.system_neutral1_1000,
)
private val NEUTRAL2 = ids(
    android.R.color.system_neutral2_0, android.R.color.system_neutral2_10, android.R.color.system_neutral2_50,
    android.R.color.system_neutral2_100, android.R.color.system_neutral2_200, android.R.color.system_neutral2_300,
    android.R.color.system_neutral2_400, android.R.color.system_neutral2_500, android.R.color.system_neutral2_600,
    android.R.color.system_neutral2_700, android.R.color.system_neutral2_800, android.R.color.system_neutral2_900,
    android.R.color.system_neutral2_1000,
)
