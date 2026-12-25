package com.gacaion.vlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.CockpitController
import com.gacaion.vlauncher.model.ActiveDialog

@Composable
fun CockpitScreen(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val clockTime by controller.clockTime.collectAsState()
    val clockDate by controller.clockDate.collectAsState()
    val weather by controller.weather.collectAsState()
    val network by controller.network.collectAsState()
    val vehicle by controller.vehicle.collectAsState()
    val wizardSteps by controller.wizardSteps.collectAsState()
    val updater by controller.updater.collectAsState()
    val media by controller.media.collectAsState()
    val gps by controller.gps.collectAsState()
    val splitPresets by controller.splitPresets.collectAsState()
    val quickAppSlots by controller.quickAppSlots.collectAsState()
    val installedApps by controller.installedApps.collectAsState()
    val tripA by controller.tripA.collectAsState()
    val tripB by controller.tripB.collectAsState()
    val tripHistory by controller.tripHistory.collectAsState()
    val toastMsg by controller.toastMessage.collectAsState()
    val bottomSafeDp by controller.bottomSafePaddingDp.collectAsState()

    val sysInsets = WindowInsets.systemBars.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .padding(
                start = sysInsets.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 10.dp,
                end = sysInsets.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) + 10.dp,
                top = sysInsets.calculateTopPadding() + 8.dp,
                // Reserve safe bottom space so the vehicle's bottom HVAC bar never overlaps the dock
                bottom = maxOf(sysInsets.calculateBottomPadding(), bottomSafeDp.dp)
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 960.dp
            val isSplitPaneWidth = maxWidth < 760.dp
            val colGap = if (isCompactWidth) 8.dp else 10.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // ==================== TOP BAR (46.dp, TABULAR NUMS) ====================
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = p.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT: Time/Date + Compact System Status
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    clockTime,
                                    fontSize = if (isCompactWidth) 17.sp else 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (!isSplitPaneWidth) {
                                    Text(clockDate, fontSize = 11.sp, color = p.textSecondary, maxLines = 1, softWrap = false)
                                }
                            }

                            VerticalDivider(modifier = Modifier.height(20.dp), color = p.outline)

                            val netLabel = when {
                                !network.online || network.transport == "none" -> "Offline"
                                network.transport == "wifi" -> network.networkName.ifBlank { "Wi-Fi" }
                                network.transport == "cellular" -> network.cellularGen.ifBlank { "4G/5G" }
                                else -> "Online"
                            }
                            TopStatusPill(
                                dotColor = if (network.online && network.transport != "none") p.success else p.error,
                                text = netLabel,
                                bg = p.surfaceHigh,
                                fg = p.textPrimary,
                                onClick = { controller.openDialog(ActiveDialog.NETWORK_SWITCHER) }
                            )

                            TopStatusPill(
                                dotColor = if (vehicle.isCloudConnected) p.success else p.warning,
                                text = if (vehicle.isCloudConnected) "GAC Cloud" else "GAC (Demo)",
                                bg = p.primaryContainer,
                                fg = p.onPrimaryContainer,
                                onClick = { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                            )

                            val grantedCount = wizardSteps.count { it.granted }
                            val allDone = wizardSteps.isNotEmpty() && grantedCount == wizardSteps.size
                            TopStatusPill(
                                dotColor = if (allDone) p.success else p.warning,
                                text = "WI $grantedCount/${wizardSteps.size}",
                                bg = if (allDone) p.successContainer else p.warningContainer,
                                fg = if (allDone) p.success else p.warning,
                                onClick = { controller.openDialog(ActiveDialog.SETUP_WIZARD) }
                            )

                            TopStatusPill(
                                dotColor = if (updater.hasUpdate) p.success else p.primary,
                                text = "v${updater.currentVersion}" + if (updater.hasUpdate) " • อัปเดต!" else "",
                                bg = if (updater.hasUpdate) p.successContainer else p.surfaceHigh,
                                fg = if (updater.hasUpdate) p.success else p.textSecondary,
                                onClick = { controller.openDialog(ActiveDialog.GIT_UPDATER) }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // RIGHT: Live Weather + HVAC Safe Margin + Theme Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.refreshWeatherNow() }
                                    .padding(horizontal = if (isCompactWidth) 8.dp else 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "${weather.emoji} ${weather.tempC}°C",
                                    fontSize = if (isCompactWidth) 11.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (!isSplitPaneWidth) {
                                    Text(
                                        "💧 ${weather.rainProbPct}%",
                                        fontSize = 10.5.sp,
                                        color = p.primary,
                                        fontWeight = FontWeight.Medium,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (!isCompactWidth) {
                                    Text(
                                        "พรุ่งนี้ ${weather.tomorrowMinC}–${weather.tomorrowMaxC}°C",
                                        fontSize = 10.sp,
                                        color = p.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Text(
                                "${bottomSafeDp}dp",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.textSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.cycleBottomSafePadding() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(p.surfaceHigh)
                                    .clickable { controller.toggleTheme() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (p.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = "สลับธีม",
                                    tint = p.textPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // ==================== UPPER STAGE: EXPANDED MEDIA (36%) + VEHICLE SHOWROOM (64%) ====================
                if (!isSplitPaneWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(colGap)
                    ) {
                        LeftMediaAppsColumn(
                            modifier = Modifier.weight(0.36f),
                            media = media,
                            onMediaAction = controller::mediaControl,
                            onSelectMediaSource = controller::selectMediaSource,
                            onOpenMediaApp = controller::openActiveMediaApp,
                            onOpenMediaPermission = { controller.triggerWizardStep("media") }
                        )

                        RightVehicleColumn(
                            modifier = Modifier.weight(0.64f),
                            vehicle = vehicle,
                            gps = gps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onSyncNow = controller::fetchGacVehicleStatusNow,
                            onToggleMockDrive = controller::toggleMockDrive
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LeftMediaAppsColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            media = media,
                            onMediaAction = controller::mediaControl,
                            onSelectMediaSource = controller::selectMediaSource,
                            onOpenMediaApp = controller::openActiveMediaApp,
                            onOpenMediaPermission = { controller.triggerWizardStep("media") }
                        )

                        RightVehicleColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(540.dp),
                            vehicle = vehicle,
                            gps = gps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onSyncNow = controller::fetchGacVehicleStatusNow,
                            onToggleMockDrive = controller::toggleMockDrive
                        )
                    }
                }

                // ==================== BOTTOM DOCK: QUICK APPS + SPLIT-SCREEN PRESETS ====================
                BottomAppsSplitDock(
                    quickAppSlots = quickAppSlots,
                    splitPresets = splitPresets,
                    installedApps = installedApps,
                    onLaunchApp = controller::launchApp,
                    onClearQuickSlot = controller::clearQuickAppSlot,
                    onPickQuickSlot = controller::openQuickAppPickerForSlot,
                    onOpenAppDrawer = { controller.openDialog(ActiveDialog.APP_DRAWER) },
                    onLaunchSplit = controller::launchSplitPreset,
                    onSwapSplit = controller::swapSplitPreset,
                    onSplitRatioChange = controller::setSplitPresetRatio,
                    onOpenSplitManager = { controller.openDialog(ActiveDialog.SPLIT_MANAGER) }
                )
            }
        }

        // ==================== MODAL DIALOGS ====================
        CockpitDialogsHost(controller = controller)

        // ==================== TOAST BANNER ====================
        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xEE18232E),
                border = androidx.compose.foundation.BorderStroke(1.dp, p.primary)
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun TopStatusPill(
    dotColor: Color,
    text: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
