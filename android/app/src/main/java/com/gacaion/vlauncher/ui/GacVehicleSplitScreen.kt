package com.gacaion.vlauncher.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.CockpitController
import com.gacaion.vlauncher.R
import com.gacaion.vlauncher.model.ActiveDialog
import com.gacaion.vlauncher.model.ElectricityTariffState
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.OwnerVehicleCustomization
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
import com.gacaion.vlauncher.model.VehicleBrandProfile
import com.gacaion.vlauncher.model.VehicleState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val SplitTabNum = TextStyle(fontFeatureSettings = "tnum")

/**
 * GAC Vehicle-Only Split-Screen Layout.
 * Strictly hides Media Player, Quick Apps, Split Presets, App Drawer, `+ เพิ่มแอป`,
 * and Bottom Dock so only essential GAC AION V telemetry is visible inside a Split window.
 */
@Composable
fun GacVehicleSplitScreen(
    controller: CockpitController,
    hostActivity: Activity,
    renderDialogs: Boolean = true
) {
    val p = LocalCockpitPalette.current
    val clockTime by controller.clockTime.collectAsState()
    val weather by controller.weather.collectAsState()
    val vehicle by controller.vehicle.collectAsState()
    val ownerProfile by controller.ownerProfile.collectAsState()
    val brandProfile = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }
    val gps by controller.gps.collectAsState()
    val tripA by controller.tripA.collectAsState()
    val tripB by controller.tripB.collectAsState()
    val tripHistory by controller.tripHistory.collectAsState()
    val tariff by controller.tariff.collectAsState()
    val toastMsg by controller.toastMessage.collectAsState()

    val sysInsets = WindowInsets.systemBars.asPaddingValues()

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        CockpitScreenBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = sysInsets.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 6.dp,
                    end = sysInsets.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 6.dp,
                    top = sysInsets.calculateTopPadding() + 6.dp,
                    bottom = sysInsets.calculateBottomPadding() + 6.dp
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Compact Split Top Bar (42.dp — comfortable RHD controls)
            CockpitPanelSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                isTopBar = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            clockTime,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary,
                            style = SplitTabNum,
                            maxLines = 1,
                            softWrap = false
                        )

                        val gacDot = when (vehicle.gacSessionState) {
                            "connected" -> p.success
                            "auth_expired" -> p.error
                            else -> p.warning
                        }
                        val gacLabel = when (vehicle.gacSessionState) {
                            "connected" -> "GAC"
                            "offline" -> "รอเน็ต"
                            "auth_expired" -> "ยืนยันใหม่!"
                            else -> "ตัวอย่าง"
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (vehicle.gacSessionState == "auth_expired") p.errorContainer else p.surfaceHigh)
                                .clickable { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(gacDot))
                            Text(
                                gacLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (vehicle.gacSessionState == "auth_expired") p.error else p.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Text(
                            "${weather.emoji} ${weather.tempC}°C",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary,
                            style = SplitTabNum,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.surfaceHigh)
                                .clickable { controller.refreshWeatherNow() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Partner App Switcher
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(99.dp))
                            .clickable { controller.openDialog(ActiveDialog.SELF_SPLIT_PICKER) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = "เปลี่ยนแอปคู่", tint = p.primary, modifier = Modifier.size(15.dp))
                        Text("แอปคู่", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, softWrap = false)
                    }

                    // Swap Side Button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, CircleShape)
                            .clickable { controller.swapActiveSelfSplitSide(hostActivity) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "สลับฝั่ง", tint = p.textPrimary, modifier = Modifier.size(17.dp))
                    }

                    // Exit Split Mode Button
                    CockpitPrimaryButton(
                        modifier = Modifier.height(34.dp),
                        onClick = { controller.exitSelfSplitMode() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "ออก Split", tint = p.onPrimary, modifier = Modifier.size(15.dp))
                            Text("ออก Split", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = p.onPrimary, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // 2. Main GAC Vehicle-Only Card
            CockpitPanelSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val needsScroll = maxHeight < 490.dp
                    val containerMod = if (needsScroll) {
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    }

                    Column(
                        modifier = containerMod,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Row 1: Compact Model Logo & Status Header (no clipped status chips)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                GacDynamicModelLogo(
                                    profile = brandProfile,
                                    trimBadge = ownerProfile.trimBadge,
                                    logoStyle = ownerProfile.logoStyle,
                                    compact = true
                                )
                                if (ownerProfile.carNickname.isNotBlank()) {
                                    Text(
                                        ownerProfile.carNickname.trim(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = p.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(p.surfaceHigh)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                                if (ownerProfile.licensePlate.isNotBlank()) {
                                    ThaiLicensePlateBadge(
                                        plate = ownerProfile.licensePlate,
                                        province = ownerProfile.plateProvince,
                                        masked = ownerProfile.plateMasked,
                                        compact = true,
                                        onToggleMask = controller::toggleLicensePlateMask
                                    )
                                }
                                SplitMiniStatusChip(
                                    label = when {
                                        vehicle.anyDoorOpen -> "🚪 เปิด!"
                                        vehicle.isLocked -> "🔒 ล็อก"
                                        else -> "🔓 ไม่ล็อก"
                                    },
                                    warn = vehicle.anyDoorOpen || !vehicle.isLocked,
                                    p = p
                                )
                                if (vehicle.acOn) {
                                    SplitMiniStatusChip("❄️ แอร์", warn = false, p = p)
                                }
                                if (vehicle.isCharging) {
                                    SplitMiniStatusChip("⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)}kW", warn = false, p = p)
                                }
                                if (vehicle.gacSessionState == "auth_expired") {
                                    Text(
                                        "🔑 ยืนยัน",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.error,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(p.errorContainer)
                                            .clickable { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            val shortSync = Regex("\\d{2}:\\d{2}").find(vehicle.lastSyncText)?.value
                                ?: when (vehicle.gacSessionState) {
                                    "connected" -> "Online"
                                    "auth_expired" -> "ยืนยันใหม่"
                                    "offline" -> "ออฟไลน์"
                                    else -> "ตัวอย่าง"
                                }
                            Row(
                                modifier = Modifier
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.fetchGacVehicleStatusNow() }
                                    .padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    shortSync,
                                    fontSize = 9.5.sp,
                                    color = p.textSecondary,
                                    style = SplitTabNum,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(Icons.Rounded.Refresh, contentDescription = "ซิงค์", tint = p.primary, modifier = Modifier.size(13.dp))
                            }
                        }

                        // Row 2: Full-Width Hero Analog-Digital Speedometer
                        SplitHeroSpeedometerCard(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(144.dp) else Modifier.fillMaxWidth().weight(0.30f),
                            speedKmh = gps.speedKmh,
                            headingDeg = gps.headingDeg,
                            p = p
                        )

                        // Row 3: Structural Blueprint (SoC% centered) + Battery Footer + 4-Wheel TPMS
                        SplitBlueprintTpmsCard(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(188.dp) else Modifier.fillMaxWidth().weight(0.37f),
                            vehicle = vehicle,
                            brandProfile = brandProfile,
                            p = p,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onOpenChargingPlanner = { controller.openDialog(ActiveDialog.CHARGING_PLANNER) }
                        )

                        // Row 4: 4 Sub-Metrics Strip
                        FourSubMetricsRow(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(54.dp) else Modifier.fillMaxWidth().weight(0.12f),
                            vehicle = vehicle,
                            p = p
                        )

                        // Row 5: Compact Trip A / Trip B Row with Cost Estimator
                        SplitTripPairRow(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(104.dp) else Modifier.fillMaxWidth().weight(0.21f),
                            tripA = tripA,
                            tripB = tripB,
                            batteryCapacityKwh = brandProfile.batteryCapacityKwh,
                            tripHistoryCount = tripHistory.size,
                            tariff = tariff,
                            p = p,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onOpenTariffSettings = { controller.openDialog(ActiveDialog.TARIFF_SETTINGS) }
                        )
                    }
                }
            }
        }

        if (renderDialogs) {
            CockpitDialogsHost(controller = controller)
        }

        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xEE18232E),
                border = BorderStroke(1.dp, p.primary)
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SplitMiniStatusChip(label: String, warn: Boolean, p: CockpitPalette) {
    Text(
        text = label,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (warn) p.warning else p.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (warn) p.warningContainer else p.surfaceHigh)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

@Composable
private fun SplitHeroSpeedometerCard(
    modifier: Modifier,
    speedKmh: Float,
    headingDeg: Float,
    p: CockpitPalette
) {
    val isMoving = speedKmh >= 1.5f
    CockpitSubCard(
        modifier = modifier,
        highlight = p.isNeon,
        lowSurface = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MetricCardBackdrop(
                bgRes = R.drawable.bg_card_speedometer,
                p = p,
                darkImageAlpha = 0.68f,
                lightImageAlpha = 0.42f,
                centerProtected = true
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isMoving) "🟢 กำลังขับ" else "🅿️ จอดนิ่ง",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMoving) p.success else p.textSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isMoving) p.successContainer else p.surfaceHigh)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Text(
                "🧭 ${headingFriendlyThai(headingDeg)}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                maxLines = 1,
                softWrap = false
            )
        }
        DigitalSpeedometerGauge(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            speedKmh = speedKmh,
            heroMode = false,
            p = p
        )
            }
        }
    }
}

