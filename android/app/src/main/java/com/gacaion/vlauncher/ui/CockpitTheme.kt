package com.gacaion.vlauncher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.CockpitThemeSwatch

@Immutable
data class CockpitPalette(
    val isDark: Boolean,
    val background: Color,
    val railBg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceLowest: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val track: Color
)

val DarkCockpitPalette = CockpitPalette(
    isDark = true,
    background = Color(0xFF0A0F14),
    railBg = Color(0xFF0F161E),
    surface = Color(0xFF141C25),
    surfaceHigh = Color(0xFF1D2834),
    surfaceLowest = Color(0xFF0D131A),
    outline = Color(0xFF283747),
    primary = Color(0xFF67D4F0),
    onPrimary = Color(0xFF003544),
    primaryContainer = Color(0xFF064A5C),
    onPrimaryContainer = Color(0xFFBDEEFF),
    success = Color(0xFF5EE094),
    successContainer = Color(0xFF103A24),
    warning = Color(0xFFFFB74D),
    warningContainer = Color(0xFF472E00),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF5A1214),
    textPrimary = Color(0xFFE6ECF2),
    textSecondary = Color(0xFFB3C0CC),
    textMuted = Color(0xFF7D8C9B),
    track = Color(0x2E9FB1C2)
)

val LightCockpitPalette = CockpitPalette(
    isDark = false,
    background = Color(0xFFEEF4F7),
    railBg = Color(0xFFE3ECF0),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE6EFF3),
    surfaceLowest = Color(0xFFF6FAFC),
    outline = Color(0xFFC2CFD6),
    primary = Color(0xFF00677E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBFEBFF),
    onPrimaryContainer = Color(0xFF002029),
    success = Color(0xFF14703E),
    successContainer = Color(0xFFD0F4DD),
    warning = Color(0xFF9C5400),
    warningContainer = Color(0xFFFFE4BC),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFFDAD6),
    textPrimary = Color(0xFF131B22),
    textSecondary = Color(0xFF3E4D57),
    textMuted = Color(0xFF6C7B85),
    track = Color(0x1F131B22)
)

val LocalCockpitPalette = staticCompositionLocalOf { DarkCockpitPalette }
val LocalCockpitThemeSwatch = staticCompositionLocalOf { CockpitThemeSwatch.AUTO_MODEL }

private val CockpitTypography = Typography(
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun AionCockpitTheme(
    darkTheme: Boolean,
    themeSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    modelAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val base = if (darkTheme) DarkCockpitPalette else LightCockpitPalette
    val targetPalette = when (themeSwatch) {
        CockpitThemeSwatch.PURE_MINIMAL -> minimalPalette(darkTheme, base)
        CockpitThemeSwatch.AUTO_MODEL -> modelAccent?.let { tintedPalette(base, it) } ?: base
        CockpitThemeSwatch.AION_CYAN -> tintedPalette(base, Color(if (darkTheme) 0xFF38BDF8 else 0xFF0284C7))
        CockpitThemeSwatch.SUNSET_ORANGE -> tintedPalette(base, Color(if (darkTheme) 0xFFFB923C else 0xFFEA580C))
        CockpitThemeSwatch.HYPTEC_CHAMPAGNE -> tintedPalette(base, Color(if (darkTheme) 0xFFD4AF37 else 0xFFA16207))
        CockpitThemeSwatch.EMERALD_MINT -> tintedPalette(base, Color(if (darkTheme) 0xFF34D399 else 0xFF059669))
        CockpitThemeSwatch.TITANIUM_SLATE -> tintedPalette(base, Color(if (darkTheme) 0xFF94A3B8 else 0xFF475569))
        CockpitThemeSwatch.NEBULA_PURPLE -> tintedPalette(base, Color(if (darkTheme) 0xFFA78BFA else 0xFF7C3AED))
    }
    val palette = targetPalette.copy(
        background = animateColorAsState(targetPalette.background, tween(350), label = "themeBackground").value,
        surface = animateColorAsState(targetPalette.surface, tween(350), label = "themeSurface").value,
        surfaceHigh = animateColorAsState(targetPalette.surfaceHigh, tween(350), label = "themeSurfaceHigh").value,
        primary = animateColorAsState(targetPalette.primary, tween(350), label = "themePrimary").value,
        primaryContainer = animateColorAsState(targetPalette.primaryContainer, tween(350), label = "themePrimaryContainer").value
    )
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline,
            outlineVariant = palette.outline,
            error = palette.error
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline,
            outlineVariant = palette.outline,
            error = palette.error
        )
    }
    CompositionLocalProvider(
        LocalCockpitPalette provides palette,
        LocalCockpitThemeSwatch provides themeSwatch
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CockpitTypography,
            content = content
        )
    }
}

private fun tintedPalette(base: CockpitPalette, primary: Color): CockpitPalette {
    return base.copy(
        primary = primary,
        onPrimary = if (base.isDark) Color(0xFF07131A) else Color.White,
        primaryContainer = primary.copy(alpha = if (base.isDark) 0.24f else 0.16f),
        onPrimaryContainer = if (base.isDark) primary.copy(red = 0.78f, green = 0.9f, blue = 1f) else primary
    )
}

private fun minimalPalette(dark: Boolean, base: CockpitPalette): CockpitPalette =
    if (dark) {
        base.copy(
            background = Color(0xFF09090B),
            railBg = Color(0xFF101012),
            surface = Color(0xFF09090B),
            surfaceHigh = Color(0xFF27272A),
            surfaceLowest = Color(0xFF09090B),
            outline = Color(0xFF27272A),
            primary = Color(0xFFE4E4E7),
            onPrimary = Color(0xFF09090B),
            primaryContainer = Color(0xFF27272A),
            onPrimaryContainer = Color(0xFFE4E4E7),
            textPrimary = Color(0xFFE4E4E7),
            textSecondary = Color(0xFFA1A1AA),
            textMuted = Color(0xFF71717A),
            track = Color(0x2EE4E4E7)
        )
    } else {
        base.copy(
            background = Color(0xFFFAFAFA),
            railBg = Color(0xFFF4F4F5),
            surface = Color(0xFFFAFAFA),
            surfaceHigh = Color(0xFFE4E4E7),
            surfaceLowest = Color(0xFFFFFFFF),
            outline = Color(0xFFD4D4D8),
            primary = Color(0xFF18181B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE4E4E7),
            onPrimaryContainer = Color(0xFF18181B),
            textPrimary = Color(0xFF18181B),
            textSecondary = Color(0xFF52525B),
            textMuted = Color(0xFF71717A),
            track = Color(0x1F18181B)
        )
    }
