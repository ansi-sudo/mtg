package com.example.mtg.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.mtg.data.settings.ThemePalette
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private class TonalPalette(private val hue: Double, private val chroma: Double) {
    private val cache = HashMap<Int, Color>()
    fun tone(t: Int): Color = cache.getOrPut(t) { lchToColor(t.toDouble(), chroma, hue) }
}

private data class Seed(
    val hue: Double,
    val chroma: Double,
    val secondaryChroma: Double,
    val tertiaryHue: Double,
    val tertiaryChroma: Double,
    val neutralChroma: Double = 5.0,
    val lightPrimaryTone: Int = 40,
    val bright: Boolean = false,
    val darkPrimaryTone: Int = 80,
    val containerChroma: Double? = null,
    val darkSeed: Seed? = null,
    val lightTertiaryTone: Int = 40,
    val darkOnAccent: Boolean = false,
)

private val seeds = mapOf(
    ThemePalette.White to Seed(hue = 86.0, chroma = 45.0, secondaryChroma = 9.0, tertiaryHue = 76.0, tertiaryChroma = 32.0, neutralChroma = 4.0, lightPrimaryTone = 72, bright = true, containerChroma = 16.0, lightTertiaryTone = 76, darkOnAccent = true,
        darkSeed = Seed(hue = 88.0, chroma = 16.0, secondaryChroma = 9.0, tertiaryHue = 76.0, tertiaryChroma = 30.0, neutralChroma = 4.0, darkPrimaryTone = 92),
    ),
    ThemePalette.Blue to Seed(hue = 262.0, chroma = 70.0, secondaryChroma = 26.0, tertiaryHue = 222.0, tertiaryChroma = 44.0, neutralChroma = 6.0),
    ThemePalette.Black to Seed(hue = 318.0, chroma = 42.0, secondaryChroma = 14.0, tertiaryHue = 8.0, tertiaryChroma = 52.0, neutralChroma = 4.0),
    ThemePalette.Red to Seed(hue = 32.0, chroma = 80.0, secondaryChroma = 28.0, tertiaryHue = 56.0, tertiaryChroma = 72.0, neutralChroma = 6.0),
    ThemePalette.Green to Seed(hue = 142.0, chroma = 64.0, secondaryChroma = 24.0, tertiaryHue = 185.0, tertiaryChroma = 42.0, neutralChroma = 6.0),
)

private class Palettes(val seed: Seed) {
    val primary = TonalPalette(seed.hue, seed.chroma)
    val container = TonalPalette(seed.hue, seed.containerChroma ?: seed.chroma)
    val secondary = TonalPalette(seed.hue, seed.secondaryChroma)
    val tertiary = TonalPalette(seed.tertiaryHue, seed.tertiaryChroma)
    val neutral = TonalPalette(seed.hue, seed.neutralChroma)
    val neutralVariant = TonalPalette(seed.hue, seed.neutralChroma * 2)
    val error = TonalPalette(30.0, 70.0)
}

private val schemeCache = HashMap<Pair<ThemePalette, Boolean>, ColorScheme>()

fun seededColorScheme(palette: ThemePalette, dark: Boolean): ColorScheme =
    schemeCache.getOrPut(palette to dark) {
        val seed = seeds[palette] ?: seeds.getValue(ThemePalette.Blue)
        val p = Palettes(if (dark) seed.darkSeed ?: seed else seed)
        if (dark) darkScheme(p) else lightScheme(p)
    }

private fun lightScheme(p: Palettes): ColorScheme {
    val b = p.seed.bright
    val cont = if (b) 94 else 90
    val onAccent = if (p.seed.darkOnAccent) p.neutral.tone(10) else Color.White
    return lightColorScheme(
        primary = p.primary.tone(p.seed.lightPrimaryTone), onPrimary = onAccent,
        primaryContainer = p.container.tone(cont), onPrimaryContainer = p.container.tone(10),
        inversePrimary = p.primary.tone(80),
        secondary = p.secondary.tone(40), onSecondary = p.secondary.tone(100),
        secondaryContainer = p.secondary.tone(cont + 1), onSecondaryContainer = p.secondary.tone(10),
        tertiary = p.tertiary.tone(p.seed.lightTertiaryTone), onTertiary = onAccent,
        tertiaryContainer = p.tertiary.tone(cont), onTertiaryContainer = p.tertiary.tone(10),
        error = p.error.tone(40), onError = p.error.tone(100),
        errorContainer = p.error.tone(90), onErrorContainer = p.error.tone(10),
        background = p.neutral.tone(if (b) 99 else 98), onBackground = p.neutral.tone(10),
        surface = p.neutral.tone(if (b) 99 else 98), onSurface = p.neutral.tone(10),
        surfaceVariant = p.neutralVariant.tone(if (b) 94 else 90), onSurfaceVariant = p.neutralVariant.tone(30),
        surfaceTint = p.primary.tone(p.seed.lightPrimaryTone),
        inverseSurface = p.neutral.tone(20), inverseOnSurface = p.neutral.tone(95),
        outline = p.neutralVariant.tone(50), outlineVariant = p.neutralVariant.tone(if (b) 86 else 80),
        scrim = Color.Black,
        surfaceBright = p.neutral.tone(if (b) 99 else 98), surfaceDim = p.neutral.tone(if (b) 90 else 87),
        surfaceContainerLowest = p.neutral.tone(100), surfaceContainerLow = p.neutral.tone(if (b) 98 else 96),
        surfaceContainer = p.neutral.tone(if (b) 97 else 94), surfaceContainerHigh = p.neutral.tone(if (b) 95 else 92),
        surfaceContainerHighest = p.neutral.tone(if (b) 93 else 90),
    )
}

