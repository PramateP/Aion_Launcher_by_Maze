package com.gacaion.vlauncher.ui

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.CockpitController
import com.gacaion.vlauncher.R
import com.gacaion.vlauncher.model.ActiveDialog
import com.gacaion.vlauncher.model.TireData
import com.gacaion.vlauncher.model.TripSlot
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
    val gps by controller.gps.collectAsState()
    val tripA by controller.tripA.collectAsState()
    val tripB by controller.tripB.collectAsState()
    val tripHistory by controller.tripHistory.collectAsState()
    val toastMsg by controller.toastMessage.collectAsState()

    val sysInsets = WindowInsets.systemBars.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .padding(
                start = sysInsets.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 8.dp,
                end = sysInsets.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 8.dp,
                top = sysInsets.calculateTopPadding() + 8.dp,
                bottom = sysInsets.calculateBottomPadding() + 8.dp
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Compact Split Top Bar (40.dp — no App Drawer, no Dock Toggle, no Media)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = RoundedCornerShape(14.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.outline)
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
                            else -> "Demo"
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
                            .height(28.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(99.dp))
                            .clickable { controller.openDialog(ActiveDialog.SELF_SPLIT_PICKER) }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = "เปลี่ยนแอปคู่", tint = p.primary, modifier = Modifier.size(14.dp))
                        Text("แอปคู่", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, softWrap = false)
                    }

                    // Swap Side Button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, CircleShape)
                            .clickable { controller.swapActiveSelfSplitSide(hostActivity) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "สลับฝั่ง", tint = p.textPrimary, modifier = Modifier.size(16.dp))
                    }

                    // Exit Split Mode Button
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.primary)
                            .clickable { controller.exitSelfSplitMode() }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "ออก Split", tint = p.onPrimary, modifier = Modifier.size(15.dp))
                        Text("ออก Split", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.onPrimary, maxLines = 1, softWrap = false)
                    }
                }
            }

            // 2. Main GAC Vehicle-Only Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.outline)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val needsScroll = maxHeight < 420.dp
                    val splitLogoHeight = (maxWidth * 0.043f).coerceIn(15.dp, 20.dp)
                    val containerMod = if (needsScroll) {
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    }

                    Column(
                        modifier = containerMod,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Row 1: Model & Status Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp),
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
                                Image(
                                    painter = painterResource(R.drawable.gac_aion_v_602_luxury_logo),
                                    contentDescription = vehicle.modelName,
                                    contentScale = ContentScale.Fit,
                                    colorFilter = ColorFilter.tint(p.textPrimary),
                                    modifier = Modifier
                                        .height(splitLogoHeight)
                                        .aspectRatio(GAC_AION_V_LOGO_ASPECT)
                                )
                                Text(
                                    vehicle.vin.takeLast(6),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.primary,
                                    style = SplitTabNum,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.primaryContainer.copy(alpha = 0.7f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                StatusChip(
                                    label = when {
                                        vehicle.anyDoorOpen -> "🚪 เปิด!"
                                        vehicle.isLocked -> "🔒 ล็อกอยู่"
                                        else -> "🔓 ไม่ล็อก"
                                    },
                                    warn = vehicle.anyDoorOpen || !vehicle.isLocked,
                                    p = p
                                )
                                if (vehicle.acOn) {
                                    StatusChip("❄️ แอร์เย็น", warn = false, p = p)
                                }
                                if (vehicle.isCharging) {
                                    StatusChip("⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW", warn = false, p = p)
                                }
                                if (vehicle.gacSessionState == "auth_expired") {
                                    Text(
                                        "🔑 ยืนยันบัญชีใหม่",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.error,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(p.errorContainer)
                                            .clickable { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.fetchGacVehicleStatusNow() }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    vehicle.lastSyncText,
                                    fontSize = 10.sp,
                                    color = p.textSecondary,
                                    style = SplitTabNum,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 90.dp)
                                )
                                Icon(Icons.Rounded.Refresh, contentDescription = "ซิงค์", tint = p.primary, modifier = Modifier.size(14.dp))
                            }
                        }

                        // Row 2: Compact Twin Gauges (SoC Ring + Analog-Digital Speedometer)
                        SplitTwinGaugesRow(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(166.dp) else Modifier.fillMaxWidth().weight(0.34f),
                            vehicle = vehicle,
                            speedKmh = gps.speedKmh,
                            headingDeg = gps.headingDeg,
                            p = p
                        )

                        // Row 3: Compact Structural Blueprint + 4-Wheel TPMS
                        SplitBlueprintTpmsCard(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(180.dp) else Modifier.fillMaxWidth().weight(0.35f),
                            vehicle = vehicle,
                            p = p,
                            onCycleTpmsUnit = controller::cycleTpmsUnit
                        )

                        // Row 4: 4 Sub-Metrics Strip
                        FourSubMetricsRow(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(60.dp) else Modifier.fillMaxWidth().weight(0.12f),
                            vehicle = vehicle,
                            p = p
                        )

                        // Row 5: Compact Trip A / Trip B Row
                        SplitTripPairRow(
                            modifier = if (needsScroll) Modifier.fillMaxWidth().height(104.dp) else Modifier.fillMaxWidth().weight(0.19f),
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            p = p,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) }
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
private fun SplitTwinGaugesRow(
    modifier: Modifier,
    vehicle: VehicleState,
    speedKmh: Float,
    headingDeg: Float,
    p: CockpitPalette
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Compact SoC Ring + Range + Temp/HV/12V
        Column(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(p.surfaceLowest)
                .border(1.dp, p.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔋 แบตเตอรี่", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted, maxLines = 1)
                Text(
                    when {
                        vehicle.isCharging -> "⚡ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)}kW"
                        vehicle.socPct >= 35.0 -> "🟢 พร้อมวิ่ง"
                        vehicle.socPct >= 20.0 -> "🟡 ควรชาร์จ"
                        else -> "🔴 แบตต่ำ!"
                    },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        vehicle.isCharging || vehicle.socPct >= 35.0 -> p.success
                        vehicle.socPct >= 20.0 -> p.warning
                        else -> p.error
                    },
                    style = SplitTabNum,
                    maxLines = 1
                )
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val ringSize = minOf(maxWidth, maxHeight).coerceIn(60.dp, 108.dp)
                val targetSweep = ((vehicle.socPct.coerceIn(0.0, 100.0) / 100.0) * 360.0).toFloat()
                val animatedSweep by animateFloatAsState(targetValue = targetSweep, animationSpec = tween(420), label = "splitSoc")
                val ringColor = when {
                    vehicle.socPct < 20.0 -> p.error
                    vehicle.socPct < 35.0 -> p.warning
                    else -> p.success
                }
                Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = (size.minDimension * 0.1f).coerceIn(8f, 13f)
                        val inset = strokeW * 0.72f
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val tickOuter = (size.minDimension / 2f) - inset - strokeW * 0.85f
                        val tickInner = tickOuter - 3.5f
                        for (i in 0 until 12) {
                            val rad = Math.toRadians(-90.0 + i * 30.0)
                            drawLine(
                                p.outline.copy(alpha = 0.5f),
                                Offset(cx + tickInner * cos(rad).toFloat(), cy + tickInner * sin(rad).toFloat()),
                                Offset(cx + tickOuter * cos(rad).toFloat(), cy + tickOuter * sin(rad).toFloat()),
                                strokeWidth = 1.6f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawArc(p.track, -90f, 360f, false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                        drawArc(ringColor.copy(alpha = 0.22f), -90f, animatedSweep, false, topLeft, arcSize, style = Stroke(strokeW + 5f, cap = StrokeCap.Round))
                        drawArc(ringColor, -90f, animatedSweep, false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${vehicle.socPct.roundToInt()}",
                            fontSize = if (ringSize >= 84.dp) 21.sp else 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary,
                            style = SplitTabNum
                        )
                        Text("%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ringColor, modifier = Modifier.padding(bottom = 2.dp))
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("วิ่งได้", fontSize = 10.sp, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp))
                    Text("${vehicle.rangeKm}", fontSize = 18.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, style = SplitTabNum)
                    Text("กม.", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp))
                }
                Text(
                    "🌡️${String.format(Locale.US, "%.0f", vehicle.batteryTempC)}° • ⚡${String.format(Locale.US, "%.0f", vehicle.hvVoltage)}V • 🔋${String.format(Locale.US, "%.1f", vehicle.aux12v)}V",
                    fontSize = 8.8.sp,
                    color = p.textSecondary,
                    style = SplitTabNum,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right: Analog-Digital Speedometer
        Column(
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(p.surfaceLowest)
                .border(1.dp, p.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🚀 ความเร็วรถ", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textMuted, maxLines = 1)
                Text("🧭 ${headingFriendlyThai(headingDeg)}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = p.primary, maxLines = 1)
            }
            AnalogDigitalSpeedometerGauge(
                modifier = Modifier.fillMaxWidth().weight(1f),
                speedKmh = speedKmh,
                p = p
            )
        }
    }
}

@Composable
private fun SplitBlueprintTpmsCard(
    modifier: Modifier,
    vehicle: VehicleState,
    p: CockpitPalette,
    onCycleTpmsUnit: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.surfaceLowest)
            .border(1.dp, p.outline, RoundedCornerShape(14.dp))
            .clickable { onCycleTpmsUnit() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🚗 ตัวรถ & ลมยาง 4 ล้อ", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1)
            Text(
                "🔄 ${vehicle.tpmsUnit}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(p.surfaceHigh)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                SplitTpmsPod("🛞 หน้าซ้าย", vehicle.fl, vehicle.tpmsUnit, p, alignEnd = false)
                SplitTpmsPod("🛞 หลังซ้าย", vehicle.rl, vehicle.tpmsUnit, p, alignEnd = false)
            }
            Box(
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                StructuralChassisCanvas(
                    modifier = Modifier.fillMaxHeight(0.94f).aspectRatio(0.49f),
                    vehicle = vehicle,
                    p = p
                )
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.End
            ) {
                SplitTpmsPod("🛞 หน้าขวา", vehicle.fr, vehicle.tpmsUnit, p, alignEnd = true)
                SplitTpmsPod("🛞 หลังขวา", vehicle.rr, vehicle.tpmsUnit, p, alignEnd = true)
            }
        }
    }
}

@Composable
private fun SplitTpmsPod(
    label: String,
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
            .clip(RoundedCornerShape(10.dp))
            .background(if (isAlert) p.warningContainer.copy(alpha = 0.55f) else p.surfaceHigh)
            .border(1.dp, if (isAlert) p.warning else p.outline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatted, fontSize = 18.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = accent, style = SplitTabNum, maxLines = 1)
            Text(unit, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp))
        }
        Text("${tireHealthText(tire)} • 🌡️${tire.tempC}°C", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = if (isAlert) p.warning else p.textSecondary, style = SplitTabNum, maxLines = 1)
    }
}

