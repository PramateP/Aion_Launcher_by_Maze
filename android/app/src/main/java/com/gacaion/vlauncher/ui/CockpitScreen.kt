package com.gacaion.vlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
fun CockpitScreen(
    controller: CockpitController,
    renderDialogs: Boolean = true
) {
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
    val selfLauncherApp by controller.selfLauncherApp.collectAsState()
    val tripA by controller.tripA.collectAsState()
    val tripB by controller.tripB.collectAsState()
    val tripHistory by controller.tripHistory.collectAsState()
    val tariff by controller.tariff.collectAsState()
    val toastMsg by controller.toastMessage.collectAsState()
    val dockVisible by controller.dockVisible.collectAsState()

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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 960.dp
            val isSplitPaneWidth = maxWidth < 760.dp
            val colGap = if (isCompactWidth) 8.dp else 10.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ==================== TOP BAR (48.dp, TABULAR NUMS) ====================
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = p.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT: Time/Date + Compact System Status
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    clockTime,
                                    fontSize = if (isCompactWidth) 18.sp else 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    clockDate,
                                    fontSize = if (isCompactWidth) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = p.textSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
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

                            val gacDot = when (vehicle.gacSessionState) {
                                "connected" -> p.success
                                "auth_expired" -> p.error
                                else -> p.warning
                            }
                            val gacText = when (vehicle.gacSessionState) {
                                "connected" -> "GAC Cloud"
                                "offline" -> "GAC (รอเน็ต)"
                                "auth_expired" -> "GAC ยืนยันใหม่!"
                                else -> "GAC (Demo)"
                            }
                            val gacBg = when (vehicle.gacSessionState) {
                                "auth_expired" -> p.errorContainer
                                "offline" -> p.warningContainer
                                else -> p.primaryContainer
                            }
                            val gacFg = when (vehicle.gacSessionState) {
                                "auth_expired" -> p.error
                                "offline" -> p.warning
                                else -> p.onPrimaryContainer
                            }
                            TopStatusPill(
                                dotColor = gacDot,
                                text = gacText,
                                bg = gacBg,
                                fg = gacFg,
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

                        // RIGHT: Live Weather + Hide/Show Shortcuts Toggle + Theme Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.refreshWeatherNow() }
                                    .padding(horizontal = if (isCompactWidth) 9.dp else 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "${weather.emoji} ${weather.tempC}°C",
                                    fontSize = if (isCompactWidth) 11.5.sp else 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (!isSplitPaneWidth) {
                                    Text(
                                        "💧 ${weather.rainProbPct}%",
                                        fontSize = 11.5.sp,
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
                                        fontSize = 11.sp,
                                        color = p.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Self Split-Screen: One-Tap Partner Picker (GAC Vehicle-Only Split Mode)
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.primaryContainer)
                                    .border(1.dp, p.primary, RoundedCornerShape(99.dp))
                                    .clickable { controller.openDialog(ActiveDialog.SELF_SPLIT_PICKER) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ViewColumn,
                                    contentDescription = "แบ่งจอข้อมูลรถ",
                                    tint = p.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    if (isCompactWidth) "แบ่งจอ" else "แบ่งจอข้อมูลรถ",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // System Tools: Quick Home, App Recovery & Backup/Restore
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .border(1.dp, p.outline, RoundedCornerShape(99.dp))
                                    .clickable { controller.openDialog(ActiveDialog.SYSTEM_TOOLS) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Build,
                                    contentDescription = "เครื่องมือกู้คืนและสำรองข้อมูล",
                                    tint = p.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (!isCompactWidth) {
                                    Text(
                                        "เครื่องมือ",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Hide / Show Bottom Shortcuts Dock Toggle
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (dockVisible) p.surfaceHigh else p.primaryContainer)
                                    .border(
                                        width = 1.dp,
                                        color = if (dockVisible) p.outline else p.primary,
                                        shape = RoundedCornerShape(99.dp)
                                    )
                                    .clickable { controller.toggleBottomDock() }
                                    .padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    if (dockVisible) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = if (dockVisible) "ซ่อนทางลัด" else "แสดงทางลัด",
                                    tint = if (dockVisible) p.textPrimary else p.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    if (dockVisible) "ซ่อนทางลัด" else "ทางลัด",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dockVisible) p.textPrimary else p.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(p.surfaceHigh)
                                    .clickable { controller.toggleTheme() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (p.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = "สลับธีม",
                                    tint = p.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // ==================== UPPER STAGE: SYMMETRICAL MEDIA (38%) + VEHICLE (62%) ====================
                if (!isSplitPaneWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(colGap)
                    ) {
                        LeftMediaAppsColumn(
                            modifier = Modifier.weight(0.38f),
                            media = media,
                            onMediaAction = controller::mediaControl,
                            onSelectMediaSource = controller::selectMediaSource,
                            onOpenMediaApp = controller::openActiveMediaApp,
                            onOpenMediaPermission = { controller.triggerWizardStep("media") }
                        )

                        RightVehicleColumn(
                            modifier = Modifier.weight(0.62f),
                            vehicle = vehicle,
                            gps = gps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            tariff = tariff,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onOpenTariffSettings = { controller.openDialog(ActiveDialog.TARIFF_SETTINGS) },
                            onSyncNow = controller::fetchGacVehicleStatusNow,
                            onOpenGacLogin = { controller.openDialog(ActiveDialog.GAC_LOGIN) }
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
                                .height(580.dp),
                            vehicle = vehicle,
                            gps = gps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            tariff = tariff,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onOpenTariffSettings = { controller.openDialog(ActiveDialog.TARIFF_SETTINGS) },
                            onSyncNow = controller::fetchGacVehicleStatusNow,
                            onOpenGacLogin = { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                        )
                    }
                }

                // ==================== COLLAPSIBLE BOTTOM DOCK (50% ICON-ONLY APPS | 50% SINGLE-ROW SPLIT) ====================
                AnimatedVisibility(
                    visible = dockVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    BottomAppsSplitDock(
                        quickAppSlots = quickAppSlots,
                        splitPresets = splitPresets,
                        installedApps = installedApps,
                        selfLauncherApp = selfLauncherApp,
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
        }

        // ==================== MODAL DIALOGS ====================
        if (renderDialogs) {
            CockpitDialogsHost(controller = controller)
        }

        // ==================== TOAST BANNER ====================
        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (dockVisible) 106.dp else 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xEE18232E),
                border = androidx.compose.foundation.BorderStroke(1.dp, p.primary)
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 13.sp,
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
            .padding(horizontal = 10.dp, vertical = 5.dp),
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
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
