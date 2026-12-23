package com.gacaion.vlauncher.ui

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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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

/**
 * Unified Center-Right Vehicle Details & Custom Cutout Showroom (~64% width on 14.6-inch RHD).
 * Replaces the removed center map and displays ONLY the user's transparent cutout image
 * (`aion-v-custom-cutout.png`) with no color-switching feature.
 */
@Composable
fun RightVehicleColumn(
    modifier: Modifier = Modifier,
    vehicle: VehicleState,
    gps: GpsDriveState,
    carBitmap: ImageBitmap?,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    onCycleTpmsUnit: () -> Unit,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleMockDrive: () -> Unit
) {
    val p = LocalCockpitPalette.current

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 500.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Sub-Column (55%): Vehicle Status Header + Custom Cutout Hero + 6 Core Metrics
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleHeaderStrip(vehicle = vehicle, gps = gps, p = p, onToggleMockDrive = onToggleMockDrive)
                        VehicleCutoutHeroStage(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            vehicle = vehicle,
                            carBitmap = carBitmap,
                            p = p
                        )
                        VehicleSixMetricsGrid(vehicle = vehicle, p = p)
                    }

                    // Right Sub-Column (45%): SoC & Range + 4-Wheel TPMS + Trip A/B + Sync Footer
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BatterySummaryCard(vehicle = vehicle, p = p)
                        TpmsFullCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            vehicle = vehicle,
                            p = p,
                            onCycleTpmsUnit = onCycleTpmsUnit
                        )
                        TripPairRow(
                            tripA = tripA,
                            tripB = tripB,
                            p = p,
                            onResetTrip = onResetTrip,
                            onSaveTrip = onSaveTrip
                        )
                        VehicleSyncFooter(
                            vehicle = vehicle,
                            tripHistoryCount = tripHistoryCount,
                            p = p,
                            onSyncNow = onSyncNow,
                            onOpenTripHistory = onOpenTripHistory
                        )
                    }
                }
            } else {
                // Narrow / Split-Screen vertical stack
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VehicleHeaderStrip(vehicle = vehicle, gps = gps, p = p, onToggleMockDrive = onToggleMockDrive)
                    VehicleCutoutHeroStage(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        vehicle = vehicle,
                        carBitmap = carBitmap,
                        p = p
                    )
                    VehicleSixMetricsGrid(vehicle = vehicle, p = p)
                    BatterySummaryCard(vehicle = vehicle, p = p)
                    TpmsFullCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        vehicle = vehicle,
                        p = p,
                        onCycleTpmsUnit = onCycleTpmsUnit
                    )
                    TripPairRow(
                        tripA = tripA,
                        tripB = tripB,
                        p = p,
                        onResetTrip = onResetTrip,
                        onSaveTrip = onSaveTrip
                    )
                    VehicleSyncFooter(
                        vehicle = vehicle,
                        tripHistoryCount = tripHistoryCount,
                        p = p,
                        onSyncNow = onSyncNow,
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
    gps: GpsDriveState,
    p: CockpitPalette,
    onToggleMockDrive: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    vehicle.modelName,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    vehicle.vin.takeLast(6),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(p.primaryContainer.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StatusMicroBadge(
                    label = when {
                        vehicle.anyDoorOpen -> "🔓 ประตูเปิด"
                        vehicle.isLocked -> "🔒 ล็อก"
                        else -> "🔓 ปลดล็อก"
                    },
                    warn = vehicle.anyDoorOpen || !vehicle.isLocked,
                    p = p
                )
                if (vehicle.trunkOpen) {
                    StatusMicroBadge("🚙 ฝาท้ายเปิด", warn = true, p = p)
                }
                if (vehicle.acOn) {
                    StatusMicroBadge("❄️ แอร์เปิด", warn = false, p = p)
                }
                if (vehicle.isCharging) {
                    StatusMicroBadge("⚡ กำลังชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW", warn = false, p = p)
                } else if (vehicle.pluggedIn) {
                    StatusMicroBadge("🔌 เสียบสายชาร์จ", warn = false, p = p)
                }
            }
        }

        // Live GPS Speed Pill (tap to toggle Drive Simulator)
        Surface(
            modifier = Modifier.clickable { onToggleMockDrive() },
            shape = RoundedCornerShape(12.dp),
            color = p.surfaceHigh,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (gps.mockDriveActive) p.warning else p.outline
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "${gps.speedKmh.roundToInt()}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        headingShort(gps.headingDeg),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        lineHeight = 10.sp
                    )
                    Text(
                        "กม./ชม.",
                        fontSize = 8.5.sp,
                        color = p.textSecondary,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMicroBadge(label: String, warn: Boolean, p: CockpitPalette) {
    Text(
        text = label,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (warn) p.warning else p.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (warn) p.warningContainer else p.surfaceHigh)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun VehicleCutoutHeroStage(
    modifier: Modifier,
    vehicle: VehicleState,
    carBitmap: ImageBitmap?,
    p: CockpitPalette
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(p.surfaceLowest, p.surfaceHigh.copy(alpha = 0.55f), p.surfaceLowest)
                )
            )
            .border(1.dp, p.outline.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Subtle showroom floor glow beneath tires
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowColor = if (vehicle.isCharging) p.success.copy(alpha = 0.22f) else p.primary.copy(alpha = 0.14f)
            val ovalW = size.width * 0.72f
            val ovalH = size.height * 0.18f
            drawOval(
                color = glowColor,
                topLeft = Offset((size.width - ovalW) / 2f, size.height * 0.74f),
                size = Size(ovalW, ovalH)
            )
        }

        if (carBitmap != null) {
            Image(
                bitmap = carBitmap,
                contentDescription = vehicle.modelName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        } else {
            Text(vehicle.modelName, color = p.textSecondary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun VehicleSixMetricsGrid(vehicle: VehicleState, p: CockpitPalette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricTile(
                Modifier.weight(1f),
                "ไมล์สะสม",
                "${String.format(Locale.US, "%,d", vehicle.odometerKm)} กม.",
                p
            )
            MetricTile(
                Modifier.weight(1f),
                "อัตราสิ้นเปลือง",
                "${String.format(Locale.US, "%.1f", vehicle.consumptionKwh100)} kWh/100",
                p,
                highlight = true
            )
            MetricTile(
                Modifier.weight(1f),
                "แบต 12V",
                "${String.format(Locale.US, "%.1f", vehicle.aux12v)} V",
                p
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricTile(
                Modifier.weight(1f),
                "อุณหภูมิแบต",
                "${String.format(Locale.US, "%.1f", vehicle.batteryTempC)}°C",
                p
            )
            MetricTile(
                Modifier.weight(1f),
                "ในรถ",
                "${String.format(Locale.US, "%.1f", vehicle.cabinTempC)}°C",
                p
            )
            MetricTile(
                Modifier.weight(1f),
                "ภายนอก",
                "${String.format(Locale.US, "%.0f", vehicle.outsideTempC)}°C",
                p
            )
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier,
    label: String,
    value: String,
    p: CockpitPalette,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, fontSize = 9.sp, color = p.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (highlight) p.primary else p.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BatterySummaryCard(vehicle: VehicleState, p: CockpitPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(66.dp),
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
                    style = Stroke(width = 12f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 12f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${vehicle.socPct.roundToInt()}%",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.textPrimary,
                    maxLines = 1
                )
                Text("SoC", fontSize = 8.5.sp, color = p.textMuted)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("ระยะทางวิ่งคงเหลือ", fontSize = 9.5.sp, color = p.textMuted, maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${vehicle.rangeKm}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Text("กม.", fontSize = 11.sp, color = p.textSecondary, modifier = Modifier.padding(bottom = 3.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "HV ${String.format(Locale.US, "%.1f", vehicle.hvVoltage)} V",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    maxLines = 1
                )
                if (vehicle.isCharging) {
                    val eta = if (vehicle.chargeRemainMin > 0) " • เหลือ ${vehicle.chargeRemainMin}น." else ""
                    Text(
                        "⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW$eta",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.success,
                        maxLines = 1
                    )
                } else {
                    Text(vehicle.modeLabel, fontSize = 9.5.sp, color = p.textMuted, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TpmsFullCard(
    modifier: Modifier,
    vehicle: VehicleState,
    p: CockpitPalette,
    onCycleTpmsUnit: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable { onCycleTpmsUnit() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ลมยาง TPMS 4 ล้อ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Text(
                "${vehicle.tpmsUnit} • แตะสลับ",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(p.surface)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                TireMetricCell("FL หน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p)
                TireMetricCell("RL หลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p)
            }

            Canvas(modifier = Modifier.size(width = 44.dp, height = 78.dp)) {
                val stroke = p.primary.copy(alpha = 0.72f)
                drawRoundRect(
                    color = p.surface,
                    topLeft = Offset(7f, 4f),
                    size = Size(size.width - 14f, size.height - 8f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = stroke,
                    topLeft = Offset(7f, 4f),
                    size = Size(size.width - 14f, size.height - 8f),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 2.5f)
                )
                val wCol = p.success
                drawRoundRect(wCol, Offset(1f, 14f), Size(6f, 16f), CornerRadius(3f, 3f))
                drawRoundRect(wCol, Offset(size.width - 7f, 14f), Size(6f, 16f), CornerRadius(3f, 3f))
                drawRoundRect(wCol, Offset(1f, size.height - 30f), Size(6f, 16f), CornerRadius(3f, 3f))
                drawRoundRect(wCol, Offset(size.width - 7f, size.height - 30f), Size(6f, 16f), CornerRadius(3f, 3f))
            }

            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.End
            ) {
                TireMetricCell("FR หน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                TireMetricCell("RR หลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
            }
        }
    }
}

@Composable
private fun TireMetricCell(
    pos: String,
    tire: TireData,
    unit: String,
    p: CockpitPalette,
    alignEnd: Boolean = false
) {
    val isLow = tire.psi < 31.0
    val formatted = when (unit) {
        "BAR" -> String.format(Locale.US, "%.2f", tire.psi / 14.5038)
        "kPa" -> (tire.psi * 6.89476).roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", tire.psi)
    }
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            "$formatted $unit",
            fontSize = 12.5.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isLow) p.warning else p.textPrimary,
            maxLines = 1,
            softWrap = false
        )
        Text(
            "$pos · ${tire.tempC}°C",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            color = p.textMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TripPairRow(
    tripA: TripSlot,
    tripB: TripSlot,
    p: CockpitPalette,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TripCompactCard(
            modifier = Modifier.weight(1f),
            label = "TRIP A",
            trip = tripA,
            p = p,
            onReset = { onResetTrip("A") },
            onSave = { onSaveTrip("A") }
        )
        TripCompactCard(
            modifier = Modifier.weight(1f),
            label = "TRIP B",
            trip = tripB,
            p = p,
            onReset = { onResetTrip("B") },
            onSave = { onSaveTrip("B") }
        )
    }
}

@Composable
private fun TripCompactCard(
    modifier: Modifier,
    label: String,
    trip: TripSlot,
    p: CockpitPalette,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.primary)
            Text(formatDurationCompact(trip.durationSec), fontSize = 9.sp, color = p.textMuted)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                String.format(Locale.US, "%.1f", trip.distanceKm),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary,
                maxLines = 1
            )
            Text("กม.", fontSize = 9.5.sp, color = p.textSecondary, modifier = Modifier.padding(bottom = 2.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface)
                    .clickable { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, maxLines = 1, softWrap = false)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.primary)
                    .clickable { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Text("บันทึก", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun VehicleSyncFooter(
    vehicle: VehicleState,
    tripHistoryCount: Int,
    p: CockpitPalette,
    onSyncNow: () -> Unit,
    onOpenTripHistory: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (vehicle.isCloudConnected) p.success else p.warning)
            )
            Text(
                "อัปเดตข้อมูลรถ: ${vehicle.lastSyncText}",
                fontSize = 10.sp,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "ซิงค์ตอนนี้",
                tint = p.primary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onSyncNow() }
            )
        }

        Text(
            "🕘 ประวัติ ($tripHistoryCount)",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(p.surfaceHigh)
                .clickable { onOpenTripHistory() }
                .padding(horizontal = 9.dp, vertical = 4.dp)
        )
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
