package com.gacaion.vlauncher.ui

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.CockpitThemeSwatch
import kotlin.math.pow

/**
 * Five genuinely distinct automotive cockpit architectures (v2.17.0):
 * - Material Design 3 is reserved strictly for `M3_MINIMAL`.
 * - Every other theme uses its own backdrop, geometry, surface material, borders, buttons, and cluster gauge.
 */
enum class CockpitVisualKind {
    M3_MINIMAL,
    CYBER_NEON,
    LUXURY_EXECUTIVE,
    SPORT_TRACK,
    AERO_GLASS
}

@Immutable
data class CockpitPalette(
    val visualKind: CockpitVisualKind,
    val forcesDarkAtmosphere: Boolean,
    val isDark: Boolean,
    val isPureMinimal: Boolean,
    val isNeon: Boolean,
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
    val accentSecondary: Color,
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
    val stageRing: Color
) {
    val neonSecondary: Color get() = accentSecondary

    val panelShape: Shape
        get() = when (visualKind) {
            CockpitVisualKind.M3_MINIMAL -> RoundedCornerShape(20.dp)
            CockpitVisualKind.CYBER_NEON -> RoundedCornerShape(15.dp)
            CockpitVisualKind.LUXURY_EXECUTIVE -> RoundedCornerShape(13.dp)
            CockpitVisualKind.SPORT_TRACK -> CutCornerShape(15.dp)
            CockpitVisualKind.AERO_GLASS -> RoundedCornerShape(24.dp)
        }

    val subCardShape: Shape
        get() = when (visualKind) {
            CockpitVisualKind.M3_MINIMAL -> RoundedCornerShape(14.dp)
            CockpitVisualKind.CYBER_NEON -> RoundedCornerShape(10.dp)
            CockpitVisualKind.LUXURY_EXECUTIVE -> RoundedCornerShape(9.dp)
            CockpitVisualKind.SPORT_TRACK -> CutCornerShape(10.dp)
            CockpitVisualKind.AERO_GLASS -> RoundedCornerShape(18.dp)
        }

    val controlShape: Shape
        get() = when (visualKind) {
            CockpitVisualKind.M3_MINIMAL -> RoundedCornerShape(14.dp)
            CockpitVisualKind.CYBER_NEON -> RoundedCornerShape(10.dp)
            CockpitVisualKind.LUXURY_EXECUTIVE -> RoundedCornerShape(9.dp)
            CockpitVisualKind.SPORT_TRACK -> CutCornerShape(9.dp)
            CockpitVisualKind.AERO_GLASS -> RoundedCornerShape(16.dp)
        }

    val pillShape: Shape
        get() = when (visualKind) {
            CockpitVisualKind.M3_MINIMAL -> RoundedCornerShape(99.dp)
            CockpitVisualKind.CYBER_NEON -> RoundedCornerShape(10.dp)
            CockpitVisualKind.LUXURY_EXECUTIVE -> RoundedCornerShape(8.dp)
            CockpitVisualKind.SPORT_TRACK -> CutCornerShape(8.dp)
            CockpitVisualKind.AERO_GLASS -> RoundedCornerShape(99.dp)
        }
}

private fun resolveVisualKind(
    swatch: CockpitThemeSwatch,
    modelDefaultSwatch: CockpitThemeSwatch
): Pair<CockpitThemeSwatch, CockpitVisualKind> {
    val eff = when (swatch) {
        CockpitThemeSwatch.AUTO_MODEL ->
            if (modelDefaultSwatch == CockpitThemeSwatch.AUTO_MODEL) CockpitThemeSwatch.AERO_GLASS else modelDefaultSwatch
        else -> swatch
    }
    val kind = when (eff) {
        CockpitThemeSwatch.CYBER_NEON -> CockpitVisualKind.CYBER_NEON
        CockpitThemeSwatch.LUXURY_EXECUTIVE -> CockpitVisualKind.LUXURY_EXECUTIVE
        CockpitThemeSwatch.SPORT_TRACK -> CockpitVisualKind.SPORT_TRACK
        CockpitThemeSwatch.AERO_GLASS -> CockpitVisualKind.AERO_GLASS
        else -> CockpitVisualKind.M3_MINIMAL
    }
    return eff to kind
}

