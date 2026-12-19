package com.gacaion.vlauncher.ui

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

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkCockpitPalette.primary,
    onPrimary = DarkCockpitPalette.onPrimary,
    primaryContainer = DarkCockpitPalette.primaryContainer,
    onPrimaryContainer = DarkCockpitPalette.onPrimaryContainer,
    background = DarkCockpitPalette.background,
    surface = DarkCockpitPalette.surface,
    onSurface = DarkCockpitPalette.textPrimary,
    onSurfaceVariant = DarkCockpitPalette.textSecondary,
    outline = DarkCockpitPalette.outline,
    error = DarkCockpitPalette.error
)

private val LightMaterialScheme = lightColorScheme(
    primary = LightCockpitPalette.primary,
    onPrimary = LightCockpitPalette.onPrimary,
    primaryContainer = LightCockpitPalette.primaryContainer,
    onPrimaryContainer = LightCockpitPalette.onPrimaryContainer,
    background = LightCockpitPalette.background,
    surface = LightCockpitPalette.surface,
    onSurface = LightCockpitPalette.textPrimary,
    onSurfaceVariant = LightCockpitPalette.textSecondary,
    outline = LightCockpitPalette.outline,
    error = LightCockpitPalette.error
)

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
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkCockpitPalette else LightCockpitPalette
    CompositionLocalProvider(LocalCockpitPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkMaterialScheme else LightMaterialScheme,
            typography = CockpitTypography,
            content = content
        )
    }
}
