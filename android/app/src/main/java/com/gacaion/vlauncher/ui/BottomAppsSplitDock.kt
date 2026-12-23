package com.gacaion.vlauncher.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.InstalledAppInfo
import com.gacaion.vlauncher.model.SplitPresetItem

/**
 * Full-width horizontal Bottom Dock combining:
 * - Left section: Quick Apps (tap to launch, long-press to clear back to `+`, tap `+` to pick app) + All Apps button
 * - Right section: Split-Screen Presets (launch pair, inline Swap left/right, 50/50 · 60/40 · 40/60 ratio, manage button)
 * Sits above the vehicle's bottom HVAC safe padding.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val slots = quickAppSlots.take(6).let {
        if (it.size < 6) it + List(6 - it.size) { "" } else it
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp),
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ==================== LEFT: QUICK APPS ====================
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // App Drawer Trigger Button
                Column(
                    modifier = Modifier
                        .size(width = 58.dp, height = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.primaryContainer)
                        .clickable { onOpenAppDrawer() }
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = "แอปทั้งหมด", tint = p.onPrimaryContainer, modifier = Modifier.size(22.dp))
                    Text(
                        "แอป",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // 6 Quick App Slots (horizontally scrollable on narrower screens)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEachIndexed { idx, pkg ->
                        val app = if (pkg.isNotBlank()) appsByPkg[pkg] else null
                        Column(
                            modifier = Modifier
                                .size(width = 68.dp, height = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (pkg.isBlank()) p.surfaceLowest else p.surfaceHigh)
                                .border(
                                    1.dp,
                                    if (pkg.isBlank()) p.outline.copy(alpha = 0.7f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (pkg.isBlank()) onPickQuickSlot(idx) else onLaunchApp(pkg)
                                    },
                                    onLongClick = {
                                        if (pkg.isNotBlank()) onClearQuickSlot(idx) else onPickQuickSlot(idx)
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (pkg.isBlank()) {
                                Icon(Icons.Rounded.Add, contentDescription = "เพิ่มแอป", tint = p.primary, modifier = Modifier.size(22.dp))
                                Text("เพิ่ม", fontSize = 9.sp, color = p.textMuted, maxLines = 1, softWrap = false)
                            } else {
                                if (app?.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(p.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    app?.label ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                                    fontSize = 8.5.sp,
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

            VerticalDivider(modifier = Modifier.height(44.dp), color = p.outline)

            // ==================== RIGHT: SPLIT-SCREEN PRESETS ====================
            Row(
                modifier = Modifier.weight(0.76f),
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
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { onLaunchSplit(preset) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                DockMiniAppIcon(leftApp, preset.leftName, p)
                                DockMiniAppIcon(rightApp, preset.rightName, p)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    preset.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 104.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        preset.ratioLabel,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(p.surface)
                                            .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(p.surface)
                                            .clickable { onSwapSplit(preset.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "สลับซ้าย-ขวา",
                                            tint = p.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Manage Split Presets Button
                Column(
                    modifier = Modifier
                        .size(width = 58.dp, height = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline, RoundedCornerShape(12.dp))
                        .clickable { onOpenSplitManager() }
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.ViewColumn, contentDescription = "จัดการคู่แอป", tint = p.primary, modifier = Modifier.size(20.dp))
                    Text(
                        "คู่แอป",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DockMiniAppIcon(app: InstalledAppInfo?, fallbackName: String, p: CockpitPalette) {
    if (app?.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(p.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                fallbackName.take(1).uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = p.primary
            )
        }
    }
}