@Composable
private fun SplitTripPairRow(
    modifier: Modifier,
    tripA: TripSlot,
    tripB: TripSlot,
    tripHistoryCount: Int,
    p: CockpitPalette,
    onResetTrip: (String) -> Unit,
    onSaveTrip: (String) -> Unit,
    onOpenTripHistory: () -> Unit
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SplitTripCard(Modifier.weight(1f).fillMaxHeight(), "🛣️ ทริป A", tripA, null, p, { onResetTrip("A") }, { onSaveTrip("A") }, null)
        SplitTripCard(Modifier.weight(1f).fillMaxHeight(), "🧭 ทริป B", tripB, tripHistoryCount, p, { onResetTrip("B") }, { onSaveTrip("B") }, onOpenTripHistory)
    }
}

@Composable
private fun SplitTripCard(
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
            .clip(RoundedCornerShape(12.dp))
            .background(p.surfaceHigh)
            .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = p.primary, maxLines = 1)
            if (historyCount != null && onOpenHistory != null) {
                Text(
                    "🕘 $historyCount",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.primary,
                    style = SplitTabNum,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(p.surface)
                        .clickable { onOpenHistory() }
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            } else {
                Text(
                    "⏱ ${formatDurationCompact(trip.durationSec)}",
                    fontSize = 9.sp,
                    color = p.textSecondary,
                    style = SplitTabNum,
                    maxLines = 1
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(String.format(Locale.US, "%.1f", trip.distanceKm), fontSize = 17.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary, style = SplitTabNum, maxLines = 1)
                Text("กม.", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, modifier = Modifier.padding(bottom = 1.dp))
            }
            Text(
                efficiencyBadgeText(trip.tripKwhPer100Km),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (trip.tripKwhPer100Km <= 14.5) p.success else if (trip.tripKwhPer100Km <= 18.0) p.primary else p.warning,
                maxLines = 1
            )
        }
        Text(
            "🔋 ${String.format(Locale.US, "%.1f", trip.effectiveSocPct)}% • ⚡ ${String.format(Locale.US, "%.1f", trip.effectiveEnergyKwh)} kWh" +
                if (trip.distanceKm >= 0.1) " • ${String.format(Locale.US, "%.1f", trip.tripKmPerKwh)} กม./kWh" else "",
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = p.primary,
            style = SplitTabNum,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(p.surface)
                    .border(1.dp, p.outline.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                    .clickable { onReset() },
                contentAlignment = Alignment.Center
            ) {
                Text("🔄 เริ่มใหม่", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(p.primary)
                    .clickable { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Text("💾 บันทึก", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.onPrimary, maxLines = 1)
            }
        }
    }
}