fun buildCockpitPalette(
    isDark: Boolean,
    swatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    modelDefaultSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AERO_GLASS
): CockpitPalette {
    val (resolvedSwatch, kind) = resolveVisualKind(swatch, modelDefaultSwatch)
    val forceDark = kind == CockpitVisualKind.CYBER_NEON ||
        kind == CockpitVisualKind.LUXURY_EXECUTIVE ||
        kind == CockpitVisualKind.SPORT_TRACK
    val effDark = if (forceDark) true else isDark

    return when (kind) {
        CockpitVisualKind.CYBER_NEON -> CockpitPalette(
            visualKind = kind,
            forcesDarkAtmosphere = true,
            isDark = true,
            isPureMinimal = false,
            isNeon = true,
            swatch = resolvedSwatch,
            background = Color(0xFF020308),
            railBg = Color(0xFF040712),
            surface = Color(0xD8060B18),
            surfaceHigh = Color(0xCC0A1328),
            surfaceLowest = Color(0xE0040711),
            outline = Color(0xFF00F5FF),
            primary = Color(0xFF00F5FF),
            onPrimary = Color(0xFFE8FFFF), // Crisp white-hot text inside hollow neon-tube buttons
            primaryContainer = Color(0x3D00F5FF),
            onPrimaryContainer = Color(0xFFE8FFFF),
            accentSecondary = Color(0xFF5CF8FF),
            success = Color(0xFF00FF9D),
            successContainer = Color(0x3300FF9D),
            warning = Color(0xFFFFEA00),
            warningContainer = Color(0x33FFEA00),
            error = Color(0xFFFF1744),
            errorContainer = Color(0x38FF1744),
            textPrimary = Color(0xFFF2FFFF),
            textSecondary = Color(0xFF8BE9FD),
            textMuted = Color(0xFF7CB4DB),
            track = Color(0x2800F5FF),
            stageBgTop = Color(0xFF020308),
            stageBgBottom = Color(0xFF080D1C),
            stageGlow = Color(0x7000F5FF),
            stageRing = Color(0x8800C8FF)
        )

        CockpitVisualKind.LUXURY_EXECUTIVE -> CockpitPalette(
            visualKind = kind,
            forcesDarkAtmosphere = true,
            isDark = true,
            isPureMinimal = false,
            isNeon = false,
            swatch = resolvedSwatch,
            background = Color(0xFF070605),
            railBg = Color(0xFF0C0A08),
            surface = Color(0xFF120F0C),
            surfaceHigh = Color(0xFF1B1612),
            surfaceLowest = Color(0xFF0B0907),
            outline = Color(0xFFD4AF37),
            primary = Color(0xFFE5C158),
            onPrimary = Color(0xFF171103),
            primaryContainer = Color(0xFF3A2E10),
            onPrimaryContainer = Color(0xFFFEF3C7),
            accentSecondary = Color(0xFFFDE68A),
            success = Color(0xFF34D399),
            successContainer = Color(0xFF0B3224),
            warning = Color(0xFFF59E0B),
            warningContainer = Color(0xFF3E2607),
            error = Color(0xFFF87171),
            errorContainer = Color(0xFF451010),
            textPrimary = Color(0xFFFAF5EC),
            textSecondary = Color(0xFFCBBBA0),
            textMuted = Color(0xFF8E7F68),
            track = Color(0x26D4AF37),
            stageBgTop = Color(0xFF070605),
            stageBgBottom = Color(0xFF16110C),
            stageGlow = Color(0x40D4AF37),
            stageRing = Color(0x40FDE68A)
        )

        CockpitVisualKind.SPORT_TRACK -> CockpitPalette(
            visualKind = kind,
            forcesDarkAtmosphere = true,
            isDark = true,
            isPureMinimal = false,
            isNeon = false,
            swatch = resolvedSwatch,
            background = Color(0xFF06080B),
            railBg = Color(0xFF0A0D12),
            surface = Color(0xFF101318),
            surfaceHigh = Color(0xFF171C23),
            surfaceLowest = Color(0xFF0A0D11),
            outline = Color(0xFF3A4454),
            primary = Color(0xFFFF3B1D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF4C130A),
            onPrimaryContainer = Color(0xFFFFE4DE),
            accentSecondary = Color(0xFFFFB800),
            success = Color(0xFF22C55E),
            successContainer = Color(0xFF0A331A),
            warning = Color(0xFFFFB800),
            warningContainer = Color(0xFF402A04),
            error = Color(0xFFFF1E1E),
            errorContainer = Color(0xFF4A0808),
            textPrimary = Color(0xFFF3F6FA),
            textSecondary = Color(0xFFA3B1C6),
            textMuted = Color(0xFF69778C),
            track = Color(0x2E94A3B8),
            stageBgTop = Color(0xFF06080B),
            stageBgBottom = Color(0xFF12161E),
            stageGlow = Color(0x36FF3B1D),
            stageRing = Color(0x2EFFB800)
        )

        CockpitVisualKind.AERO_GLASS -> if (effDark) {
            CockpitPalette(
                visualKind = kind,
                forcesDarkAtmosphere = false,
                isDark = true,
                isPureMinimal = false,
                isNeon = false,
                swatch = resolvedSwatch,
                background = Color(0xFF050C18),
                railBg = Color(0x990A1426),
                surface = Color(0x9E0D1B30),
                surfaceHigh = Color(0xA8132642),
                surfaceLowest = Color(0x99091324),
                outline = Color(0x7A7DD3FC),
                primary = Color(0xFF38BDF8),
                onPrimary = Color(0xFF00253A),
                primaryContainer = Color(0x550284C7),
                onPrimaryContainer = Color(0xFFE0F2FE),
                accentSecondary = Color(0xFF818CF8),
                success = Color(0xFF34D399),
                successContainer = Color(0x38059669),
                warning = Color(0xFFFBBF24),
                warningContainer = Color(0x38D97706),
                error = Color(0xFFFB7185),
                errorContainer = Color(0x38E11D48),
                textPrimary = Color(0xFFF0F9FF),
                textSecondary = Color(0xFFC8ECFF),
                textMuted = Color(0xFF9AC4E6),
                track = Color(0x337DD3FC),
                stageBgTop = Color(0xFF071326),
                stageBgBottom = Color(0xFF10223D),
                stageGlow = Color(0x4538BDF8),
                stageRing = Color(0x45818CF8)
            )
        } else {
            CockpitPalette(
                visualKind = kind,
                forcesDarkAtmosphere = false,
                isDark = false,
                isPureMinimal = false,
                isNeon = false,
                swatch = resolvedSwatch,
                background = Color(0xFFD8ECFA),
                railBg = Color(0xB8E6F4FE),
                surface = Color(0xB8FFFFFF),
                surfaceHigh = Color(0x9CF0F9FF),
                surfaceLowest = Color(0xCCFFFFFF),
                outline = Color(0x660369A1),
                primary = Color(0xFF0369A1),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0x66BAE6FD),
                onPrimaryContainer = Color(0xFF0C4A6E),
                accentSecondary = Color(0xFF4F46E5),
                success = Color(0xFF047857),
                successContainer = Color(0x88D1FAE5),
                warning = Color(0xFFB45309),
                warningContainer = Color(0x88FEF3C7),
                error = Color(0xFFE11D48),
                errorContainer = Color(0x88FFE4E6),
                textPrimary = Color(0xFF0C2340),
                textSecondary = Color(0xFF1F3E61),
                textMuted = Color(0xFF3E6184),
                track = Color(0x220284C7),
                stageBgTop = Color(0xFFE6F4FE),
                stageBgBottom = Color(0xFFCDE7F9),
                stageGlow = Color(0x400284C7),
                stageRing = Color(0x336366F1)
            )
        }

        CockpitVisualKind.M3_MINIMAL -> if (effDark) {
            CockpitPalette(
                visualKind = kind,
                forcesDarkAtmosphere = false,
                isDark = true,
                isPureMinimal = true,
                isNeon = false,
                swatch = resolvedSwatch,
                background = Color(0xFF09090B),
                railBg = Color(0xFF0E0E11),
                surface = Color(0xFF121215),
                surfaceHigh = Color(0xFF18181B),
                surfaceLowest = Color(0xFF0C0C0E),
                outline = Color(0xFF27272A),
                primary = Color(0xFFE4E4E7),
                onPrimary = Color(0xFF09090B),
                primaryContainer = Color(0xFF27272A),
                onPrimaryContainer = Color(0xFFFAFAFA),
                accentSecondary = Color(0xFFA1A1AA),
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
                visualKind = kind,
                forcesDarkAtmosphere = false,
                isDark = false,
                isPureMinimal = true,
                isNeon = false,
                swatch = resolvedSwatch,
                background = Color(0xFFFAFAFA),
                railBg = Color(0xFFF4F4F5),
                surface = Color(0xFFFFFFFF),
                surfaceHigh = Color(0xFFF4F4F5),
                surfaceLowest = Color(0xFFFFFFFF),
                outline = Color(0xFFE4E4E7),
                primary = Color(0xFF18181B),
                onPrimary = Color(0xFFFAFAFA),
                primaryContainer = Color(0xFFE4E4E7),
                onPrimaryContainer = Color(0xFF09090B),
                accentSecondary = Color(0xFF52525B),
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
    }
}

val DarkCockpitPalette: CockpitPalette = buildCockpitPalette(isDark = true, swatch = CockpitThemeSwatch.M3_MINIMAL)
val LightCockpitPalette: CockpitPalette = buildCockpitPalette(isDark = false, swatch = CockpitThemeSwatch.M3_MINIMAL)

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
    modelDefaultSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AERO_GLASS,
    content: @Composable () -> Unit
) {
    val target = buildCockpitPalette(
        isDark = darkTheme,
        swatch = swatch,
        modelDefaultSwatch = modelDefaultSwatch
    )
    val animSpec = tween<Color>(durationMillis = 280)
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
        accentSecondary = animateColorAsState(target.accentSecondary, animSpec, label = "accentSec").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "textSecondary").value,
        stageBgTop = animateColorAsState(target.stageBgTop, animSpec, label = "stageTop").value,
        stageBgBottom = animateColorAsState(target.stageBgBottom, animSpec, label = "stageBot").value,
        stageGlow = animateColorAsState(target.stageGlow, animSpec, label = "stageGlow").value,
        stageRing = animateColorAsState(target.stageRing, animSpec, label = "stageRing").value
    )

    val colorScheme = if (target.isDark) {
        darkColorScheme(
            primary = animatedPalette.primary,
            onPrimary = if (target.isNeon) Color(0xFF001822) else animatedPalette.onPrimary,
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

// ==================== SHARED THEME ARCHITECTURE COMPOSABLES ====================

/**
 * Full-screen atmospheric backdrop unique to each of the 5 cockpit themes.
 */
@Composable
fun CockpitScreenBackdrop(modifier: Modifier = Modifier) {
    val p = LocalCockpitPalette.current
    when (p.visualKind) {
        CockpitVisualKind.M3_MINIMAL -> {
            Box(modifier = modifier.fillMaxSize().background(p.background))
        }

        CockpitVisualKind.CYBER_NEON -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xFF020308))

                // Ambient pure electric cyan light pools
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF00F5FF).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.20f, h * 0.36f),
                        radius = maxOf(w, h) * 0.48f
                    ),
                    center = Offset(w * 0.20f, h * 0.36f),
                    radius = maxOf(w, h) * 0.48f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF00B8FF).copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(w * 0.80f, h * 0.38f),
                        radius = maxOf(w, h) * 0.48f
                    ),
                    center = Offset(w * 0.80f, h * 0.38f),
                    radius = maxOf(w, h) * 0.48f
                )

                // Synthwave perspective laser grid across lower half
                val horizonY = h * 0.48f
                val gridBottom = h
                val gridHeight = gridBottom - horizonY
                for (i in 0..8) {
                    val t = (i / 8f).pow(1.8f)
                    val y = horizonY + gridHeight * t
                    drawLine(
                        color = Color(0xFF00F5FF).copy(alpha = 0.08f + 0.14f * t),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f + t * 1.4f
                    )
                }
                val vanishX = w * 0.5f
                val rayCount = 14
                for (i in 0..rayCount) {
                    val frac = i.toFloat() / rayCount.toFloat()
                    val bx = -w * 0.45f + (w * 1.90f) * frac
                    val isCenter = i == rayCount / 2
                    drawLine(
                        color = (if (i % 2 == 0) Color(0xFF00F5FF) else Color(0xFF0099CC))
                            .copy(alpha = if (isCenter) 0.24f else 0.12f),
                        start = Offset(vanishX, horizonY),
                        end = Offset(bx, gridBottom),
                        strokeWidth = if (isCenter) 2f else 1.2f
                    )
                }
                // Glowing neon cyan horizon line
                drawLine(
                    color = Color(0xFF00D8FF).copy(alpha = 0.28f),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 6f
                )
                drawLine(
                    color = Color(0xFF00F5FF).copy(alpha = 0.55f),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 1.5f
                )
            }
        }

        CockpitVisualKind.LUXURY_EXECUTIVE -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xFF070605))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFD4AF37).copy(alpha = 0.15f), Color.Transparent),
                        center = Offset(w * 0.54f, h * 0.14f),
                        radius = maxOf(w, h) * 0.55f
                    ),
                    center = Offset(w * 0.54f, h * 0.14f),
                    radius = maxOf(w, h) * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8C6B1F).copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(w * 0.15f, h * 0.88f),
                        radius = maxOf(w, h) * 0.42f
                    ),
                    center = Offset(w * 0.15f, h * 0.88f),
                    radius = maxOf(w, h) * 0.42f
                )
            }
        }

        CockpitVisualKind.SPORT_TRACK -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xFF06080B))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF3B1D).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.16f),
                        radius = maxOf(w, h) * 0.45f
                    ),
                    center = Offset(w * 0.88f, h * 0.16f),
                    radius = maxOf(w, h) * 0.45f
                )
                val step = 28.dp.toPx()
                var x = -h
                while (x < w + h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.024f),
                        start = Offset(x, 0f),
                        end = Offset(x + h * 0.7f, h),
                        strokeWidth = 1.2f
                    )
                    x += step
                }
            }
        }

        CockpitVisualKind.AERO_GLASS -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = p.background)
                val orbAlpha = if (p.isDark) 0.36f else 0.30f
                val r1 = maxOf(w, h) * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF06B6D4).copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.22f),
                        radius = r1
                    ),
                    center = Offset(w * 0.18f, h * 0.22f),
                    radius = r1
                )
                val r2 = maxOf(w, h) * 0.46f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6366F1).copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.26f),
                        radius = r2
                    ),
                    center = Offset(w * 0.82f, h * 0.26f),
                    radius = r2
                )
                val r3 = maxOf(w, h) * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF10B981).copy(alpha = orbAlpha * 0.88f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.88f),
                        radius = r3
                    ),
                    center = Offset(w * 0.50f, h * 0.88f),
                    radius = r3
                )
            }
        }
    }
}

