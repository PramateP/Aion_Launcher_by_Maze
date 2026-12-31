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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.CockpitThemeSwatch

@Immutable
data class CockpitPalette(
    val isDark: Boolean,
    val isPureMinimal: Boolean,
    val swatch: CockpitThemeSwatch,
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
    val track: Color,
    val stageBgTop: Color,
    val stageBgBottom: Color,
    val stageGlow: Color,
    val stageRing: Color,
    val isNeon: Boolean = false,
    val neonSecondary: Color = Color(0xFFE879F9)
)

private data class AccentTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color
)

private fun resolveAccentTokens(isDark: Boolean, swatch: CockpitThemeSwatch): AccentTokens {
    return when (swatch) {
        CockpitThemeSwatch.PURE_MINIMAL -> if (isDark) {
            AccentTokens(Color(0xFFE4E4E7), Color(0xFF09090B), Color(0xFF27272A), Color(0xFFFAFAFA))
        } else {
            AccentTokens(Color(0xFF18181B), Color(0xFFFAFAFA), Color(0xFFE4E4E7), Color(0xFF09090B))
        }
        CockpitThemeSwatch.CYBER_NEON -> if (isDark) {
            AccentTokens(Color(0xFF00F5FF), Color(0xFF001F24), Color(0xFF083344), Color(0xFFA5F3FC))
        } else {
            AccentTokens(Color(0xFF0096C7), Color(0xFFFFFFFF), Color(0xFFCFFAFE), Color(0xFF083344))
        }
        CockpitThemeSwatch.SUNSET_ORANGE -> if (isDark) {
            AccentTokens(Color(0xFFFB923C), Color(0xFF431407), Color(0xFF5A250C), Color(0xFFFFEDD5))
        } else {
            AccentTokens(Color(0xFFEA580C), Color(0xFFFFFFFF), Color(0xFFFFEDD5), Color(0xFF431407))
        }
        CockpitThemeSwatch.HYPTEC_CHAMPAGNE -> if (isDark) {
            AccentTokens(Color(0xFFD4AF37), Color(0xFF2E2200), Color(0xFF47370A), Color(0xFFFEF3C7))
        } else {
            AccentTokens(Color(0xFFA16207), Color(0xFFFFFFFF), Color(0xFFFEF3C7), Color(0xFF422006))
        }
        CockpitThemeSwatch.EMERALD_MINT -> if (isDark) {
            AccentTokens(Color(0xFF34D399), Color(0xFF022C22), Color(0xFF064E3B), Color(0xFFD1FAE5))
        } else {
            AccentTokens(Color(0xFF059669), Color(0xFFFFFFFF), Color(0xFFD1FAE5), Color(0xFF064E3B))
        }
        CockpitThemeSwatch.TITANIUM_SLATE -> if (isDark) {
            AccentTokens(Color(0xFF94A3B8), Color(0xFF0F172A), Color(0xFF334155), Color(0xFFE2E8F0))
        } else {
            AccentTokens(Color(0xFF475569), Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF0F172A))
        }
        CockpitThemeSwatch.NEBULA_PURPLE -> if (isDark) {
            AccentTokens(Color(0xFFA78BFA), Color(0xFF2E1065), Color(0xFF4C1D95), Color(0xFFEDE9FE))
        } else {
            AccentTokens(Color(0xFF7C3AED), Color(0xFFFFFFFF), Color(0xFFEDE9FE), Color(0xFF2E1065))
        }
        CockpitThemeSwatch.AION_CYAN, CockpitThemeSwatch.AUTO_MODEL -> if (isDark) {
            AccentTokens(Color(0xFF38BDF8), Color(0xFF003549), Color(0xFF0C4A6E), Color(0xFFE0F2FE))
        } else {
            AccentTokens(Color(0xFF0284C7), Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFF0C4A6E))
        }
    }
}