@Composable
private fun SplitBlueprintTpmsCard(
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
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🚗 ตัวรถ • แบต & ลมยาง", fontSize = 10.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1)
            if (brandProfile.supportedFeatures.hasTpms) {
                Text(
                    "🔄 ${vehicle.tpmsUnit}",
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(p.surfaceHigh.copy(alpha = 0.86f))
                        .clickable { onCycleTpmsUnit() }
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (brandProfile.supportedFeatures.hasTpms) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { onCycleTpmsUnit() },
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SplitTpmsPod(Modifier.weight(1f), "หน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p, alignEnd = false)
                    SplitTpmsPod(Modifier.weight(1f), "หลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p, alignEnd = false)
                }
            }
            Box(
                modifier = Modifier.weight(if (brandProfile.supportedFeatures.hasTpms) 0.92f else 1f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.fillMaxHeight(0.92f).aspectRatio(0.49f),
                    contentAlignment = Alignment.Center
                ) {
                    StructuralChassisCanvas(
                        modifier = Modifier.fillMaxSize(),
                        vehicle = vehicle,
                        p = p,
                        modelId = brandProfile.modelId
                    )
                    CarCenterBatteryBadge(
                        socPct = vehicle.socPct,
                        isCharging = vehicle.isCharging,
                        compact = true,
                        p = p,
                        modifier = Modifier
                            .offset(y = 3.dp)
                            .clickable { onOpenChargingPlanner() }
                    )
                }
            }
            if (brandProfile.supportedFeatures.hasTpms) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clickable { onCycleTpmsUnit() },
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    SplitTpmsPod(Modifier.weight(1f), "หน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                    SplitTpmsPod(Modifier.weight(1f), "หลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
                }
            }
        }
        BatteryDetailsFooterBar(
            vehicle = vehicle,
            compact = true,
            p = p,
            modifier = Modifier.clickable { onOpenChargingPlanner() }
        )
            }
        }
    }
}

