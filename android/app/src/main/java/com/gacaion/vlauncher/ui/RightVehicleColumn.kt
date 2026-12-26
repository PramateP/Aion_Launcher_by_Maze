package com.gacaion.vlauncher.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.GpsDriveState
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
import com.gacaion.vlauncher.model.VehicleState
import java.util.Locale
import kotlin.math.roundToInt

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
    gps: GpsDriveState,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    onCycleTpmsUnit: () -> Unit,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenGacLogin: () -> Unit
) {
    val p = LocalCockpitPalette.current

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
                        p = p,
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )

                    // Main 2-Pane Zero-Scroll Grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left Pane (48%): True-Proportion SUV Blueprint + Enlarged 4-Wheel TPMS
                        ChassisTpmsBlueprintCard(
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight(),
                            vehicle = vehicle,
                            p = p,
                            onCycleTpmsUnit = onCycleTpmsUnit
                        )

                        // Right Pane (52%): Balanced 3-Tier Telemetry Stack
                        Column(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            BatteryPackCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.38f),
                                vehicle = vehicle,
                                gps = gps,
                                p = p
                            )

                            FourSubMetricsRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.24f),
                                vehicle = vehicle,
                                p = p
                            )

                            TripPairRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.38f),
                                tripA = tripA,
                                tripB = tripB,
                                tripHistoryCount = tripHistoryCount,
                                p = p,
                                onResetTrip = onResetTrip,
                                onSaveTrip = onSaveTrip,
                                onOpenTripHistory = onOpenTripHistory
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
                        p = p,
                        onSyncNow = onSyncNow,
                        onOpenGacLogin = onOpenGacLogin
                    )
                    ChassisTpmsBlueprintCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp),
                        vehicle = vehicle,
                        p = p,
                        onCycleTpmsUnit = onCycleTpmsUnit
                    )
                    BatteryPackCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp),
                        vehicle = vehicle,
                        gps = gps,
                        p = p
                    )
                    FourSubMetricsRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        vehicle = vehicle,
                        p = p
                    )
                    TripPairRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp),
                        tripA = tripA,
                        tripB = tripB,
                        tripHistoryCount = tripHistoryCount,
                        p = p,
                        onResetTrip = onResetTrip,
                        onSaveTrip = onSaveTrip,
                        onOpenTripHistory = onOpenTripHistory
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleHeaderStrip(
    vehicle: VehicleState,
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
            Text(
                vehicle.modelName,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                vehicle.vin.takeLast(6),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(p.primaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
            StatusChip(
                label = when {
                    vehicle.anyDoorOpen -> "🔓 ประตูเปิด"
                    vehicle.isLocked -> "🔒 ล็อก"
                    else -> "🔓 ปลดล็อก"
                },
                warn = vehicle.anyDoorOpen || !vehicle.isLocked,
                p = p
            )
            if (vehicle.trunkOpen) {
                StatusChip("🚙 ฝาท้ายเปิด", warn = true, p = p)
            }
            if (vehicle.acOn) {
                StatusChip("❄️ แอร์เปิด", warn = false, p = p)
            }
            if (vehicle.isCharging) {
                StatusChip("⚡ ชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW", warn = false, p = p)
            } else if (vehicle.pluggedIn) {
                StatusChip("🔌 เสียบสาย", warn = false, p = p)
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
            } else if (vehicle.gacSessionState == "offline") {
                StatusChip("📡 รอเน็ต", warn = true, p = p)
            }
        }

        // Cloud Sync Pill (GPS Speed moved prominently inside BatteryPackCard)
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(p.surfaceHigh)
                .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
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
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = p.textSecondary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 148.dp)
            )
            Icon(Icons.Rounded.Refresh, contentDescription = "ซิงค์", tint = p.primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun StatusChip(label: String, warn: Boolean, p: CockpitPalette) {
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
    p: CockpitPalette,
    onCycleTpmsUnit: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceLowest)
            .border(1.dp, p.outline, RoundedCornerShape(16.dp))
            .clickable { onCycleTpmsUnit() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "ผังโครงสร้างรถ & ลมยาง TPMS",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${vehicle.tpmsUnit} • สลับหน่วย",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(p.surfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.Start
            ) {
                TpmsWheelPod("FL หน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p, alignEnd = false)
                TpmsWheelPod("RL หลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p, alignEnd = false)
            }

            // Strictly proportioned AION V SUV blueprint (~1 : 2.04 width-to-length ratio)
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
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.End
            ) {
                TpmsWheelPod("FR หน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                TpmsWheelPod("RR หลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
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
    val isLow = tire.psi < 31.0
    val isHot = tire.tempC >= 60
    val accent = if (isLow || isHot) p.warning else p.primary
    val formatted = when (unit) {
        "BAR" -> String.format(Locale.US, "%.2f", tire.psi / 14.5038)
        "kPa" -> (tire.psi * 6.89476).roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", tire.psi)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isLow || isHot) p.warningContainer.copy(alpha = 0.55f) else p.surfaceHigh)
            .border(1.dp, if (isLow || isHot) p.warning else p.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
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
            "🌡 ${tire.tempC}°C",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isHot) p.warning else p.textSecondary,
            style = TabularNum,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StructuralChassisCanvas(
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
private fun BatteryPackCard(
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Side: Enlarged SoC Ring + Remaining Range + Battery Temp/HV/12V
        Row(
            modifier = Modifier.weight(1.25f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(82.dp),
                contentAlignment = Alignment.Center
            ) {
                val sweep = ((vehicle.socPct.coerceIn(0.0, 100.0) / 100.0) * 360.0).toFloat()
                val ringColor = when {
                    vehicle.socPct < 20.0 -> p.error
                    vehicle.socPct < 35.0 -> p.warning
                    else -> p.success
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = p.track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 13f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 13f, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${vehicle.socPct.roundToInt()}%",
                        fontSize = 19.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.textPrimary,
                        style = TabularNum,
                        maxLines = 1
                    )
                    Text("SoC", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "ระยะทางวิ่งคงเหลือ",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${vehicle.rangeKm}",
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = p.primary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "กม.",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🌡 ${String.format(Locale.US, "%.1f", vehicle.batteryTempC)}°C",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "HV ${String.format(Locale.US, "%.0f", vehicle.hvVoltage)}V",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "12V ${String.format(Locale.US, "%.1f", vehicle.aux12v)}V",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        style = TabularNum,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Right Side: Prominent Live GPS Speed HUD (utilizes previously empty right half)
        Column(
            modifier = Modifier
                .weight(0.75f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(p.surfaceLowest)
                .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "ความเร็ว GPS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "🧭 ${headingShort(gps.headingDeg)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "${gps.speedKmh.roundToInt()}",
                    fontSize = 34.sp,
                    lineHeight = 35.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    style = TabularNum,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "กม./ชม.",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Text(
                if (vehicle.isCharging) "⚡ ชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW" else vehicle.modeLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (vehicle.isCharging) p.success else p.textSecondary,
                style = TabularNum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FourSubMetricsRow(
    modifier: Modifier,
    vehicle: VehicleState,
    p: CockpitPalette
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SubMetricBox(
            Modifier.weight(1f).fillMaxHeight(),
            label = "ไมล์สะสม",
            mainValue = String.format(Locale.US, "%,d", vehicle.odometerKm),
            unit = "กม.",
            p = p
        )
        SubMetricBox(
            Modifier.weight(1f).fillMaxHeight(),
            label = "สิ้นเปลือง",
            mainValue = String.format(Locale.US, "%.1f", vehicle.consumptionKwh100),
            unit = "kWh",
            p = p,
            highlight = true
        )
        SubMetricBox(
            Modifier.weight(1f).fillMaxHeight(),
            label = "ในรถ",
            mainValue = String.format(Locale.US, "%.1f", vehicle.cabinTempC),
            unit = "°C",
            p = p
        )
        SubMetricBox(
            Modifier.weight(1f).fillMaxHeight(),
            label = "ภายนอก",
            mainValue = String.format(Locale.US, "%.0f", vehicle.outsideTempC),
            unit = "°C",
            p = p
        )
    }
}

@Composable
private fun SubMetricBox(
    modifier: Modifier,
    label: String,
    mainValue: String,
    unit: String,
    p: CockpitPalette,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                mainValue,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) p.primary else p.textPrimary,
                style = TabularNum,
                maxLines = 1,
                softWrap = false
            )
            Text(
                unit,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.textMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun TripPairRow(
    modifier: Modifier,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    p: CockpitPalette,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        TripCompactCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "TRIP A",
            trip = tripA,
            historyCount = null,
            p = p,
            onReset = { onResetTrip("A") },
            onSave = { onSaveTrip("A") },
            onOpenHistory = null
        )
        TripCompactCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "TRIP B",
            trip = tripB,
            historyCount = tripHistoryCount,
            p = p,
            onReset = { onResetTrip("B") },
            onSave = { onSaveTrip("B") },
            onOpenHistory = onOpenTripHistory
        )
    }
}

@Composable
private fun TripCompactCard(
    modifier: Modifier,
    label: String,
    trip: TripSlot,
    historyCount: Int?,
    p: CockpitPalette,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onOpenHistory: (() -> Unit)?
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, maxLines = 1)
            if (historyCount != null && onOpenHistory != null) {
                Text(
                    "🕘 ประวัติ ($historyCount)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    style = TabularNum,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.surface)
                        .clickable { onOpenHistory() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    String.format(Locale.US, "%.1f", trip.distanceKm),
                    fontSize = 27.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    style = TabularNum,
                    maxLines = 1
                )
                Text(
                    "กม.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Text(
                "⏱ ${formatDurationCompact(trip.durationSec)}  •  Max ${trip.maxSpeedKmh} กม./ชม.",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = p.textSecondary,
                style = TabularNum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surface)
                    .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, maxLines = 1, softWrap = false)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.primary)
                    .clickable { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Text("บันทึก", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1, softWrap = false)
            }
        }
    }
}

private fun headingShort(deg: Float): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val norm = ((deg % 360f) + 360f) % 360f
    val idx = ((norm / 45f).roundToInt()) % 8
    return dirs[idx]
}

private fun formatDurationCompact(sec: Long): String {
    val h = sec / 3600L
    val m = (sec % 3600L) / 60L
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}
