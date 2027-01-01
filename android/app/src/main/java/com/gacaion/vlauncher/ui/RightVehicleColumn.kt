package com.gacaion.vlauncher.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.R
import com.gacaion.vlauncher.model.ElectricityTariffState
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.GpsDriveState
import com.gacaion.vlauncher.model.OwnerVehicleCustomization
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
import com.gacaion.vlauncher.model.VehicleBrandProfile
import com.gacaion.vlauncher.model.VehicleState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val TabularNum = TextStyle(fontFeatureSettings = "tnum")

/**
 * Symmetrical Zero-Scroll EV Vehicle Dashboard (62% width on 14.6-inch RHD landscape cockpit).
 * - Header height (36.dp), padding (14.dp × 12.dp), and gap (10.dp) match LeftMediaAppsColumn exactly.
 * - Top-Down SUV Blueprint locks a true ~1 : 2.04 aspectRatio(0.49f) so it never stretches vertically.
 * - Right pane fills space evenly: Battery SoC/Range + GPS Speed HUD, enlarged 4 sub-metrics, and Trip A/B
 *   with duration, max speed, and taller tactile buttons.
 */
@Composable
fun RightVehicleColumn(
    modifier: Modifier = Modifier,
    vehicle: VehicleState,
    ownerProfile: OwnerVehicleCustomization = OwnerVehicleCustomization(),
    gps: GpsDriveState,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    tariff: ElectricityTariffState = ElectricityTariffState(),
    onCycleTpmsUnit: () -> Unit,
    onTogglePlateMask: () -> Unit = {},
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onOpenTariffSettings: () -> Unit = {},
    onOpenChargingPlanner: () -> Unit = {},
    onSyncNow: () -> Unit,
    onOpenGacLogin: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val brandProfile = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }
    val tripMaxSpeed = maxOf(tripA.maxSpeedKmh, tripB.maxSpeedKmh)

    CockpitPanelSurface(
        modifier = modifier.fillMaxHeight()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth >= 480.dp

            if (isLandscape) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Strip (36.dp — aligned on exact same plane as MediaSourceHeaderBar)
                    VehicleHeaderStrip(
                        vehicle = vehicle,
                        brandProfile = brandProfile,
                        ownerProfile = ownerProfile,
                        p = p,
                        onTogglePlateMask = onTogglePlateMask,
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )

                    // Main 2-Pane Zero-Scroll Grid (49% Car+Battery+TPMS+4 Metrics | 51% Hero Speedometer + Trip A/B)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Center Pane (49%): Top-Down Blueprint (SoC% inside) + Battery Footer + TPMS + 4 Sub-Metrics Strip
                        Column(
                            modifier = Modifier
                                .weight(0.49f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            ChassisTpmsBlueprintCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.80f),
                                vehicle = vehicle,
                                brandProfile = brandProfile,
                                p = p,
                                onCycleTpmsUnit = onCycleTpmsUnit,
                                onOpenChargingPlanner = onOpenChargingPlanner
                            )

                            FourSubMetricsRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.20f),
                                vehicle = vehicle,
                                p = p
                            )
                        }

                        // Right Driver Pane (51%): Full-Width Hero Speedometer + Trip A/B (zero remote buttons)
                        Column(
                            modifier = Modifier
                                .weight(0.51f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            HeroSpeedometerCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.57f),
                                vehicle = vehicle,
                                gps = gps,
                                tripMaxSpeedKmh = tripMaxSpeed,
                                p = p
                            )

                            TripPairRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.43f),
                                tripA = tripA,
                                tripB = tripB,
                                batteryCapacityKwh = brandProfile.batteryCapacityKwh,
                                tripHistoryCount = tripHistoryCount,
                                tariff = tariff,
                                p = p,
                                onResetTrip = onResetTrip,
                                onSaveTrip = onSaveTrip,
                                onOpenTripHistory = onOpenTripHistory,
                                onOpenTariffSettings = onOpenTariffSettings
                            )
                        }
                    }
                }
            } else {
                // Narrow / Split-Screen vertical fallback
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VehicleHeaderStrip(
                        vehicle = vehicle,
                        brandProfile = brandProfile,
                        ownerProfile = ownerProfile,
                        p = p,
                        onTogglePlateMask = onTogglePlateMask,
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )
                    ChassisTpmsBlueprintCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp),
                        vehicle = vehicle,
                        brandProfile = brandProfile,
                        p = p,
                        onCycleTpmsUnit = onCycleTpmsUnit
                    )
                    FourSubMetricsRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        vehicle = vehicle,
                        p = p
                    )
                    HeroSpeedometerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(236.dp),
                        vehicle = vehicle,
                        gps = gps,
                        tripMaxSpeedKmh = tripMaxSpeed,
                        p = p
                    )
                    TripPairRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        tripA = tripA,
                        tripB = tripB,
                        batteryCapacityKwh = brandProfile.batteryCapacityKwh,
                        tripHistoryCount = tripHistoryCount,
                        tariff = tariff,
                        p = p,
                        onResetTrip = onResetTrip,
                        onSaveTrip = onSaveTrip,
                        onOpenTripHistory = onOpenTripHistory,
                        onOpenTariffSettings = onOpenTariffSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleHeaderStrip(
    vehicle: VehicleState,
    brandProfile: VehicleBrandProfile,
    ownerProfile: OwnerVehicleCustomization,
    p: CockpitPalette,
    onTogglePlateMask: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenGacLogin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            GacDynamicModelLogo(
                profile = brandProfile,
                trimBadge = ownerProfile.trimBadge,
                logoStyle = ownerProfile.logoStyle,
                compact = false
            )
            if (ownerProfile.carNickname.isNotBlank()) {
                Text(
                    text = ownerProfile.carNickname.trim(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (ownerProfile.licensePlate.isNotBlank()) {
                ThaiLicensePlateBadge(
                    plate = ownerProfile.licensePlate,
                    province = ownerProfile.plateProvince,
                    masked = ownerProfile.plateMasked,
                    compact = true,
                    onToggleMask = onTogglePlateMask
                )
            }
            StatusChip(
                label = when {
                    vehicle.anyDoorOpen -> "🚪 ประตูเปิด!"
                    vehicle.isLocked -> "🔒 ล็อกอยู่"
                    else -> "🔓 ไม่ล็อก"
                },
                warn = vehicle.anyDoorOpen || !vehicle.isLocked,
                p = p
            )
            if (brandProfile.supportedFeatures.hasTailgateControl && vehicle.trunkOpen) {
                StatusChip("🧳 ฝาท้ายเปิด!", warn = true, p = p)
            }
            if (brandProfile.supportedFeatures.hasClimateControl && vehicle.acOn) {
                StatusChip("❄️ แอร์เย็น", warn = false, p = p)
            }
            if (vehicle.isCharging) {
                StatusChip("⚡ กำลังชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW", warn = false, p = p)
            } else if (vehicle.pluggedIn) {
                StatusChip("🔌 เสียบสายชาร์จ", warn = false, p = p)
            }
            if (vehicle.gacSessionState == "auth_expired") {
                Text(
                    text = "🔑 ยืนยันบัญชีใหม่",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.error,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(p.errorContainer)
                        .clickable { onOpenGacLogin() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // Quiet Inline Connectivity & Sync Pill
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(p.surfaceHigh)
                .border(1.dp, p.outline.copy(alpha = 0.65f), RoundedCornerShape(99.dp))
                .clickable { onSyncNow() }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        when (vehicle.gacSessionState) {
                            "connected" -> p.success
                            "auth_expired" -> p.error
                            else -> p.warning
                        }
                    )
            )
            Text(
                vehicle.lastSyncText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = p.textSecondary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 148.dp)
            )
            Icon(Icons.Rounded.Refresh, contentDescription = "ซิงค์", tint = p.primary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
internal fun StatusChip(label: String, warn: Boolean, p: CockpitPalette) {
    Text(
        text = label,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (warn) p.warning else p.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (warn) p.warningContainer else p.surfaceHigh)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
private fun ChassisTpmsBlueprintCard(
    modifier: Modifier,
    vehicle: VehicleState,
    brandProfile: VehicleBrandProfile,
    p: CockpitPalette,
    onCycleTpmsUnit: () -> Unit,
    onOpenChargingPlanner: () -> Unit = {}
) {
    CockpitSubCard(
        modifier = modifier,
        lowSurface = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            VehicleThemeStageBackdrop(p = p)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "🚗 ตัวรถ • แบตเตอรี่ & ลมยาง 4 ล้อ",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (brandProfile.supportedFeatures.hasTpms) {
                Text(
                    "🔄 หน่วย: ${vehicle.tpmsUnit}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(p.surfaceHigh.copy(alpha = 0.86f))
                        .clickable { onCycleTpmsUnit() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (brandProfile.supportedFeatures.hasTpms) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onCycleTpmsUnit() },
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.Start
                ) {
                    TpmsWheelPod("หน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p, alignEnd = false)
                    TpmsWheelPod("หลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p, alignEnd = false)
                }
            }

            Box(
                modifier = Modifier
                    .weight(if (brandProfile.supportedFeatures.hasTpms) 1.14f else 1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.95f)
                        .aspectRatio(0.49f),
                    contentAlignment = Alignment.Center
                ) {
                    StructuralChassisCanvas(
                        modifier = Modifier.fillMaxSize(),
                        vehicle = vehicle,
                        p = p
                    )
                    CarCenterBatteryBadge(
                        socPct = vehicle.socPct,
                        isCharging = vehicle.isCharging,
                        compact = false,
                        p = p,
                        modifier = Modifier
                            .offset(y = 6.dp)
                            .clickable { onOpenChargingPlanner() }
                    )
                }
            }

            if (brandProfile.supportedFeatures.hasTpms) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onCycleTpmsUnit() },
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.End
                ) {
                    TpmsWheelPod("หน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                    TpmsWheelPod("หลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
                }
            }
        }

        // Integrated Battery Summary Footer Bar (tap to open Charging Time Calculator & GAC Schedule)
        BatteryDetailsFooterBar(
            vehicle = vehicle,
            compact = false,
            p = p,
            modifier = Modifier.clickable { onOpenChargingPlanner() }
        )
            }
        }
    }
}

@Composable
internal fun CarCenterBatteryBadge(
    socPct: Double,
    isCharging: Boolean,
    compact: Boolean,
    p: CockpitPalette,
    modifier: Modifier = Modifier
) {
    val accent = when {
        socPct < 20.0 -> p.error
        socPct < 35.0 -> p.warning
        else -> p.success
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
            .background(if (p.isDark) Color(0xDC0B1018) else Color(0xF0FFFFFF))
            .border(
                width = 1.2.dp,
                color = accent.copy(alpha = 0.90f),
                shape = RoundedCornerShape(if (compact) 8.dp else 10.dp)
            )
            .padding(
                horizontal = if (compact) 5.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        if (isCharging) {
            Text(
                "⚡",
                fontSize = if (compact) 8.5.sp else 11.sp
            )
        }
        Text(
            "${socPct.roundToInt()}",
            fontSize = if (compact) 13.5.sp else 18.5.sp,
            lineHeight = if (compact) 14.sp else 19.sp,
            fontWeight = FontWeight.Black,
            color = p.textPrimary,
            style = TabularNum,
            maxLines = 1,
            softWrap = false
        )
        Text(
            "%",
            fontSize = if (compact) 8.5.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(top = 1.dp),
            maxLines = 1
        )
    }
}

@Composable
internal fun BatteryDetailsFooterBar(
    vehicle: VehicleState,
    compact: Boolean,
    p: CockpitPalette,
    modifier: Modifier = Modifier
) {
    val stateLabel = when {
        vehicle.isCharging -> "⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)}kW"
        vehicle.socPct >= 35.0 -> "🟢 พร้อมวิ่ง"
        vehicle.socPct >= 20.0 -> "🟡 ควรชาร์จ"
        else -> "🔴 แบตต่ำ!"
    }
    val stateColor = when {
        vehicle.isCharging || vehicle.socPct >= 35.0 -> p.success
        vehicle.socPct >= 20.0 -> p.warning
        else -> p.error
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp))
            .background(p.surfaceHigh.copy(alpha = 0.92f))
            .border(
                1.dp,
                if (p.isPureMinimal) p.outline.copy(alpha = 0.78f) else p.primary.copy(alpha = 0.42f),
                RoundedCornerShape(if (compact) 9.dp else 12.dp)
            )
            .padding(
                horizontal = if (compact) 8.dp else 9.dp,
                vertical = if (compact) 4.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            Text(
                if (compact) "🔋" else "🔋 วิ่งได้",
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                "${vehicle.rangeKm}",
                fontSize = if (compact) 14.5.sp else 19.sp,
                lineHeight = if (compact) 15.sp else 20.sp,
                fontWeight = FontWeight.Black,
                color = if (p.isPureMinimal) p.textPrimary else p.primary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
            Text(
                "กม.",
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                stateLabel,
                fontSize = if (compact) 8.8.sp else 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = stateColor,
                style = TabularNum,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(p.surfaceLowest)
                    .padding(horizontal = if (compact) 4.dp else 5.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            Text(
                "🌡️ ${String.format(Locale.US, "%.0f", vehicle.batteryTempC)}°C • ⚡ ${String.format(Locale.US, "%.0f", vehicle.hvVoltage)}V • 🔋 ${String.format(Locale.US, "%.1f", vehicle.aux12v)}V",
                fontSize = if (compact) 8.8.sp else 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun VehicleThemeStageBackdrop(
    p: CockpitPalette,
    modifier: Modifier = Modifier
) {
    val bgRes = when (p.visualKind) {
        CockpitVisualKind.CYBER_NEON -> R.drawable.bg_vehicle_cyber_neon
        CockpitVisualKind.SPORT_TRACK -> R.drawable.bg_vehicle_sport_carbon
        CockpitVisualKind.LUXURY_EXECUTIVE -> R.drawable.bg_vehicle_luxury_gold
        CockpitVisualKind.AERO_GLASS -> R.drawable.bg_vehicle_aero_glass
        CockpitVisualKind.M3_MINIMAL -> if (p.isDark) R.drawable.bg_vehicle_m3_dark else R.drawable.bg_vehicle_m3_light
    }
    val scrim = if (p.isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xB8040810),
                Color(0x42040810),
                Color(0x52040810),
                Color(0xBD040810)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xCCFFFFFF),
                Color(0x55FFFFFF),
                Color(0x66FFFFFF),
                Color(0xD8FFFFFF)
            )
        )
    }
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (p.isPureMinimal) 0.62f else 0.78f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrim)
        )
    }
}

@Composable
internal fun MetricCardBackdrop(
    @DrawableRes bgRes: Int,
    p: CockpitPalette,
    darkImageAlpha: Float = 0.88f,
    lightImageAlpha: Float = 0.78f,
    centerProtected: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scrim = if (p.isDark) {
        if (centerProtected) {
            Brush.radialGradient(
                colors = listOf(Color(0x52040812), Color(0x28040812))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0x46040812), Color(0x24040812), Color(0x58040812))
            )
        }
    } else {
        if (centerProtected) {
            Brush.radialGradient(
                colors = listOf(Color(0x18FFFFFF), Color(0x2EFFFFFF))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0x56FFFFFF), Color(0x38FFFFFF), Color(0x64FFFFFF))
            )
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (p.isDark) darkImageAlpha else lightImageAlpha,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrim)
        )
    }
}

