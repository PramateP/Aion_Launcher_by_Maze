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
 * Symmetrical Media Player Column (38% width on 14.6-inch landscape cockpit).
 * - Matches RightVehicleColumn outer padding (14.dp × 12.dp), header height (36.dp), and gap (10.dp)
 *   so the Album Artwork top edge aligns on the exact same horizontal plane as the Blueprint & Battery cards.
 * - Half-card framed album artwork showcase with enlarged driving-friendly typography.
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val isFullHeight = maxHeight >= 270.dp
            val cardHeight = maxHeight

            if (isFullHeight) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Source Switcher Bar (fixed 36.dp — aligned with VehicleHeaderStrip)
                    MediaSourceHeaderBar(
                        media = media,
                        p = p,
                        barHeight = 36,
                        onSelectMediaSource = onSelectMediaSource,
                        onOpenMediaPermission = onOpenMediaPermission,
                        onOpenMediaApp = onOpenMediaApp
                    )

                    // 2. Half-Card Framed Album Artwork (~50%-54% of Card height, symmetrical margins)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(p.primaryContainer, p.surfaceHigh, p.surfaceLowest)
                                )
                            )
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.18f))
                                        .border(1.dp, p.outline.copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = p.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Text(
                                    "แตะเพื่อเปิดแอปสื่อ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = p.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // 3. Bottom Half: Track Info + Progress Bar + Playback Controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = media.title,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary,
                                maxLines = if (cardHeight >= 400.dp) 2 else 1,
                                lineHeight = 23.sp,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.artist,
                                fontSize = 13.5.sp,
                                color = p.textSecondary,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.sourceName,
                                fontSize = 10.5.sp,
                                color = p.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(p.primaryContainer.copy(alpha = 0.65f))
                                    .padding(horizontal = 11.dp, vertical = 3.dp)
                            )
                        }

                        MediaProgressAndControls(
                            media = media,
                            p = p,
                            onMediaAction = onMediaAction
                        )
                    }
                }
            } else {
                // Compact Split-Pane Fallback: Album Artwork takes ~46% width on the left
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MediaSourceHeaderBar(
                        media = media,
                        p = p,
                        barHeight = 32,
                        onSelectMediaSource = onSelectMediaSource,
                        onOpenMediaPermission = onOpenMediaPermission,
                        onOpenMediaApp = onOpenMediaApp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 2.dp)
                                .weight(0.46f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(p.primaryContainer, p.surfaceHigh, p.surfaceLowest)
                                    )
                                )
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
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.18f))
                                        .border(1.dp, p.outline.copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = p.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = media.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = p.textPrimary,
                                    maxLines = 2,
                                    lineHeight = 20.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = media.artist,
                                    fontSize = 12.5.sp,
                                    color = p.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = media.sourceName,
                                    fontSize = 10.sp,
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(p.primaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }

                            MediaProgressAndControls(
                                media = media,
                                p = p,
                                onMediaAction = onMediaAction
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaSourceHeaderBar(
    media: MediaState,
    p: CockpitPalette,
    barHeight: Int,
    onSelectMediaSource: (String, Boolean) -> Unit,
    onOpenMediaPermission: () -> Unit,
    onOpenMediaApp: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            media.sources.forEach { src ->
                val bg = if (src.selected) p.primaryContainer else p.surfaceHigh
                val fg = if (src.selected) p.onPrimaryContainer else p.textSecondary
                Row(
                    modifier = Modifier
                        .height((barHeight - 2).dp)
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
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (src.hasActiveSession) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(p.success)
                        )
                    }
                    Text(
                        text = src.label,
                        fontSize = 12.sp,
                        fontWeight = if (src.selected) FontWeight.Bold else FontWeight.SemiBold,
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
                fontSize = 11.sp,
                color = p.warning,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.warningContainer)
                    .clickable { onOpenMediaPermission() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(barHeight.dp)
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
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MediaProgressAndControls(
    media: MediaState,
    p: CockpitPalette,
    onMediaAction: (String) -> Unit
) {
    val progress = if (media.durationMs > 0L) {
        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = p.primary,
                trackColor = p.track
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatMs(media.positionMs),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    style = TabularTimeStyle
                )
                Text(
                    formatMs(media.durationMs),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    style = TabularTimeStyle
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val hasRoomForCenteredRow = maxWidth >= 340.dp
            if (hasRoomForCenteredRow) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                                .clickable { onMediaAction("prev") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า", tint = p.textPrimary, modifier = Modifier.size(26.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 90.dp, height = 50.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(p.primary)
                                .clickable { onMediaAction("toggle") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (media.playing) "หยุด" else "เล่น",
                                tint = p.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.surfaceHigh)
                                .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                                .clickable { onMediaAction("next") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป", tint = p.textPrimary, modifier = Modifier.size(26.dp))
                        }
                    }

                    ShuffleControlButton(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        shuffleEnabled = media.shuffleEnabled,
                        compact = false,
                        p = p,
                        onClick = { onMediaAction("shuffle") }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                            .clickable { onMediaAction("prev") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "ก่อนหน้า", tint = p.textPrimary, modifier = Modifier.size(22.dp))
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
                            .size(width = 46.dp, height = 42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceHigh)
                            .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                            .clickable { onMediaAction("next") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "ถัดไป", tint = p.textPrimary, modifier = Modifier.size(22.dp))
                    }
                    ShuffleControlButton(
                        shuffleEnabled = media.shuffleEnabled,
                        compact = true,
                        p = p,
                        onClick = { onMediaAction("shuffle") }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShuffleControlButton(
    modifier: Modifier = Modifier,
    shuffleEnabled: Boolean,
    compact: Boolean,
    p: CockpitPalette,
    onClick: () -> Unit
) {
    val activeTint = if (p.isPureMinimal) p.onPrimaryContainer else p.primary
    val bg = if (shuffleEnabled) p.primaryContainer else p.surfaceHigh
    val borderColor = if (shuffleEnabled) p.primary else p.outline
    val borderWidth = if (shuffleEnabled) 1.5.dp else 1.dp
    val iconTint = if (shuffleEnabled) activeTint else p.textSecondary

    Box(
        modifier = modifier
            .size(width = if (compact) 44.dp else 48.dp, height = if (compact) 42.dp else 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Shuffle,
            contentDescription = if (shuffleEnabled) "ปิดสุ่มเพลง" else "เปิดสุ่มเพลง",
            tint = iconTint,
            modifier = Modifier.size(if (compact) 20.dp else 22.dp)
        )
        if (shuffleEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(activeTint)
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
