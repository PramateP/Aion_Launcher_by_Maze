package com.gacaion.vlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.R
import com.gacaion.vlauncher.model.GacBrandLine
import com.gacaion.vlauncher.model.VehicleBrandProfile
import com.gacaion.vlauncher.model.VehicleLogoStyle

/**
 * Dynamic brand wordmark & emblem switcher for all 7 Thailand GAC models:
 * AION V, AION Y Plus, AION UT, AION ES, HYPTEC HT, HYPTEC SSR, GAC M8.
 * Reuses the high-res official PNG lockup when AION V + OFFICIAL_LOCKUP + 602 Luxury is active.
 */
@Composable
fun GacDynamicModelLogo(
    profile: VehicleBrandProfile,
    trimBadge: String,
    logoStyle: VehicleLogoStyle = VehicleLogoStyle.OFFICIAL_LOCKUP,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalCockpitPalette.current
    val resolvedTrim = trimBadge.trim().ifBlank { profile.defaultTrimBadges.firstOrNull().orEmpty() }
    val useOfficialAionV602 =
        profile.modelId == "AION_V" &&
            logoStyle == VehicleLogoStyle.OFFICIAL_LOCKUP &&
            resolvedTrim.equals("602 Luxury", ignoreCase = true)

    if (useOfficialAionV602) {
        Image(
            painter = painterResource(R.drawable.gac_aion_v_602_luxury_logo),
            contentDescription = "GAC AION V 602 Luxury",
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(p.textPrimary),
            modifier = modifier
                .height(if (compact) 15.dp else 23.dp)
                .aspectRatio(GAC_AION_V_LOGO_ASPECT)
        )
        return
    }

    val h = if (compact) 18.dp else 24.dp
    val showEmblem = logoStyle != VehicleLogoStyle.MINIMAL_BADGE

    Row(
        modifier = modifier.height(h),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        if (showEmblem) {
            GacLineEmblem(
                brandLine = profile.brandLine,
                tint = p.textPrimary,
                accent = if (p.isPureMinimal) p.textPrimary else p.primary,
                size = if (compact) 15.dp else 20.dp
            )
            if (logoStyle == VehicleLogoStyle.OFFICIAL_LOCKUP) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(if (compact) 11.dp else 14.dp)
                        .background(p.outline)
                )
            }
        }

        val brandPrefix = when (profile.brandLine) {
            GacBrandLine.AION -> "AION"
            GacBrandLine.HYPTEC -> "HYPTEC"
            GacBrandLine.GAC -> "GAC"
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
        ) {
            Text(
                text = brandPrefix,
                fontSize = if (compact) 11.sp else 14.sp,
                fontWeight = if (profile.brandLine == GacBrandLine.HYPTEC) FontWeight.SemiBold else FontWeight.Black,
                letterSpacing = if (profile.brandLine == GacBrandLine.HYPTEC) 1.6.sp else 1.1.sp,
                color = p.textPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = profile.shortCode,
                fontSize = if (compact) 13.sp else 17.sp,
                fontWeight = FontWeight.Black,
                fontStyle = if (profile.modelId in setOf("AION_V", "HYPTEC_SSR", "AION_ES")) FontStyle.Italic else FontStyle.Normal,
                letterSpacing = 0.6.sp,
                color = if (p.isPureMinimal) p.textPrimary else p.primary,
                maxLines = 1,
                softWrap = false
            )
        }

        if (resolvedTrim.isNotBlank()) {
            val trimParts = resolvedTrim.split(" ", limit = 2)
            if (!compact && logoStyle == VehicleLogoStyle.OFFICIAL_LOCKUP && trimParts.size == 2 && trimParts[0].all { it.isDigit() }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = trimParts[0],
                        fontSize = 9.5.sp,
                        lineHeight = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = trimParts[1].uppercase(),
                        fontSize = 6.8.sp,
                        lineHeight = 7.2.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = p.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                Text(
                    text = resolvedTrim,
                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                    lineHeight = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(p.surfaceHigh)
                        .border(0.8.dp, p.outline, RoundedCornerShape(5.dp))
                        .padding(horizontal = if (compact) 4.dp else 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun GacLineEmblem(
    brandLine: GacBrandLine,
    tint: Color,
    accent: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(width = size * 1.28f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (h * 0.11f).coerceAtLeast(1.8f)

        when (brandLine) {
            GacBrandLine.GAC -> {
                // Iconic oval (G) GAC emblem
                drawOval(
                    color = tint,
                    topLeft = Offset(sw, h * 0.14f),
                    size = Size(w - sw * 2f, h * 0.72f),
                    style = Stroke(width = sw)
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.90f, h * 0.50f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.50f, h * 0.68f),
                    strokeWidth = sw * 0.85f,
                    cap = StrokeCap.Round
                )
            }

            GacBrandLine.AION -> {
                // Cross-barless geometric A-wing + subtle diamond core
                val chevron = Path().apply {
                    moveTo(w * 0.08f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.92f, h * 0.84f)
                }
                drawPath(
                    path = chevron,
                    color = tint,
                    style = Stroke(width = sw * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val diamond = Path().apply {
                    moveTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.62f, h * 0.70f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.38f, h * 0.70f)
                    close()
                }
                drawPath(diamond, color = accent)
            }

            GacBrandLine.HYPTEC -> {
                // Dual-wing luxury arrow crest
                val crest = Path().apply {
                    moveTo(w * 0.12f, h * 0.22f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.88f, h * 0.22f)
                }
                drawPath(
                    path = crest,
                    color = accent,
                    style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.30f, h * 0.26f),
                    end = Offset(w * 0.70f, h * 0.26f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Styled Thai license plate badge placed cleanly below the vehicle showroom stage.
 * Tapping the badge directly toggles Privacy Mask (`••• ••••`) with no extra button.
 */
@Composable
fun ThaiLicensePlateBadge(
    plate: String,
    province: String,
    masked: Boolean,
    compact: Boolean = false,
    onToggleMask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cleanPlate = plate.trim()
    if (cleanPlate.isBlank()) return
    val p = LocalCockpitPalette.current
    val displayPlate = if (masked) "••• ••••" else cleanPlate
    val displayProvince = province.trim().ifBlank { "กรุงเทพมหานคร" }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 7.dp else 9.dp))
            .background(if (p.isDark) Color(0xE618181B) else Color(0xFFFDFDFD))
            .border(
                width = 1.dp,
                color = if (p.isPureMinimal) p.outline else p.outline.copy(alpha = 0.9f),
                shape = RoundedCornerShape(if (compact) 7.dp else 9.dp)
            )
            .clickable { onToggleMask() }
            .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        Text(
            text = displayPlate,
            fontSize = if (compact) 9.5.sp else 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = p.textPrimary,
            letterSpacing = if (masked) 1.4.sp else 0.5.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = "·",
            fontSize = if (compact) 9.sp else 11.sp,
            color = p.textMuted
        )
        Text(
            text = displayProvince,
            fontSize = if (compact) 8.5.sp else 10.sp,
            fontWeight = FontWeight.Medium,
            color = p.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (masked) "แสดงป้ายทะเบียน" else "ซ่อนป้ายทะเบียน",
            tint = p.textMuted,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
    }
}

/**
 * Sleek automotive 3/4 Canvas silhouette fallback for models without a bundled PNG/WebP render
 * (AION ES sedan, HYPTEC SSR supercar, GAC M8 flagship MPV, and generic fallback).
 */
@Composable
fun GacVectorVehicleSilhouette(
    modelId: String,
    primaryColor: Color,
    bodyTint: Color,
    modifier: Modifier = Modifier
) {
    val p = LocalCockpitPalette.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.78f
        val accent = if (p.isPureMinimal) p.textPrimary else primaryColor

        val bodyPath = Path().apply {
            when (modelId) {
                "HYPTEC_SSR" -> {
                    // Low-slung electric supercar
                    moveTo(w * 0.08f, baseY - h * 0.08f)
                    cubicTo(w * 0.14f, baseY - h * 0.24f, w * 0.30f, baseY - h * 0.31f, w * 0.44f, baseY - h * 0.33f)
                    cubicTo(w * 0.56f, baseY - h * 0.49f, w * 0.72f, baseY - h * 0.51f, w * 0.84f, baseY - h * 0.34f)
                    cubicTo(w * 0.92f, baseY - h * 0.28f, w * 0.95f, baseY - h * 0.18f, w * 0.93f, baseY - h * 0.06f)
                    lineTo(w * 0.08f, baseY - h * 0.05f)
                    close()
                }
                "GAC_M8" -> {
                    // Flagship executive MPV
                    moveTo(w * 0.09f, baseY - h * 0.07f)
                    lineTo(w * 0.11f, baseY - h * 0.36f)
                    cubicTo(w * 0.16f, baseY - h * 0.42f, w * 0.26f, baseY - h * 0.45f, w * 0.33f, baseY - h * 0.61f)
                    lineTo(w * 0.83f, baseY - h * 0.63f)
                    cubicTo(w * 0.91f, baseY - h * 0.62f, w * 0.93f, baseY - h * 0.45f, w * 0.93f, baseY - h * 0.08f)
                    close()
                }
                "AION_ES" -> {
                    // Sleek fastback EV sedan
                    moveTo(w * 0.07f, baseY - h * 0.08f)
                    cubicTo(w * 0.12f, baseY - h * 0.27f, w * 0.27f, baseY - h * 0.32f, w * 0.37f, baseY - h * 0.36f)
                    cubicTo(w * 0.48f, baseY - h * 0.54f, w * 0.70f, baseY - h * 0.54f, w * 0.84f, baseY - h * 0.35f)
                    cubicTo(w * 0.92f, baseY - h * 0.30f, w * 0.94f, baseY - h * 0.20f, w * 0.93f, baseY - h * 0.08f)
                    close()
                }
                else -> {
                    // Modern SUV silhouette fallback
                    moveTo(w * 0.10f, baseY - h * 0.08f)
                    lineTo(w * 0.13f, baseY - h * 0.34f)
                    lineTo(w * 0.34f, baseY - h * 0.40f)
                    lineTo(w * 0.45f, baseY - h * 0.60f)
                    lineTo(w * 0.84f, baseY - h * 0.58f)
                    lineTo(w * 0.92f, baseY - h * 0.34f)
                    lineTo(w * 0.91f, baseY - h * 0.08f)
                    close()
                }
            }
        }

        val bodyBrush = Brush.verticalGradient(
            colors = listOf(
                bodyTint.copy(alpha = 0.95f),
                bodyTint.copy(alpha = 0.52f)
            ),
            startY = h * 0.14f,
            endY = baseY
        )
        drawPath(bodyPath, brush = bodyBrush)
        drawPath(bodyPath, color = accent.copy(alpha = 0.78f), style = Stroke(width = 3.2f, join = StrokeJoin.Round))

        // Cabin greenhouse glass strip
        val glassPath = Path().apply {
            when (modelId) {
                "HYPTEC_SSR" -> {
                    moveTo(w * 0.45f, baseY - h * 0.32f)
                    cubicTo(w * 0.55f, baseY - h * 0.45f, w * 0.69f, baseY - h * 0.46f, w * 0.79f, baseY - h * 0.32f)
                    close()
                }
                "GAC_M8" -> {
                    moveTo(w * 0.30f, baseY - h * 0.43f)
                    lineTo(w * 0.36f, baseY - h * 0.56f)
                    lineTo(w * 0.86f, baseY - h * 0.57f)
                    lineTo(w * 0.89f, baseY - h * 0.43f)
                    close()
                }
                else -> {
                    moveTo(w * 0.39f, baseY - h * 0.36f)
                    lineTo(w * 0.48f, baseY - h * 0.49f)
                    lineTo(w * 0.78f, baseY - h * 0.48f)
                    lineTo(w * 0.82f, baseY - h * 0.35f)
                    close()
                }
            }
        }
        drawPath(glassPath, color = if (p.isDark) Color(0xCC090D14) else Color(0xCC334155))
        drawPath(glassPath, color = accent.copy(alpha = 0.35f), style = Stroke(width = 1.6f))

        // Front DRL light bar accent
        drawRoundRect(
            color = if (p.isPureMinimal) p.textPrimary.copy(alpha = 0.9f) else accent,
            topLeft = Offset(w * 0.12f, baseY - h * 0.23f),
            size = Size(w * 0.11f, h * 0.032f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Wheels (Front & Rear)
        val rOuter = (h * 0.125f).coerceAtLeast(12f)
        val wheelY = baseY - rOuter * 0.35f
        val leftX = w * 0.26f
        val rightX = w * 0.74f
        listOf(leftX, rightX).forEach { wx ->
            drawCircle(color = Color(0xFF0C0F14), radius = rOuter, center = Offset(wx, wheelY))
            drawCircle(color = p.textSecondary.copy(alpha = 0.75f), radius = rOuter * 0.62f, center = Offset(wx, wheelY), style = Stroke(width = 2.6f))
            drawCircle(color = accent.copy(alpha = 0.85f), radius = rOuter * 0.20f, center = Offset(wx, wheelY))
        }
    }
}
