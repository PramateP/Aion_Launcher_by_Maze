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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gacaion.vlauncher.model.MediaState

private val TabularTimeStyle = TextStyle(fontFeatureSettings = "tnum")

/**
 * Balanced Media Player Column (~36% width on 14.6-inch landscape cockpit).
 * - Fits cleanly above the bottom dock with zero overflow or clipping.
 * - Volume controls have been completely removed; only real working playback controls remain.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LeftMediaAppsColumn(
    modifier: Modifier = Modifier,
    media: MediaState,
    onMediaAction: (String) -> Unit,
    onSelectMediaSource: (String, Boolean) -> Unit,
    onOpenMediaApp: () -> Unit,
    onOpenMediaPermission: () -> Unit
) {
    val p = LocalCockpitPalette.current

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(20.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Source Switcher Bar (fixed 32.dp height)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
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
                        .size(32.dp)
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

            // 2. Adaptive Artwork & Track Showcase (fills exact remaining vertical room)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val midW = maxWidth
                val midH = maxHeight
                if (midH >= 190.dp) {
                    val artSize = minOf(midW * 0.60f, midH - 84.dp).coerceIn(92.dp, 196.dp)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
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
                                    Text("แตะเปิดแอปสื่อ", fontSize = 10.sp, color = p.textMuted, maxLines = 1)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = media.title,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary,
                                maxLines = if (midH >= 230.dp) 2 else 1,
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
                            Text(
                                text = media.sourceName,
                                fontSize = 9.5.sp,
                                color = p.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.primaryContainer.copy(alpha = 0.6f))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    val artSize = (midH - 12.dp).coerceIn(72.dp, 132.dp)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(artSize)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(p.primaryContainer, p.surfaceLowest)))
                                .border(1.dp, p.outline.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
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
                                Icon(Icons.Rounded.MusicNote, null, tint = p.primary, modifier = Modifier.size(artSize * 0.42f))
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = media.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary,
                                maxLines = 2,
                                lineHeight = 19.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.artist,
                                fontSize = 12.sp,
                                color = p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.sourceName,
                                fontSize = 9.5.sp,
                                color = p.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.primaryContainer.copy(alpha = 0.6f))
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 3. Progress Bar + Core Playback Controls (Prev / Play-Pause / Next)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Text(formatMs(media.positionMs), fontSize = 10.5.sp, color = p.textMuted, style = TabularTimeStyle)
                        Text(formatMs(media.durationMs), fontSize = 10.5.sp, color = p.textMuted, style = TabularTimeStyle)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 54.dp, height = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                            .clickable { onMediaAction("prev") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า", tint = p.textPrimary, modifier = Modifier.size(25.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 84.dp, height = 48.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(p.primary)
                            .clickable { onMediaAction("toggle") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.playing) "หยุด" else "เล่น",
                            tint = p.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 54.dp, height = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                            .clickable { onMediaAction("next") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป", tint = p.textPrimary, modifier = Modifier.size(25.dp))
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}
