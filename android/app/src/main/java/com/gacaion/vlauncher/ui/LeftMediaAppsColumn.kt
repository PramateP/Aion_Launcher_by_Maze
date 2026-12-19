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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.InstalledAppInfo
import com.gacaion.vlauncher.model.MediaState
import com.gacaion.vlauncher.model.SplitPresetItem

/**
 * Left Column (34% width):
 * 1. Media Player Card with Media Source Switcher chips (Spotify / YT Music / YouTube / active sessions)
 * 2. Compact 3-Column Horizontal Split-Screen Presets Row (frees vertical room for Quick Apps!)
 * 3. Proportional 3x2 Quick Apps Grid with `+ เพิ่ม` and `แอปทั้งหมด` header buttons
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LeftMediaAppsColumn(
    modifier: Modifier = Modifier,
    media: MediaState,
    splitPresets: List<SplitPresetItem>,
    quickAppSlots: List<String>,
    installedApps: List<InstalledAppInfo>,
    onMediaAction: (String) -> Unit,
    onSelectMediaSource: (String, Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onVolumeStep: (Int) -> Unit,
    onOpenMediaApp: () -> Unit,
    onOpenMediaPermission: () -> Unit,
    onLaunchSplit: (SplitPresetItem) -> Unit,
    onSwapSplit: (String) -> Unit,
    onSplitRatioChange: (String, Int) -> Unit,
    onOpenSplitManager: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onClearQuickSlot: (Int) -> Unit,
    onPickQuickSlot: (Int) -> Unit,
    onOpenAppDrawer: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val appsByPkg = installedApps.associateBy { it.packageName }

    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Media Player Card (Source Switcher + Metadata + Transport + Volume)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Media Source Switcher Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        media.sources.forEach { src ->
                            val bg = if (src.selected) p.primaryContainer else p.surfaceHigh
                            val fg = if (src.selected) p.onPrimaryContainer else p.textSecondary
                            Row(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(bg)
                                    .border(
                                        width = if (src.selected) 1.dp else 0.dp,
                                        color = if (src.selected) p.primary else Color.Transparent,
                                        shape = RoundedCornerShape(99.dp)
                                    )
                                    .combinedClickable(
                                        onClick = { onSelectMediaSource(src.packageName, false) },
                                        onLongClick = { onSelectMediaSource(src.packageName, true) }
                                    )
                                    .padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (src.hasActiveSession) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(p.success)
                                    )
                                }
                                Text(
                                    text = src.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (src.selected) FontWeight.Bold else FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (!media.permissionGranted) {
                        Text(
                            text = "เปิดสิทธิ์",
                            fontSize = 9.5.sp,
                            color = p.warning,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(p.warningContainer)
                                .clickable { onOpenMediaPermission() }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                            .clickable { onOpenMediaApp() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.OpenInFull,
                            contentDescription = "ขยายแอปสื่อ",
                            tint = p.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Artwork + Track Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(p.primaryContainer, p.surfaceHigh)))
                            .clickable { onOpenMediaApp() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (media.artwork != null) {
                            Image(
                                bitmap = media.artwork,
                                contentDescription = media.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.MusicNote, null, tint = p.primary, modifier = Modifier.size(26.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = media.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.artist,
                            fontSize = 11.sp,
                            color = p.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.sourceName,
                            fontSize = 9.sp,
                            color = p.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Progress bar + timestamps
                val progress = if (media.durationMs > 0L) {
                    (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = p.primary,
                        trackColor = p.track
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatMs(media.positionMs), fontSize = 9.5.sp, color = p.textMuted)
                        Text(formatMs(media.durationMs), fontSize = 9.5.sp, color = p.textMuted)
                    }
                }

                // Transport Controls + Volume Slider (well-proportioned touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    IconButton(
                        onClick = { onMediaAction("prev") },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = p.textPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { onMediaAction("toggle") },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(p.primary)
                    ) {
                        Icon(
                            if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = p.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = { onMediaAction("next") },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                    ) {
                        Icon(Icons.Rounded.SkipNext, null, tint = p.textPrimary, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    IconButton(onClick = { onVolumeStep(-1) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.VolumeDown, null, tint = p.textSecondary, modifier = Modifier.size(17.dp))
                    }
                    Slider(
                        value = media.volumePercent.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..100f,
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = p.primary,
                            activeTrackColor = p.primary,
                            inactiveTrackColor = p.track
                        )
                    )
                    IconButton(onClick = { onVolumeStep(1) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = p.textSecondary, modifier = Modifier.size(17.dp))
                    }
                    Text(
                        "${media.volumePercent}%",
                        fontSize = 9.5.sp,
                        color = p.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(27.dp)
                    )
                }
            }
        }

        // 2. Compact 3-Column Horizontal Split-Screen Presets Card (leaves plenty of room for Quick Apps!)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "แบ่ง 2 หน้าจอ",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                    Text(
                        "⚙️ จัดการ",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.primaryContainer)
                            .clickable { onOpenSplitManager() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    splitPresets.take(3).forEach { preset ->
                        val leftApp = appsByPkg[preset.leftPkg]
                        val rightApp = appsByPkg[preset.rightPkg]
                        val nextRatio = when (preset.leftPercent) {
                            50 -> 60
                            60 -> 40
                            else -> 50
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceHigh)
                                .clickable { onLaunchSplit(preset) }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    MiniAppDot(leftApp, preset.leftName, p)
                                    MiniAppDot(rightApp, preset.rightName, p)
                                }
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "สลับซ้าย-ขวา",
                                    tint = p.textSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(p.surface)
                                        .clickable { onSwapSplit(preset.id) }
                                        .padding(2.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    preset.label,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    preset.ratioLabel,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(p.surface)
                                        .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Apps Card (6 proportional 3x2 customizable tiles that never clip!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "แอปด่วน",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary
                        )
                        Text(
                            "(กดค้างลบ)",
                            fontSize = 9.5.sp,
                            color = p.textMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "+ เพิ่ม",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.onPrimaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.primaryContainer)
                                .clickable {
                                    val emptyIdx = quickAppSlots.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 }
                                    onPickQuickSlot(emptyIdx)
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        Text(
                            "แอปทั้งหมด",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.surfaceHigh)
                                .clickable { onOpenAppDrawer() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                val slots = quickAppSlots.take(6).let {
                    if (it.size < 6) it + List(6 - it.size) { "" } else it
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            for (col in 0..2) {
                                val idx = row * 3 + col
                                val pkg = slots[idx]
                                val app = if (pkg.isNotBlank()) appsByPkg[pkg] else null
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 44.dp)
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
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (pkg.isBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "เพิ่มแอป", tint = p.primary, modifier = Modifier.size(18.dp))
                                            Text("เพิ่ม", fontSize = 10.5.sp, color = p.textMuted, fontWeight = FontWeight.Medium)
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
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
                                                    Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Text(
                                                text = app?.label ?: shortPkgName(pkg),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = p.textPrimary,
                                                maxLines = 2,
                                                lineHeight = 12.sp,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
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
    }
}

@Composable
private fun MiniAppDot(app: InstalledAppInfo?, fallbackName: String, p: CockpitPalette) {
    if (app?.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(5.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(5.dp))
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

private fun shortPkgName(pkg: String): String =
    pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}
