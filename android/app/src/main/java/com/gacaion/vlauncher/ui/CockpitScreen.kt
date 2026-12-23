package com.gacaion.vlauncher.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.vector.ImageVector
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
    val maps by controller.maps.collectAsState()
    val splitPresets by controller.splitPresets.collectAsState()
    val quickAppSlots by controller.quickAppSlots.collectAsState()
    val installedApps by controller.installedApps.collectAsState()
    val vehicleBitmaps by controller.vehicleBitmaps.collectAsState()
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
                // Reserve safe bottom space so the vehicle's bottom HVAC bar never overlaps buttons
                bottom = maxOf(sysInsets.calculateBottomPadding(), bottomSafeDp.dp)
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 960.dp
            val isSplitPaneWidth = maxWidth < 760.dp
            val colGap = if (isCompactWidth) 6.dp else 8.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ==================== TOP BAR (RESPONSIVE, NO OVERLAP, NO GEAR INDICATOR) ====================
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
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT: Scrollable Time/Date + Compact System Status (never overlaps right group)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(clockTime, fontSize = if (isCompactWidth) 17.sp else 19.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary, maxLines = 1, softWrap = false)
                                if (!isSplitPaneWidth) {
                                    Text(clockDate, fontSize = 11.sp, color = p.textSecondary, maxLines = 1, softWrap = false)
                                }
                            }

                            VerticalDivider(modifier = Modifier.height(20.dp), color = p.outline)

                            // Network Status Pill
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

                            // GAC Cloud Login Pill
                            TopStatusPill(
                                dotColor = if (vehicle.isCloudConnected) p.success else p.warning,
                                text = if (vehicle.isCloudConnected) "GAC Cloud" else "GAC (Demo)",
                                bg = p.primaryContainer,
                                fg = p.onPrimaryContainer,
                                onClick = { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                            )

                            // Setup Wizard Pill
                            val grantedCount = wizardSteps.count { it.granted }
                            val allDone = wizardSteps.isNotEmpty() && grantedCount == wizardSteps.size
                            TopStatusPill(
                                dotColor = if (allDone) p.success else p.warning,
                                text = "WI $grantedCount/${wizardSteps.size}",
                                bg = if (allDone) p.successContainer else p.warningContainer,
                                fg = if (allDone) p.success else p.warning,
                                onClick = { controller.openDialog(ActiveDialog.SETUP_WIZARD) }
                            )

                            // Git App Updater Version Pill
                            TopStatusPill(
                                dotColor = if (updater.hasUpdate) p.success else p.primary,
                                text = "v${updater.currentVersion}" + if (updater.hasUpdate) " • อัปเดต!" else "",
                                bg = if (updater.hasUpdate) p.successContainer else p.surfaceHigh,
                                fg = if (updater.hasUpdate) p.success else p.textSecondary,
                                onClick = { controller.openDialog(ActiveDialog.GIT_UPDATER) }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // RIGHT: Vehicle Odometer & Consumption + Live Weather + Safe Inset + Theme Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Total Odometer & Average Consumption
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.fetchGacVehicleStatusNow() }
                                    .padding(horizontal = if (isCompactWidth) 8.dp else 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "🛣️ ${String.format(java.util.Locale.US, "%,d", vehicle.odometerKm)} กม.",
                                    fontSize = if (isCompactWidth) 10.5.sp else 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (!isSplitPaneWidth) {
                                    Text("•", fontSize = 10.sp, color = p.textMuted)
                                    Text(
                                        "⚡ ${String.format(java.util.Locale.US, "%.1f", vehicle.consumptionKwh100)} kWh/100กม.",
                                        fontSize = if (isCompactWidth) 10.5.sp else 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { controller.refreshWeatherNow() }
                                    .padding(horizontal = if (isCompactWidth) 8.dp else 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("${weather.emoji} ${weather.tempC}°C", fontSize = if (isCompactWidth) 11.sp else 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, softWrap = false)
                                if (!isSplitPaneWidth) {
                                    Text("💧 ${weather.rainProbPct}%", fontSize = 10.5.sp, color = p.primary, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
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

                            // Compact Bottom Safe Inset Cycle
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

                // ==================== MAIN BODY: RESPONSIVE 3-COLUMN OR SPLIT-PANE STACK ====================
                if (!isSplitPaneWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(colGap)
                    ) {
                        LeftMediaAppsColumn(
                            modifier = Modifier.weight(0.34f),
                            media = media,
                            splitPresets = splitPresets,
                            quickAppSlots = quickAppSlots,
                            installedApps = installedApps,
                            onMediaAction = controller::mediaControl,
                            onSelectMediaSource = controller::selectMediaSource,
                            onVolumeChange = controller::setVolumePercent,
                            onVolumeStep = controller::adjustVolume,
                            onOpenMediaApp = controller::openActiveMediaApp,
                            onOpenMediaPermission = { controller.triggerWizardStep("media") },
                            onLaunchSplit = controller::launchSplitPreset,
                            onSwapSplit = controller::swapSplitPreset,
                            onSplitRatioChange = controller::setSplitPresetRatio,
                            onOpenSplitManager = { controller.openDialog(ActiveDialog.SPLIT_MANAGER) },
                            onLaunchApp = controller::launchApp,
                            onClearQuickSlot = controller::clearQuickAppSlot,
                            onPickQuickSlot = controller::openQuickAppPickerForSlot,
                            onOpenAppDrawer = { controller.openDialog(ActiveDialog.APP_DRAWER) }
                        )

                        CenterMapsColumn(
                            modifier = Modifier.weight(0.34f),
                            maps = maps,
                            isOnline = network.online && network.transport != "none",
                            onSearchQueryChange = controller::updateMapSearchQuery,
                            onSearchPlaces = { q -> controller.searchPlacesInPane(q, autoStartFirst = false) },
                            onClearSearchResults = controller::clearMapSearchResults,
                            onStartRouteTo = controller::startInPaneNavigation,
                            onCancelRoute = controller::cancelInPaneNavigation,
                            onToggleVoiceMute = controller::toggleMapVoiceMuted,
                            onToggleEvPins = controller::toggleMapEvPins,
                            onToggleNorthUp = controller::toggleMapNorthUp,
                            onRecenter = controller::recenterMap,
                            onZoomStep = controller::sendMapZoom,
                            onUserPanned = controller::onMapUserPanned,
                            onLaunchMapsWindowed = controller::launchMapsWindowed,
                            onLaunchMapsSplit = controller::launchMapsSplitScreen,
                            onLaunchMapsFullscreen = controller::launchMapsFullscreen,
                            onReturnHome = controller::returnToLauncherHome,
                            onSetPreferWindowMode = controller::setPreferredMapsWindowMode,
                            onQuickShortcut = controller::navigateQuickShortcut,
                            onOpenHomeWorkConfig = { controller.openDialog(ActiveDialog.HOME_WORK_CONFIG) },
                            onToggleMockDrive = controller::toggleMockDrive
                        )

                        RightVehicleColumn(
                            modifier = Modifier.weight(0.32f),
                            vehicle = vehicle,
                            vehicleBitmaps = vehicleBitmaps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            onSelectColor = controller::selectVehicleColor,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onSyncNow = controller::fetchGacVehicleStatusNow
                        )
                    }
                } else {
                    // Split-Screen / narrow window adaptive vertical stack with bounded card heights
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
                                .height(450.dp),
                            media = media,
                            splitPresets = splitPresets,
                            quickAppSlots = quickAppSlots,
                            installedApps = installedApps,
                            onMediaAction = controller::mediaControl,
                            onSelectMediaSource = controller::selectMediaSource,
                            onVolumeChange = controller::setVolumePercent,
                            onVolumeStep = controller::adjustVolume,
                            onOpenMediaApp = controller::openActiveMediaApp,
                            onOpenMediaPermission = { controller.triggerWizardStep("media") },
                            onLaunchSplit = controller::launchSplitPreset,
                            onSwapSplit = controller::swapSplitPreset,
                            onSplitRatioChange = controller::setSplitPresetRatio,
                            onOpenSplitManager = { controller.openDialog(ActiveDialog.SPLIT_MANAGER) },
                            onLaunchApp = controller::launchApp,
                            onClearQuickSlot = controller::clearQuickAppSlot,
                            onPickQuickSlot = controller::openQuickAppPickerForSlot,
                            onOpenAppDrawer = { controller.openDialog(ActiveDialog.APP_DRAWER) }
                        )

                        CenterMapsColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            maps = maps,
                            isOnline = network.online && network.transport != "none",
                            onSearchQueryChange = controller::updateMapSearchQuery,
                            onSearchPlaces = { q -> controller.searchPlacesInPane(q, autoStartFirst = false) },
                            onClearSearchResults = controller::clearMapSearchResults,
                            onStartRouteTo = controller::startInPaneNavigation,
                            onCancelRoute = controller::cancelInPaneNavigation,
                            onToggleVoiceMute = controller::toggleMapVoiceMuted,
                            onToggleEvPins = controller::toggleMapEvPins,
                            onToggleNorthUp = controller::toggleMapNorthUp,
                            onRecenter = controller::recenterMap,
                            onZoomStep = controller::sendMapZoom,
                            onUserPanned = controller::onMapUserPanned,
                            onLaunchMapsWindowed = controller::launchMapsWindowed,
                            onLaunchMapsSplit = controller::launchMapsSplitScreen,
                            onLaunchMapsFullscreen = controller::launchMapsFullscreen,
                            onReturnHome = controller::returnToLauncherHome,
                            onSetPreferWindowMode = controller::setPreferredMapsWindowMode,
                            onQuickShortcut = controller::navigateQuickShortcut,
                            onOpenHomeWorkConfig = { controller.openDialog(ActiveDialog.HOME_WORK_CONFIG) },
                            onToggleMockDrive = controller::toggleMockDrive
                        )

                        RightVehicleColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(460.dp),
                            vehicle = vehicle,
                            vehicleBitmaps = vehicleBitmaps,
                            tripA = tripA,
                            tripB = tripB,
                            tripHistoryCount = tripHistory.size,
                            onSelectColor = controller::selectVehicleColor,
                            onCycleTpmsUnit = controller::cycleTpmsUnit,
                            onResetTrip = controller::resetTrip,
                            onSaveTrip = controller::saveTrip,
                            onOpenTripHistory = { controller.openDialog(ActiveDialog.TRIP_HISTORY) },
                            onSyncNow = controller::fetchGacVehicleStatusNow
                        )
                    }
                }
            }
        }

        // ==================== MODAL DIALOGS ====================
        CockpitDialogsHost(controller = controller)

        // ==================== TOAST BANNER ====================
        AnimatedVisibility(
            visible = toastMsg != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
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
            overflow = TextOverflow.Ellipsis
        )
    }
}
