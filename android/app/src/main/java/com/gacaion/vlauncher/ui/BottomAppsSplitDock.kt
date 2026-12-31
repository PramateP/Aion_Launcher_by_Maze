package com.gacaion.vlauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.InstalledAppInfo
import com.gacaion.vlauncher.model.SplitPresetItem

/**
 * Symmetrical Two-Zone Bottom Dock (50% | 50%) for the 14.6-inch RHD cockpit display:
 * - Left Zone (50%): Icon-Only Single Quick Apps (app names hidden on Home — zero clipping!).
 * - Right Zone (50%): Single-Row Dual-Icon Split-Screen Capsules (`[Left|Right] + [Ratio] + [Swap]`).
 */
@Composable
fun BottomAppsSplitDock(
    modifier: Modifier = Modifier,
    quickAppSlots: List<String>,
    splitPresets: List<SplitPresetItem>,
    installedApps: List<InstalledAppInfo>,
    selfLauncherApp: InstalledAppInfo? = null,
    onLaunchApp: (String) -> Unit,
    onClearQuickSlot: (Int) -> Unit,
    onPickQuickSlot: (Int) -> Unit,
    onOpenAppDrawer: () -> Unit,
    onLaunchSplit: (SplitPresetItem) -> Unit,
    onSwapSplit: (String) -> Unit,
    onSplitRatioChange: (String, Int) -> Unit,
    onOpenSplitManager: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val appsByPkg = installedApps.associateBy { it.packageName }
    val splitAppsByPkg = if (selfLauncherApp != null) {
        appsByPkg + (selfLauncherApp.packageName to selfLauncherApp)
    } else appsByPkg
    val slots = quickAppSlots.take(8).let {
        if (it.size < 8) it + List(8 - it.size) { "" } else it
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= 760.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleQuickAppsZone(
                    modifier = Modifier
                        .weight(0.50f)
                        .fillMaxHeight(),
                    slots = slots,
                    appsByPkg = appsByPkg,
                    p = p,
                    onLaunchApp = onLaunchApp,
                    onClearQuickSlot = onClearQuickSlot,
                    onPickQuickSlot = onPickQuickSlot,
                    onOpenAppDrawer = onOpenAppDrawer
                )
                SplitPresetsZone(
                    modifier = Modifier
                        .weight(0.50f)
                        .fillMaxHeight(),
                    splitPresets = splitPresets,
                    appsByPkg = splitAppsByPkg,
                    p = p,
                    onLaunchSplit = onLaunchSplit,
                    onSwapSplit = onSwapSplit,
                    onSplitRatioChange = onSplitRatioChange,
                    onOpenSplitManager = onOpenSplitManager
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SingleQuickAppsZone(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    slots = slots,
                    appsByPkg = appsByPkg,
                    p = p,
                    onLaunchApp = onLaunchApp,
                    onClearQuickSlot = onClearQuickSlot,
                    onPickQuickSlot = onPickQuickSlot,
                    onOpenAppDrawer = onOpenAppDrawer
                )
                SplitPresetsZone(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    splitPresets = splitPresets,
                    appsByPkg = splitAppsByPkg,
                    p = p,
                    onLaunchSplit = onLaunchSplit,
                    onSwapSplit = onSwapSplit,
                    onSplitRatioChange = onSplitRatioChange,
                    onOpenSplitManager = onOpenSplitManager
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SingleQuickAppsZone(
    modifier: Modifier,
    slots: List<String>,
    appsByPkg: Map<String, InstalledAppInfo>,
    p: CockpitPalette,
    onLaunchApp: (String) -> Unit,
    onClearQuickSlot: (Int) -> Unit,
    onPickQuickSlot: (Int) -> Unit,
    onOpenAppDrawer: () -> Unit
) {
    CockpitPanelSurface(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📱 แอปด่วน",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "กดค้างลบ • แตะ + เพิ่ม",
                    fontSize = 10.sp,
                    color = p.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // App Drawer Trigger (Icon-Only 56×56 squircle)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(p.controlShape)
                        .background(p.primaryContainer)
                        .border(1.dp, p.primary.copy(alpha = 0.55f), p.controlShape)
                        .clickable { onOpenAppDrawer() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Apps,
                        contentDescription = "แอปทั้งหมด",
                        tint = p.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // 8 Icon-Only Quick App Squircles (No labels on Home — clean & unclipped)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slots.forEachIndexed { idx, pkg ->
                        val app = if (pkg.isNotBlank()) appsByPkg[pkg] else null
                        val isEmpty = pkg.isBlank()
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(p.controlShape)
                                .background(if (isEmpty) p.surfaceLowest else p.surfaceHigh)
                                .border(
                                    width = 1.dp,
                                    color = if (isEmpty) p.primary.copy(alpha = 0.55f) else p.outline.copy(alpha = if (p.isNeon) 0.72f else 0.55f),
                                    shape = p.controlShape
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (isEmpty) onPickQuickSlot(idx) else onLaunchApp(pkg)
                                    },
                                    onLongClick = {
                                        if (!isEmpty) onClearQuickSlot(idx) else onPickQuickSlot(idx)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isEmpty) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "เพิ่มแอป",
                                    tint = p.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else if (app?.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Apps,
                                        contentDescription = pkg,
                                        tint = p.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPresetsZone(
    modifier: Modifier,
    splitPresets: List<SplitPresetItem>,
    appsByPkg: Map<String, InstalledAppInfo>,
    p: CockpitPalette,
    onLaunchSplit: (SplitPresetItem) -> Unit,
    onSwapSplit: (String) -> Unit,
    onSplitRatioChange: (String, Int) -> Unit,
    onOpenSplitManager: () -> Unit
) {
    CockpitPanelSurface(
        modifier = modifier,
        accentOverride = if (p.isNeon) p.accentSecondary else p.primary.copy(alpha = 0.75f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            p.primaryContainer.copy(alpha = 0.16f),
                            p.primaryContainer.copy(alpha = 0.06f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "◫ คู่แอปแบ่ง 2 จอ (Split)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "แตะเปิดคู่ • สลับฝั่ง/สัดส่วน",
                        fontSize = 10.sp,
                        color = p.textMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Single-Row Dual-Icon Split Capsules (zero 2-line stacking, zero bottom clipping)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        splitPresets.forEach { preset ->
                            val leftApp = appsByPkg[preset.leftPkg]
                            val rightApp = appsByPkg[preset.rightPkg]
                            val nextRatio = when (preset.leftPercent) {
                                50 -> 60
                                60 -> 40
                                else -> 50
                            }
                            Row(
                                modifier = Modifier
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(p.surfaceHigh)
                                    .border(1.dp, p.primary.copy(alpha = 0.38f), RoundedCornerShape(15.dp))
                                    .clickable { onLaunchSplit(preset) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Dual-Screen Icon Frame: [30.dp Left | 2.dp Cyan Bar | 30.dp Right]
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.surfaceLowest)
                                        .border(1.dp, p.outline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 7.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DockMiniAppIcon(leftApp, preset.leftName, p, 30.dp)
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(p.primary)
                                    )
                                    DockMiniAppIcon(rightApp, preset.rightName, p, 30.dp)
                                }

                                // Inline Ratio Chip (40.dp tall — easy RHD touch target, tabular-nums)
                                Box(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.primaryContainer)
                                        .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                        .padding(horizontal = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        preset.ratioLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = p.onPrimaryContainer,
                                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Inline Swap Button (40×40.dp)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.surface)
                                        .border(1.dp, p.outline, RoundedCornerShape(10.dp))
                                        .clickable { onSwapSplit(preset.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.SwapHoriz,
                                        contentDescription = "สลับซ้าย-ขวา",
                                        tint = p.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Trailing Add Pair Icon-Only Squircle
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 56.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(p.surfaceLowest)
                                .border(1.dp, p.primary.copy(alpha = 0.45f), RoundedCornerShape(15.dp))
                                .clickable { onOpenSplitManager() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "เพิ่มคู่แอป",
                                tint = p.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Manage Split Presets Icon-Only Button (Rightmost RHD side)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(p.primaryContainer)
                            .clickable { onOpenSplitManager() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ViewColumn,
                            contentDescription = "จัดการคู่แอป",
                            tint = p.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMiniAppIcon(
    app: InstalledAppInfo?,
    fallbackName: String,
    p: CockpitPalette,
    size: Dp
) {
    if (app?.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(7.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(7.dp))
                .background(p.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                fallbackName.take(1).uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary
            )
        }
    }
}