@Composable
private fun SplitTpmsPod(
    modifier: Modifier,
    label: String,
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
        modifier = modifier.fillMaxWidth(),
        alert = isAlert,
        translucentOverlay = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TpmsTireWatermark(
                alignEnd = alignEnd,
                isAlert = isAlert,
                p = p
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(label, fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, maxLines = 1, softWrap = false)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(formatted, fontSize = 16.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = accent, style = SplitTabNum, maxLines = 1, softWrap = false)
                    Text(unit, fontSize = 8.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp), softWrap = false)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (isAlert) {
                        Text("${tireHealthText(tire)} • ${tire.tempC}°C", fontSize = 8.8.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, color = p.warning, style = SplitTabNum, maxLines = 1, softWrap = false)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(p.success)
                        )
                        Text("${tire.tempC}°C", fontSize = 8.8.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, style = SplitTabNum, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitTripPairRow(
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
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SplitTripCard(Modifier.weight(1f).fillMaxHeight(), "🛣️ ทริป A", tripA, batteryCapacityKwh, null, tariff, p, { onResetTrip("A") }, { onSaveTrip("A") }, null, onOpenTariffSettings)
        SplitTripCard(Modifier.weight(1f).fillMaxHeight(), "🧭 ทริป B", tripB, batteryCapacityKwh, tripHistoryCount, tariff, p, { onResetTrip("B") }, { onSaveTrip("B") }, onOpenTripHistory, onOpenTariffSettings)
    }
}

@Composable
private fun SplitTripCard(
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
    val costBaht = trip.estimatedCostBaht(tariff.rateBahtPerKwh)
    val costPerKm = trip.costPerKmBaht(tariff.rateBahtPerKwh)
    CockpitSubCard(
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MetricCardBackdrop(
                bgRes = R.drawable.bg_card_trip_route,
                p = p,
                darkImageAlpha = 0.74f,
                lightImageAlpha = 0.58f,
                centerProtected = false
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, maxLines = 1, softWrap = false)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tariff.shortChipLabel,
                    fontSize = 8.3.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    style = SplitTabNum,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(p.surface)
                        .border(0.8.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                        .clickable { onOpenTariffSettings() }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
                if (historyCount != null && onOpenHistory != null) {
                    Text(
                        "🕘$historyCount",
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        style = SplitTabNum,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(p.surface)
                            .clickable { onOpenHistory() }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                } else {
                    Text(
                        "⏱${formatDurationCompact(trip.durationSec)}",
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        color = p.textSecondary,
                        style = SplitTabNum,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(String.format(Locale.US, "%.1f", trip.distanceKm), fontSize = 15.5.sp, lineHeight = 16.5.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary, style = SplitTabNum, maxLines = 1)
                Text("กม.", fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp))
            }
            Text(
                efficiencyBadgeText(trip.tripKwhPer100Km),
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (trip.tripKwhPer100Km <= 14.5) p.success else if (trip.tripKwhPer100Km <= 18.0) p.primary else p.warning,
                maxLines = 1,
                softWrap = false
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (p.isDark) Color(0x78050A14) else Color(0xC2FFFFFF))
                .clickable { onOpenTariffSettings() }
                .padding(horizontal = 4.dp, vertical = 1.5.dp)
        ) {
            val lineSp = if (maxWidth < 165.dp) 8.0.sp else 8.6.sp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.5.dp)
            ) {
                Text(
                    "🔋 ${String.format(Locale.US, "%.1f", trip.effectiveSocPctForCapacity(batteryCapacityKwh))}% • ⚡ ${String.format(Locale.US, "%.1f", trip.effectiveEnergyKwh)} kWh" +
                        if (trip.distanceKm >= 0.1) " • ${String.format(Locale.US, "%.1f", trip.tripKmPerKwh)} กม./kWh" else "",
                    fontSize = lineSp,
                    letterSpacing = (-0.1).sp,
                    lineHeight = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.primary,
                    style = SplitTabNum,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "💰 ${String.format(Locale.US, "%.2f", costBaht)} ฿" +
                        if (trip.distanceKm >= 0.1) " (${String.format(Locale.US, "%.2f", costPerKm)} ฿/กม.)" else " (${tariff.modeLabel})",
                    fontSize = lineSp,
                    letterSpacing = (-0.1).sp,
                    lineHeight = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.success,
                    style = SplitTabNum,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface.copy(alpha = 0.90f))
                    .border(1.dp, p.outline.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .clickable { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Text("↺ เริ่มใหม่", fontSize = 10.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, maxLines = 1, softWrap = false)
            }
            CockpitPrimaryButton(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp),
                onClick = { onSave() }
            ) {
                Text("💾 บันทึก", fontSize = 10.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1, softWrap = false)
            }
        }
            }
        }
    }
}