/**
 * Primary panel surface transforming shape, material texture, glow, and borders per Theme Architecture.
 * NOTE: `drawBehind` is applied BEFORE `clip` in CYBER_NEON so outer Gaussian neon spill stays unclipped.
 */
@Composable
fun CockpitPanelSurface(
    modifier: Modifier = Modifier,
    isTopBar: Boolean = false,
    accentOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalCockpitPalette.current
    when (p.visualKind) {
        CockpitVisualKind.M3_MINIMAL -> {
            val shape = RoundedCornerShape(if (isTopBar) 16.dp else 20.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(p.surface)
                    .border(1.dp, accentOverride ?: p.outline, shape),
                content = content
            )
        }

        CockpitVisualKind.CYBER_NEON -> {
            val cr = if (isTopBar) 12.dp else 15.dp
            val shape = RoundedCornerShape(cr)
            val glowColor = accentOverride ?: p.primary
            val cornerAccent = Color(0xFF70FAFF)
            Box(
                modifier = modifier
                    .drawBehind {
                        val crPx = cr.toPx()
                        val strokePx = 1.9.dp.toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val blurPx = (if (isTopBar) 9.dp else 14.dp).toPx().coerceAtLeast(1f)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = (if (isTopBar) 3.5.dp else 5.dp).toPx()
                            color = glowColor.copy(alpha = 0.65f).toArgb()
                            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                        }
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            inset, inset, size.width - inset, size.height - inset, innerCr, innerCr, paint
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        val crPx = cr.toPx()
                        val strokePx = 1.9.dp.toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val rectSize = Size(
                            (size.width - strokePx).coerceAtLeast(1f),
                            (size.height - strokePx).coerceAtLeast(1f)
                        )
                        // Uniform pure-cyan neon tube (no diagonal brightness mismatch)
                        drawRoundRect(
                            color = glowColor,
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = strokePx)
                        )
                        // Crisp incandescent core centered along the same concentric path
                        drawRoundRect(
                            color = Color(0xC8FFFFFF),
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = 0.65.dp.toPx())
                        )
                        // 4 identical concentric 90° corner highlight arcs hugging innerCr
                        val diam = innerCr * 2f
                        val arcStyle = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        val arcSize = Size(diam, diam)
                        // Top-left
                        drawArc(
                            color = cornerAccent,
                            startAngle = 180f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = arcStyle
                        )
                        // Top-right
                        drawArc(
                            color = cornerAccent,
                            startAngle = 270f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(size.width - inset - diam, inset),
                            size = arcSize,
                            style = arcStyle
                        )
                        // Bottom-right
                        drawArc(
                            color = cornerAccent,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(size.width - inset - diam, size.height - inset - diam),
                            size = arcSize,
                            style = arcStyle
                        )
                        // Bottom-left
                        drawArc(
                            color = cornerAccent,
                            startAngle = 90f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(inset, size.height - inset - diam),
                            size = arcSize,
                            style = arcStyle
                        )
                    }
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xDC081326),
                                Color(0xE2040710),
                                Color(0xDC051322)
                            )
                        )
                    ),
                content = content
            )
        }

        CockpitVisualKind.LUXURY_EXECUTIVE -> {
            val cr = if (isTopBar) 10.dp else 13.dp
            val shape = RoundedCornerShape(cr)
            val goldBrush = Brush.linearGradient(
                listOf(Color(0xFFFDE68A), Color(0xFFD4AF37), Color(0xFF6E5011), Color(0xFFF5D061))
            )
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A1510), Color(0xFF0E0B08), Color(0xFF15110C))
                        )
                    )
                    .border(1.4.dp, if (accentOverride != null) Brush.linearGradient(listOf(accentOverride, accentOverride)) else goldBrush, shape)
                    .drawWithContent {
                        drawContent()
                        val pad = 4.dp.toPx()
                        val innerCr = (cr.toPx() - pad).coerceAtLeast(2f)
                        drawRoundRect(
                            color = Color(0x52D4AF37),
                            topLeft = Offset(pad, pad),
                            size = Size((size.width - pad * 2f).coerceAtLeast(1f), (size.height - pad * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    },
                content = content
            )
        }

        CockpitVisualKind.SPORT_TRACK -> {
            val cut = if (isTopBar) 9.dp else 15.dp
            val shape = CutCornerShape(cut)
            val stripeColor = accentOverride ?: p.primary
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Color(0xFF101318))
                    .drawWithContent {
                        // Subtle carbon-fiber diagonal micro-weave behind content
                        val step = 9.dp.toPx()
                        var x = -size.height
                        while (x < size.width + size.height) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.024f),
                                start = Offset(x, 0f),
                                end = Offset(x + size.height * 0.65f, size.height),
                                strokeWidth = 1.6f
                            )
                            x += step
                        }
                        drawContent()
                        // Racing telemetry top accent bar
                        val cutPx = cut.toPx()
                        drawLine(
                            color = stripeColor,
                            start = Offset(cutPx, 1.5.dp.toPx()),
                            end = Offset((size.width - cutPx).coerceAtLeast(cutPx + 4f), 1.5.dp.toPx()),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Square
                        )
                    }
                    .border(1.3.dp, accentOverride ?: p.outline, shape),
                content = content
            )
        }

        CockpitVisualKind.AERO_GLASS -> {
            val shape = RoundedCornerShape(if (isTopBar) 18.dp else 24.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(p.surface)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (p.isDark) 0.09f else 0.36f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(
                            if (p.isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.56f),
                                    Color.White.copy(alpha = 0.14f),
                                    (accentOverride ?: p.primary).copy(alpha = 0.52f)
                                )
                            } else {
                                listOf(
                                    Color(0xCCFFFFFF),
                                    Color(0x4A0369A1),
                                    Color(0x7A0369A1)
                                )
                            }
                        ),
                        shape = shape
                    ),
                content = content
            )
        }
    }
}