@Composable
internal fun TpmsTireWatermark(
    alignEnd: Boolean,
    isAlert: Boolean,
    p: CockpitPalette,
    modifier: Modifier = Modifier
) {
    val strokeColor = (if (isAlert) p.warning else p.primary)
        .copy(alpha = if (p.isDark) 0.24f else 0.20f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val h = size.height
        val w = size.width
        val rOuter = h * 0.62f
        val rInner = h * 0.42f
        val rHub = h * 0.22f
        val cx = if (alignEnd) w - h * 0.16f else h * 0.16f
        val cy = h * 0.56f
        drawCircle(
            color = strokeColor,
            radius = rOuter,
            center = Offset(cx, cy),
            style = Stroke(width = (h * 0.11f).coerceIn(5f, 12f))
        )
        drawCircle(
            color = strokeColor.copy(alpha = strokeColor.alpha * 0.8f),
            radius = rInner,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
        drawCircle(
            color = strokeColor.copy(alpha = strokeColor.alpha * 0.7f),
            radius = rHub,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
        // Subtle radial spokes
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72.0) + 18.0)
            drawLine(
                color = strokeColor.copy(alpha = strokeColor.alpha * 0.75f),
                start = Offset(cx + (cos(angle) * rHub).toFloat(), cy + (sin(angle) * rHub).toFloat()),
                end = Offset(cx + (cos(angle) * rInner).toFloat(), cy + (sin(angle) * rInner).toFloat()),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun TpmsWheelPod(
    posLabel: String,
    tire: TireData,
    unit: String,
    p: CockpitPalette,
    alignEnd: Boolean
) {
    val isAlert = tire.psi < 31.0 || tire.psi > 42.0 || tire.tempC >= 60
    val accent = when {
        isAlert -> p.warning
        p.visualKind == CockpitVisualKind.AERO_GLASS && p.isDark -> Color(0xFF7EE8FF)
        else -> p.primary
    }
    val formatted = when (unit) {
        "BAR" -> String.format(Locale.US, "%.2f", tire.psi / 14.5038)
        "kPa" -> (tire.psi * 6.89476).roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", tire.psi)
    }

    CockpitSubCard(
        modifier = Modifier.fillMaxWidth(),
        alert = isAlert,
        translucentOverlay = true
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            TpmsTireWatermark(
                alignEnd = alignEnd,
                isAlert = isAlert,
                p = p,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    posLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        formatted,
                        fontSize = 24.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        unit,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isAlert) {
                        Text(
                            "${tireHealthText(tire)} • ${tire.tempC}°C",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.warning,
                            style = TabularNum,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(p.success)
                        )
                        Text(
                            "${tire.tempC}°C",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary,
                            style = TabularNum,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StructuralChassisCanvas(
    modifier: Modifier,
    vehicle: VehicleState,
    p: CockpitPalette
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = w * 0.13f
        val bodyW = w - padX * 2f
        val bodyTop = h * 0.085f
        val bodyH = h * 0.855f
        val bodyLeft = padX
        val bodyRight = padX + bodyW

        // Front DRL light cones
        val leftBeam = Path().apply {
            moveTo(bodyLeft + bodyW * 0.14f, bodyTop + 4f)
            lineTo(bodyLeft - w * 0.06f, 0f)
            lineTo(bodyLeft + bodyW * 0.42f, 0f)
            lineTo(bodyLeft + bodyW * 0.36f, bodyTop + 4f)
            close()
        }
        val rightBeam = Path().apply {
            moveTo(bodyRight - bodyW * 0.14f, bodyTop + 4f)
            lineTo(bodyRight + w * 0.06f, 0f)
            lineTo(bodyRight - bodyW * 0.42f, 0f)
            lineTo(bodyRight - bodyW * 0.36f, bodyTop + 4f)
            close()
        }
        val beamAlpha = if (p.isNeon) 0.28f else 0.16f
        drawPath(leftBeam, color = p.primary.copy(alpha = beamAlpha))
        drawPath(rightBeam, color = p.primary.copy(alpha = beamAlpha))

        // Wheels (FL, FR, RL, RR) with TPMS alert coloring
        val wh = bodyH * 0.155f
        val ww = w * 0.125f
        val fWheelY = bodyTop + bodyH * 0.14f
        val rWheelY = bodyTop + bodyH * 0.695f
        fun wheelColor(t: TireData) = if (t.psi < 31.0 || t.tempC >= 60) p.warning else p.success

        drawRoundRect(wheelColor(vehicle.fl), Offset(bodyLeft - ww * 0.72f, fWheelY), Size(ww, wh), CornerRadius(ww * 0.42f, ww * 0.42f))
        drawRoundRect(wheelColor(vehicle.fr), Offset(bodyRight - ww * 0.28f, fWheelY), Size(ww, wh), CornerRadius(ww * 0.42f, ww * 0.42f))
        drawRoundRect(wheelColor(vehicle.rl), Offset(bodyLeft - ww * 0.72f, rWheelY), Size(ww, wh), CornerRadius(ww * 0.42f, ww * 0.42f))
        drawRoundRect(wheelColor(vehicle.rr), Offset(bodyRight - ww * 0.28f, rWheelY), Size(ww, wh), CornerRadius(ww * 0.42f, ww * 0.42f))

        // Leader ticks toward 4 TPMS pods
        drawLine(p.primary.copy(alpha = 0.45f), Offset(0f, fWheelY + wh / 2f), Offset(bodyLeft - ww * 0.78f, fWheelY + wh / 2f), strokeWidth = 2.5f)
        drawLine(p.primary.copy(alpha = 0.45f), Offset(bodyRight + ww * 0.78f, fWheelY + wh / 2f), Offset(w, fWheelY + wh / 2f), strokeWidth = 2.5f)
        drawLine(p.primary.copy(alpha = 0.45f), Offset(0f, rWheelY + wh / 2f), Offset(bodyLeft - ww * 0.78f, rWheelY + wh / 2f), strokeWidth = 2.5f)
        drawLine(p.primary.copy(alpha = 0.45f), Offset(bodyRight + ww * 0.78f, rWheelY + wh / 2f), Offset(w, rWheelY + wh / 2f), strokeWidth = 2.5f)

        // Side mirrors (AION V SUV silhouette)
        val mirrorY = bodyTop + bodyH * 0.255f
        val mirrorW = bodyW * 0.14f
        val mirrorH = bodyH * 0.042f
        drawRoundRect(p.surfaceHigh, Offset(bodyLeft - mirrorW * 0.85f, mirrorY), Size(mirrorW, mirrorH), CornerRadius(8f, 8f))
        drawRoundRect(p.primary.copy(alpha = 0.75f), Offset(bodyLeft - mirrorW * 0.85f, mirrorY), Size(mirrorW, mirrorH), CornerRadius(8f, 8f), style = Stroke(width = 2f))
        drawRoundRect(p.surfaceHigh, Offset(bodyRight - mirrorW * 0.15f, mirrorY), Size(mirrorW, mirrorH), CornerRadius(8f, 8f))
        drawRoundRect(p.primary.copy(alpha = 0.75f), Offset(bodyRight - mirrorW * 0.15f, mirrorY), Size(mirrorW, mirrorH), CornerRadius(8f, 8f), style = Stroke(width = 2f))

        // Main SUV body silhouette
        val cornerR = bodyW * 0.30f
        drawRoundRect(
            color = p.surfaceHigh,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(cornerR, cornerR)
        )
        if (p.isNeon) {
            drawRoundRect(
                color = p.primary.copy(alpha = 0.26f),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(cornerR, cornerR),
                style = Stroke(width = 9f)
            )
        }
        drawRoundRect(
            color = p.primary.copy(alpha = if (p.isNeon) 0.96f else 0.78f),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(cornerR, cornerR),
            style = Stroke(width = 3f)
        )

        // Subtle hood crease lines
        drawLine(
            p.outline.copy(alpha = 0.55f),
            Offset(bodyLeft + bodyW * 0.20f, bodyTop + bodyH * 0.045f),
            Offset(bodyLeft + bodyW * 0.24f, bodyTop + bodyH * 0.17f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            p.outline.copy(alpha = 0.55f),
            Offset(bodyRight - bodyW * 0.20f, bodyTop + bodyH * 0.045f),
            Offset(bodyRight - bodyW * 0.24f, bodyTop + bodyH * 0.17f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )

        // Tapered Windshield & Panoramic Roof & Rear Glass
        val windshield = Path().apply {
            moveTo(bodyLeft + bodyW * 0.13f, bodyTop + bodyH * 0.20f)
            lineTo(bodyRight - bodyW * 0.13f, bodyTop + bodyH * 0.20f)
            lineTo(bodyRight - bodyW * 0.18f, bodyTop + bodyH * 0.32f)
            lineTo(bodyLeft + bodyW * 0.18f, bodyTop + bodyH * 0.32f)
            close()
        }
        drawPath(windshield, color = p.surfaceLowest)

        drawRoundRect(
            color = p.surfaceLowest,
            topLeft = Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH * 0.335f),
            size = Size(bodyW * 0.68f, bodyH * 0.40f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        val rearGlass = Path().apply {
            moveTo(bodyLeft + bodyW * 0.18f, bodyTop + bodyH * 0.755f)
            lineTo(bodyRight - bodyW * 0.18f, bodyTop + bodyH * 0.755f)
            lineTo(bodyRight - bodyW * 0.14f, bodyTop + bodyH * 0.875f)
            lineTo(bodyLeft + bodyW * 0.14f, bodyTop + bodyH * 0.875f)
            close()
        }
        drawPath(rearGlass, color = p.surfaceLowest)

        // Magazine Battery Pack live floor visual (75.3 kWh)
        val batPadX = bodyW * 0.22f
        val batLeft = bodyLeft + batPadX
        val batW = bodyW - batPadX * 2f
        val batTop = bodyTop + bodyH * 0.365f
        val batH = bodyH * 0.34f
        val socFrac = (vehicle.socPct / 100.0).coerceIn(0.05, 1.0).toFloat()
        val batColor = when {
            vehicle.socPct < 20.0 -> p.error
            vehicle.socPct < 35.0 -> p.warning
            else -> p.success
        }
        drawRoundRect(
            color = batColor.copy(alpha = 0.20f),
            topLeft = Offset(batLeft, batTop),
            size = Size(batW, batH),
            cornerRadius = CornerRadius(10f, 10f)
        )
        val fillH = batH * socFrac
        drawRoundRect(
            color = batColor.copy(alpha = 0.62f),
            topLeft = Offset(batLeft, batTop + (batH - fillH)),
            size = Size(batW, fillH),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = batColor.copy(alpha = 0.90f),
            topLeft = Offset(batLeft, batTop),
            size = Size(batW, batH),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.5f)
        )

        // Door lock accent bars
        val doorColor = if (vehicle.anyDoorOpen) p.warning else if (vehicle.isLocked) p.primary else p.textMuted
        drawLine(doorColor, Offset(bodyLeft + 3f, bodyTop + bodyH * 0.30f), Offset(bodyLeft + 3f, bodyTop + bodyH * 0.68f), strokeWidth = 4f, cap = StrokeCap.Round)
        drawLine(doorColor, Offset(bodyRight - 3f, bodyTop + bodyH * 0.30f), Offset(bodyRight - 3f, bodyTop + bodyH * 0.68f), strokeWidth = 4f, cap = StrokeCap.Round)

        // Charge port dot (front-right fender)
        if (vehicle.isCharging || vehicle.pluggedIn) {
            drawCircle(
                color = if (vehicle.isCharging) p.success else p.warning,
                radius = 6f,
                center = Offset(bodyRight - 2f, bodyTop + bodyH * 0.145f)
            )
        }

        // Front DRL light bar accents
        drawLine(p.primary, Offset(bodyLeft + bodyW * 0.14f, bodyTop + 5f), Offset(bodyLeft + bodyW * 0.36f, bodyTop + 5f), strokeWidth = 4f, cap = StrokeCap.Round)
        drawLine(p.primary, Offset(bodyRight - bodyW * 0.14f, bodyTop + 5f), Offset(bodyRight - bodyW * 0.36f, bodyTop + 5f), strokeWidth = 4f, cap = StrokeCap.Round)

        // Rear trunk & tail-light bar
        val tailColor = if (vehicle.trunkOpen) p.warning else p.error
        if (p.isNeon) {
            drawLine(tailColor.copy(alpha = 0.30f), Offset(bodyLeft + bodyW * 0.14f, bodyTop + bodyH - 5f), Offset(bodyRight - bodyW * 0.14f, bodyTop + bodyH - 5f), strokeWidth = 9f, cap = StrokeCap.Round)
        }
        drawLine(tailColor, Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH - 5f), Offset(bodyRight - bodyW * 0.16f, bodyTop + bodyH - 5f), strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
}

@Composable
private fun HeroSpeedometerCard(
    modifier: Modifier,
    vehicle: VehicleState,
    gps: GpsDriveState,
    tripMaxSpeedKmh: Int,
    p: CockpitPalette
) {
    val isMoving = gps.speedKmh >= 1.5f
    CockpitSubCard(
        modifier = modifier,
        highlight = p.isNeon,
        lowSurface = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MetricCardBackdrop(
                bgRes = R.drawable.bg_card_speedometer,
                p = p,
                darkImageAlpha = 0.72f,
                lightImageAlpha = 0.48f,
                centerProtected = true
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
        // Top HUD row: Drive/Park state | Compass
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMoving) "🟢 กำลังขับ" else "🅿️ จอดนิ่ง",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMoving) p.success else p.textSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isMoving) p.successContainer else p.surfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
            Text(
                text = "🧭 ${headingFriendlyThai(gps.headingDeg)}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                maxLines = 1,
                softWrap = false
            )
        }

        // Enlarged Hero 7-Segment Digital Speedometer (zero overlap in any aspect ratio)
        DigitalSpeedometerGauge(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            speedKmh = gps.speedKmh,
            heroMode = true,
            p = p
        )

        // Clean bottom corner HUD stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "🚀 สูงสุดทริป $tripMaxSpeedKmh กม./ชม.",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textMuted,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
            Text(
                "⚡ เฉลี่ย ${String.format(Locale.US, "%.1f", vehicle.consumptionKwh100)} kWh/100",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textMuted,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
        }
            }
        }
    }
}

private val SEVEN_SEG_MASKS = intArrayOf(
    0b0111111, // 0: A B C D E F
    0b0000110, // 1: B C
    0b1011011, // 2: A B D E G
    0b1001111, // 3: A B C D G
    0b1100110, // 4: B C F G
    0b1101101, // 5: A C D F G
    0b1111101, // 6: A C D E F G
    0b0000111, // 7: A B C
    0b1111111, // 8: A B C D E F G
    0b1101111  // 9: A B C D F G
)

private fun buildSevenSegPath(
    segIdx: Int,
    ox: Float,
    oy: Float,
    dw: Float,
    dh: Float,
    thicknessRatio: Float = 0.205f
): Path {
    val t = dw * thicknessRatio
    val r = t * 0.5f
    val g = t * 0.16f
    val midY = dh * 0.5f

    fun sx(x: Float, y: Float): Float = ox + x + ((midY - y) / dh) * (dw * 0.11f)
    fun sy(y: Float): Float = oy + y

    val pts: Array<Pair<Float, Float>> = when (segIdx) {
        0 -> { // A (top)
            val x1 = r + g
            val x2 = dw - r - g
            val cy = r
            arrayOf(x1 to cy, (x1 + r) to 0f, (x2 - r) to 0f, x2 to cy, (x2 - r) to t, (x1 + r) to t)
        }
        1 -> { // B (upper-right)
            val y1 = r + g
            val y2 = midY - g
            val cx = dw - r
            arrayOf(cx to y1, dw to (y1 + r), dw to (y2 - r), cx to y2, (dw - t) to (y2 - r), (dw - t) to (y1 + r))
        }
        2 -> { // C (lower-right)
            val y1 = midY + g
            val y2 = dh - r - g
            val cx = dw - r
            arrayOf(cx to y1, dw to (y1 + r), dw to (y2 - r), cx to y2, (dw - t) to (y2 - r), (dw - t) to (y1 + r))
        }
        3 -> { // D (bottom)
            val x1 = r + g
            val x2 = dw - r - g
            val cy = dh - r
            arrayOf(x1 to cy, (x1 + r) to (dh - t), (x2 - r) to (dh - t), x2 to cy, (x2 - r) to dh, (x1 + r) to dh)
        }
        4 -> { // E (lower-left)
            val y1 = midY + g
            val y2 = dh - r - g
            arrayOf(r to y1, t to (y1 + r), t to (y2 - r), r to y2, 0f to (y2 - r), 0f to (y1 + r))
        }
        5 -> { // F (upper-left)
            val y1 = r + g
            val y2 = midY - g
            arrayOf(r to y1, t to (y1 + r), t to (y2 - r), r to y2, 0f to (y2 - r), 0f to (y1 + r))
        }
        else -> { // G (middle)
            val x1 = r + g
            val x2 = dw - r - g
            val cy = midY
            arrayOf(x1 to cy, (x1 + r) to (cy - r), (x2 - r) to (cy - r), x2 to cy, (x2 - r) to (cy + r), (x1 + r) to (cy + r))
        }
    }

    return Path().apply {
        moveTo(sx(pts[0].first, pts[0].second), sy(pts[0].second))
        for (i in 1 until pts.size) {
            lineTo(sx(pts[i].first, pts[i].second), sy(pts[i].second))
        }
        close()
    }
}

@Composable
internal fun DigitalSpeedometerGauge(
    modifier: Modifier,
    speedKmh: Float,
    heroMode: Boolean = false,
    p: CockpitPalette
) {
    val clamped = speedKmh.coerceIn(0f, 240f)
    val animatedSpeed by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 240),
        label = "digitalSpeed"
    )
    val displaySpeed = animatedSpeed.roundToInt().coerceIn(0, 999)
    val activeColor = when {
        displaySpeed >= 150 -> p.error
        p.visualKind == CockpitVisualKind.CYBER_NEON -> p.primary
        p.visualKind == CockpitVisualKind.SPORT_TRACK && displaySpeed >= 120 -> p.accentSecondary
        p.visualKind == CockpitVisualKind.SPORT_TRACK -> p.textPrimary
        p.visualKind == CockpitVisualKind.LUXURY_EXECUTIVE -> Color(0xFFF5D061)
        p.visualKind == CockpitVisualKind.AERO_GLASS && displaySpeed >= 125 -> p.warning
        p.visualKind == CockpitVisualKind.AERO_GLASS -> if (p.isDark) Color(0xFF7EE8FF) else Color(0xFF0369A1)
        displaySpeed >= 125 -> p.warning
        else -> p.textPrimary
    }
    val modeLabelText = when (p.visualKind) {
        CockpitVisualKind.CYBER_NEON -> "NEON HUD"
        CockpitVisualKind.SPORT_TRACK -> "RS TRACK"
        CockpitVisualKind.LUXURY_EXECUTIVE -> "EXECUTIVE"
        CockpitVisualKind.AERO_GLASS -> "HOLO HUD"
        CockpitVisualKind.M3_MINIMAL -> "DIGITAL"
    }
    val ghostColor = if (p.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        // ==================== ZONE 1: 7-SEGMENT LCD/LED DIGITS + UNIT STACK ====================
        val topZoneH = h * (if (heroMode) 0.65f else 0.67f)
        val dh = minOf(topZoneH * 0.88f, (w * 0.92f) / 2.66f).coerceAtLeast(22f)
        val dw = dh * 0.53f
        val dGap = dh * 0.13f
        val uGap = dh * 0.17f
        val uWidth = dh * 0.64f
        val totalLockupW = 3f * dw + 2f * dGap + uGap + uWidth
        val startX = (w - totalLockupW) / 2f
        val digitTopY = (topZoneH - dh) / 2f

        val slots = intArrayOf(
            if (displaySpeed >= 100) (displaySpeed / 100) % 10 else -1,
            if (displaySpeed >= 10) (displaySpeed / 10) % 10 else -1,
            displaySpeed % 10
        )

        val neonBlurPaint = if (p.isNeon) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL_AND_STROKE
                strokeWidth = (dh * 0.08f).coerceIn(4f, 12f)
                color = activeColor.copy(alpha = 0.78f).toArgb()
                maskFilter = android.graphics.BlurMaskFilter((dh * 0.13f).coerceAtLeast(2f), android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
        } else null
        val luxCoreColor = Color(0x88FEF3C7)

        for (slotIdx in 0..2) {
            val dx = startX + slotIdx * (dw + dGap)
            // Always draw ghost 888 LCD matrix
            for (seg in 0..6) {
                val path = buildSevenSegPath(seg, dx, digitTopY, dw, dh)
                drawPath(path = path, color = ghostColor)
            }
            val digit = slots[slotIdx]
            if (digit >= 0) {
                val mask = SEVEN_SEG_MASKS[digit]
                for (seg in 0..6) {
                    if ((mask and (1 shl seg)) != 0) {
                        val path = buildSevenSegPath(seg, dx, digitTopY, dw, dh)
                        when (p.visualKind) {
                            CockpitVisualKind.CYBER_NEON -> {
                                // 1) True Gaussian outer plasma glow
                                neonBlurPaint?.let {
                                    drawContext.canvas.nativeCanvas.drawPath(path.asAndroidPath(), it)
                                }
                                // 2) Clean solid saturated electric cyan neon digit (zero white stripe)
                                drawPath(path = path, color = activeColor)
                            }
                            CockpitVisualKind.LUXURY_EXECUTIVE -> {
                                drawPath(path = path, color = activeColor)
                                val corePath = buildSevenSegPath(seg, dx, digitTopY, dw, dh, thicknessRatio = 0.085f)
                                drawPath(path = corePath, color = luxCoreColor)
                            }
                            CockpitVisualKind.AERO_GLASS -> {
                                drawPath(path = path, color = activeColor)
                            }
                            CockpitVisualKind.SPORT_TRACK -> {
                                drawPath(path = path, color = activeColor)
                            }
                            CockpitVisualKind.M3_MINIMAL -> {
                                drawPath(path = path, color = activeColor)
                            }
                        }
                    }
                }
            }
        }

        // Right-side unit stack
        val unitX = startX + 3f * dw + 2f * dGap + uGap
        val tagPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.LEFT
            textSize = (dh * 0.135f).coerceIn(13f, 22f)
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            letterSpacing = 0.08f
            color = (
                when {
                    p.isNeon -> p.primary
                    p.visualKind == CockpitVisualKind.AERO_GLASS -> p.textSecondary
                    else -> p.textMuted
                }
            ).toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText(modeLabelText, unitX, digitTopY + dh * 0.22f, tagPaint)

        val kmhPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.LEFT
            textSize = (dh * 0.23f).coerceIn(17f, 38f)
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = activeColor.toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText("KM/H", unitX, digitTopY + dh * 0.66f, kmhPaint)

        val thPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.LEFT
            textSize = (dh * 0.17f).coerceIn(14f, 27f)
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            color = p.textSecondary.toArgb()
        }
        drawContext.canvas.nativeCanvas.drawText("กม./ชม.", unitX, digitTopY + dh * 0.94f, thPaint)

        // ==================== ZONE 2: SLANTED SEGMENTED LED SPEED BAR (0-180 KM/H) ====================
        val segCount = if (heroMode) 30 else 24
        val barW = minOf(w * 0.92f, totalLockupW * 1.18f).coerceAtLeast(w * 0.76f)
        val barLeft = (w - barW) / 2f
        val barTop = h * 0.72f
        val barH = (h * 0.105f).coerceIn(6f, 15f)
        val segGap = (barW * 0.011f).coerceIn(2f, 5f)
        val segW = (barW - segGap * (segCount - 1)) / segCount
        val slantShift = barH * 0.28f
        val litCount = if (displaySpeed == 0) 0 else ((animatedSpeed / 180f).coerceIn(0f, 1f) * segCount).roundToInt().coerceIn(1, segCount)

        val ledBlurPaint = if (p.isNeon) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                maskFilter = android.graphics.BlurMaskFilter((barH * 0.7f).coerceAtLeast(2f), android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
        } else null
        for (i in 0 until segCount) {
            val sx0 = barLeft + i * (segW + segGap)
            val segSpeed = ((i + 1).toFloat() / segCount.toFloat()) * 180f
            val isLit = i < litCount
            val segColor = when {
                isLit && p.visualKind == CockpitVisualKind.SPORT_TRACK -> when {
                    segSpeed > 144f -> Color(0xFFFF1E1E)
                    segSpeed > 90f -> Color(0xFFFFB800)
                    else -> Color(0xFF22C55E)
                }
                isLit && p.visualKind == CockpitVisualKind.CYBER_NEON -> when {
                    segSpeed > 150f -> p.error
                    segSpeed > 105f -> Color(0xFF78FCFF)
                    else -> p.primary
                }
                isLit && p.visualKind == CockpitVisualKind.LUXURY_EXECUTIVE -> when {
                    segSpeed > 150f -> p.error
                    segSpeed > 120f -> Color(0xFFFDE68A)
                    else -> Color(0xFFD4AF37)
                }
                isLit && segSpeed > 150f -> p.error
                isLit && segSpeed > 125f -> p.warning
                isLit -> activeColor
                segSpeed > 150f -> p.error.copy(alpha = 0.22f)
                else -> p.track
            }
            val block = Path().apply {
                moveTo(sx0 + slantShift, barTop)
                lineTo(sx0 + segW + slantShift, barTop)
                lineTo(sx0 + segW, barTop + barH)
                lineTo(sx0, barTop + barH)
                close()
            }
            if (isLit && ledBlurPaint != null) {
                ledBlurPaint.color = segColor.copy(alpha = 0.72f).toArgb()
                drawContext.canvas.nativeCanvas.drawPath(block.asAndroidPath(), ledBlurPaint)
            }
            drawPath(path = block, color = segColor)
        }

        // Scale numbers cleanly below the bar (edge labels aligned inward so zero clipping)
        val scaleTextSize = (h * 0.088f).coerceIn(13f, if (heroMode) 22f else 17f)
        val scaleY = (barTop + barH + scaleTextSize * 1.12f).coerceAtMost(h - 2f)
        val scalePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = scaleTextSize
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val ticks = intArrayOf(0, 30, 60, 90, 120, 150, 180)
        for (v in ticks) {
            val frac = v / 180f
            val tx = barLeft + barW * frac
            scalePaint.textAlign = when (v) {
                0 -> android.graphics.Paint.Align.LEFT
                180 -> android.graphics.Paint.Align.RIGHT
                else -> android.graphics.Paint.Align.CENTER
            }
            scalePaint.color = (
                when {
                    v >= 150 -> p.error
                    p.isNeon -> p.textSecondary.copy(alpha = 0.85f)
                    p.visualKind == CockpitVisualKind.AERO_GLASS -> p.textSecondary
                    else -> p.textMuted
                }
            ).toArgb()
            drawContext.canvas.nativeCanvas.drawText(v.toString(), tx, scaleY, scalePaint)
        }
    }
}

@Composable
internal fun FourSubMetricsRow(
    modifier: Modifier,
    vehicle: VehicleState,
    p: CockpitPalette
) {
    val kmPerKwh = 100.0 / vehicle.consumptionKwh100.coerceAtLeast(1.0)
    BoxWithConstraints(modifier = modifier) {
        val isCompactW = maxWidth < 430.dp
        val isTight = maxWidth < 360.dp
        val showHint = maxHeight >= 46.dp
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (isTight) 5.dp else 7.dp)
        ) {
            SubMetricBox(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                bgRes = R.drawable.bg_card_odometer,
                mainValue = String.format(Locale.US, "%,d", vehicle.odometerKm),
                unit = "กม.",
                secondaryValue = null,
                showHint = showHint,
                isCompactW = isCompactW,
                p = p
            )
            SubMetricBox(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                bgRes = R.drawable.bg_card_energy,
                mainValue = String.format(Locale.US, "%.1f", vehicle.consumptionKwh100),
                unit = "kWh",
                secondaryValue = "${String.format(Locale.US, "%.1f", kmPerKwh)} กม./kWh",
                showHint = showHint,
                isCompactW = isCompactW,
                p = p,
                highlight = true
            )
            SubMetricBox(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                bgRes = R.drawable.bg_card_cabin_temp,
                mainValue = String.format(Locale.US, "%.1f", vehicle.cabinTempC),
                unit = "°C",
                secondaryValue = null,
                showHint = showHint,
                isCompactW = isCompactW,
                p = p
            )
            SubMetricBox(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                bgRes = R.drawable.bg_card_outside_temp,
                mainValue = String.format(Locale.US, "%.0f", vehicle.outsideTempC),
                unit = "°C",
                secondaryValue = null,
                showHint = showHint,
                isCompactW = isCompactW,
                p = p
            )
        }
    }
}

