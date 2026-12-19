package com.gacaion.vlauncher.ui

import android.annotation.SuppressLint
import android.graphics.Rect
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gacaion.vlauncher.model.MapsNavState
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CenterMapsColumn(
    modifier: Modifier = Modifier,
    maps: MapsNavState,
    isOnline: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onLaunchMapsWindowed: (Rect, String, Boolean) -> Unit,
    onLaunchMapsFullscreen: (String, Boolean) -> Unit,
    onQuickShortcut: (String, Rect?) -> Unit,
    onOpenHomeWorkConfig: () -> Unit,
    onToggleMockDrive: () -> Unit
) {
    val p = LocalCockpitPalette.current
    var stageBounds by remember { mutableStateOf(Rect(360, 80, 920, 680)) }
    var activeEmbedUrl by remember {
        mutableStateOf("https://maps.google.com/maps?q=${maps.lat},${maps.lng}&hl=th&z=14&output=embed")
    }

    LaunchedEffect(maps.hasGps, maps.lat, maps.lng) {
        if (maps.hasGps && maps.searchQuery.isBlank()) {
            activeEmbedUrl = String.format(
                Locale.US,
                "https://maps.google.com/maps?q=%.5f,%.5f&hl=th&z=15&output=embed",
                maps.lat,
                maps.lng
            )
        }
    }

    fun triggerEmbedSearch(q: String) {
        val clean = q.trim()
        activeEmbedUrl = if (clean.isBlank()) {
            String.format(
                Locale.US,
                "https://maps.google.com/maps?q=%.5f,%.5f&hl=th&z=15&output=embed",
                maps.lat,
                maps.lng
            )
        } else {
            val enc = URLEncoder.encode(clean, "UTF-8")
            "https://maps.google.com/maps?q=$enc&hl=th&z=15&output=embed"
        }
    }

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Search Bar + Windowed/Fullscreen Real Google Maps Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceHigh)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = p.textMuted, modifier = Modifier.size(18.dp))
                    BasicTextField(
                        value = maps.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(p.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            triggerEmbedSearch(maps.searchQuery)
                            if (maps.searchQuery.isNotBlank()) {
                                onLaunchMapsWindowed(stageBounds, maps.searchQuery, true)
                            }
                        }),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (maps.searchQuery.isEmpty()) {
                                Text("ค้นหาจุดหมายใน Google Maps...", color = p.textMuted, fontSize = 12.sp, maxLines = 1)
                            }
                            inner()
                        }
                    )
                    if (maps.searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "ล้าง",
                            tint = p.textMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    onSearchQueryChange("")
                                    triggerEmbedSearch("")
                                }
                        )
                    }
                }

                // Launch Real Google Maps in Center Bounds / Split
                FilledTonalIconButton(
                    onClick = { onLaunchMapsWindowed(stageBounds, maps.searchQuery, false) },
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = p.primaryContainer,
                        contentColor = p.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "เปิด Maps กรอบกลาง", modifier = Modifier.size(18.dp))
                }

                // Expand Real Google Maps Fullscreen
                FilledIconButton(
                    onClick = { onLaunchMapsFullscreen(maps.searchQuery, maps.searchQuery.isNotBlank()) },
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = p.primary,
                        contentColor = p.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "เปิด Maps เต็มจอ", modifier = Modifier.size(18.dp))
                }
            }

            // 2. Quick Nav Shortcuts: บ้าน | ที่ทำงาน | สถานีชาร์จใกล้ฉัน | Edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickNavChip(
                    modifier = Modifier.weight(1f),
                    icon = "🏠",
                    label = if (maps.homeDestination.isBlank()) "บ้าน (ตั้งค่า)" else "บ้าน",
                    onClick = { onQuickShortcut("home", stageBounds) },
                    onLongClick = onOpenHomeWorkConfig
                )
                QuickNavChip(
                    modifier = Modifier.weight(1f),
                    icon = "🏢",
                    label = if (maps.workDestination.isBlank()) "ที่ทำงาน (ตั้งค่า)" else "ที่ทำงาน",
                    onClick = { onQuickShortcut("work", stageBounds) },
                    onLongClick = onOpenHomeWorkConfig
                )
                QuickNavChip(
                    modifier = Modifier.weight(1.15f),
                    icon = "⚡",
                    label = "สถานีชาร์จใกล้ฉัน",
                    accent = true,
                    onClick = { onQuickShortcut("ev", stageBounds) },
                    onLongClick = {}
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceHigh)
                        .clickable { onOpenHomeWorkConfig() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.EditLocationAlt, contentDescription = "ตั้งค่าบ้าน/ที่ทำงาน", tint = p.textSecondary, modifier = Modifier.size(16.dp))
                }
            }

            // 3. Map Stage (Live Embedded Google Maps WebView + Real Navigation Telemetry Overlay / Offline Radar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceLowest)
                    .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInWindow()
                        stageBounds = Rect(
                            b.left.roundToInt(),
                            b.top.roundToInt(),
                            b.right.roundToInt(),
                            b.bottom.roundToInt()
                        )
                    }
            ) {
                if (isOnline) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webViewClient = WebViewClient()
                                loadUrl(activeEmbedUrl)
                            }
                        },
                        update = { wv ->
                            if (wv.url != activeEmbedUrl) {
                                wv.loadUrl(activeEmbedUrl)
                            }
                        }
                    )
                } else {
                    // Offline GPS Radar Canvas Fallback
                    OfflineGpsRadar(
                        lat = maps.lat,
                        lng = maps.lng,
                        hasMaps = maps.isMapsInstalled,
                        onOpenRealMaps = { onLaunchMapsFullscreen(maps.searchQuery, false) }
                    )
                }

                // Live Turn-by-Turn & ETA Overlay (from Google Maps NotificationListener)
                if (maps.navActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .fillMaxWidth(0.92f),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xE60B1520),
                        border = androidx.compose.foundation.BorderStroke(1.dp, p.success)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Navigation, null, tint = p.success, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (maps.navTitle.isNotBlank()) {
                                    Text(maps.navTitle, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (maps.navText.isNotBlank()) {
                                    Text(maps.navText, color = Color(0xFFC5D5E4), fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (maps.navEta.isNotBlank()) {
                                Text(maps.navEta, color = p.success, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Telemetry Strip: Live GPS Speed + Compass + Open Real Maps CTA
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xD90E1620),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4467D4F0))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${maps.speedKmh.roundToInt()}",
                                    color = Color(0xFF67D4F0),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "KM/H",
                                    color = Color(0xFFAEC0D1),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            Text(
                                text = headingLabel(maps.headingDeg),
                                color = Color(0xFFE0ECF5),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (maps.mockDriveActive) "■ หยุด" else "▶ ทดสอบ",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (maps.mockDriveActive) Color(0xFFFFB74D) else Color(0xFFCEE3F0),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x33FFFFFF))
                                    .clickable { onToggleMockDrive() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            Text(
                                text = "↗ แอปจริง",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF003544),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF67D4F0))
                                    .clickable { onLaunchMapsFullscreen(maps.searchQuery, maps.searchQuery.isNotBlank()) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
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
private fun QuickNavChip(
    modifier: Modifier = Modifier,
    icon: String,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val p = LocalCockpitPalette.current
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (accent) p.primaryContainer else p.surfaceHigh)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(icon, fontSize = 12.sp)
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accent) p.onPrimaryContainer else p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OfflineGpsRadar(
    lat: Double,
    lng: Double,
    hasMaps: Boolean,
    onOpenRealMaps: () -> Unit
) {
    val p = LocalCockpitPalette.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.42f
            for (i in 1..3) {
                drawCircle(
                    color = p.primary.copy(alpha = 0.14f),
                    radius = maxR * (i / 3f),
                    center = c,
                    style = Stroke(width = 2f)
                )
            }
            drawCircle(color = p.primary, radius = 8f, center = c)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("📡 แผนที่ออฟไลน์ / GPS Standby", color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                String.format(Locale.US, "พิกัดล่าสุด: %.4f° N, %.4f° E", lat, lng),
                color = p.textSecondary,
                fontSize = 12.sp
            )
            if (hasMaps) {
                Button(onClick = onOpenRealMaps) {
                    Text("เปิดแอป Google Maps ในเครื่อง")
                }
            }
        }
    }
}

private fun headingLabel(deg: Float): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val norm = ((deg % 360f) + 360f) % 360f
    val idx = ((norm / 45f).roundToInt()) % 8
    return "🧭 ${dirs[idx]} ${norm.roundToInt()}°"
}
