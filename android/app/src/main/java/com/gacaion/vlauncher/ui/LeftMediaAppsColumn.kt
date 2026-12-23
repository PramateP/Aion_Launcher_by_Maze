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
import com.gacaion.vlauncher.model.MediaState
import kotlin.math.roundToInt

/**
 * Expanded Full-Height Media Player Column (~36% width on 14.6-inch landscape cockpit).
 * Quick Apps and Split-Screen Presets have moved down into [BottomAppsSplitDock].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LeftMediaAppsColumn(
    modifier: Modifier = Modifier,
    media: MediaState,
    onMediaAction: (String) -> Unit,
    onSelectMediaSource: (String, Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onVolumeStep: (Int) -> Unit,
    onOpenMediaApp: () -> Unit,
    onOpenMediaPermission: () -> Unit
) {
    val p = LocalCockpitPalette.current

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val colW = maxWidth
            val colH = maxHeight
            val heroLayout = colH >= 310.dp
            val artSize = minOf(colW * 0.54f, colH * 0.42f).coerceIn(84.dp, 178.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Media Source Switcher Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .height(30.dp)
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
                                    .padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                    fontSize = 10.5.sp,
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
                            fontSize = 10.sp,
                            color = p.warning,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.warningContainer)
                                .clickable { onOpenMediaPermission() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, CircleShape)
                            .clickable { onOpenMediaApp() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.OpenInFull,
                            contentDescription = "ขยายแอปสื่อเต็มจอ",
                            tint = p.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 2. Hero Artwork & Track Metadata Showcase
                if (heroLayout) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(artSize)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.linearGradient(listOf(p.primaryContainer, p.surfaceLowest)))
                                .border(1.dp, p.outline.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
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
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = p.primary, modifier = Modifier.size(artSize * 0.36f))
                                    Text("แตะเพื่อเปิดแอปสื่อ", fontSize = 10.sp, color = p.textMuted)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = media.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary,
                                maxLines = 2,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.artist,
                                fontSize = 12.5.sp,
                                color = p.textSecondary,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = media.sourceName,
                                    fontSize = 9.5.sp,
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(p.primaryContainer.copy(alpha = 0.6f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                                if (media.volumeMode == "software_dsp") {
                                    Text(
                                        text = "DSP",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = p.onPrimaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(p.primaryContainer)
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(p.primaryContainer, p.surfaceLowest)))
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
                                Icon(Icons.Rounded.MusicNote, null, tint = p.primary, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(media.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(media.artist, fontSize = 11.5.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(media.sourceName, fontSize = 9.5.sp, color = p.primary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                // 3. Progress Bar + Transport + 3-Layer Volume Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val progress = if (media.durationMs > 0L) {
                        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = p.primary,
                            trackColor = p.track
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatMs(media.positionMs), fontSize = 10.5.sp, color = p.textMuted)
                            Text(formatMs(media.durationMs), fontSize = 10.5.sp, color = p.textMuted)
                        }
                    }

                    // Dedicated Transport Controls Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                                .clickable { onMediaAction("prev") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า", tint = p.textPrimary, modifier = Modifier.size(24.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 74.dp, height = 46.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.primary)
                                .clickable { onMediaAction("toggle") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (media.playing) "หยุด" else "เล่น",
                                tint = p.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 50.dp, height = 42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                                .clickable { onMediaAction("next") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป", tint = p.textPrimary, modifier = Modifier.size(24.dp))
                        }
                    }

                    // Dedicated Clamped-Thumb Volume Control Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceLowest)
                            .border(1.dp, p.outline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 36.dp)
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
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        ResponsiveVolumeTrack(
                            valuePercent = media.volumePercent,
                            onValueChange = onVolumeChange,
                            p = p,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 36.dp)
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
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "${media.volumePercent}%",
                            fontSize = 11.sp,
                            color = if (media.volumeMode == "software_dsp") p.primary else p.textSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(min = 38.dp)
                        )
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

            drawRoundRect(
                color = p.track,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            drawRoundRect(
                color = p.primary,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(thumbX.coerceAtLeast(trackHeight), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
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

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}