@Composable
private fun SubMetricBox(
    modifier: Modifier,
    @DrawableRes bgRes: Int,
    mainValue: String,
    unit: String,
    secondaryValue: String?,
    showHint: Boolean,
    isCompactW: Boolean,
    p: CockpitPalette,
    highlight: Boolean = false
) {
    val valueStyle = if (p.isDark) {
        TabularNum.copy(shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1.5f), blurRadius = 4f))
    } else {
        TabularNum
    }
    CockpitSubCard(
        modifier = modifier,
        highlight = highlight
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MetricCardBackdrop(
                bgRes = bgRes,
                p = p,
                darkImageAlpha = 0.90f,
                lightImageAlpha = 0.82f,
                centerProtected = true
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isCompactW) 4.dp else 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (p.isDark) Color(0x88050A14) else Color(0xD6FFFFFF))
                        .border(
                            0.8.dp,
                            if (p.isDark) Color(0x30FFFFFF) else Color(0x44000000),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = if (isCompactW) 6.dp else 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            mainValue,
                            fontSize = if (isCompactW) 16.sp else 20.sp,
                            lineHeight = if (isCompactW) 18.sp else 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (highlight) p.primary else p.textPrimary,
                            style = valueStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            unit,
                            fontSize = if (isCompactW) 9.sp else 10.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    if (showHint && secondaryValue != null) {
                        Text(
                            secondaryValue,
                            fontSize = if (isCompactW) 8.4.sp else 9.5.sp,
                            lineHeight = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (highlight) p.primary else p.textSecondary,
                            style = TabularNum,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TripPairRow(
    modifier: Modifier,
    tripA: TripSlot,
    tripB: TripSlot,
    batteryCapacityKwh: Double,
    tripHistoryCount: Int,
    tariff: ElectricityTariffState,
    p: CockpitPalette,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onOpenTariffSettings: () -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        TripCompactCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "🛣️ ทริป A",
            trip = tripA,
            batteryCapacityKwh = batteryCapacityKwh,
            historyCount = null,
            tariff = tariff,
            p = p,
            onReset = { onResetTrip("A") },
            onSave = { onSaveTrip("A") },
            onOpenHistory = null,
            onOpenTariffSettings = onOpenTariffSettings
        )
        TripCompactCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "🧭 ทริป B",
            trip = tripB,
            batteryCapacityKwh = batteryCapacityKwh,
            historyCount = tripHistoryCount,
            tariff = tariff,
            p = p,
            onReset = { onResetTrip("B") },
            onSave = { onSaveTrip("B") },
            onOpenHistory = onOpenTripHistory,
            onOpenTariffSettings = onOpenTariffSettings
        )
    }
}

