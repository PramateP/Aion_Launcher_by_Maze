package com.gacaion.vlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val activeDialog by controller.activeDialog.collectAsState()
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
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ==================== TOP BAR (NO GEAR INDICATOR) ====================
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
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // LEFT: Time/Date + Compact System Status (Network, GAC, WI, Git Updater)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(clockTime, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                            Text(clockDate, fontSize = 11.sp, color = p.textSecondary)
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

                    // RIGHT: Live Weather (Temp, Rain %, Tomorrow Range) + Theme Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.surfaceHigh)
                                .clickable { controller.refreshWeatherNow() }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("${weather.emoji} ${weather.tempC}°C", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("💧 ฝน ${weather.rainProbPct}%", fontSize = 11.sp, color = p.primary, fontWeight = FontWeight.Medium)
                            Text(
                                "พรุ่งนี้ ${weather.tomorrowMinC}–${weather.tomorrowMaxC}°C",
                                fontSize = 11.sp,
                                color = p.textSecondary
                            )
                        }

                        IconButton(
                            onClick = { controller.toggleTheme() },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceHigh)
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

            // ==================== MAIN BODY: VERTICAL QUICK RAIL + 3 COLUMNS (RHD) ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Far-Left Vertical Quick Rail (Home, App Drawer, + Add App, Accessibility Shortcut)
                Surface(
                    modifier = Modifier
                        .width(64.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.railBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RailButton(
                            icon = Icons.Rounded.Home,
                            label = "หน้าแรก",
                            active = activeDialog == ActiveDialog.NONE,
                            onClick = { controller.closeDialogs() }
                        )
                        RailButton(
                            icon = Icons.Rounded.Apps,
                            label = "แอป",
                            active = activeDialog == ActiveDialog.APP_DRAWER,
                            onClick = { controller.openDialog(ActiveDialog.APP_DRAWER) }
                        )
                        RailButton(
                            icon = Icons.Rounded.AddBox,
                            label = "เพิ่มแอป",
                            active = activeDialog == ActiveDialog.QUICK_APP_PICKER,
                            onClick = { controller.openQuickAppPickerForSlot(null) }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        RailButton(
                            icon = Icons.Rounded.AccessibilityNew,
                            label = "ทางลัด",
                            active = false,
                            onClick = { controller.triggerAccessibilityShortcut() }
                        )
                        RailButton(
                            icon = Icons.Rounded.Height,
                            label = "${bottomSafeDp}dp",
                            active = false,
                            onClick = { controller.cycleBottomSafePadding() }
                        )
                    }
                }

                // LEFT COLUMN (~34%): Media Player + Split-Screen Presets + Quick Apps
                LeftMediaAppsColumn(
                    modifier = Modifier.weight(0.34f),
                    media = media,
                    splitPresets = splitPresets,
                    quickAppSlots = quickAppSlots,
                    installedApps = installedApps,
                    onMediaAction = controller::mediaControl,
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

                // CENTER COLUMN (~33%): Real Google Maps Navigation
                CenterMapsColumn(
                    modifier = Modifier.weight(0.33f),
                    maps = maps,
                    isOnline = network.online && network.transport != "none",
                    onSearchQueryChange = controller::updateMapSearchQuery,
                    onLaunchMapsWindowed = controller::launchMapsWindowed,
                    onLaunchMapsFullscreen = controller::launchMapsFullscreen,
                    onQuickShortcut = controller::navigateQuickShortcut,
                    onOpenHomeWorkConfig = { controller.openDialog(ActiveDialog.HOME_WORK_CONFIG) },
                    onToggleMockDrive = controller::toggleMockDrive
                )

                // RIGHT COLUMN (~33%): Consolidated AION V Status (RHD Driver Side)
                RightVehicleColumn(
                    modifier = Modifier.weight(0.33f),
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

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val p = LocalCockpitPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) p.primaryContainer else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) p.primary else p.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            label,
            fontSize = 9.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) p.onPrimaryContainer else p.textMuted,
            maxLines = 1
        )
    }
}