fun buildCockpitPalette(
    isDark: Boolean,
    swatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    modelDefaultSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AION_CYAN
): CockpitPalette {
    val resolvedSwatch = when (swatch) {
        CockpitThemeSwatch.AUTO_MODEL ->
            if (modelDefaultSwatch == CockpitThemeSwatch.AUTO_MODEL) CockpitThemeSwatch.AION_CYAN else modelDefaultSwatch
        else -> swatch
    }
    val isMinimal = resolvedSwatch == CockpitThemeSwatch.PURE_MINIMAL
    val isNeon = resolvedSwatch == CockpitThemeSwatch.CYBER_NEON
    val acc = resolveAccentTokens(isDark, resolvedSwatch)

    return if (isMinimal) {
        if (isDark) {
            CockpitPalette(
                isDark = true,
                isPureMinimal = true,
                swatch = resolvedSwatch,
                background = Color(0xFF09090B),
                railBg = Color(0xFF0E0E11),
                surface = Color(0xFF121215),
                surfaceHigh = Color(0xFF18181B),
                surfaceLowest = Color(0xFF0C0C0E),
                outline = Color(0xFF27272A),
                primary = acc.primary,
                onPrimary = acc.onPrimary,
                primaryContainer = acc.primaryContainer,
                onPrimaryContainer = acc.onPrimaryContainer,
                success = Color(0xFF10B981),
                successContainer = Color(0xFF064E3B),
                warning = Color(0xFFF59E0B),
                warningContainer = Color(0xFF451A03),
                error = Color(0xFFEF4444),
                errorContainer = Color(0xFF450A0A),
                textPrimary = Color(0xFFFAFAFA),
                textSecondary = Color(0xFFA1A1AA),
                textMuted = Color(0xFF71717A),
                track = Color(0x2EE4E4E7),
                stageBgTop = Color(0xFF09090B),
                stageBgBottom = Color(0xFF121215),
                stageGlow = Color.Transparent,
                stageRing = Color.Transparent
            )
        } else {
            CockpitPalette(
                isDark = false,
                isPureMinimal = true,
                swatch = resolvedSwatch,
                background = Color(0xFFFAFAFA),
                railBg = Color(0xFFF4F4F5),
                surface = Color(0xFFFFFFFF),
                surfaceHigh = Color(0xFFF4F4F5),
                surfaceLowest = Color(0xFFFFFFFF),
                outline = Color(0xFFE4E4E7),
                primary = acc.primary,
                onPrimary = acc.onPrimary,
                primaryContainer = acc.primaryContainer,
                onPrimaryContainer = acc.onPrimaryContainer,
                success = Color(0xFF047857),
                successContainer = Color(0xFFD1FAE5),
                warning = Color(0xFFB45309),
                warningContainer = Color(0xFFFEF3C7),
                error = Color(0xFFB91C1C),
                errorContainer = Color(0xFFFEE2E2),
                textPrimary = Color(0xFF09090B),
                textSecondary = Color(0xFF52525B),
                textMuted = Color(0xFF71717A),
                track = Color(0x1F18181B),
                stageBgTop = Color(0xFFFAFAFA),
                stageBgBottom = Color(0xFFF4F4F5),
                stageGlow = Color.Transparent,
                stageRing = Color.Transparent
            )
        }
    } else if (isNeon) {
        if (isDark) {
            CockpitPalette(
                isDark = true,
                isPureMinimal = false,
                swatch = resolvedSwatch,
                background = Color(0xFF04060C),
                railBg = Color(0xFF070B16),
                surface = Color(0xFF0A0F1D),
                surfaceHigh = Color(0xFF111A2E),
                surfaceLowest = Color(0xFF060A14),
                outline = Color(0x8A00F5FF),
                primary = acc.primary,
                onPrimary = acc.onPrimary,
                primaryContainer = acc.primaryContainer,
                onPrimaryContainer = acc.onPrimaryContainer,
                success = Color(0xFF00FF9D),
                successContainer = Color(0xFF033A28),
                warning = Color(0xFFFACC15),
                warningContainer = Color(0xFF422006),
                error = Color(0xFFFF2A85),
                errorContainer = Color(0xFF4C0519),
                textPrimary = Color(0xFFF0FDFF),
                textSecondary = Color(0xFF9AC2E4),
                textMuted = Color(0xFF6285A8),
                track = Color(0x2800F5FF),
                stageBgTop = Color(0xFF04060C),
                stageBgBottom = Color(0xFF0D1426),
                stageGlow = Color(0x5900F5FF),
                stageRing = Color(0x99E879F9),
                isNeon = true,
                neonSecondary = Color(0xFFE879F9)
            )
        } else {
            CockpitPalette(
                isDark = false,
                isPureMinimal = false,
                swatch = resolvedSwatch,
                background = Color(0xFFE8F4FA),
                railBg = Color(0xFFD8ECF8),
                surface = Color(0xFFF8FDFF),
                surfaceHigh = Color(0xFFE3F2FC),
                surfaceLowest = Color(0xFFFFFFFF),
                outline = Color(0x800096C7),
                primary = acc.primary,
                onPrimary = acc.onPrimary,
                primaryContainer = acc.primaryContainer,
                onPrimaryContainer = acc.onPrimaryContainer,
                success = Color(0xFF00A86B),
                successContainer = Color(0xFFD1FAE5),
                warning = Color(0xFFD97706),
                warningContainer = Color(0xFFFEF3C7),
                error = Color(0xFFE11D48),
                errorContainer = Color(0xFFFEE2E2),
                textPrimary = Color(0xFF061325),
                textSecondary = Color(0xFF284B6E),
                textMuted = Color(0xFF56789A),
                track = Color(0x220096C7),
                stageBgTop = Color(0xFFF0FAFF),
                stageBgBottom = Color(0xFFDDF0FA),
                stageGlow = Color(0x330096C7),
                stageRing = Color(0x4DD946EF),
                isNeon = true,
                neonSecondary = Color(0xFFD946EF)
            )
        }
    } else if (isDark) {
        CockpitPalette(
            isDark = true,
            isPureMinimal = false,
            swatch = resolvedSwatch,
            background = Color(0xFF070A0F),
            railBg = Color(0xFF0D131A),
            surface = Color(0xFF111722),
            surfaceHigh = Color(0xFF192230),
            surfaceLowest = Color(0xFF0B1018),
            outline = Color(0xFF263345),
            primary = acc.primary,
            onPrimary = acc.onPrimary,
            primaryContainer = acc.primaryContainer,
            onPrimaryContainer = acc.onPrimaryContainer,
            success = Color(0xFF34D399),
            successContainer = Color(0xFF064E3B),
            warning = Color(0xFFF59E0B),
            warningContainer = Color(0xFF451A03),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF450A0A),
            textPrimary = Color(0xFFE8EEF5),
            textSecondary = Color(0xFFAAB7C7),
            textMuted = Color(0xFF758599),
            track = Color(0x2E9FB1C2),
            stageBgTop = Color(0xFF070A0F),
            stageBgBottom = Color(0xFF111722),
            stageGlow = acc.primary.copy(alpha = 0.24f),
            stageRing = acc.primary.copy(alpha = 0.52f)
        )
    } else {
        CockpitPalette(
            isDark = false,
            isPureMinimal = false,
            swatch = resolvedSwatch,
            background = Color(0xFFEEF3F7),
            railBg = Color(0xFFE2E8F0),
            surface = Color(0xFFFFFFFF),
            surfaceHigh = Color(0xFFF1F5F9),
            surfaceLowest = Color(0xFFF8FAFC),
            outline = Color(0xFFCBD5E1),
            primary = acc.primary,
            onPrimary = acc.onPrimary,
            primaryContainer = acc.primaryContainer,
            onPrimaryContainer = acc.onPrimaryContainer,
            success = Color(0xFF047857),
            successContainer = Color(0xFFD1FAE5),
            warning = Color(0xFFB45309),
            warningContainer = Color(0xFFFEF3C7),
            error = Color(0xFFB91C1C),
            errorContainer = Color(0xFFFEE2E2),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF334155),
            textMuted = Color(0xFF64748B),
            track = Color(0x1F0F172A),
            stageBgTop = Color(0xFFF8FAFC),
            stageBgBottom = Color(0xFFE2E8F0),
            stageGlow = Color.White.copy(alpha = 0.85f),
            stageRing = acc.primary.copy(alpha = 0.28f)
        )
    }
}