@Composable
private fun TripCompactCard(
    modifier: Modifier,
    label: String,
    trip: TripSlot,
    batteryCapacityKwh: Double,
    historyCount: Int?,
    tariff: ElectricityTariffState,
    p: CockpitPalette,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onOpenHistory: (() -> Unit)?,
    onOpenTariffSettings: () -> Unit
) {
    val effText = efficiencyBadgeText(trip.tripKwhPer100Km)
    val effColor = when {
        trip.distanceKm < 0.1 -> p.textMuted
        trip.tripKwhPer100Km <= 14.5 -> p.success
        trip.tripKwhPer100Km <= 18.0 -> p.primary
        else -> p.warning
    }
    val effBg = when {
        trip.distanceKm < 0.1 -> p.surface
        trip.tripKwhPer100Km <= 14.5 -> p.successContainer
        trip.tripKwhPer100Km <= 18.0 -> p.primaryContainer.copy(alpha = 0.7f)
        else -> p.warningContainer
    }
    val costBaht = trip.estimatedCostBaht(tariff.rateBahtPerKwh)
    val costPerKm = trip.costPerKmBaht(tariff.rateBahtPerKwh)

    CockpitSubCard(
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MetricCardBackdrop(
                bgRes = R.drawable.bg_card_trip_route,
                p = p,
                darkImageAlpha = 0.80f,
                lightImageAlpha = 0.65f,
                centerProtected = false
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
        val isCompactH = maxHeight < 146.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Trip Title + History Pill (Trip B) | Tariff Rate Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, maxLines = 1, softWrap = false)
                    if (historyCount != null && onOpenHistory != null) {
                        Text(
                            "🕘$historyCount",
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.primary,
                            style = TabularNum,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.surface)
                                .clickable { onOpenHistory() }
                                .padding(horizontal = 4.dp, vertical = 1.5.dp)
                        )
                    }
                }
                Text(
                    tariff.shortChipLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    style = TabularNum,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(p.surface)
                        .border(1.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .clickable { onOpenTariffSettings() }
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                )
            }

            // Row 2: Distance | Efficiency Badge stacked cleanly over Duration & Max Speed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (p.isDark) Color(0x66050A14) else Color(0xBCFFFFFF))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        String.format(Locale.US, "%.1f", trip.distanceKm),
                        fontSize = if (isCompactH) 19.sp else 21.5.sp,
                        lineHeight = if (isCompactH) 20.sp else 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "กม.",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        effText,
                        fontSize = 8.8.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = effColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(effBg)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                    Text(
                        "⏱${formatDurationCompact(trip.durationSec)} • 🚀${trip.maxSpeedKmh}",
                        fontSize = 9.sp,
                        lineHeight = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textSecondary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Row 3: Electricity Used (% + kWh + km/kWh) & Trip Cost (THB + THB/km) — zero truncation
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(p.surfaceLowest.copy(alpha = 0.90f))
                    .border(1.dp, p.outline.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                    .clickable { onOpenTariffSettings() }
                    .padding(horizontal = 5.dp, vertical = if (isCompactH) 3.dp else 4.dp)
            ) {
                val lineSp = when {
                    maxWidth < 152.dp -> 8.0.sp
                    maxWidth < 176.dp -> 8.5.sp
                    else -> 9.4.sp
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Text(
                        "🔋 ${String.format(Locale.US, "%.1f", trip.effectiveSocPctForCapacity(batteryCapacityKwh))}% • ⚡ ${String.format(Locale.US, "%.1f", trip.effectiveEnergyKwh)} kWh" +
                            if (trip.distanceKm >= 0.1) " • ${String.format(Locale.US, "%.1f", trip.tripKmPerKwh)} กม./kWh" else "",
                        fontSize = lineSp,
                        letterSpacing = (-0.15).sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "💰 ค่าไฟ ${String.format(Locale.US, "%.2f", costBaht)} บาท" +
                            if (trip.distanceKm >= 0.1) " (${String.format(Locale.US, "%.2f", costPerKm)} ฿/กม.)" else " (${tariff.modeLabel})",
                        fontSize = lineSp,
                        letterSpacing = (-0.15).sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.success,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Row 4: Friendly Action Buttons (RHD Driving Touch Targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompactH) 32.dp else 36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(p.surface.copy(alpha = 0.90f))
                        .border(1.dp, p.outline.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                        .clickable { onReset() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↺ เริ่มใหม่", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, maxLines = 1, softWrap = false)
                }
                CockpitPrimaryButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompactH) 32.dp else 36.dp),
                    onClick = { onSave() }
                ) {
                    Text("💾 บันทึก", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1, softWrap = false)
                }
            }
        }
            }
        }
    }
}

