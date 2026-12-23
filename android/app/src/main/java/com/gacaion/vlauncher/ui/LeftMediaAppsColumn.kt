package com.gacaion.vlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.InstalledAppInfo
import com.gacaion.vlauncher.model.MediaState
import com.gacaion.vlauncher.model.SplitPresetItem
import kotlin.math.roundToInt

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

    BoxWithConstraints(modifier = modifier.fillMaxHeight()) {
        val colW = maxWidth
        val colH = maxHeight
        val isNarrow = colW < 285.dp
        val isShort = colH < 500.dp
        val cardGap = if (isShort) 6.dp else 8.dp
        val artSize = if (isShort) 42.dp else 48.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(cardGap)
        ) {
            // 1. Media Player Card (Source Switcher + Metadata + Non-Overlapping 2-Row Controls)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = p.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isShort) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isShort) 5.dp else 7.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            media.sources.forEach { src ->
                                val bg = if (src.selected) p.primaryContainer else p.surfaceHigh
                                val fg = if (src.selected) p.onPrimaryContainer else p.textSecondary
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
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
                                        maxLines = 1,
                                        softWrap = false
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
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.warningContainer)
                                    .clickable { onOpenMediaPermission() }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, CircleShape)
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
                                .size(artSize)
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
                                Icon(Icons.Rounded.MusicNote, null, tint = p.primary, modifier = Modifier.size(24.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = media.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.artist,
                                fontSize = 10.5.sp,
                                color = p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = media.sourceName,
                                    fontSize = 9.sp,
                                    color = p.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (media.volumeMode == "software_dsp") {
                                    Text(
                                        text = "DSP",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = p.onPrimaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(p.primaryContainer)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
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

                    // Row 1: Dedicated Transport Controls Bar (explicit Box hitboxes — ZERO overlap)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(12.dp))
                                .clickable { onMediaAction("prev") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า", tint = p.textPrimary, modifier = Modifier.size(21.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 60.dp, height = 38.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.primary)
                                .clickable { onMediaAction("toggle") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (media.playing) "หยุด" else "เล่น",
                                tint = p.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(12.dp))
                                .clickable { onMediaAction("next") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป", tint = p.textPrimary, modifier = Modifier.size(21.dp))
                        }
                    }

                    // Row 2: Dedicated Tactile Volume Bar (clamped thumb + explicit Vol− / Vol+ boxes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(10.dp))
                                .clickable { onVolumeStep(-1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeDown,
                                contentDescription = "ลดเสียง",
                                tint = p.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        ResponsiveVolumeTrack(
                            valuePercent = media.volumePercent,
                            onValueChange = onVolumeChange,
                            p = p,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(10.dp))
                                .clickable { onVolumeStep(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "เพิ่มเสียง",
                                tint = p.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Text(
                            text = "${media.volumePercent}%",
                            fontSize = 10.5.sp,
                            color = if (media.volumeMode == "software_dsp") p.primary else p.textSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(min = 36.dp)
                        )
                    }
                }
            }

            // 2. Responsive Split-Screen Presets Card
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "แบ่ง 2 หน้าจอ",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "⚙️ จัดการ",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.primaryContainer)
                                .clickable { onOpenSplitManager() }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    val splitRowMod = if (isNarrow) {
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    Row(
                        modifier = splitRowMod,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        splitPresets.take(3).forEach { preset ->
                            val leftApp = appsByPkg[preset.leftPkg]
                            val rightApp = appsByPkg[preset.rightPkg]
                            val nextRatio = when (preset.leftPercent) {
                                50 -> 60
                                60 -> 40
                                else -> 50
                            }
                            val cardMod = if (isNarrow) {
                                Modifier.width(108.dp)
                            } else {
                                Modifier.weight(1f)
                            }
                            Column(
                                modifier = cardMod
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { onLaunchSplit(preset) }
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MiniAppDot(leftApp, preset.leftName, p)
                                        MiniAppDot(rightApp, preset.rightName, p)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(p.surface)
                                            .clickable { onSwapSplit(preset.id) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "สลับซ้าย-ขวา",
                                            tint = p.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(p.surface)
                                            .clickable { onSplitRatioChange(preset.id, nextRatio) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Quick Apps Card (6 responsive 3x2 customizable tiles that switch vertical/horizontal cleanly)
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "แอปด่วน",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (!isNarrow) {
                                Text(
                                    "(กดค้างลบ)",
                                    fontSize = 9.sp,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.primaryContainer)
                                    .clickable {
                                        val emptyIdx = quickAppSlots.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 }
                                        onPickQuickSlot(emptyIdx)
                                    }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "+ เพิ่ม",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.surfaceHigh)
                                    .clickable { onOpenAppDrawer() }
                                    .padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "แอปทั้งหมด",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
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
                                    BoxWithConstraints(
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
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val tileCompact = maxWidth < 96.dp
                                        if (pkg.isBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "เพิ่มแอป", tint = p.primary, modifier = Modifier.size(17.dp))
                                                Text("เพิ่ม", fontSize = 10.sp, color = p.textMuted, fontWeight = FontWeight.Medium, maxLines = 1)
                                            }
                                        } else if (tileCompact) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (app?.icon != null) {
                                                    Image(
                                                        bitmap = app.icon,
                                                        contentDescription = app.label,
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(p.primaryContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                Text(
                                                    text = app?.label ?: shortPkgName(pkg),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = p.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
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
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(p.primaryContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(17.dp))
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
}

/**
 * Custom clamped-thumb volume bar whose interactive area and visual thumb stay strictly inside its
 * own box bounds — never overlapping adjacent Vol− / Vol+ buttons at 0% or 100%.
 */
@Composable
private fun ResponsiveVolumeTrack(
    valuePercent: Int,
    onValueChange: (Int) -> Unit,
    p: CockpitPalette,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    val frac = (valuePercent.coerceIn(0, 100) / 100f)

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val pct = ((offset.x / w).coerceIn(0f, 1f) * 100f).roundToInt()
                    latestOnChange(pct)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val pct = ((change.position.x / w).coerceIn(0f, 1f) * 100f).roundToInt()
                    latestOnChange(pct)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val thumbRadius = 8.dp.toPx()
            val trackHeight = 8.dp.toPx()
            val cy = size.height / 2f
            val minX = thumbRadius
            val maxX = (size.width - thumbRadius).coerceAtLeast(minX)
            val usableW = (maxX - minX).coerceAtLeast(1f)
            val thumbX = minX + usableW * frac

            // Inactive background track
            drawRoundRect(
                color = p.track,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            // Active fill track
            drawRoundRect(
                color = p.primary,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(thumbX.coerceAtLeast(trackHeight), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            // Subtle outer halo + thumb clamped strictly within [thumbRadius, width - thumbRadius]
            drawCircle(
                color = p.primary.copy(alpha = 0.25f),
                radius = thumbRadius + 2.dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = p.primary,
                radius = thumbRadius,
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = p.onPrimary,
                radius = thumbRadius * 0.42f,
                center = Offset(thumbX, cy)
            )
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