val DarkCockpitPalette: CockpitPalette = buildCockpitPalette(isDark = true, swatch = CockpitThemeSwatch.AION_CYAN)
val LightCockpitPalette: CockpitPalette = buildCockpitPalette(isDark = false, swatch = CockpitThemeSwatch.AION_CYAN)

val LocalCockpitPalette = staticCompositionLocalOf { DarkCockpitPalette }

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
    swatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    modelDefaultSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AION_CYAN,
    content: @Composable () -> Unit
) {
    val target = buildCockpitPalette(
        isDark = darkTheme,
        swatch = swatch,
        modelDefaultSwatch = modelDefaultSwatch
    )
    val animSpec = tween<Color>(durationMillis = 320)
    val animatedPalette = target.copy(
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        surface = animateColorAsState(target.surface, animSpec, label = "surface").value,
        surfaceHigh = animateColorAsState(target.surfaceHigh, animSpec, label = "surfaceHigh").value,
        surfaceLowest = animateColorAsState(target.surfaceLowest, animSpec, label = "surfaceLowest").value,
        outline = animateColorAsState(target.outline, animSpec, label = "outline").value,
        primary = animateColorAsState(target.primary, animSpec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, animSpec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, animSpec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, animSpec, label = "onPrimaryContainer").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "textSecondary").value,
        stageBgTop = animateColorAsState(target.stageBgTop, animSpec, label = "stageTop").value,
        stageBgBottom = animateColorAsState(target.stageBgBottom, animSpec, label = "stageBot").value,
        stageGlow = animateColorAsState(target.stageGlow, animSpec, label = "stageGlow").value,
        stageRing = animateColorAsState(target.stageRing, animSpec, label = "stageRing").value,
        neonSecondary = animateColorAsState(target.neonSecondary, animSpec, label = "neonSec").value
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = animatedPalette.primary,
            onPrimary = animatedPalette.onPrimary,
            primaryContainer = animatedPalette.primaryContainer,
            onPrimaryContainer = animatedPalette.onPrimaryContainer,
            background = animatedPalette.background,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.outline,
            error = animatedPalette.error
        )
    } else {
        lightColorScheme(
            primary = animatedPalette.primary,
            onPrimary = animatedPalette.onPrimary,
            primaryContainer = animatedPalette.primaryContainer,
            onPrimaryContainer = animatedPalette.onPrimaryContainer,
            background = animatedPalette.background,
            surface = animatedPalette.surface,
            onSurface = animatedPalette.textPrimary,
            onSurfaceVariant = animatedPalette.textSecondary,
            outline = animatedPalette.outline,
            error = animatedPalette.error
        )
    }

    CompositionLocalProvider(LocalCockpitPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CockpitTypography,
            content = content
        )
    }
}