internal fun headingFriendlyThai(deg: Float): String {
    val dirs = arrayOf("เหนือ N", "ตอ.เหนือ NE", "ตะวันออก E", "ตอ.ใต้ SE", "ใต้ S", "ตต.ใต้ SW", "ตะวันตก W", "ตต.เหนือ NW")
    val norm = ((deg % 360f) + 360f) % 360f
    val idx = ((norm / 45f).roundToInt()) % 8
    return dirs[idx]
}

internal fun efficiencyBadgeText(kwh100: Double): String = when {
    kwh100 <= 0.0 -> "🌱 เริ่มทริป"
    kwh100 <= 14.5 -> "🌿 ประหยัด"
    kwh100 <= 18.0 -> "👍 ปกติ"
    else -> "🔥 กินไฟสูง"
}

internal fun efficiencyIconOnly(kwh100: Double): String = when {
    kwh100 <= 0.0 -> "🌱"
    kwh100 <= 14.5 -> "🌿"
    kwh100 <= 18.0 -> "👍"
    else -> "🔥"
}

internal fun cabinTempFeelText(tempC: Double): String = when {
    tempC <= 23.0 -> "🧊 เย็นฉ่ำ"
    tempC <= 26.0 -> "😊 เย็นสบาย"
    else -> "🌤️ อุ่น"
}

internal fun outsideTempFeelText(tempC: Double): String = when {
    tempC >= 34.0 -> "🔥 อากาศร้อน"
    tempC >= 29.0 -> "☀️ อบอุ่น"
    else -> "🍃 เย็นสบาย"
}

internal fun outsideTempFeelShortText(tempC: Double): String = when {
    tempC >= 34.0 -> "🔥 ร้อน"
    tempC >= 29.0 -> "☀️ อบอุ่น"
    else -> "🍃 เย็น"
}

internal fun tireHealthText(tire: TireData): String = when {
    tire.tempC >= 60 -> "🔥 ยางร้อน!"
    tire.psi < 31.0 -> "⚠️ ลมอ่อน!"
    tire.psi > 42.0 -> "⚠️ ลมแข็ง"
    else -> "✅ ปกติ"
}

internal fun headingShort(deg: Float): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val norm = ((deg % 360f) + 360f) % 360f
    val idx = ((norm / 45f).roundToInt()) % 8
    return dirs[idx]
}

internal fun formatDurationCompact(sec: Long): String {
    val h = sec / 3600L
    val m = (sec % 3600L) / 60L
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}
