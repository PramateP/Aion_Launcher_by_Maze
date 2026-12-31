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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * Dynamic official model logo switcher for all 8 Thailand models (no `GAC` prefix):
 * AION V, AION i60, AION Y Plus, AION UT, AION ES, HYPTEC HT, HYPTEC SSR, M8 PHEV.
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
    val rawTrim = trimBadge.trim().ifBlank { profile.defaultTrimBadges.firstOrNull().orEmpty() }
    val resolvedTrim = if (profile.modelId == "GAC_M8") {
        rawTrim.replace(Regex("^PHEV\\s+", RegexOption.IGNORE_CASE), "").trim()
    } else {
        rawTrim
    }

    val h = if (compact) 18.dp else 24.dp

    if (logoStyle == VehicleLogoStyle.OFFICIAL_LOCKUP) {
        val (logoRes, logoHeight) = when (profile.modelId) {
            "AION_V" -> R.drawable.logo_aion_v to (if (compact) 15.dp else 20.dp)
            "AION_I60" -> R.drawable.logo_aion_i60 to (if (compact) 14.dp else 19.dp)
            "AION_Y_PLUS" -> R.drawable.logo_aion_y_plus to (if (compact) 14.dp else 19.dp)
            "AION_UT" -> R.drawable.logo_aion_ut to (if (compact) 14.dp else 19.dp)
            "AION_ES" -> R.drawable.logo_aion_es to (if (compact) 14.dp else 19.dp)
            "HYPTEC_HT" -> R.drawable.logo_hyptec_ht to (if (compact) 13.dp else 17.dp)
            "HYPTEC_SSR" -> R.drawable.logo_hyptec_brand to (if (compact) 14.dp else 19.dp)
            "GAC_M8" -> R.drawable.logo_m8_phev to (if (compact) 14.dp else 18.dp)
            else -> R.drawable.logo_aion_v to (if (compact) 15.dp else 20.dp)
        }

        Row(
            modifier = modifier.height(h),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Image(
                painter = painterResource(logoRes),
                contentDescription = profile.displayName,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(p.textPrimary),
                modifier = Modifier.height(logoHeight)
            )
            if (profile.modelId == "HYPTEC_SSR") {
                Text(
                    text = "SSR",
                    fontSize = if (compact) 12.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    color = p.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (resolvedTrim.isNotBlank()) {
                TrimBadgeChip(
                    resolvedTrim = resolvedTrim,
                    logoStyle = logoStyle,
                    compact = compact
                )
            }
        }
        return
    }

    val showEmblem = logoStyle != VehicleLogoStyle.MINIMAL_BADGE && profile.brandLine != GacBrandLine.GAC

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
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp)
        ) {
            if (profile.brandLine != GacBrandLine.GAC) {
                val brandPrefix = when (profile.brandLine) {
                    GacBrandLine.AION -> "AION"
                    GacBrandLine.HYPTEC -> "HYPTEC"
                    GacBrandLine.GAC -> ""
                }
                Text(
                    text = brandPrefix,
                    fontSize = if (compact) 11.sp else 14.sp,
                    fontWeight = if (profile.brandLine == GacBrandLine.HYPTEC) FontWeight.SemiBold else FontWeight.Black,
                    letterSpacing = if (profile.brandLine == GacBrandLine.HYPTEC) 1.6.sp else 1.1.sp,
                    color = p.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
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
            TrimBadgeChip(
                resolvedTrim = resolvedTrim,
                logoStyle = logoStyle,
                compact = compact
            )
        }
    }
}

@Composable
private fun TrimBadgeChip(
    resolvedTrim: String,
    logoStyle: VehicleLogoStyle,
    compact: Boolean
) {
    val p = LocalCockpitPalette.current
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