/**
 * Secondary inner card container (Speedometer, Blueprint+TPMS, TPMS wheel pods, Sub-Metrics, Trip A/B).
 */
@Composable
fun CockpitSubCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    alert: Boolean = false,
    lowSurface: Boolean = false,
    translucentOverlay: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalCockpitPalette.current
    val bgAlpha = if (translucentOverlay) 0.76f else 1f
    when (p.visualKind) {
        CockpitVisualKind.M3_MINIMAL -> {
            val shape = RoundedCornerShape(14.dp)
            val baseBg = if (alert) p.warningContainer.copy(alpha = 0.55f) else if (lowSurface) p.surfaceLowest else p.surfaceHigh
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(if (translucentOverlay) baseBg.copy(alpha = baseBg.alpha * 0.80f) else baseBg)
                    .border(1.dp, if (alert) p.warning else p.outline, shape),
                content = content
            )
        }

        CockpitVisualKind.CYBER_NEON -> {
            val cr = 10.dp
            val shape = RoundedCornerShape(cr)
            val isHeroOrAlert = highlight || alert
            val rim = when {
                alert -> p.error
                highlight -> Color(0xFF68FAFF)
                else -> p.primary.copy(alpha = 0.72f)
            }
            val baseBg = if (lowSurface) Color(0xCC040814) else Color(0xB808142A)
            Box(
                modifier = modifier
                    .drawBehind {
                        val crPx = cr.toPx()
                        val strokePx = (if (isHeroOrAlert) 1.5.dp else 1.2.dp).toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = (if (isHeroOrAlert) 3.dp else 2.2.dp).toPx()
                            color = rim.copy(alpha = if (isHeroOrAlert) 0.48f else 0.26f).toArgb()
                            maskFilter = BlurMaskFilter((if (isHeroOrAlert) 8.dp else 6.dp).toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                        }
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            inset, inset, size.width - inset, size.height - inset, innerCr, innerCr, paint
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        val crPx = cr.toPx()
                        val strokePx = (if (isHeroOrAlert) 1.5.dp else 1.2.dp).toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val rectSize = Size(
                            (size.width - strokePx).coerceAtLeast(1f),
                            (size.height - strokePx).coerceAtLeast(1f)
                        )
                        drawRoundRect(
                            color = rim,
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = strokePx)
                        )
                        drawRoundRect(
                            color = if (isHeroOrAlert) Color(0xAAFFFFFF) else Color(0x55FFFFFF),
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = 0.45.dp.toPx())
                        )
                    }
                    .clip(shape)
                    .background(if (translucentOverlay) baseBg.copy(alpha = baseBg.alpha * 0.82f) else baseBg),
                content = content
            )
        }

        CockpitVisualKind.LUXURY_EXECUTIVE -> {
            val shape = RoundedCornerShape(9.dp)
            val rimBrush = if (alert) {
                Brush.linearGradient(listOf(p.warning, p.warning))
            } else {
                Brush.linearGradient(
                    listOf(Color(0xAAFDE68A), Color(0x70D4AF37), Color(0x506E5011))
                )
            }
            val baseBg = if (lowSurface) Color(0xFF0A0806) else Color(0xFF17130E)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(if (translucentOverlay) baseBg.copy(alpha = bgAlpha) else baseBg)
                    .border(1.dp, rimBrush, shape),
                content = content
            )
        }

        CockpitVisualKind.SPORT_TRACK -> {
            val shape = CutCornerShape(10.dp)
            val rim = when {
                alert -> p.warning
                highlight -> p.primary
                else -> p.outline
            }
            val baseBg = if (alert) p.warningContainer.copy(alpha = 0.45f) else if (lowSurface) Color(0xFF090C10) else Color(0xFF161B22)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(if (translucentOverlay) baseBg.copy(alpha = baseBg.alpha * bgAlpha) else baseBg)
                    .border(1.1.dp, rim, shape),
                content = content
            )
        }

        CockpitVisualKind.AERO_GLASS -> {
            val shape = RoundedCornerShape(18.dp)
            val cardBg = when {
                alert -> p.warningContainer.copy(alpha = 0.50f)
                lowSurface -> if (p.isDark) Color(0xAD061122) else Color(0xCCFFFFFF)
                translucentOverlay -> if (p.isDark) Color(0x6E0B1A30) else Color(0x99FFFFFF)
                else -> if (p.isDark) Color(0x6E0B1A30) else Color(0x99FFFFFF)
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(cardBg)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            if (p.isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.10f),
                                    p.primary.copy(alpha = if (highlight) 0.65f else 0.25f)
                                )
                            } else {
                                listOf(
                                    Color(0xCCFFFFFF),
                                    Color(0x4A0369A1),
                                    if (highlight) Color(0xB30369A1) else Color(0x7A0369A1)
                                )
                            }
                        ),
                        shape = shape
                    ),
                content = content
            )
        }
    }
}

