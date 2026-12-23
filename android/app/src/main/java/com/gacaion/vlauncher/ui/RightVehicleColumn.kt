package com.gacaion.vlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.AionVColors
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
import com.gacaion.vlauncher.model.VehicleState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Right RHD Consolidated AION V Status Column (exact 5-row vertical stack, zero duplicate TPMS):
 * 1. Circular SoC % Ring + Range   |   Compact 4-Wheel TPMS Diagram
 * 2. AION V Car Cutout (long-press -> color picker, auto-collapses after selecting color)
 * 3. 2-Column Stats: Odometer (กม.) | Consumption (kWh/100 กม.)
 * 4. 4-Cell Sub-Metrics: 12V | Batt Temp | Outside Temp | Cabin Temp
 * 5. Trip A / Trip B (Reset & Save History) + Last Updated footer line
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RightVehicleColumn(
    modifier: Modifier = Modifier,
    vehicle: VehicleState,
    vehicleBitmaps: Map<String, ImageBitmap>,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    onSelectColor: (String) -> Unit,
    onCycleTpmsUnit: () -> Unit,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit,
    onSyncNow: () -> Unit
) {
    val p = LocalCockpitPalette.current
    var colorPickerOpen by remember { mutableStateOf(false) }
    val activeColorSpec = AionVColors.find(vehicle.colorCode)
    val carBitmap = vehicleBitmaps[activeColorSpec.assetPath]
        ?: vehicleBitmaps.values.firstOrNull()

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 305.dp
            val isVeryNarrow = maxWidth < 265.dp
            val ringSize = if (isCompact) 52.dp else 64.dp
            val rangeFont = if (isCompact) 16.sp else 19.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isCompact) 9.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
            ) {
                // 1. SoC % Ring + Range paired with Compact 4-Wheel TPMS Diagram (no RL/RR clipping!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 104.dp else 114.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Circular SoC % + Range
                    Row(
                        modifier = Modifier
                            .weight(0.47f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .padding(horizontal = if (isCompact) 6.dp else 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 7.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(ringSize),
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
                                    style = Stroke(width = if (isCompact) 9f else 11f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = if (isCompact) 9f else 11f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${vehicle.socPct.roundToInt()}%",
                                    fontSize = if (isCompact) 13.5.sp else 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text("SoC", fontSize = 8.sp, color = p.textMuted)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text("ระยะวิ่งคงเหลือ", fontSize = 8.5.sp, color = p.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${vehicle.rangeKm}",
                                    fontSize = rangeFont,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text("กม.", fontSize = 9.sp, color = p.textSecondary, modifier = Modifier.padding(bottom = 2.dp), maxLines = 1, softWrap = false)
                            }
                            if (vehicle.isCharging) {
                                Text(
                                    "⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.success,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                Text(
                                    vehicle.modeLabel,
                                    fontSize = 9.sp,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Compact 4-Wheel TPMS Diagram (tap to switch PSI / BAR / kPa)
                    Column(
                        modifier = Modifier
                            .weight(0.53f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .clickable { onCycleTpmsUnit() }
                            .padding(horizontal = if (isCompact) 6.dp else 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ลมยาง TPMS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, maxLines = 1)
                            Text(vehicle.tpmsUnit, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = p.primary, maxLines = 1)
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
                                MiniTireCell("FL", vehicle.fl, vehicle.tpmsUnit, p)
                                MiniTireCell("RL", vehicle.rl, vehicle.tpmsUnit, p)
                            }

                            if (!isVeryNarrow) {
                                // Mini top-down chassis outline
                                Canvas(modifier = Modifier.size(width = 28.dp, height = 56.dp)) {
                                    val stroke = p.primary.copy(alpha = 0.7f)
                                    drawRoundRect(
                                        color = p.surface,
                                        topLeft = Offset(5f, 3f),
                                        size = Size(size.width - 10f, size.height - 6f),
                                        cornerRadius = CornerRadius(9f, 9f)
                                    )
                                    drawRoundRect(
                                        color = stroke,
                                        topLeft = Offset(5f, 3f),
                                        size = Size(size.width - 10f, size.height - 6f),
                                        cornerRadius = CornerRadius(9f, 9f),
                                        style = Stroke(width = 2f)
                                    )
                                    val wCol = p.success
                                    drawRoundRect(wCol, Offset(0f, 10f), Size(5f, 13f), CornerRadius(2f, 2f))
                                    drawRoundRect(wCol, Offset(size.width - 5f, 10f), Size(5f, 13f), CornerRadius(2f, 2f))
                                    drawRoundRect(wCol, Offset(0f, size.height - 23f), Size(5f, 13f), CornerRadius(2f, 2f))
                                    drawRoundRect(wCol, Offset(size.width - 5f, size.height - 23f), Size(5f, 13f), CornerRadius(2f, 2f))
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.End
                            ) {
                                MiniTireCell("FR", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                                MiniTireCell("RR", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
                            }
                        }
                    }
                }

                // 2. AION V Car Visual (Long-press to open color picker; auto-collapses immediately on selection)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.surfaceLowest)
                        .combinedClickable(
                            onClick = { if (colorPickerOpen) colorPickerOpen = false },
                            onLongClick = { colorPickerOpen = !colorPickerOpen }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (carBitmap != null) {
                        val cf = activeColorSpec.tintMatrix?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
                        Image(
                            bitmap = carBitmap,
                            contentDescription = vehicle.modelName,
                            contentScale = ContentScale.Fit,
                            colorFilter = cf,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    } else {
                        Text(vehicle.modelName, color = p.textSecondary, fontWeight = FontWeight.Bold)
                    }

                    // Subtle model/color label at top-left (end-padded so it never touches the top-right pill)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 8.dp, end = 96.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            vehicle.modelName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isVeryNarrow) {
                            Text(
                                "• ${activeColorSpec.nameTh.replace("สี", "")}",
                                fontSize = 9.5.sp,
                                color = p.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        "กดค้างเปลี่ยนสี",
                        fontSize = 9.5.sp,
                        color = p.textMuted,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.surface.copy(alpha = 0.72f))
                            .clickable { colorPickerOpen = !colorPickerOpen }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )

                    // Floating Auto-Collapsible Color Swatch Picker
                    this@Column.AnimatedVisibility(
                        visible = colorPickerOpen,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.surface.copy(alpha = 0.94f))
                                .border(1.dp, p.primary, RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AionVColors.ALL.forEach { spec ->
                                val selected = spec.code == vehicle.colorCode
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 26.dp else 22.dp)
                                        .clip(CircleShape)
                                        .background(Color(spec.swatchHex))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) p.primary else Color.White.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onSelectColor(spec.code)
                                            colorPickerOpen = false // Auto-collapse immediately after choosing
                                        }
                                )
                            }
                        }
                    }
                }

                // 3. 4-Cell Sub-Metrics: 12V | อุณหภูมิแบต | อุณหภูมิภายนอก | ในรถ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallMetricCell(Modifier.weight(1f), "แบต 12V", String.format(Locale.US, "%.1fV", vehicle.aux12v), p)
                    SmallMetricCell(Modifier.weight(1f), "อุณหภูมิแบต", String.format(Locale.US, "%.1f°C", vehicle.batteryTempC), p)
                    SmallMetricCell(Modifier.weight(1f), "ภายนอก", String.format(Locale.US, "%.0f°C", vehicle.outsideTempC), p)
                    SmallMetricCell(Modifier.weight(1f), "ในรถ", String.format(Locale.US, "%.1f°C", vehicle.cabinTempC), p)
                }

                // 4. Trip A / Trip B Cards (Reset & Save History)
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

                // Last Updated Footer Line (weight prevents overlap with History pill)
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
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTireCell(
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
            formatted,
            fontSize = 12.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isLow) p.warning else p.textPrimary
        )
        Text(
            "$pos · ${tire.tempC}°",
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            color = p.textMuted
        )
    }
}

@Composable
private fun SmallMetricCell(
    modifier: Modifier,
    label: String,
    value: String,
    p: CockpitPalette
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(p.surfaceHigh)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 8.5.sp, color = p.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1)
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
            .clip(RoundedCornerShape(12.dp))
            .background(p.surfaceHigh)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.primary)
            Text(
                formatDurationCompact(trip.durationSec),
                fontSize = 9.sp,
                color = p.textMuted
            )
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                String.format(Locale.US, "%.1f", trip.distanceKm),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary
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
                    .height(32.dp)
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
                    .height(32.dp)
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

private fun formatDurationCompact(sec: Long): String {
    val h = sec / 3600L
    val m = (sec % 3600L) / 60L
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}
