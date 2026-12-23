package com.gacaion.vlauncher.ui

import android.annotation.SuppressLint
import android.graphics.Rect
import android.webkit.JavascriptInterface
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gacaion.vlauncher.model.MapPlaceCandidate
import com.gacaion.vlauncher.model.MapsNavState
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Center Real Google Maps Launch & Control Zone (`com.google.android.apps.maps`).
 * - Launches the real Google Maps app in Freeform bounds, Split-Screen, or Fullscreen with a
 *   1-tap return-to-home pill and quick Intent shortcuts (Home, Work, EV Chargers).
 * - Uses a clean, watermark-free dark OpenStreetMap + Vector GPS background as fallback
 *   when Google Maps is not docked (zero CartoDB / API KEY REQUIRED watermark).
 */
@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun CenterMapsColumn(
    modifier: Modifier = Modifier,
    maps: MapsNavState,
    isOnline: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchPlaces: (String) -> Unit,
    onClearSearchResults: () -> Unit,
    onStartRouteTo: (Double, Double, String) -> Unit,
    onCancelRoute: () -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleEvPins: () -> Unit,
    onToggleNorthUp: () -> Unit,
    onRecenter: () -> Unit,
    onZoomStep: (Float) -> Unit,
    onUserPanned: () -> Unit,
    onLaunchMapsWindowed: (Rect, String, Boolean) -> Unit,
    onLaunchMapsSplit: (String, Boolean) -> Unit,
    onLaunchMapsFullscreen: (String, Boolean) -> Unit,
    onReturnHome: () -> Unit,
    onSetPreferWindowMode: (String) -> Unit,
    onQuickShortcut: (String, Rect?) -> Unit,
    onOpenHomeWorkConfig: () -> Unit,
    onToggleMockDrive: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val ctx = LocalContext.current
    var stageBounds by remember { mutableStateOf(Rect(360, 80, 920, 680)) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val mapHtml = remember {
        try {
            ctx.assets.open("cockpit_map.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            ""
        }
    }

    val latestOnUserPanned by rememberUpdatedState(onUserPanned)
    val latestOnStartRoute by rememberUpdatedState(onStartRouteTo)

    LaunchedEffect(pageLoaded, maps.googleMapsApiKey) {
        if (pageLoaded) {
            val escaped = JSONObject.quote(maps.googleMapsApiKey.trim())
            webViewRef?.evaluateJavascript("window.cockpitMapSetApiKey($escaped);", null)
        }
    }

    LaunchedEffect(pageLoaded, maps.lat, maps.lng, maps.headingDeg, maps.followCar, maps.northUp) {
        if (pageLoaded) {
            val payload = JSONObject().apply {
                put("lat", maps.lat)
                put("lng", maps.lng)
                put("heading", if (maps.northUp) 0.0 else maps.headingDeg.toDouble())
                put("follow", maps.followCar)
                put("northUp", maps.northUp)
            }.toString()
            webViewRef?.evaluateJavascript("window.cockpitMapUpdate(${JSONObject.quote(payload)});", null)
        }
    }

    LaunchedEffect(pageLoaded, maps.routeSeq) {
        if (pageLoaded) {
            val fit = maps.routeActive
            webViewRef?.evaluateJavascript(
                "window.cockpitMapSetRoute(${JSONObject.quote(maps.routePointsJson)}, $fit);",
                null
            )
        }
    }

    LaunchedEffect(pageLoaded, maps.evPinsJson, maps.showEvPins) {
        if (pageLoaded) {
            webViewRef?.evaluateJavascript(
                "window.cockpitMapSetChargers(${JSONObject.quote(maps.evPinsJson)}, ${maps.showEvPins});",
                null
            )
        }
    }

    LaunchedEffect(pageLoaded, maps.mapCommandSeq) {
        if (pageLoaded && maps.mapCommandSeq > 0) {
            when (maps.mapCommand) {
                "recenter" -> webViewRef?.evaluateJavascript("window.cockpitMapRecenter();", null)
                "zoom_in" -> webViewRef?.evaluateJavascript("window.cockpitMapZoomStep(0.75);", null)
                "zoom_out" -> webViewRef?.evaluateJavascript("window.cockpitMapZoomStep(-0.75);", null)
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(18.dp),
        color = p.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isNarrow = maxWidth < 310.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Real Google Maps Search Bar + Quick Intent Chips (Home / Work / EV)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceHigh)
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = p.textMuted, modifier = Modifier.size(16.dp))
                    BasicTextField(
                        value = maps.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = p.textPrimary, fontSize = 12.sp),
                        cursorBrush = SolidColor(p.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            val q = maps.searchQuery.trim()
                            if (q.isNotBlank()) {
                                when (maps.preferWindowMode) {
                                    "split" -> onLaunchMapsSplit(q, false)
                                    "fullscreen" -> onLaunchMapsFullscreen(q, false)
                                    else -> onLaunchMapsWindowed(stageBounds, q, false)
                                }
                            } else {
                                onSearchPlaces(q)
                            }
                        }),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (maps.searchQuery.isEmpty()) {
                                Text("ค้นหาใน Google Maps จริง...", color = p.textMuted, fontSize = 11.sp, maxLines = 1)
                            }
                            inner()
                        }
                    )
                    if (maps.searching || maps.routeLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = p.primary
                        )
                    } else if (maps.searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "ล้าง",
                            tint = p.textMuted,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable {
                                    onSearchQueryChange("")
                                    onClearSearchResults()
                                }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.primaryContainer)
                        .clickable {
                            val q = maps.searchQuery.trim()
                            when (maps.preferWindowMode) {
                                "split" -> onLaunchMapsSplit(q, q.isNotBlank())
                                "fullscreen" -> onLaunchMapsFullscreen(q, q.isNotBlank())
                                else -> onLaunchMapsWindowed(stageBounds, q, q.isNotBlank())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = "เปิด Google Maps", tint = p.onPrimaryContainer, modifier = Modifier.size(17.dp))
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceHigh)
                        .clickable { onOpenHomeWorkConfig() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "ตั้งค่าแผนที่", tint = p.textSecondary, modifier = Modifier.size(16.dp))
                }
            }

            // 1.5 Quick Intent Chips + Window/Home Control Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickNavChip(
                    modifier = Modifier.weight(1f),
                    icon = "🏠",
                    label = "บ้าน",
                    onClick = { onQuickShortcut("home", stageBounds) },
                    onLongClick = onOpenHomeWorkConfig
                )
                QuickNavChip(
                    modifier = Modifier.weight(1f),
                    icon = "🏢",
                    label = if (isNarrow) "งาน" else "ที่ทำงาน",
                    onClick = { onQuickShortcut("work", stageBounds) },
                    onLongClick = onOpenHomeWorkConfig
                )
                QuickNavChip(
                    modifier = Modifier.weight(1.15f),
                    icon = "⚡",
                    label = if (isNarrow) "ชาร์จ" else "สถานีชาร์จ",
                    accent = true,
                    onClick = { onQuickShortcut("ev", stageBounds) },
                    onLongClick = {}
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapsModeButton(
                    modifier = Modifier.weight(1f),
                    label = if (isNarrow) "📌 กลาง" else "📌 วางกลางจอ",
                    active = maps.preferWindowMode == "center"
                ) {
                    onSetPreferWindowMode("center")
                    onLaunchMapsWindowed(stageBounds, maps.searchQuery, maps.searchQuery.isNotBlank())
                }
                MapsModeButton(
                    modifier = Modifier.weight(1f),
                    label = if (isNarrow) "⊞ แบ่งจอ" else "⊞ แบ่งจอคู่",
                    active = maps.preferWindowMode == "split"
                ) {
                    onSetPreferWindowMode("split")
                    onLaunchMapsSplit(maps.searchQuery, maps.searchQuery.isNotBlank())
                }
                MapsModeButton(
                    modifier = Modifier.weight(0.9f),
                    label = "⛶ เต็มจอ",
                    active = maps.preferWindowMode == "fullscreen"
                ) {
                    onSetPreferWindowMode("fullscreen")
                    onLaunchMapsFullscreen(maps.searchQuery, maps.searchQuery.isNotBlank())
                }
                MapsModeButton(
                    modifier = Modifier.weight(0.75f),
                    label = "⌂ โฮม",
                    active = false,
                    highlight = true
                ) {
                    onReturnHome()
                }
            }

            // 2. Dark Map Stage + Floating Navigation HUD
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0B1218))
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
                if (isOnline && mapHtml.isNotBlank()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                setBackgroundColor(android.graphics.Color.parseColor("#0B1218"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = true
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; AION-V-Cockpit) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onUserPanned() {
                                            post { latestOnUserPanned() }
                                        }

                                        @JavascriptInterface
                                        fun onChargerClicked(lat: Double, lng: Double, name: String) {
                                            post { latestOnStartRoute(lat, lng, name) }
                                        }

                                        @JavascriptInterface
                                        fun onGoogleAuthError() {
                                            // Silent graceful fallback to Dark Slippy Map already handled in JS
                                        }
                                    },
                                    "AionMapHost"
                                )
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        pageLoaded = true
                                    }
                                }
                                webViewRef = this
                                loadDataWithBaseURL("https://aion-cockpit.local/", mapHtml, "text/html", "UTF-8", null)
                            }
                        }
                    )
                } else {
                    OfflineGpsRadar(
                        lat = maps.lat,
                        lng = maps.lng,
                        hasMaps = maps.isMapsInstalled,
                        onOpenRealMaps = { onLaunchMapsFullscreen(maps.searchQuery, false) }
                    )
                }

                // Top-Left Green Maneuver Card (Matches reference photo)
                if (maps.routeActive || maps.navActive) {
                    val arrow = if (maps.routeActive) maps.nextArrow else "↑"
                    val primaryLine = if (maps.routeActive) {
                        maps.nextDistText.ifBlank { "กำลังนำทาง" }
                    } else {
                        maps.navTitle.ifBlank { "กำลังนำทาง" }
                    }
                    val subLine = if (maps.routeActive) maps.nextRoadText else maps.navText

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .widthIn(max = 210.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xEB0E7F4F),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x664ADE80))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(arrow, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    primaryLine,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (subLine.isNotBlank()) {
                                Text(
                                    subLine,
                                    color = Color(0xFFD6FFE8),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Search Results Dropdown Overlay
                if (maps.searchResults.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(8.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xF2101A24),
                        border = androidx.compose.foundation.BorderStroke(1.dp, p.primary)
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("เลือกจุดหมายเพื่อเริ่มนำทาง", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.primary)
                                Icon(
                                    Icons.Rounded.Close,
                                    null,
                                    tint = Color(0xFFB8C9D9),
                                    modifier = Modifier.size(16.dp).clickable { onClearSearchResults() }
                                )
                            }
                            maps.searchResults.forEach { c ->
                                PlaceResultRow(c) {
                                    onStartRouteTo(c.lat, c.lng, c.name)
                                }
                            }
                        }
                    }
                }

                // Right-Side Floating Translucent Control Buttons
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MapFabButton(Icons.Rounded.OpenInFull, "เปิด Google Maps เต็มจอ") {
                        val destQuery = if (maps.routeActive) "${maps.destLat},${maps.destLng}" else maps.searchQuery
                        onLaunchMapsFullscreen(destQuery, maps.routeActive || maps.searchQuery.isNotBlank())
                    }
                    MapFabButton(
                        if (maps.voiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        "เสียงนำทาง",
                        tint = if (maps.voiceMuted) Color(0xFFFFB74D) else Color.White
                    ) { onToggleVoiceMute() }
                    MapFabButton(
                        Icons.Rounded.Explore,
                        "ทิศแผนที่",
                        tint = if (maps.northUp) Color(0xFF29E3FF) else Color.White
                    ) { onToggleNorthUp() }
                    MapFabButton(
                        Icons.Rounded.EvStation,
                        "สถานีชาร์จ EV",
                        tint = if (maps.showEvPins) Color(0xFF29E3FF) else Color(0xFF7D90A3)
                    ) { onToggleEvPins() }
                }

                // Right Zoom Buttons (+ / -) + Recenter Pill above bottom card
                val bottomHudClearance = if (maps.routeActive) 80.dp else 46.dp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = bottomHudClearance),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MapMiniCircle("+") { onZoomStep(1f) }
                        MapMiniCircle("−") { onZoomStep(-1f) }
                    }
                    if (!maps.followCar) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xE60E1822))
                                .border(1.dp, Color(0x6629E3FF), RoundedCornerShape(99.dp))
                                .clickable { onRecenter() }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("▲", color = Color(0xFF29E3FF), fontSize = 10.sp)
                            Text("กลับไปที่เส้นทาง", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Bottom-Left Live GPS Speed Pill (+ Mock Drive toggle on tap)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = bottomHudClearance)
                        .clickable { onToggleMockDrive() },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xD90E1620),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (maps.mockDriveActive) Color(0xFFFFB74D) else Color(0x4467D4F0)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${maps.speedKmh.roundToInt()}",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "กม./ชม.",
                            color = Color(0xFFAEC0D1),
                            fontSize = 9.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            headingShort(maps.headingDeg),
                            color = Color(0xFF67D4F0),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
                        )
                    }
                }

                // Clean Real Google Maps Dock Card (when not in active maneuver HUD)
                if (!maps.routeActive && !maps.navActive && maps.searchResults.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 12.dp, end = 48.dp, top = 12.dp, bottom = 46.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xDC0B141E),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x5529E3FF))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("🗺️", fontSize = 15.sp)
                                Text(
                                    "พร้อมเปิดแอป Google Maps จริง",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        if (maps.supportsFreeform) Color(0x2E4ADE80) else Color(0x2EFFB74D)
                                    )
                                    .padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (maps.supportsFreeform) Color(0xFF4ADE80) else Color(0xFFFFB74D))
                                )
                                Text(
                                    when {
                                        !maps.isMapsInstalled -> "ยังไม่พบแอป Google Maps ในเครื่อง"
                                        maps.supportsFreeform -> "รองรับ Freeform วางหน้าต่างกลางจอ"
                                        else -> "ใช้โหมด Split-Screen / เต็มจอ + ปุ่มลอยกลับโฮม"
                                    },
                                    color = if (maps.supportsFreeform) Color(0xFF86EFAC) else Color(0xFFFFD180),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    val q = maps.searchQuery.trim()
                                    when (maps.preferWindowMode) {
                                        "split" -> onLaunchMapsSplit(q, q.isNotBlank())
                                        "fullscreen" -> onLaunchMapsFullscreen(q, q.isNotBlank())
                                        else -> onLaunchMapsWindowed(stageBounds, q, q.isNotBlank())
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF29E3FF),
                                    contentColor = Color(0xFF002B38)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("เปิดแอป Google Maps จริง", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom Route Summary Card (Matches Reference Photo: [✕] 7 นาที • 3.9 กม. · ถึง 07:30 • ถึงปลายทางเหลือ ~66% [↗])
                if (maps.routeActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xEB0E1620),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4429E3FF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x33FFFFFF))
                                    .clickable { onCancelRoute() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "ยกเลิกนำทาง", tint = Color.White, modifier = Modifier.size(18.dp))
                            }

                            Column(
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "${maps.routeRemainMin} นาที",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "${String.format(Locale.US, "%.1f", maps.routeRemainKm)} กม. · ถึง ${maps.routeEtaTime}",
                                    color = Color(0xFFD1DFE9),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                maps.arrivalSocPct?.let { soc ->
                                    Text(
                                        "ถึงปลายทางเหลือ ~$soc%",
                                        color = if (soc < 15) Color(0xFFFF8A65) else Color(0xFF4ADE80),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF29E3FF))
                                    .clickable {
                                        onLaunchMapsFullscreen("${maps.destLat},${maps.destLng}", true)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "เปิดใน Google Maps", tint = Color(0xFF002B38), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else {
                    // Compact idle footer strip when no active route
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xCC0E1620),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x3367D4F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                when {
                                    maps.navActive && maps.navEta.isNotBlank() -> "นำทางสด • ETA ${maps.navEta}"
                                    maps.googleMapsApiKey.isNotBlank() -> "Google Maps • Traffic Live"
                                    else -> "OSM Dark Fallback • ไม่มีลายน้ำ"
                                },
                                color = Color(0xFF9FB4C7),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "↗ เปิด Google Maps",
                                color = Color(0xFF29E3FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onLaunchMapsFullscreen(maps.searchQuery, maps.searchQuery.isNotBlank()) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
private fun PlaceResultRow(c: MapPlaceCandidate, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x22FFFFFF))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Place, null, tint = Color(0xFF29E3FF), modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(c.name, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(c.subtitle, color = Color(0xFF9FB4C7), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MapFabButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xCC0E1620))
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun MapMiniCircle(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(0xCC0E1620))
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (accent) p.primaryContainer else p.surfaceHigh)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(icon, fontSize = 11.sp)
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accent) p.onPrimaryContainer else p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MapsModeButton(
    modifier: Modifier = Modifier,
    label: String,
    active: Boolean,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalCockpitPalette.current
    val bg = when {
        highlight -> Color(0x3329E3FF)
        active -> p.primaryContainer
        else -> p.surfaceHigh
    }
    val fg = when {
        highlight -> Color(0xFF29E3FF)
        active -> p.onPrimaryContainer
        else -> p.textSecondary
    }
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = 1.dp,
                color = if (active || highlight) Color(0x6629E3FF) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            softWrap = false,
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

private fun headingShort(deg: Float): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val norm = ((deg % 360f) + 360f) % 360f
    val idx = ((norm / 45f).roundToInt()) % 8
    return dirs[idx]
}
