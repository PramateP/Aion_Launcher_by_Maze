package com.gacaion.vlauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LeftMediaAppsColumn(
    modifier: Modifier = Modifier,
    media: MediaState,
    splitPresets: List<SplitPresetItem>,
    quickAppSlots: List<String>,
    installedApps: List<InstalledAppInfo>,
    onMediaAction: (String) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Media Player Card (Spotify / YouTube Music via MediaSession + AudioManager)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(p.primaryContainer, p.surfaceHigh))
                            )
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
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = p.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = media.sourceName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!media.permissionGranted) {
                                Text(
                                    text = "เปิดสิทธิ์",
                                    fontSize = 10.sp,
                                    color = p.warning,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.warningContainer)
                                        .clickable { onOpenMediaPermission() }
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = media.title,
                            fontSize = 14.sp,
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
                    }

                    IconButton(
                        onClick = onOpenMediaApp,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                    ) {
                        Icon(
                            Icons.Rounded.OpenInFull,
                            contentDescription = "ขยายแอปสื่อ",
                            tint = p.textPrimary,
                            modifier = Modifier.size(16.dp)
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
                        Text(formatMs(media.positionMs), fontSize = 10.sp, color = p.textMuted)
                        Text(formatMs(media.durationMs), fontSize = 10.sp, color = p.textMuted)
                    }
                }

                // Transport Controls + Volume Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                    Spacer(modifier = Modifier.width(4.dp))

                    // Real AudioManager Volume Control
                    IconButton(
                        onClick = { onVolumeStep(-1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeDown, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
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
                    IconButton(
                        onClick = { onVolumeStep(1) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        "${media.volumePercent}%",
                        fontSize = 10.sp,
                        color = p.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(28.dp)
                    )
                }
            }
        }

        // 2. Split-Screen Presets Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "แบ่ง 2 หน้าจอ (Split-Screen)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                    Text(
                        "⚙️ จัดการ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.primaryContainer)
                            .clickable { onOpenSplitManager() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                splitPresets.take(3).forEach { preset ->
                    val leftApp = appsByPkg[preset.leftPkg]
                    val rightApp = appsByPkg[preset.rightPkg]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.surfaceHigh)
                            .clickable { onLaunchSplit(preset) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniAppDot(leftApp, preset.leftName, p)
                        MiniAppDot(rightApp, preset.rightName, p)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                preset.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${preset.leftName} + ${preset.rightName}",
                                fontSize = 9.5.sp,
                                color = p.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Quick Ratio Cycle Chip (50/50 -> 60/40 -> 40/60)
                        val nextRatio = when (preset.leftPercent) {
                            50 -> 60
                            60 -> 40
                            else -> 50
                        }
                        Text(
                            preset.ratioLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.surface)
                                .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                        // Swap Left <-> Right
                        Icon(
                            Icons.Rounded.SwapHoriz,
                            contentDescription = "สลับซ้าย-ขวา",
                            tint = p.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(p.surface)
                                .clickable { onSwapSplit(preset.id) }
                                .padding(3.dp)
                        )
                    }
                }
            }
        }

        // 3. Quick Apps Card (6 large 3x2 customizable slots)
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
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "แอปด่วน",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary
                        )
                        Text(
                            "(กดค้างลบ • แตะ + เพิ่ม)",
                            fontSize = 10.sp,
                            color = p.textMuted
                        )
                    }
                    Text(
                        "แอปทั้งหมด",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(p.surfaceHigh)
                            .clickable { onOpenAppDrawer() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                val slots = quickAppSlots.take(6).let {
                    if (it.size < 6) it + List(6 - it.size) { "" } else it
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (row in 0..1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0..2) {
                                val idx = row * 3 + col
                                val pkg = slots[idx]
                                val app = if (pkg.isNotBlank()) appsByPkg[pkg] else null
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (pkg.isBlank()) p.surfaceLowest else p.surfaceHigh)
                                        .border(
                                            1.dp,
                                            if (pkg.isBlank()) p.outline.copy(alpha = 0.7f) else Color.Transparent,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                if (pkg.isBlank()) onPickQuickSlot(idx) else onLaunchApp(pkg)
                                            },
                                            onLongClick = {
                                                if (pkg.isNotBlank()) onClearQuickSlot(idx) else onPickQuickSlot(idx)
                                            }
                                        )
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (pkg.isBlank()) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = "เพิ่มแอป",
                                                tint = p.primary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text("เพิ่มแอป", fontSize = 10.sp, color = p.textMuted)
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (app?.icon != null) {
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
                                                        contentDescription = null,
                                                        tint = p.primary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = app?.label ?: shortPkgName(pkg),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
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
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(p.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                fallbackName.take(1).uppercase(),
                fontSize = 11.sp,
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
