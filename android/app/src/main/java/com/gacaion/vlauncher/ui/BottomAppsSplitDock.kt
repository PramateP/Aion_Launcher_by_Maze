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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.InstalledAppInfo
import com.gacaion.vlauncher.model.SplitPresetItem

/**
 * Two-Zone Bottom Dock for the 14.6-inch RHD cockpit display:
 * - Left Zone (~52%): Single Quick Apps (neutral dark card, vertical squircle single-icon tiles, 8 slots)
 * - Right Zone (~48%): Split-Screen Presets (cyan-tinted card, wide dual-icon capsules with divider bar,
 *   ratio toggle chip, and left/right swap button)
 * Wraps cleanly into two stacked cards when window width < 760.dp.
 */
@Composable
fun BottomAppsSplitDock(
    modifier: Modifier = Modifier,
    quickAppSlots: List<String>,
    splitPresets: List<SplitPresetItem>,
    installedApps: List<InstalledAppInfo>,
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
    val slots = quickAppSlots.take(8).let {
        if (it.size < 8) it + List(8 - it.size) { "" } else it
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= 760.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleQuickAppsZone(
                    modifier = Modifier
                        .weight(0.52f)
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
                        .weight(0.48f)
                        .fillMaxHeight(),
                    splitPresets = splitPresets,
                    appsByPkg = appsByPkg,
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
                    appsByPkg = appsByPkg,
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📱 แอปด่วนเดี่ยว",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "กดค้างลบ • แตะ + เพิ่ม",
                    fontSize = 8.5.sp,
                    color = p.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // App Drawer Trigger Button
                Column(
                    modifier = Modifier
                        .size(width = 66.dp, height = 60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.primaryContainer)
                        .clickable { onOpenAppDrawer() }
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.Apps,
                        contentDescription = "แอปทั้งหมด",
                        tint = p.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        "ทั้งหมด",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // 8 Single Quick App Vertical Squircle Tiles (Horizontally Scrollable)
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
                        Column(
                            modifier = Modifier
                                .size(width = 72.dp, height = 60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isEmpty) p.surfaceLowest else p.surfaceHigh)
                                .border(
                                    width = 1.dp,
                                    color = if (isEmpty) p.primary.copy(alpha = 0.45f) else p.outline.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (isEmpty) onPickQuickSlot(idx) else onLaunchApp(pkg)
                                    },
                                    onLongClick = {
                                        if (!isEmpty) onClearQuickSlot(idx) else onPickQuickSlot(idx)
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                        ) {
                            if (isEmpty) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "เพิ่มแอป",
                                    tint = p.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    "เพิ่มแอป",
                                    fontSize = 9.sp,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                if (app?.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(p.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Apps,
                                            null,
                                            tint = p.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    app?.label ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = BorderStroke(1.2.dp, p.primary.copy(alpha = 0.5f))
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
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "◫ คู่แอปแบ่ง 2 จอ (Split)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        "แตะเปิดคู่ • สลับฝั่ง/สัดส่วน",
                        fontSize = 8.5.sp,
                        color = p.textMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Horizontally Scrollable Wide Dual-Icon Split Capsules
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
                                    .height(60.dp)
                                    .widthIn(min = 178.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(p.surfaceHigh)
                                    .border(1.dp, p.primary.copy(alpha = 0.36f), RoundedCornerShape(15.dp))
                                    .clickable { onLaunchSplit(preset) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Dual-Screen Icon Frame: [Left Icon | Cyan Divider | Right Icon]
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.surfaceLowest)
                                        .border(1.dp, p.outline, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    DockMiniAppIcon(leftApp, preset.leftName, p, 24.dp)
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(p.primary)
                                    )
                                    DockMiniAppIcon(rightApp, preset.rightName, p, 24.dp)
                                }

                                // Title + Tactile Ratio & Swap Controls
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        preset.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 116.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(24.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(p.primaryContainer)
                                                .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                preset.ratioLabel,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = p.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(width = 30.dp, height = 24.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(p.surface)
                                                .border(1.dp, p.outline, RoundedCornerShape(7.dp))
                                                .clickable { onSwapSplit(preset.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.SwapHoriz,
                                                contentDescription = "สลับซ้าย-ขวา",
                                                tint = p.textPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Trailing Add Pair Shortcut
                        Row(
                            modifier = Modifier
                                .height(60.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(p.surfaceLowest)
                                .border(1.dp, p.primary.copy(alpha = 0.4f), RoundedCornerShape(15.dp))
                                .clickable { onOpenSplitManager() }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "เพิ่มคู่แอป",
                                tint = p.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                "เพิ่มคู่",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Manage Split Presets Button (Rightmost RHD side)
                    Column(
                        modifier = Modifier
                            .size(width = 64.dp, height = 60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.primaryContainer)
                            .clickable { onOpenSplitManager() }
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.ViewColumn,
                            contentDescription = "จัดการคู่แอป",
                            tint = p.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            "จัดการ",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false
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
                .clip(RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp))
                .background(p.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                fallbackName.take(1).uppercase(),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary
            )
        }
    }
}