/**
 * Primary action button adapting its physical rendering per Theme Architecture.
 * In CYBER_NEON, renders as a hollow glowing neon tube (`#051A28` core + BlurMaskFilter glow + white filament).
 * Because `p.onPrimary` is `#E8FFFF` in CYBER_NEON, any child Icon/Text tinted `p.onPrimary` glows automatically.
 */
@Composable
fun CockpitPrimaryButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalCockpitPalette.current
    when (p.visualKind) {
        CockpitVisualKind.CYBER_NEON -> {
            val cr = 10.dp
            val shape = RoundedCornerShape(cr)
            Box(
                modifier = modifier
                    .drawBehind {
                        val crPx = cr.toPx()
                        val strokePx = 1.9.dp.toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 4.dp.toPx()
                            color = p.primary.copy(alpha = 0.78f).toArgb()
                            maskFilter = BlurMaskFilter(11.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
                        }
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            inset, inset, size.width - inset, size.height - inset, innerCr, innerCr, paint
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        val crPx = cr.toPx()
                        val strokePx = 1.9.dp.toPx()
                        val inset = strokePx / 2f
                        val innerCr = (crPx - inset).coerceAtLeast(1f)
                        val rectSize = Size(
                            (size.width - strokePx).coerceAtLeast(1f),
                            (size.height - strokePx).coerceAtLeast(1f)
                        )
                        drawRoundRect(
                            color = p.primary,
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = strokePx)
                        )
                        drawRoundRect(
                            color = Color(0xE0FFFFFF),
                            topLeft = Offset(inset, inset),
                            size = rectSize,
                            cornerRadius = CornerRadius(innerCr, innerCr),
                            style = Stroke(width = 0.7.dp.toPx())
                        )
                    }
                    .clip(shape)
                    .background(Color(0xFF051C2B))
                    .clickable { onClick() },
                contentAlignment = contentAlignment,
                content = content
            )
        }

        CockpitVisualKind.LUXURY_EXECUTIVE -> {
            val shape = RoundedCornerShape(9.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFDE68A), Color(0xFFD4AF37), Color(0xFFB58E25))
                        )
                    )
                    .clickable { onClick() },
                contentAlignment = contentAlignment,
                content = content
            )
        }

        CockpitVisualKind.SPORT_TRACK -> {
            val shape = CutCornerShape(9.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFF3B1D), Color(0xFFCC240B))
                        )
                    )
                    .clickable { onClick() },
                contentAlignment = contentAlignment,
                content = content
            )
        }

        CockpitVisualKind.AERO_GLASS -> {
            val shape = RoundedCornerShape(99.dp)
            val btnBrush = if (p.isDark) {
                Brush.linearGradient(listOf(p.primary, p.accentSecondary))
            } else {
                Brush.linearGradient(listOf(Color(0xFF0369A1), Color(0xFF4F46E5)))
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(btnBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), shape)
                    .clickable { onClick() },
                contentAlignment = contentAlignment,
                content = content
            )
        }

        CockpitVisualKind.M3_MINIMAL -> {
            val shape = RoundedCornerShape(99.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(p.primary)
                    .clickable { onClick() },
                contentAlignment = contentAlignment,
                content = content
            )
        }
    }
}