private fun darkScheme(p: Palettes) = darkColorScheme(
    primary = p.container.tone(p.seed.darkPrimaryTone), onPrimary = p.container.tone(20),
    primaryContainer = p.primary.tone(30), onPrimaryContainer = p.primary.tone(90),
    inversePrimary = p.primary.tone(40),
    secondary = p.secondary.tone(80), onSecondary = p.secondary.tone(20),
    secondaryContainer = p.secondary.tone(30), onSecondaryContainer = p.secondary.tone(90),
    tertiary = p.tertiary.tone(80), onTertiary = p.tertiary.tone(20),
    tertiaryContainer = p.tertiary.tone(30), onTertiaryContainer = p.tertiary.tone(90),
    error = p.error.tone(80), onError = p.error.tone(20),
    errorContainer = p.error.tone(30), onErrorContainer = p.error.tone(90),
    background = p.neutral.tone(6), onBackground = p.neutral.tone(90),
    surface = p.neutral.tone(6), onSurface = p.neutral.tone(90),
    surfaceVariant = p.neutralVariant.tone(30), onSurfaceVariant = p.neutralVariant.tone(80),
    surfaceTint = p.container.tone(p.seed.darkPrimaryTone),
    inverseSurface = p.neutral.tone(90), inverseOnSurface = p.neutral.tone(20),
    outline = p.neutralVariant.tone(60), outlineVariant = p.neutralVariant.tone(30),
    scrim = Color.Black,
    surfaceBright = p.neutral.tone(24), surfaceDim = p.neutral.tone(6),
    surfaceContainerLowest = p.neutral.tone(4), surfaceContainerLow = p.neutral.tone(10),
    surfaceContainer = p.neutral.tone(12), surfaceContainerHigh = p.neutral.tone(17),
    surfaceContainerHighest = p.neutral.tone(22),
)

internal fun lchToColor(l: Double, c: Double, hDeg: Double): Color {
    if (l <= 0.0) return Color.Black
    if (l >= 100.0) return Color.White
    var lo = 0.0
    var hi = c
    var best = labToRgb(l, 0.0, 0.0)!!
    labToRgb(l, c * cos(Math.toRadians(hDeg)), c * sin(Math.toRadians(hDeg)))?.let { return it.toColor() }
    repeat(18) {
        val mid = (lo + hi) / 2
        val h = Math.toRadians(hDeg)
        val rgb = labToRgb(l, mid * cos(h), mid * sin(h))
        if (rgb != null) { best = rgb; lo = mid } else hi = mid
    }
    return best.toColor()
}

private fun DoubleArray.toColor() = Color(this[0].toFloat(), this[1].toFloat(), this[2].toFloat())

private fun labToRgb(l: Double, a: Double, b: Double): DoubleArray? {
    val fy = (l + 16) / 116
    val fx = fy + a / 500
    val fz = fy - b / 200
    fun finv(t: Double) = if (t > 6.0 / 29) t * t * t else 3 * (6.0 / 29).pow(2) * (t - 4.0 / 29)
    val x = 0.95047 * finv(fx)
    val y = 1.00000 * finv(fy)
    val z = 1.08883 * finv(fz)
    val rl = 3.2404542 * x - 1.5371385 * y - 0.4985314 * z
    val gl = -0.9692660 * x + 1.8760108 * y + 0.0415560 * z
    val bl = 0.0556434 * x - 0.2040259 * y + 1.0572252 * z
    val eps = 1e-4
    if (rl < -eps || gl < -eps || bl < -eps || rl > 1 + eps || gl > 1 + eps || bl > 1 + eps) return null
    fun gamma(v: Double): Double {
        val c = v.coerceIn(0.0, 1.0)
        return if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
    }
    return doubleArrayOf(gamma(rl), gamma(gl), gamma(bl))
}
