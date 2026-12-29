package com.gacaion.vlauncher.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.ElectricityTariffState
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.GpsDriveState
import com.gacaion.vlauncher.model.OwnerVehicleCustomization
import com.gacaion.vlauncher.model.RemoteCommandUiState
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
import com.gacaion.vlauncher.model.VehicleBrandProfile
import com.gacaion.vlauncher.model.VehicleState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val TabularNum = TextStyle(fontFeatureSettings = "tnum")

// Official transparent horizontal lockup: [ (G) GAC | AION V 602 LUXURY ] (1520 x 173 px)
internal const val GAC_AION_V_LOGO_ASPECT = 1520f / 173f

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
    commandState: RemoteCommandUiState = RemoteCommandUiState(),
    gps: GpsDriveState,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    tariff: ElectricityTariffState = ElectricityTariffState(),
    onCycleTpmsUnit: () -> Unit,
    onTogglePlateMask: () -> Unit = {},
    onSendQuickCommand: (String, String) -> Unit = { _, _ -> },
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onOpenTariffSettings: () -> Unit = {},
    onSyncNow: () -> Unit,
    onOpenGacLogin: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val brandProfile = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }
    var showTopDownBlueprint by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.outline)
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
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )

                    // Main 2-Pane Zero-Scroll Grid (49% Showroom Stage + TPMS + 4 Metrics | 51% Hero Twin Gauges + Controls + Trip A/B)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Center Pane (49%): Adaptive Showroom Stage / Blueprint + TPMS + 4 Sub-Metrics Strip
                        Column(
                            modifier = Modifier
                                .weight(0.49f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            ChassisTpmsBlueprintCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.79f),
                                vehicle = vehicle,
                                brandProfile = brandProfile,
                                ownerProfile = ownerProfile,
                                showTopDownBlueprint = showTopDownBlueprint,
                                onToggleBlueprintView = { showTopDownBlueprint = !showTopDownBlueprint },
                                onTogglePlateMask = onTogglePlateMask,
                                p = p,
                                onCycleTpmsUnit = onCycleTpmsUnit
                            )

                            FourSubMetricsRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.21f),
                                vehicle = vehicle,
                                p = p
                            )
                        }

                        // Right Driver Pane (51%): Hero EV Gauges + Capability-Filtered 56dp Controls + Trip A/B
                        Column(
                            modifier = Modifier
                                .weight(0.51f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TwinGaugesClusterCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.47f),
                                vehicle = vehicle,
                                gps = gps,
                                p = p
                            )

                            QuickVehicleControlsRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                vehicle = vehicle,
                                profile = brandProfile,
                                commandState = commandState,
                                p = p,
                                onSendCommand = onSendQuickCommand
                            )

                            TripPairRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.40f),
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
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )
                    ChassisTpmsBlueprintCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(238.dp),
                        vehicle = vehicle,
                        brandProfile = brandProfile,
                        ownerProfile = ownerProfile,
                        showTopDownBlueprint = showTopDownBlueprint,
                        onToggleBlueprintView = { showTopDownBlueprint = !showTopDownBlueprint },
                        onTogglePlateMask = onTogglePlateMask,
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
                    TwinGaugesClusterCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        vehicle = vehicle,
                        gps = gps,
                        p = p
                    )
                    QuickVehicleControlsRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        vehicle = vehicle,
                        profile = brandProfile,
                        commandState = commandState,
                        p = p,
                        onSendCommand = onSendQuickCommand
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
    ownerProfile: OwnerVehicleCustomization,
    showTopDownBlueprint: Boolean,
    onToggleBlueprintView: () -> Unit,
    onTogglePlateMask: () -> Unit,
    p: CockpitPalette,
    onCycleTpmsUnit: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceLowest)
            .border(1.dp, p.outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (showTopDownBlueprint) "🚗 ผังโครงสร้าง & ลมยาง 4 ล้อ" else "✨ โชว์รูมรถ & ลมยาง TPMS",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline.copy(alpha = 0.6f), CircleShape)
                        .clickable { onToggleBlueprintView() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (showTopDownBlueprint) Icons.Rounded.DirectionsCar else Icons.Rounded.ViewInAr,
                        contentDescription = "สลับมุมมองรถ",
                        tint = p.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (brandProfile.supportedFeatures.hasTpms) {
                    Text(
                        "🔄 ${vehicle.tpmsUnit}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.surfaceHigh)
                            .clickable { onCycleTpmsUnit() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (!showTopDownBlueprint) {
            // Adaptive Showroom Stage (Daylight Studio / Night Cyber-Lounge / Pure Minimal Matte Zen)
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleShowroomStage(
                    profile = brandProfile,
                    customization = ownerProfile,
                    isCharging = vehicle.isCharging,
                    compact = false,
                    showPlateBelow = true,
                    onTogglePlateMask = onTogglePlateMask,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, p.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                )

                if (brandProfile.supportedFeatures.hasTpms) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCycleTpmsUnit() },
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactTpmsChip(Modifier.weight(1f), "FL", vehicle.fl, vehicle.tpmsUnit, p)
                        CompactTpmsChip(Modifier.weight(1f), "FR", vehicle.fr, vehicle.tpmsUnit, p)
                        CompactTpmsChip(Modifier.weight(1f), "RL", vehicle.rl, vehicle.tpmsUnit, p)
                        CompactTpmsChip(Modifier.weight(1f), "RR", vehicle.rr, vehicle.tpmsUnit, p)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable { onCycleTpmsUnit() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.Start
                ) {
                    TpmsWheelPod("🛞 ล้อหน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p, alignEnd = false)
                    TpmsWheelPod("🛞 ล้อหลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p, alignEnd = false)
                }

                Box(
                    modifier = Modifier
                        .weight(1.12f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    StructuralChassisCanvas(
                        modifier = Modifier
                            .fillMaxHeight(0.92f)
                            .aspectRatio(0.49f),
                        vehicle = vehicle,
                        p = p
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.End
                ) {
                    TpmsWheelPod("🛞 ล้อหน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                    TpmsWheelPod("🛞 ล้อหลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
                }
            }
        }
    }
}

@Composable
private fun CompactTpmsChip(
    modifier: Modifier,
    pos: String,
    tire: TireData,
    unit: String,
    p: CockpitPalette
) {
    val isAlert = tire.psi < 31.0 || tire.psi > 42.0 || tire.tempC >= 60
    val valStr = when (unit) {
        "BAR" -> String.format(Locale.US, "%.2f", tire.psi / 14.5038)
        "kPa" -> (tire.psi * 6.89476).roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", tire.psi)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isAlert) p.warningContainer.copy(alpha = 0.55f) else p.surfaceHigh)
            .border(1.dp, if (isAlert) p.warning else p.outline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "$pos · ${tire.tempC}°C",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAlert) p.warning else p.textMuted,
            style = TabularNum,
            maxLines = 1
        )
        Text(
            "$valStr $unit",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isAlert) p.warning else p.primary,
            style = TabularNum,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickVehicleControlsRow(
    modifier: Modifier,
    vehicle: VehicleState,
    profile: VehicleBrandProfile,
    commandState: RemoteCommandUiState,
    p: CockpitPalette,
    onSendCommand: (String, String) -> Unit
) {
    val f = profile.supportedFeatures
    val buttons = buildList {
        if (f.hasRemoteLock) {
            val cmd = if (vehicle.isLocked) "unlock" else "lock"
            val lbl = if (vehicle.isLocked) "ปลดล็อก" else "ล็อกรถ"
            add(Triple(cmd, lbl, if (vehicle.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen))
        }
        if (f.hasClimateControl) {
            val cmd = if (vehicle.acOn) "aircon-off" else "aircon-on"
            val lbl = if (vehicle.acOn) "ปิดแอร์" else "เปิดแอร์"
            add(Triple(cmd, lbl, Icons.Rounded.AcUnit))
        }
        if (f.hasTailgateControl) {
            val cmd = if (vehicle.trunkOpen) "tailgate-close" else "tailgate-open"
            val lbl = if (f.hasGullwingDoors) "Gullwing" else if (f.hasSlidingDoors) "ประตูสไลด์" else if (vehicle.trunkOpen) "ปิดท้าย" else "เปิดท้าย"
            add(Triple(cmd, lbl, Icons.Rounded.DirectionsCar))
        }
        if (f.hasSmartFridge) {
            add(Triple("fridge-on", "ตู้เย็น", Icons.Rounded.Kitchen))
        }
    }
    if (buttons.isEmpty()) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            buttons.forEach { (cmd, label, icon) ->
                val isSending = commandState.activeCommand == cmd && commandState.phase == "sending"
                val isDone = commandState.activeCommand == cmd && commandState.phase == "done"
                val isActive = (cmd == "lock" && vehicle.isLocked) ||
                    (cmd == "aircon-off" && vehicle.acOn) ||
                    (cmd == "tailgate-close" && vehicle.trunkOpen)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isDone -> p.successContainer
                                isActive -> p.primaryContainer
                                else -> p.surfaceHigh
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                isDone -> p.success
                                isSending || isActive -> p.primary
                                else -> p.outline.copy(alpha = 0.7f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isSending) { onSendCommand(cmd, label) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                        contentDescription = label,
                        tint = when {
                            isDone -> p.success
                            isActive -> p.onPrimaryContainer
                            else -> p.primary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            isSending -> "กำลังส่ง..."
                            isDone -> "สำเร็จ"
                            else -> label
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isDone -> p.success
                            isActive -> p.onPrimaryContainer
                            else -> p.textPrimary
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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
    val accent = if (isAlert) p.warning else p.primary
    val formatted = when (unit) {
        "BAR" -> String.format(Locale.US, "%.2f", tire.psi / 14.5038)
        "kPa" -> (tire.psi * 6.89476).roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", tire.psi)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isAlert) p.warningContainer.copy(alpha = 0.55f) else p.surfaceHigh)
            .border(1.dp, if (isAlert) p.warning else p.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            posLabel,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = p.textSecondary,
            maxLines = 1,
            softWrap = false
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
        Text(
            "${tireHealthText(tire)} • 🌡️ ${tire.tempC}°C",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isAlert) p.warning else p.textSecondary,
            style = TabularNum,
            maxLines = 1,
            softWrap = false
        )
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
        drawPath(leftBeam, color = p.primary.copy(alpha = 0.16f))
        drawPath(rightBeam, color = p.primary.copy(alpha = 0.16f))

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
        drawRoundRect(
            color = p.primary.copy(alpha = 0.78f),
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
        drawLine(tailColor, Offset(bodyLeft + bodyW * 0.16f, bodyTop + bodyH - 5f), Offset(bodyRight - bodyW * 0.16f, bodyTop + bodyH - 5f), strokeWidth = 4.5f, cap = StrokeCap.Round)
    }
}

@Composable
private fun TwinGaugesClusterCard(
    modifier: Modifier,
    vehicle: VehicleState,
    gps: GpsDriveState,
    p: CockpitPalette
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Pod (48%): Enlarged SoC Ring + Remaining Range + Battery Telemetry
        Column(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(p.surfaceLowest)
                .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🔋 แบตเตอรี่รถ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        vehicle.isCharging -> "⚡ ชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW"
                        vehicle.socPct >= 35.0 -> "🟢 พร้อมวิ่ง"
                        vehicle.socPct >= 20.0 -> "🟡 ควรชาร์จ"
                        else -> "🔴 แบตต่ำ!"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        vehicle.isCharging || vehicle.socPct >= 35.0 -> p.success
                        vehicle.socPct >= 20.0 -> p.warning
                        else -> p.error
                    },
                    style = TabularNum,
                    maxLines = 1,
                    softWrap = false
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val ringSize = minOf(maxWidth, maxHeight).coerceIn(84.dp, 136.dp)
                val targetSweep = ((vehicle.socPct.coerceIn(0.0, 100.0) / 100.0) * 360.0).toFloat()
                val animatedSweep by animateFloatAsState(
                    targetValue = targetSweep,
                    animationSpec = tween(durationMillis = 450),
                    label = "socSweep"
                )
                val ringColor = when {
                    vehicle.socPct < 20.0 -> p.error
                    vehicle.socPct < 35.0 -> p.warning
                    else -> p.success
                }
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = (size.minDimension * 0.095f).coerceIn(10f, 16f)
                        val inset = strokeW * 0.72f
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val tickOuter = (size.minDimension / 2f) - inset - strokeW * 0.85f
                        val tickInner = tickOuter - (size.minDimension * 0.032f).coerceAtLeast(3.5f)

                        // 12 subtle inner dial ticks
                        for (i in 0 until 12) {
                            val rad = Math.toRadians((-90.0 + i * 30.0))
                            val sx = cx + tickInner * cos(rad).toFloat()
                            val sy = cy + tickInner * sin(rad).toFloat()
                            val ex = cx + tickOuter * cos(rad).toFloat()
                            val ey = cy + tickOuter * sin(rad).toFloat()
                            drawLine(
                                color = p.outline.copy(alpha = 0.55f),
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Background track
                        drawArc(
                            color = p.track,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        // Soft glow halo (suppressed in PURE_MINIMAL Monochrome Zen mode)
                        if (!p.isPureMinimal) {
                            drawArc(
                                color = ringColor.copy(alpha = 0.22f),
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW + 7f, cap = StrokeCap.Round)
                            )
                        }
                        // Main active arc
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${vehicle.socPct.roundToInt()}",
                                fontSize = if (ringSize >= 108.dp) 29.sp else 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.Black,
                                color = p.textPrimary,
                                style = TabularNum,
                                maxLines = 1
                            )
                            Text(
                                "%",
                                fontSize = if (ringSize >= 108.dp) 14.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ringColor,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Text(
                            "แบตคงเหลือ",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textMuted
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "🛣️ วิ่งได้อีก",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier.padding(bottom = 3.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "${vehicle.rangeKm}",
                        fontSize = 26.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Black,
                        color = if (p.isPureMinimal) p.textPrimary else p.primary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "กม.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    "🌡️ แบต ${String.format(Locale.US, "%.1f", vehicle.batteryTempC)}°C • ⚡ ไฟหลัก ${String.format(Locale.US, "%.0f", vehicle.hvVoltage)}V • 🔋 แบตเล็ก ${String.format(Locale.US, "%.1f", vehicle.aux12v)}V",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    style = TabularNum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right Pod (52%): Analog Needle + Small Scale Numbers + Digital Speedometer
        Column(
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(p.surfaceLowest)
                .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🚀 ความเร็วรถ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "🧭 ${headingFriendlyThai(gps.headingDeg)}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            AnalogDigitalSpeedometerGauge(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                speedKmh = gps.speedKmh,
                p = p
            )
        }
    }
}

@Composable
internal fun AnalogDigitalSpeedometerGauge(
    modifier: Modifier,
    speedKmh: Float,
    p: CockpitPalette
) {
    val clamped = speedKmh.coerceIn(0f, 180f)
    val animatedSpeed by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 280),
        label = "speedNeedle"
    )
    val sweepTotal = 250f
    val startAngle = 145f // 0 km/h bottom-left, 90 km/h top-center (270 deg), 180 km/h bottom-right

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.54f
            val radius = minOf(w * 0.45f, h * 0.48f).coerceAtLeast(36f)
            val strokeW = (radius * 0.105f).coerceIn(6f, 11f)
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Outer background 250-deg track
            drawArc(
                color = p.track,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Redline accent track (150..180 km/h)
            val redStart = startAngle + (150f / 180f) * sweepTotal
            val redSweep = (30f / 180f) * sweepTotal
            drawArc(
                color = p.error.copy(alpha = 0.28f),
                startAngle = redStart,
                sweepAngle = redSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active progress arc (glow halo suppressed in PURE_MINIMAL mode)
            val activeSweep = (animatedSpeed / 180f) * sweepTotal
            if (activeSweep > 0.5f) {
                val activeColor = if (animatedSpeed >= 150f) p.error else p.primary
                if (!p.isPureMinimal) {
                    drawArc(
                        color = activeColor.copy(alpha = 0.24f),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW + 6f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    color = activeColor,
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // 19 radial ticks (every 10 km/h) + 7 small scale numbers (0..180 every 30)
            val tickOuter = radius - strokeW * 0.65f
            val labelRadius = tickOuter - (radius * 0.24f)
            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = (radius * 0.145f).coerceIn(14f, 22f)
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            }
            for (stepKm in 0..180 step 10) {
                val isMajor = stepKm % 30 == 0
                val isRed = stepKm >= 150
                val deg = startAngle + (stepKm / 180f) * sweepTotal
                val rad = Math.toRadians(deg.toDouble())
                val tickLen = if (isMajor) radius * 0.125f else radius * 0.07f
                val innerR = tickOuter - tickLen
                val tickColor = when {
                    isRed -> p.error.copy(alpha = if (isMajor) 0.95f else 0.7f)
                    isMajor -> p.textSecondary
                    else -> p.textMuted.copy(alpha = 0.55f)
                }
                drawLine(
                    color = tickColor,
                    start = Offset(cx + innerR * cos(rad).toFloat(), cy + innerR * sin(rad).toFloat()),
                    end = Offset(cx + tickOuter * cos(rad).toFloat(), cy + tickOuter * sin(rad).toFloat()),
                    strokeWidth = if (isMajor) 2.8f else 1.7f,
                    cap = StrokeCap.Round
                )
                if (isMajor) {
                    val lx = cx + labelRadius * cos(rad).toFloat()
                    val ly = cy + labelRadius * sin(rad).toFloat() - (textPaint.descent() + textPaint.ascent()) / 2f
                    textPaint.color = (if (isRed) p.error else p.textMuted).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(stepKm.toString(), lx, ly, textPaint)
                }
            }

            // Tapered glowing needle
            val needleDeg = startAngle + (animatedSpeed / 180f) * sweepTotal
            val needleRad = Math.toRadians(needleDeg.toDouble())
            val tipLen = radius * 0.76f
            val tailLen = radius * 0.18f
            val halfBase = (radius * 0.042f).coerceIn(2.6f, 4.6f)
            val cosN = cos(needleRad).toFloat()
            val sinN = sin(needleRad).toFloat()
            val perpX = -sinN
            val perpY = cosN

            val needlePath = Path().apply {
                moveTo(cx + tipLen * cosN, cy + tipLen * sinN)
                lineTo(cx - tailLen * cosN + halfBase * perpX, cy - tailLen * sinN + halfBase * perpY)
                lineTo(cx - tailLen * cosN - halfBase * perpX, cy - tailLen * sinN - halfBase * perpY)
                close()
            }
            val needleAccent = if (animatedSpeed >= 150f) p.error else p.primary
            drawPath(
                path = needlePath,
                color = needleAccent.copy(alpha = 0.25f),
                style = Stroke(width = 5f)
            )
            drawPath(path = needlePath, color = needleAccent)

            // Dual-ring metallic hub cap
            drawCircle(
                color = p.surfaceHigh,
                radius = (radius * 0.115f).coerceIn(6.5f, 11f),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = p.primary,
                radius = (radius * 0.115f).coerceIn(6.5f, 11f),
                center = Offset(cx, cy),
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = p.textPrimary,
                radius = (radius * 0.048f).coerceIn(3f, 5f),
                center = Offset(cx, cy)
            )
        }

        // Crisp Digital Readout nested in lower open dial window
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "${clamped.roundToInt()}",
                fontSize = 25.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
            Text(
                "กม./ชม.",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary,
                maxLines = 1,
                softWrap = false
            )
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
                Modifier.weight(1f).fillMaxHeight(),
                label = "🛣️ ไมล์สะสม",
                mainValue = String.format(Locale.US, "%,d", vehicle.odometerKm),
                unit = "กม.",
                hint = if (isCompactW) "วิ่งรวม" else "วิ่งรวมทั้งหมด",
                showHint = showHint,
                isCompactW = isCompactW,
                p = p
            )
            SubMetricBox(
                Modifier.weight(1f).fillMaxHeight(),
                label = if (isCompactW) "⚡ กินไฟ" else "⚡ อัตรากินไฟ",
                mainValue = String.format(Locale.US, "%.1f", vehicle.consumptionKwh100),
                unit = "kWh",
                hint = if (isCompactW) {
                    "${efficiencyIconOnly(vehicle.consumptionKwh100)} ${String.format(Locale.US, "%.1f", kmPerKwh)} กม./kWh"
                } else {
                    "${efficiencyBadgeText(vehicle.consumptionKwh100)} • ${String.format(Locale.US, "%.1f", kmPerKwh)} กม./kWh"
                },
                showHint = showHint,
                isCompactW = isCompactW,
                p = p,
                highlight = true
            )
            SubMetricBox(
                Modifier.weight(1f).fillMaxHeight(),
                label = "❄️ ในรถ",
                mainValue = String.format(Locale.US, "%.1f", vehicle.cabinTempC),
                unit = "°C",
                hint = cabinTempFeelText(vehicle.cabinTempC),
                showHint = showHint,
                isCompactW = isCompactW,
                p = p
            )
            SubMetricBox(
                Modifier.weight(1f).fillMaxHeight(),
                label = "🌤️ ภายนอก",
                mainValue = String.format(Locale.US, "%.0f", vehicle.outsideTempC),
                unit = "°C",
                hint = outsideTempFeelShortText(vehicle.outsideTempC),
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
    label: String,
    mainValue: String,
    unit: String,
    hint: String,
    showHint: Boolean,
    isCompactW: Boolean,
    p: CockpitPalette,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = if (isCompactW) 3.dp else 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            label,
            fontSize = if (isCompactW) 9.5.sp else 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                mainValue,
                fontSize = if (isCompactW) 14.5.sp else 17.5.sp,
                lineHeight = if (isCompactW) 16.sp else 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) p.primary else p.textPrimary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
            Text(
                unit,
                fontSize = if (isCompactW) 8.5.sp else 10.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                color = p.textMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }
        if (showHint) {
            Text(
                hint,
                fontSize = if (isCompactW) 8.2.sp else 9.2.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (highlight) p.primary else p.textMuted,
                style = TabularNum,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        val isCompactH = maxHeight < 146.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Trip Title + Tariff Rate Chip + Efficiency Badge + History Chip (Trip B)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, maxLines = 1, softWrap = false)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tariff.shortChipLabel,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(p.surface)
                            .border(1.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .clickable { onOpenTariffSettings() }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                    Text(
                        effText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = effColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(effBg)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                    if (historyCount != null && onOpenHistory != null) {
                        Text(
                            "🕘($historyCount)",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.primary,
                            style = TabularNum,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(p.surface)
                                .clickable { onOpenHistory() }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Row 2: Distance + Duration & Max Speed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        String.format(Locale.US, "%.1f", trip.distanceKm),
                        fontSize = if (isCompactH) 20.sp else 23.5.sp,
                        lineHeight = if (isCompactH) 21.sp else 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary,
                        style = TabularNum,
                        maxLines = 1
                    )
                    Text(
                        "กม.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    "⏱ ${formatDurationCompact(trip.durationSec)} • 🚀 ${trip.maxSpeedKmh}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.textSecondary,
                    style = TabularNum,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Row 3: Electricity Used (% + kWh + km/kWh) & Trip Cost (THB + THB/km)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surfaceLowest)
                    .border(1.dp, p.outline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable { onOpenTariffSettings() }
                    .padding(horizontal = 7.dp, vertical = if (isCompactH) 3.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    "🔋 ${String.format(Locale.US, "%.1f", trip.effectiveSocPctForCapacity(batteryCapacityKwh))}% • ⚡ ${String.format(Locale.US, "%.1f", trip.effectiveEnergyKwh)} kWh" +
                        if (trip.distanceKm >= 0.1) " • 📊 ${String.format(Locale.US, "%.1f", trip.tripKmPerKwh)} กม./kWh" else "",
                    fontSize = if (isCompactH) 9.8.sp else 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    style = TabularNum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "💰 ค่าไฟ ${String.format(Locale.US, "%.2f", costBaht)} บาท" +
                        if (trip.distanceKm >= 0.1) " (${String.format(Locale.US, "%.2f", costPerKm)} ฿/กม.)" else " (${tariff.modeLabel})",
                    fontSize = if (isCompactH) 9.8.sp else 10.6.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.success,
                    style = TabularNum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Row 4: Friendly Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompactH) 27.dp else 32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(p.surface)
                        .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                        .clickable { onReset() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↺ เริ่มใหม่", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, maxLines = 1, softWrap = false)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompactH) 27.dp else 32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(p.primary)
                        .clickable { onSave() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("💾 บันทึก", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1, softWrap = false)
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
