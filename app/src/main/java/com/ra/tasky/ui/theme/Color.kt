package com.ra.tasky.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.ra.tasky.features.settings.model.Theme

private fun palette(base: Long, panel: Long, text: Long, muted: Long, accent: Long, ink: Long): ColorScheme {
    val background = Color(base)
    val surface = Color(panel)
    val foreground = Color(text)
    val primary = Color(accent)
    val onPrimary = Color(ink)
    val dark = background.luminance() < 0.5f
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val secondary = when (base) {
        0xFF08111F -> Color(0xFF94C2FF)
        0xFF10271F -> Color(0xFF7FDAC5)
        0xFFF7E9E9 -> Color(0xFF714B6B)
        else -> Color(muted)
    }
    val tertiary = if (dark) Color(0xFFFFCB82) else Color(0xFF7E5019)
    return scheme.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = lerp(surface, primary, .20f), onPrimaryContainer = foreground,
        secondary = secondary, onSecondary = onPrimary,
        secondaryContainer = lerp(surface, primary, .17f), onSecondaryContainer = foreground,
        tertiary = tertiary, onTertiary = onPrimary,
        tertiaryContainer = lerp(surface, tertiary, .17f), onTertiaryContainer = foreground,
        background = background, onBackground = foreground,
        surface = surface, onSurface = foreground, surfaceTint = primary,
        surfaceVariant = lerp(surface, foreground, .08f), onSurfaceVariant = Color(muted),
        surfaceContainerLowest = background, surfaceContainerLow = lerp(surface, background, .28f),
        surfaceContainer = surface, surfaceContainerHigh = lerp(surface, foreground, .04f),
        surfaceContainerHighest = lerp(surface, foreground, .09f),
        surfaceDim = lerp(surface, Color.Black, .10f), surfaceBright = lerp(surface, Color.White, .08f),
        inverseSurface = foreground, inverseOnSurface = background, inversePrimary = onPrimary,
        outline = lerp(surface, foreground, .52f), outlineVariant = lerp(surface, foreground, .17f)
    )
}

private val palettes = mapOf(
    Theme.SCI_FI to palette(0xFF08111F, 0xFF112235, 0xFFEFF7FF, 0xFFAEC6DA, 0xFF68F1DF, 0xFF092126),
    Theme.PAPER to palette(0xFFF1E8D7, 0xFFFFF9ED, 0xFF332A21, 0xFF685948, 0xFF75421F, 0xFFFFF9ED),
    Theme.NATURE to palette(0xFF10271F, 0xFF1A372C, 0xFFEFF9ED, 0xFFBFD2BF, 0xFFA7E88B, 0xFF102615),
    Theme.MINIMAL to palette(0xFFF2F3F5, 0xFFFFFFFF, 0xFF191C22, 0xFF505866, 0xFF303946, 0xFFFFFFFF),
    Theme.JAPANESE to palette(0xFFF7E9E9, 0xFFFFF8F6, 0xFF37262C, 0xFF74565D, 0xFF962E50, 0xFFFFFFFF)
)
private val monochrome = palette(0xFF0D0E10, 0xFF1B1D20, 0xFFF8FAFC, 0xFFBBC0C7, 0xFFE7EBF0, 0xFF15161A)

fun themeColors(theme: Theme, index: Int = 0): ColorScheme =
    if (theme == Theme.MINIMAL && index == 1) monochrome else palettes.getValue(theme)
