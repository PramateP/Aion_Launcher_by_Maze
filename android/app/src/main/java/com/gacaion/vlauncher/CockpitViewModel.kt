package com.gacaion.vlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.util.TypedValue
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.gacaion.vlauncher.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

/**
 * Central state & platform controller for the Native Jetpack Compose AION V Cockpit Launcher (v2.3.1).
 */
class CockpitController(
    private val activity: Activity,
    val gacClient: GacConnectNativeClient,
    val networkMonitor: NetworkMonitor,
    val gitUpdater: GitAppUpdater
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = activity.getSharedPreferences("aion_v_launcher_prefs", Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _darkTheme = MutableStateFlow((prefs.getString("theme_mode", "dark") ?: "dark") != "light")
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _bottomSafePaddingDp = MutableStateFlow(prefs.getInt("bottom_safe_dp", 28).coerceIn(12, 56))
    val bottomSafePaddingDp: StateFlow<Int> = _bottomSafePaddingDp.asStateFlow()

    private val _activeDialog = MutableStateFlow(ActiveDialog.NONE)
    val activeDialog: StateFlow<ActiveDialog> = _activeDialog.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _clockTime = MutableStateFlow("00:00")
    val clockTime: StateFlow<String> = _clockTime.asStateFlow()

    private val _clockDate = MutableStateFlow("")
    val clockDate: StateFlow<String> = _clockDate.asStateFlow()

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _quickAppSlots = MutableStateFlow<List<String>>(loadQuickAppSlots())
    val quickAppSlots: StateFlow<List<String>> = _quickAppSlots.asStateFlow()

    private val _pickingQuickSlotIndex = MutableStateFlow<Int?>(null)
    val pickingQuickSlotIndex: StateFlow<Int?> = _pickingQuickSlotIndex.asStateFlow()

    private val _splitPresets = MutableStateFlow<List<SplitPresetItem>>(loadSplitPresets())
    val splitPresets: StateFlow<List<SplitPresetItem>> = _splitPresets.asStateFlow()

    private val _media = MutableStateFlow(MediaState())
    val media: StateFlow<MediaState> = _media.asStateFlow()

    private val _maps = MutableStateFlow(loadInitialMapsState())
    val maps: StateFlow<MapsNavState> = _maps.asStateFlow()

    private val _vehicle = MutableStateFlow(
        VehicleState(
            colorCode = prefs.getString("vehicle_color_code", "VOLCANO_ORANGE") ?: "VOLCANO_ORANGE",
            isCloudConnected = gacClient.isAuthenticated(),
            modeLabel = if (gacClient.isAuthenticated()) "GAC Cloud" else "Demo"
        )
    )
    val vehicle: StateFlow<VehicleState> = _vehicle.asStateFlow()

    private val _tripA = MutableStateFlow(loadTripSlot("A", 18.4, 1140L, 64))
    val tripA: StateFlow<TripSlot> = _tripA.asStateFlow()

    private val _tripB = MutableStateFlow(loadTripSlot("B", 142.8, 7620L, 108))
    val tripB: StateFlow<TripSlot> = _tripB.asStateFlow()

    private val _tripHistory = MutableStateFlow<List<SavedTripEntry>>(loadTripHistory())
    val tripHistory: StateFlow<List<SavedTripEntry>> = _tripHistory.asStateFlow()

    private val _network = MutableStateFlow(NetworkUiState())
    val network: StateFlow<NetworkUiState> = _network.asStateFlow()

    private val _wizardSteps = MutableStateFlow<List<WizardStepStatus>>(emptyList())
    val wizardSteps: StateFlow<List<WizardStepStatus>> = _wizardSteps.asStateFlow()

    private val _gacAuth = MutableStateFlow(loadInitialGacAuth())
    val gacAuth: StateFlow<GacAuthUiState> = _gacAuth.asStateFlow()

    private val _updater = MutableStateFlow(loadInitialUpdaterState())
    val updater: StateFlow<GitUpdaterUiState> = _updater.asStateFlow()

    private val _vehicleBitmaps = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val vehicleBitmaps: StateFlow<Map<String, ImageBitmap>> = _vehicleBitmaps.asStateFlow()

    private val _appActionTarget = MutableStateFlow<InstalledAppInfo?>(null)
    val appActionTarget: StateFlow<InstalledAppInfo?> = _appActionTarget.asStateFlow()

    private var lastGpsLocation: Location? = null
    private var locationListener: LocationListener? = null
    private var toastJob: Job? = null
    private var mockDriveJob: Job? = null
    private var packageReceiverRegistered = false
    private var volumeReceiverRegistered = false
    private var autoCheckJob: Job? = null
    private var mockCaptchaTargetX: Int = 148
    private var lastSplitLeftPct: Int = 60
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeRouteSteps: List<NavRouteStep> = emptyList()
    private var activeStepIdx = 0
    private var lastSpokenStepIdx = -1
    private var lastEvFetchLat = 0.0
    private var lastEvFetchLng = 0.0
    private var cachedEvPins: List<EvStationPin> = emptyList()
    private var cachedRouteCoords: List<Pair<Double, Double>> = emptyList()
    private var mockRouteCursor = 0
    private var appOverlayReturnPill: View? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadInstalledAppsAsync()
            refreshMapsInstalled()
        }
    }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pct = MediaPlaybackListenerService.getVolumePercent(activity)
            val mode = MediaPlaybackListenerService.getVolumeMode(activity)
            _media.update { it.copy(volumePercent = pct, volumeMode = mode) }
        }
    }

    fun start() {
        loadVehicleBitmapsAsync()
        loadInstalledAppsAsync()
        refreshMapsInstalled()
        registerPackageReceiver()
        registerVolumeReceiver()
        refreshWizardStatus()
        refreshMediaSnapshot()
        refreshNetworkFromJson(networkMonitor.getStatusJson())
        refreshUpdaterStatus()
        initThaiTts()
        startClockLoop()
        startMediaProgressTicker()
        startLocationUpdatesIfAllowed()
        fetchWeatherAsync(_maps.value.lat, _maps.value.lng)
        fetchNearbyEvChargers(_maps.value.lat, _maps.value.lng, force = false)
        startGacPollingLoop()
        scheduleGitAutoCheck()
    }

    fun onResume() {
        hideOverlayReturnPill()
        networkMonitor.refreshSoon()
        refreshWizardStatus()
        refreshMediaSnapshot()
        refreshUpdaterStatus()
        refreshMapsInstalled()
        _maps.update { it.copy(supportsFreeform = hasFreeformSupport(), mapsLaunchedMode = "idle") }
        startLocationUpdatesIfAllowed()
    }

    fun destroy() {
        hideOverlayReturnPill()
        mockDriveJob?.cancel()
        autoCheckJob?.cancel()
        toastJob?.cancel()
        scope.cancel()
        stopLocationUpdates()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        if (packageReceiverRegistered) {
            try {
                activity.unregisterReceiver(packageReceiver)
            } catch (_: Exception) {}
            packageReceiverRegistered = false
        }
        if (volumeReceiverRegistered) {
            try {
                activity.unregisterReceiver(volumeReceiver)
            } catch (_: Exception) {}
            volumeReceiverRegistered = false
        }
    }

    // ==================== Toast & Global UI ====================

    fun showToast(msg: String) {
        _toastMessage.value = msg
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(3200)
            _toastMessage.value = null
        }
    }

    fun openDialog(dialog: ActiveDialog) {
        if (dialog == ActiveDialog.SETUP_WIZARD) refreshWizardStatus()
        if (dialog == ActiveDialog.NETWORK_SWITCHER) refreshNetworkFromJson(networkMonitor.getStatusJson())
        if (dialog == ActiveDialog.GIT_UPDATER) refreshUpdaterStatus()
        if (dialog == ActiveDialog.GAC_LOGIN) syncGacSessionToUi()
        _activeDialog.value = dialog
    }

    fun closeDialogs() {
        _activeDialog.value = ActiveDialog.NONE
        _appActionTarget.value = null
        _pickingQuickSlotIndex.value = null
    }

    fun setAppActionTarget(app: InstalledAppInfo?) {
        _appActionTarget.value = app
    }

    fun toggleTheme() {
        val next = !_darkTheme.value
        _darkTheme.value = next
        prefs.edit().putString("theme_mode", if (next) "dark" else "light").apply()
    }

    fun cycleBottomSafePadding() {
        val next = when (_bottomSafePaddingDp.value) {
            16 -> 28
            28 -> 40
            else -> 16
        }
        _bottomSafePaddingDp.value = next
        prefs.edit().putInt("bottom_safe_dp", next).apply()
        showToast("ปรับระยะเผื่อขอบล่างสำหรับแถบแอร์เป็น ${next}dp")
    }

    // ==================== Clock & Live Weather ====================

    private fun startClockLoop() {
        val thDays = arrayOf("อา.", "จ.", "อ.", "พ.", "พฤ.", "ศ.", "ส.")
        val thMonths = arrayOf(
            "ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.",
            "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค."
        )
        scope.launch {
            while (isActive) {
                val cal = Calendar.getInstance()
                val hh = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
                val mm = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
                _clockTime.value = "$hh:$mm"
                val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
                val dom = cal.get(Calendar.DAY_OF_MONTH)
                val mon = cal.get(Calendar.MONTH)
                _clockDate.value = "${thDays[dow.coerceIn(0, 6)]} $dom ${thMonths[mon.coerceIn(0, 11)]}"
                delay(1000L)
            }
        }
    }

    fun refreshWeatherNow() {
        val m = _maps.value
        fetchWeatherAsync(m.lat, m.lng, if (m.hasGps) "พิกัดรถ" else "กรุงเทพฯ")
        showToast("กำลังอัปเดตสภาพอากาศสดจากพิกัด GPS...")
    }

    private fun fetchWeatherAsync(lat: Double, lng: Double, cityLabel: String = "กรุงเทพฯ") {
        scope.launch(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val urlStr =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng" +
                        "&current=temperature_2m,weather_code,precipitation_probability" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                        "&timezone=auto&forecast_days=2"
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 9000
                }
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val json = JSONObject(body)
                    val cur = json.optJSONObject("current")
                    val daily = json.optJSONObject("daily")
                    val curTemp = cur?.optDouble("temperature_2m", 32.0)?.roundToInt() ?: 32
                    val curCode = cur?.optInt("weather_code", 2) ?: 2
                    val maxArr = daily?.optJSONArray("temperature_2m_max")
                    val minArr = daily?.optJSONArray("temperature_2m_min")
                    val rainArr = daily?.optJSONArray("precipitation_probability_max")
                    val curRain = cur?.optInt("precipitation_probability", -1) ?: -1
                    val rainProb = if (curRain >= 0) curRain else (rainArr?.optInt(0, 0) ?: 0)
                    val tomMax = if (maxArr != null && maxArr.length() > 1) maxArr.optDouble(1, curTemp + 1.0).roundToInt() else curTemp + 1
                    val tomMin = if (minArr != null && minArr.length() > 1) minArr.optDouble(1, curTemp - 6.0).roundToInt() else curTemp - 6
                    val (emoji, label) = weatherCodeToInfo(curCode)
                    val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    _weather.value = WeatherState(
                        tempC = curTemp,
                        rainProbPct = rainProb.coerceIn(0, 100),
                        tomorrowMinC = tomMin,
                        tomorrowMaxC = tomMax,
                        conditionLabel = label,
                        emoji = emoji,
                        locationName = cityLabel,
                        updatedAt = stamp
                    )
                    if (!_vehicle.value.isCloudConnected) {
                        _vehicle.update { it.copy(outsideTempC = curTemp.toDouble()) }
                    }
                }
            } catch (_: Exception) {
                // Keep previous/default weather silently when offline
            } finally {
                conn?.disconnect()
            }
        }
    }

    private fun weatherCodeToInfo(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "ท้องฟ้าแจ่มใส"
        1 -> "🌤️" to "แดดบางส่วน"
        2 -> "⛅" to "มีเมฆบางส่วน"
        3 -> "☁️" to "เมฆมาก"
        45, 48 -> "🌫️" to "มีหมอก"
        51, 53, 55, 61, 63, 65 -> "🌧️" to "ฝนตก"
        80, 81, 82 -> "🌦️" to "ฝนฟ้าคะนอง"
        95, 96, 99 -> "⛈️" to "พายุฝน"
        else -> "⛅" to "ปกติ"
    }

    // ==================== Vehicle Cutout Assets & Color Persistence ====================

    private fun loadVehicleBitmapsAsync() {
        scope.launch(Dispatchers.IO) {
            val map = HashMap<String, ImageBitmap>()
            val paths = AionVColors.ALL.map { it.assetPath }.distinct()
            for (path in paths) {
                try {
                    activity.assets.open(path).use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream)
                        if (bmp != null) map[path] = bmp.asImageBitmap()
                    }
                } catch (_: Exception) {}
            }
            _vehicleBitmaps.value = map
        }
    }

    fun selectVehicleColor(colorCode: String) {
        val spec = AionVColors.find(colorCode)
        prefs.edit().putString("vehicle_color_code", spec.code).apply()
        _vehicle.update { it.copy(colorCode = spec.code) }
        showToast("เปลี่ยนสีรถเป็น ${spec.nameTh} และบันทึกแล้ว")
    }

    fun cycleTpmsUnit() {
        val next = when (_vehicle.value.tpmsUnit) {
            "PSI" -> "BAR"
            "BAR" -> "kPa"
            else -> "PSI"
        }
        _vehicle.update { it.copy(tpmsUnit = next) }
    }

    // ==================== Installed Apps, Quick Apps & Uninstall ====================

    private fun registerPackageReceiver() {
        if (packageReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            activity.registerReceiver(packageReceiver, filter)
            packageReceiverRegistered = true
        } catch (_: Exception) {}
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiverRegistered) return
        try {
            val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                activity.registerReceiver(volumeReceiver, filter)
            }
            volumeReceiverRegistered = true
        } catch (_: Exception) {}
    }

    private fun loadInstalledAppsAsync() {
        scope.launch(Dispatchers.IO) {
            val pm = activity.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val infos = pm.queryIntentActivities(mainIntent, 0)
            val seen = HashSet<String>()
            val list = ArrayList<InstalledAppInfo>()

            for (ri in infos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == activity.packageName || !seen.add(pkg)) continue
                val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val bmp = drawableToBitmap(ri.loadIcon(pm))?.asImageBitmap()
                val resizable = isActivityResizable(ri.activityInfo)
                val isSys = ((ri.activityInfo?.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0
                list.add(InstalledAppInfo(pkg, label, bmp, resizable, isSys))
            }
            list.sortBy { it.label.lowercase(Locale.getDefault()) }
            _installedApps.value = list
        }
    }

    private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        return try {
            val size = 96
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun isActivityResizable(activityInfo: android.content.pm.ActivityInfo?): Boolean {
        if (activityInfo == null) return true
        return try {
            val f = android.content.pm.ActivityInfo::class.java.getDeclaredField("resizeMode")
            f.isAccessible = true
            f.getInt(activityInfo) != 0
        } catch (_: Exception) {
            true
        }
    }

    private fun loadQuickAppSlots(): List<String> {
        val defaultSlots = listOf(
            "com.google.android.apps.maps",
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube",
            "com.android.vending",
            "com.xatori.plugshare"
        )
        val raw = prefs.getString("quick_apps_compose_v2", null)
            ?: prefs.getString("quick_apps_v1", null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val out = MutableList(6) { "" }
                for (i in 0 until minOf(6, arr.length())) {
                    val v = arr.opt(i)
                    out[i] = when (v) {
                        is JSONObject -> v.optString("packageName", "")
                        is String -> v
                        else -> ""
                    }
                }
                return out
            } catch (_: Exception) {}
        }
        return defaultSlots
    }

    private fun saveQuickAppSlots(slots: List<String>) {
        val arr = JSONArray()
        slots.take(6).forEach { arr.put(it) }
        prefs.edit().putString("quick_apps_compose_v2", arr.toString()).commit()
    }

    fun clearQuickAppSlot(index: Int) {
        val list = _quickAppSlots.value.toMutableList()
        if (index !in list.indices) return
        list[index] = ""
        _quickAppSlots.value = list
        saveQuickAppSlots(list)
        showToast("นำแอปออกจากช่องด่วนแล้ว (แตะ + เพื่อเพิ่มแอปใหม่)")
    }

    fun openQuickAppPickerForSlot(index: Int?) {
        val target = index ?: _quickAppSlots.value.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 }
        _pickingQuickSlotIndex.value = target
        _activeDialog.value = ActiveDialog.QUICK_APP_PICKER
    }

    fun assignQuickAppToSlot(pkg: String, slotIndex: Int? = null) {
        val list = _quickAppSlots.value.toMutableList()
        val targetIdx = slotIndex
            ?: _pickingQuickSlotIndex.value
            ?: list.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 }
        if (targetIdx !in list.indices) return
        list[targetIdx] = pkg
        _quickAppSlots.value = list
        saveQuickAppSlots(list)
        val appName = _installedApps.value.firstOrNull { it.packageName == pkg }?.label ?: pkg
        showToast("เพิ่ม $appName ลงช่องแอปด่วนแล้ว")
        _pickingQuickSlotIndex.value = null
        if (_activeDialog.value == ActiveDialog.QUICK_APP_PICKER) {
            _activeDialog.value = ActiveDialog.NONE
        }
    }

    fun launchApp(packageName: String) {
        if (packageName.isBlank()) return
        try {
            val intent = activity.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(intent)
            } else {
                showToast("ไม่พบแอป $packageName บนกล่อง AI Box")
            }
        } catch (e: Exception) {
            showToast("เปิดแอปไม่สำเร็จ: ${e.message}")
        }
    }

    fun uninstallApp(packageName: String) {
        if (packageName.isBlank() || packageName == activity.packageName) return
        val candidates = listOf(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(intent)
                showToast("เปิดหน้าถอนการติดตั้ง $packageName แล้ว")
                return
            } catch (_: Exception) {}
        }
        showToast("ไม่สามารถเปิดหน้าถอนการติดตั้งสำหรับแอปนี้ได้")
    }

    // ==================== Split-Screen Presets & Multi-Window ====================

    private fun defaultSplitPresets(): List<SplitPresetItem> = listOf(
        SplitPresetItem(
            id = "maps_spotify",
            label = "นำทาง + Spotify",
            leftPkg = "com.google.android.apps.maps",
            rightPkg = "com.spotify.music",
            leftName = "Google Maps",
            rightName = "Spotify",
            leftPercent = 60
        ),
        SplitPresetItem(
            id = "maps_ytmusic",
            label = "นำทาง + YT Music",
            leftPkg = "com.google.android.apps.maps",
            rightPkg = "com.google.android.apps.youtube.music",
            leftName = "Google Maps",
            rightName = "YT Music",
            leftPercent = 50
        ),
        SplitPresetItem(
            id = "maps_youtube",
            label = "นำทาง + YouTube",
            leftPkg = "com.google.android.apps.maps",
            rightPkg = "com.google.android.youtube",
            leftName = "Google Maps",
            rightName = "YouTube",
            leftPercent = 50
        )
    )

    private fun loadSplitPresets(): List<SplitPresetItem> {
        val raw = prefs.getString("split_presets_v1", null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val out = mutableListOf<SplitPresetItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pct = o.optInt("leftPercent", 50).let {
                        when {
                            it >= 55 -> 60
                            it <= 45 -> 40
                            else -> 50
                        }
                    }
                    out.add(
                        SplitPresetItem(
                            id = o.optString("id", "preset_$i"),
                            label = o.optString("label", "Split ${i + 1}"),
                            leftPkg = o.optString("leftPkg", "com.google.android.apps.maps"),
                            rightPkg = o.optString("rightPkg", "com.spotify.music"),
                            leftName = o.optString("leftName", "Left"),
                            rightName = o.optString("rightName", "Right"),
                            leftPercent = pct
                        )
                    )
                }
                if (out.isNotEmpty()) return out
            } catch (_: Exception) {}
        }
        return defaultSplitPresets()
    }

    private fun saveSplitPresets(list: List<SplitPresetItem>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("label", p.label)
                put("leftPkg", p.leftPkg)
                put("rightPkg", p.rightPkg)
                put("leftName", p.leftName)
                put("rightName", p.rightName)
                put("leftPercent", p.leftPercent)
                put("ratio", "${p.leftPercent}:${100 - p.leftPercent}")
            })
        }
        prefs.edit().putString("split_presets_v1", arr.toString()).commit()
    }

    fun upsertSplitPreset(preset: SplitPresetItem) {
        val list = _splitPresets.value.toMutableList()
        val idx = list.indexOfFirst { it.id == preset.id }
        if (idx >= 0) list[idx] = preset else list.add(preset)
        _splitPresets.value = list
        saveSplitPresets(list)
        showToast("บันทึกคู่แอป \"${preset.label}\" (${preset.ratioLabel}) แล้ว")
    }

    fun deleteSplitPreset(id: String) {
        val list = _splitPresets.value.filterNot { it.id == id }
        val final = if (list.isEmpty()) defaultSplitPresets() else list
        _splitPresets.value = final
        saveSplitPresets(final)
    }

    fun resetSplitPresets() {
        val defs = defaultSplitPresets()
        _splitPresets.value = defs
        saveSplitPresets(defs)
        showToast("คืนค่า Split-Screen Preset เริ่มต้นแล้ว")
    }

    fun swapSplitPreset(id: String) {
        val list = _splitPresets.value.map { p ->
            if (p.id == id) {
                p.copy(
                    leftPkg = p.rightPkg,
                    rightPkg = p.leftPkg,
                    leftName = p.rightName,
                    rightName = p.leftName,
                    leftPercent = 100 - p.leftPercent
                )
            } else p
        }
        _splitPresets.value = list
        saveSplitPresets(list)
        showToast("สลับฝั่งซ้าย-ขวาแล้ว")
    }

    fun setSplitPresetRatio(id: String, leftPct: Int) {
        val clamped = when {
            leftPct >= 55 -> 60
            leftPct <= 45 -> 40
            else -> 50
        }
        lastSplitLeftPct = clamped
        val list = _splitPresets.value.map { p ->
            if (p.id == id) p.copy(leftPercent = clamped) else p
        }
        _splitPresets.value = list
        saveSplitPresets(list)
    }

    fun launchSplitPreset(preset: SplitPresetItem) {
        val pm = activity.packageManager
        val leftIntent = pm.getLaunchIntentForPackage(preset.leftPkg)
        val rightIntent = pm.getLaunchIntentForPackage(preset.rightPkg)

        if (leftIntent == null && rightIntent == null) {
            showToast("ไม่พบทั้ง 2 แอปบนกล่อง AI Box กรุณาติดตั้งแอปก่อน")
            return
        }
        if (leftIntent == null || rightIntent == null) {
            val single = (leftIntent ?: rightIntent)!!
            single.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { activity.startActivity(single) } catch (_: Exception) {}
            val missing = if (leftIntent == null) preset.leftName else preset.rightName
            showToast("ไม่พบ $missing — เปิดอีกแอปแบบเต็มจอแทนแล้ว")
            return
        }

        val leftRi = pm.resolveActivity(leftIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val rightRi = pm.resolveActivity(rightIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val unresizable = when {
            !isActivityResizable(leftRi?.activityInfo) -> preset.leftName
            !isActivityResizable(rightRi?.activityInfo) -> preset.rightName
            else -> null
        }

        val bounds = getScreenBounds()
        val splitX = (bounds.width() * preset.leftPercent / 100.0).toInt().coerceIn(1, (bounds.width() - 1).coerceAtLeast(1))
        val leftRect = Rect(0, 0, splitX, bounds.height())
        val rightRect = Rect(splitX, 0, bounds.width(), bounds.height())

        leftIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        rightIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )

        val helper = SplitScreenAccessibilityService.instance
        startWithBounds(leftIntent, leftRect)
        if (helper != null) {
            mainHandler.postDelayed({
                helper.triggerSplitDock()
                mainHandler.postDelayed({
                    startWithBounds(rightIntent, rightRect)
                }, 420L)
            }, 460L)
        } else {
            mainHandler.postDelayed({
                startWithBounds(rightIntent, rightRect)
            }, 420L)
        }

        val supportsFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        val msg = when {
            unresizable != null -> "เปิดคู่แอป (${preset.ratioLabel}) — หมายเหตุ: $unresizable อาจล็อกขนาดหน้าจอ"
            !supportsFreeform && preset.leftPercent != 50 -> "ส่งคำสั่งแบ่งจอ (${preset.ratioLabel}) แล้ว — หากเฟิร์มแวร์ล็อก 50/50 สามารถลากเส้นแบ่งเพิ่มได้"
            helper != null -> "เปิดคู่แอป ${preset.leftName} + ${preset.rightName} (${preset.ratioLabel}) แล้ว"
            else -> "ส่งคำสั่งเปิด Multi-Window (${preset.ratioLabel}) แล้ว (แนะนำเปิด Accessibility Shortcut เพื่อช่วยแบ่งจอ)"
        }
        showToast(msg)
    }

    private fun getScreenBounds(): Rect {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.windowManager.currentWindowMetrics.bounds
        } else {
            val dm = activity.resources.displayMetrics
            Rect(0, 0, dm.widthPixels, dm.heightPixels)
        }
    }

    private fun startWithBounds(intent: Intent, bounds: Rect?) {
        if (bounds != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                val opts = ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()
                activity.startActivity(intent, opts)
                return
            } catch (_: Exception) {}
        }
        try {
            activity.startActivity(intent)
        } catch (_: Exception) {}
    }

    // ==================== MediaSession & Volume Bridge ====================

    fun refreshMediaSnapshot() {
        val json = JSONObject(MediaPlaybackListenerService.getStatusJson(activity))
        val art = MediaPlaybackListenerService.latestArtworkBitmap?.asImageBitmap()
        val activePkg = json.optString("packageName", "")
        val prefPkg = json.optString("preferredPackage", "")
        val activeSet = HashSet<String>()
        val activeArr = json.optJSONArray("activeSessionPackages")
        if (activeArr != null) {
            for (i in 0 until activeArr.length()) {
                val p = activeArr.optString(i, "")
                if (p.isNotBlank()) activeSet.add(p)
            }
        }
        val selectedPkg = activePkg.ifBlank { prefPkg.ifBlank { "com.spotify.music" } }
        val pm = activity.packageManager
        val baseSources = listOf(
            Triple("spotify", "Spotify", "com.spotify.music"),
            Triple("ytmusic", "YT Music", "com.google.android.apps.youtube.music"),
            Triple("youtube", "YouTube", "com.google.android.youtube")
        )
        val sourceList = baseSources.map { (id, label, pkg) ->
            MediaSourceOption(
                id = id,
                label = label,
                packageName = pkg,
                installed = pm.getLaunchIntentForPackage(pkg) != null,
                hasActiveSession = pkg in activeSet,
                selected = selectedPkg == pkg
            )
        }.toMutableList()
        for (extraPkg in activeSet) {
            if (sourceList.none { it.packageName == extraPkg }) {
                val label = try {
                    val ai = pm.getApplicationInfo(extraPkg, 0)
                    pm.getApplicationLabel(ai).toString().take(12)
                } catch (_: Exception) {
                    extraPkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                }
                sourceList.add(
                    MediaSourceOption(
                        id = extraPkg,
                        label = label,
                        packageName = extraPkg,
                        installed = true,
                        hasActiveSession = true,
                        selected = selectedPkg == extraPkg
                    )
                )
            }
        }

        _media.value = MediaState(
            hasSession = json.optBoolean("hasSession", false),
            permissionGranted = json.optBoolean("permissionGranted", false),
            packageName = activePkg,
            selectedSourcePkg = selectedPkg,
            sources = sourceList,
            sourceName = json.optString("sourceName", "SPOTIFY / YT MUSIC"),
            title = json.optString("title", "").ifBlank { "พร้อมเล่นเพลง" },
            artist = json.optString("artist", "").ifBlank {
                if (json.optBoolean("permissionGranted", false)) "เปิด Spotify หรือ YouTube Music เพื่อเล่นเพลง" else "อนุญาต Media Listener เพื่อดึงข้อมูลจริง"
            },
            playing = json.optBoolean("playing", false),
            positionMs = json.optLong("positionMs", 0L),
            durationMs = json.optLong("durationMs", 210_000L).coerceAtLeast(1000L),
            artwork = art,
            volumePercent = json.optInt("volumePercent", 65),
            volumeMode = json.optString("volumeMode", "stream")
        )
    }

    fun selectMediaSource(pkg: String, forceOpen: Boolean = false) {
        if (pkg.isBlank()) return
        val switched = if (forceOpen) {
            MediaPlaybackListenerService.preferredSourcePkg = pkg
            MediaPlaybackListenerService.openActiveMediaApp(activity, fallbackPkg = pkg)
        } else {
            MediaPlaybackListenerService.selectMediaSource(activity, pkg, launchIfInactive = true)
        }
        mainHandler.postDelayed({ refreshMediaSnapshot() }, 200L)
        if (!switched) {
            showToast("ไม่พบแอปสื่อที่เลือกบนกล่อง AI Box")
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun onMediaChangedFromService(jsonStr: String) {
        scope.launch { refreshMediaSnapshot() }
    }

    private fun startMediaProgressTicker() {
        scope.launch {
            while (isActive) {
                delay(1000L)
                val m = _media.value
                if (m.playing) {
                    _media.update {
                        it.copy(positionMs = (it.positionMs + 1000L).coerceAtMost(it.durationMs))
                    }
                }
            }
        }
    }

    fun mediaControl(action: String) {
        MediaPlaybackListenerService.controlPlayback(activity, action)
        mainHandler.postDelayed({ refreshMediaSnapshot() }, 250L)
    }

    fun setVolumePercent(pct: Int) {
        val actual = MediaPlaybackListenerService.setVolumePercent(activity, pct)
        val mode = MediaPlaybackListenerService.getVolumeMode(activity)
        _media.update { it.copy(volumePercent = actual, volumeMode = mode) }
    }

    fun adjustVolume(direction: Int) {
        val actual = MediaPlaybackListenerService.adjustVolume(activity, direction)
        val mode = MediaPlaybackListenerService.getVolumeMode(activity)
        _media.update { it.copy(volumePercent = actual, volumeMode = mode) }
        if (mode == "fixed_carplay") {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val panel = Intent("android.settings.panel.action.VOLUME").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (panel.resolveActivity(activity.packageManager) != null) {
                        activity.startActivity(panel)
                        return
                    }
                }
            } catch (_: Exception) {}
            showToast("กล่องล็อกสัญญาณเสียงคงที่ผ่าน CarPlay — ปรับระดับเสียงที่ปุ่มพวงมาลัยรถ")
        }
    }

    fun openActiveMediaApp() {
        val ok = MediaPlaybackListenerService.openActiveMediaApp(activity)
        if (!ok) {
            showToast("ไม่พบ Spotify / YouTube Music บนกล่อง AI Box")
        }
    }

    // ==================== Real Google Maps Navigation & Windowing ====================

    private fun loadInitialMapsState(): MapsNavState {
        val home = prefs.getString("nav_home_dest", "") ?: ""
        val work = prefs.getString("nav_work_dest", "") ?: ""
        val apiKey = prefs.getString("google_maps_api_key", "") ?: ""
        val preferMode = prefs.getString("maps_prefer_mode", "center") ?: "center"
        val installed = activity.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        return MapsNavState(
            isMapsInstalled = installed,
            supportsFreeform = hasFreeformSupport(),
            preferWindowMode = preferMode,
            googleMapsApiKey = apiKey,
            homeDestination = home,
            workDestination = work
        )
    }

    fun hasFreeformSupport(): Boolean {
        val hasFeature = try {
            activity.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        } catch (_: Exception) {
            false
        }
        if (hasFeature) return true
        return try {
            Settings.Global.getInt(activity.contentResolver, "enable_freeform_support", 0) == 1
        } catch (_: Exception) {
            false
        }
    }

    fun setPreferredMapsWindowMode(mode: String) {
        val clean = when (mode) {
            "split", "fullscreen", "center" -> mode
            else -> "center"
        }
        prefs.edit().putString("maps_prefer_mode", clean).apply()
        _maps.update { it.copy(preferWindowMode = clean) }
    }

    private fun showOverlayReturnPill() {
        val a11y = SplitScreenAccessibilityService.instance
        if (a11y != null && a11y.showMapsReturnPill()) {
            return
        }
        if (!Settings.canDrawOverlays(activity)) return
        mainHandler.post {
            try {
                hideAppOverlayReturnPillInternal()
                val wm = activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return@post
                val dp = activity.resources.displayMetrics.density
                val container = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((10 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
                    background = GradientDrawable().apply {
                        setColor(AndroidColor.parseColor("#E60D1722"))
                        cornerRadius = 24 * dp
                        setStroke((1.5f * dp).toInt(), AndroidColor.parseColor("#29E3FF"))
                    }
                    elevation = 16 * dp
                }
                fun pillBtn(label: String, bgHex: String, textHex: String, marginRight: Boolean, onClick: () -> Unit): TextView {
                    return TextView(activity).apply {
                        text = label
                        setTextColor(AndroidColor.parseColor(textHex))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
                        background = GradientDrawable().apply {
                            setColor(AndroidColor.parseColor(bgHex))
                            cornerRadius = 18 * dp
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            if (marginRight) marginEnd = (6 * dp).toInt()
                        }
                        setOnClickListener { onClick() }
                    }
                }
                container.addView(
                    pillBtn("⌂ กลับโฮม AION V", "#29E3FF", "#002B38", true) {
                        returnToLauncherHome()
                    }
                )
                container.addView(
                    pillBtn("✕", "#1B2632", "#A9B8C6", false) {
                        hideOverlayReturnPill()
                    }
                )
                val lpType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    lpType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = (10 * dp).toInt()
                }
                wm.addView(container, params)
                appOverlayReturnPill = container
            } catch (_: Exception) {}
        }
    }

    fun hideOverlayReturnPill() {
        SplitScreenAccessibilityService.instance?.hideMapsReturnPill()
        mainHandler.post { hideAppOverlayReturnPillInternal() }
    }

    private fun hideAppOverlayReturnPillInternal() {
        val v = appOverlayReturnPill ?: return
        appOverlayReturnPill = null
        try {
            val wm = activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.removeViewImmediate(v)
        } catch (_: Exception) {
            try {
                val wm = activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.removeView(v)
            } catch (_: Exception) {}
        }
    }

    fun returnToLauncherHome() {
        hideOverlayReturnPill()
        _maps.update { it.copy(mapsLaunchedMode = "idle") }
        try {
            val intent = Intent(activity, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            activity.startActivity(intent)
        } catch (_: Exception) {
            SplitScreenAccessibilityService.instance?.performHomeAction()
        }
    }

    private fun initThaiTts() {
        try {
            tts = TextToSpeech(activity) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val res = tts?.setLanguage(Locale("th", "TH"))
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!ttsReady) {
                        tts?.setLanguage(Locale.US)
                        ttsReady = true
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun speakGuidance(text: String) {
        if (_maps.value.voiceMuted || !ttsReady || text.isBlank()) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nav_${System.currentTimeMillis()}")
        } catch (_: Exception) {}
    }

    fun toggleMapVoiceMuted() {
        val next = !_maps.value.voiceMuted
        _maps.update { it.copy(voiceMuted = next) }
        showToast(if (next) "ปิดเสียงนำทางแล้ว" else "เปิดเสียงนำทางแล้ว")
    }

    fun toggleMapEvPins() {
        val next = !_maps.value.showEvPins
        _maps.update { it.copy(showEvPins = next) }
        if (next) {
            fetchNearbyEvChargers(_maps.value.lat, _maps.value.lng, force = false)
        }
    }

    fun toggleMapNorthUp() {
        _maps.update { it.copy(northUp = !it.northUp) }
    }

    fun onMapUserPanned() {
        _maps.update { it.copy(followCar = false) }
    }

    fun recenterMap() {
        _maps.update {
            it.copy(
                followCar = true,
                mapCommand = "recenter",
                mapCommandSeq = it.mapCommandSeq + 1
            )
        }
    }

    fun sendMapZoom(delta: Float) {
        _maps.update {
            it.copy(
                mapCommand = if (delta >= 0) "zoom_in" else "zoom_out",
                mapCommandSeq = it.mapCommandSeq + 1
            )
        }
    }

    fun clearMapSearchResults() {
        _maps.update { it.copy(searchResults = emptyList(), searching = false) }
    }

    private fun computeArrivalSoc(remainKm: Double): Int {
        val v = _vehicle.value
        val cons = v.consumptionKwh100.coerceIn(8.0, 35.0)
        val packKwh = 75.3
        val usedPct = ((remainKm * cons) / 100.0) / packKwh * 100.0
        return (v.socPct - usedPct).roundToInt().coerceIn(0, 100)
    }

    private fun formatDistTh(meters: Double): String {
        return if (meters >= 1000.0) {
            String.format(Locale.US, "%.1f กม.", meters / 1000.0)
        } else {
            val rounded = ((meters / 10.0).roundToInt() * 10).coerceAtLeast(0)
            "$rounded ม."
        }
    }

    private fun formatEtaTime(durationSec: Double): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.SECOND, durationSec.roundToInt().coerceAtLeast(0))
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
    }

    private fun parseLatLngPair(raw: String): Pair<Double, Double>? {
        val m = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""").matchEntire(raw) ?: return null
        val lat = m.groupValues[1].toDoubleOrNull() ?: return null
        val lng = m.groupValues[2].toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lng in -180.0..180.0) lat to lng else null
    }

    fun searchPlacesInPane(query: String, autoStartFirst: Boolean = false) {
        val q = query.trim()
        if (q.isEmpty()) {
            _maps.update { it.copy(searchResults = emptyList(), searching = false) }
            return
        }
        parseLatLngPair(q)?.let { (lat, lng) ->
            if (autoStartFirst) {
                startInPaneNavigation(lat, lng, q)
            } else {
                _maps.update {
                    it.copy(
                        searchResults = listOf(MapPlaceCandidate("พิกัดที่ระบุ", String.format(Locale.US, "%.5f, %.5f", lat, lng), lat, lng)),
                        searching = false
                    )
                }
            }
            return
        }

        _maps.update { it.copy(searching = true) }
        val apiKey = _maps.value.googleMapsApiKey.trim()
        val curLat = _maps.value.lat
        val curLng = _maps.value.lng

        scope.launch(Dispatchers.IO) {
            val found = ArrayList<MapPlaceCandidate>()
            try {
                if (apiKey.isNotBlank()) {
                    val enc = Uri.encode(q)
                    val urlStr = "https://maps.googleapis.com/maps/api/geocode/json?address=$enc&language=th&region=th&key=${Uri.encode(apiKey)}"
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 9000; readTimeout = 9000
                    }
                    try {
                        val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val obj = JSONObject(txt)
                        val arr = obj.optJSONArray("results")
                        if (arr != null) {
                            for (i in 0 until minOf(5, arr.length())) {
                                val item = arr.getJSONObject(i)
                                val loc = item.optJSONObject("geometry")?.optJSONObject("location") ?: continue
                                val addr = item.optString("formatted_address", q)
                                val shortName = addr.substringBefore(",").trim().ifBlank { q }
                                found.add(MapPlaceCandidate(shortName, addr, loc.optDouble("lat"), loc.optDouble("lng")))
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                if (found.isEmpty()) {
                    val enc = Uri.encode(q)
                    val viewBox = String.format(
                        Locale.US,
                        "&viewbox=%.3f,%.3f,%.3f,%.3f",
                        curLng - 0.8, curLat + 0.8, curLng + 0.8, curLat - 0.8
                    )
                    val urlStr = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&accept-language=th&q=$enc$viewBox"
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 9000; readTimeout = 9000
                        setRequestProperty("User-Agent", "AionVCockpitLauncher/2.2.0 (Android AI Box)")
                    }
                    try {
                        val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val arr = JSONArray(txt)
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val lat = item.optString("lat").toDoubleOrNull() ?: continue
                            val lng = item.optString("lon").toDoubleOrNull() ?: continue
                            val display = item.optString("display_name", q)
                            val name = item.optString("name", "").ifBlank { display.substringBefore(",") }
                            found.add(MapPlaceCandidate(name, display, lat, lng))
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            } catch (_: Exception) {}

            if (found.isEmpty()) {
                _maps.update { it.copy(searching = false, searchResults = emptyList()) }
                showToast("ไม่พบสถานที่ \"$q\" — ลองระบุคำค้นให้ชัดขึ้นหรือเปิด Google Maps เต็มจอ")
            } else if (autoStartFirst) {
                val first = found.first()
                _maps.update { it.copy(searching = false, searchResults = emptyList()) }
                startInPaneNavigation(first.lat, first.lng, first.name)
            } else {
                _maps.update { it.copy(searching = false, searchResults = found) }
            }
        }
    }

    fun startInPaneNavigation(destLat: Double, destLng: Double, destName: String) {
        val startLat = _maps.value.lat
        val startLng = _maps.value.lng
        val apiKey = _maps.value.googleMapsApiKey.trim()
        _maps.update {
            it.copy(
                routeLoading = true,
                searchResults = emptyList(),
                destName = destName.ifBlank { "ปลายทาง" },
                destLat = destLat,
                destLng = destLng
            )
        }
        scope.launch(Dispatchers.IO) {
            var routeCoords = ArrayList<Pair<Double, Double>>()
            var steps = ArrayList<NavRouteStep>()
            var totalDistM = 0.0
            var totalDurS = 0.0

            try {
                if (apiKey.isNotBlank()) {
                    val urlStr = String.format(
                        Locale.US,
                        "https://maps.googleapis.com/maps/api/directions/json?origin=%.6f,%.6f&destination=%.6f,%.6f&language=th&mode=driving&key=%s",
                        startLat, startLng, destLat, destLng, Uri.encode(apiKey)
                    )
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10000; readTimeout = 10000
                    }
                    try {
                        val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val obj = JSONObject(txt)
                        val route = obj.optJSONArray("routes")?.optJSONObject(0)
                        val leg = route?.optJSONArray("legs")?.optJSONObject(0)
                        if (route != null && leg != null) {
                            totalDistM = leg.optJSONObject("distance")?.optDouble("value", 0.0) ?: 0.0
                            totalDurS = leg.optJSONObject("duration")?.optDouble("value", 0.0) ?: 0.0
                            val poly = route.optJSONObject("overview_polyline")?.optString("points", "") ?: ""
                            routeCoords = decodeGooglePolyline(poly)
                            val stArr = leg.optJSONArray("steps")
                            if (stArr != null) {
                                for (i in 0 until stArr.length()) {
                                    val s = stArr.getJSONObject(i)
                                    val htmlInstr = s.optString("html_instructions", "").replace(Regex("<[^>]+>"), " ").trim()
                                    val man = s.optString("maneuver", "")
                                    val dM = s.optJSONObject("distance")?.optDouble("value", 0.0) ?: 0.0
                                    val sl = s.optJSONObject("start_location")
                                    steps.add(
                                        NavRouteStep(
                                            instructionTh = htmlInstr.ifBlank { "ตรงไป" },
                                            maneuverArrow = arrowFromManeuver(man),
                                            roadName = htmlInstr.take(40),
                                            distanceMeters = dM,
                                            lat = sl?.optDouble("lat", startLat) ?: startLat,
                                            lng = sl?.optDouble("lng", startLng) ?: startLng
                                        )
                                    )
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }

                if (routeCoords.size < 2) {
                    val urlStr = String.format(
                        Locale.US,
                        "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
                        startLng, startLat, destLng, destLat
                    )
                    val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10000; readTimeout = 10000
                        setRequestProperty("User-Agent", "AionVCockpitLauncher/2.3.1")
                    }
                    try {
                        val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val obj = JSONObject(txt)
                        val route = obj.optJSONArray("routes")?.optJSONObject(0)
                        if (route != null) {
                            totalDistM = route.optDouble("distance", 0.0)
                            totalDurS = route.optDouble("duration", 0.0)
                            val coords = route.optJSONObject("geometry")?.optJSONArray("coordinates")
                            if (coords != null) {
                                for (i in 0 until coords.length()) {
                                    val pt = coords.getJSONArray(i)
                                    routeCoords.add(pt.getDouble(1) to pt.getDouble(0))
                                }
                            }
                            val osrmSteps = route.optJSONArray("legs")?.optJSONObject(0)?.optJSONArray("steps")
                            if (osrmSteps != null) {
                                for (i in 0 until osrmSteps.length()) {
                                    val s = osrmSteps.getJSONObject(i)
                                    val manObj = s.optJSONObject("maneuver")
                                    val mType = manObj?.optString("type", "") ?: ""
                                    val mMod = manObj?.optString("modifier", "") ?: ""
                                    val locArr = manObj?.optJSONArray("location")
                                    val road = s.optString("name", "").ifBlank { s.optString("ref", "") }
                                    val dist = s.optDouble("distance", 0.0)
                                    val (arrow, instr) = thaiOsrmManeuver(mType, mMod, road)
                                    steps.add(
                                        NavRouteStep(
                                            instructionTh = instr,
                                            maneuverArrow = arrow,
                                            roadName = road.ifBlank { instr },
                                            distanceMeters = dist,
                                            lat = if (locArr != null && locArr.length() >= 2) locArr.getDouble(1) else startLat,
                                            lng = if (locArr != null && locArr.length() >= 2) locArr.getDouble(0) else startLng
                                        )
                                    )
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            } catch (_: Exception) {}

            if (routeCoords.size < 2) {
                _maps.update { it.copy(routeLoading = false) }
                showToast("คำนวณเส้นทางไม่สำเร็จ — ตรวจสอบอินเทอร์เน็ตหรือกดเปิด Google Maps เต็มจอ")
                return@launch
            }

            val ptsJson = JSONArray().apply {
                routeCoords.forEach { (la, ln) ->
                    put(JSONArray().apply { put(la); put(ln) })
                }
            }.toString()
            val remainKm = totalDistM / 1000.0
            val remainMin = (totalDurS / 60.0).roundToInt().coerceAtLeast(1)
            val etaStr = formatEtaTime(totalDurS)
            val arrivalSoc = computeArrivalSoc(remainKm)
            val firstStep = steps.firstOrNull()

            cachedRouteCoords = routeCoords
            activeRouteSteps = steps
            activeStepIdx = 0
            lastSpokenStepIdx = -1
            mockRouteCursor = 0

            _maps.update { cur ->
                cur.copy(
                    routeActive = true,
                    routeLoading = false,
                    routeRemainKm = remainKm,
                    routeRemainMin = remainMin,
                    routeEtaTime = etaStr,
                    arrivalSocPct = arrivalSoc,
                    nextArrow = firstStep?.maneuverArrow ?: "↑",
                    nextDistText = formatDistTh(firstStep?.distanceMeters ?: totalDistM),
                    nextRoadText = firstStep?.roadName ?: destName,
                    routePointsJson = ptsJson,
                    routeSeq = cur.routeSeq + 1,
                    followCar = true
                )
            }
            speakGuidance("เริ่มนำทางไป ${destName} ระยะทาง ${String.format(Locale.US, "%.1f", remainKm)} กิโลเมตร")
            lastSpokenStepIdx = 0
        }
    }

    fun cancelInPaneNavigation() {
        activeRouteSteps = emptyList()
        cachedRouteCoords = emptyList()
        activeStepIdx = 0
        lastSpokenStepIdx = -1
        _maps.update { cur ->
            cur.copy(
                routeActive = false,
                routeLoading = false,
                destName = "",
                routePointsJson = "[]",
                routeSeq = cur.routeSeq + 1,
                nextDistText = "",
                nextRoadText = "",
                arrivalSocPct = null,
                followCar = true
            )
        }
        showToast("ยกเลิกเส้นทางนำทางแล้ว")
    }

    fun fetchNearbyEvChargers(lat: Double, lng: Double, force: Boolean = false) {
        if (!force && cachedEvPins.isNotEmpty()) {
            val moved = distanceMeters(lat, lng, lastEvFetchLat, lastEvFetchLng)
            if (moved < 2500.0) return
        }
        lastEvFetchLat = lat
        lastEvFetchLng = lng
        scope.launch(Dispatchers.IO) {
            val pins = ArrayList<EvStationPin>()
            try {
                val query = "[out:json][timeout:10];node[\"amenity\"=\"charging_station\"](around:6000,$lat,$lng);out 20;"
                val urlStr = "https://overpass-api.de/api/interpreter?data=${Uri.encode(query)}"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000; readTimeout = 9000
                    setRequestProperty("User-Agent", "AionVCockpitLauncher/2.3.1")
                }
                try {
                    val txt = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val elems = JSONObject(txt).optJSONArray("elements")
                    if (elems != null) {
                        for (i in 0 until elems.length()) {
                            val el = elems.getJSONObject(i)
                            val la = el.optDouble("lat", Double.NaN)
                            val ln = el.optDouble("lon", Double.NaN)
                            if (!la.isFinite() || !ln.isFinite()) continue
                            val tags = el.optJSONObject("tags")
                            val name = tags?.optString("name", "")?.ifBlank {
                                tags.optString("operator", "")
                            }?.ifBlank { "สถานีชาร์จ EV" } ?: "สถานีชาร์จ EV"
                            pins.add(EvStationPin(name, la, ln))
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {}

            if (pins.isEmpty()) {
                // Curated fallback pins near Bangkok center so UI shows EV pins even if Overpass times out
                if (lat in 13.5..14.0 && lng in 100.3..100.8) {
                    pins.add(EvStationPin("PTT EV Station PluZ", lat + 0.008, lng + 0.006))
                    pins.add(EvStationPin("EA Anywhere Central", lat - 0.006, lng + 0.009))
                    pins.add(EvStationPin("MG / EVolt SuperCharge", lat + 0.005, lng - 0.008))
                }
            }
            cachedEvPins = pins
            val json = JSONArray().apply {
                pins.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("lat", p.lat)
                        put("lng", p.lng)
                    })
                }
            }.toString()
            _maps.update { it.copy(evPinsJson = json) }
        }
    }

    fun showNearbyEvChargersList() {
        val m = _maps.value
        val cur = cachedEvPins
        if (cur.isEmpty()) {
            fetchNearbyEvChargers(m.lat, m.lng, force = true)
            showToast("กำลังค้นหาสถานีชาร์จ EV ใกล้รถ...")
            return
        }
        val sorted = cur.sortedBy { distanceMeters(m.lat, m.lng, it.lat, it.lng) }.take(5)
        val candidates = sorted.map {
            val dKm = distanceMeters(m.lat, m.lng, it.lat, it.lng) / 1000.0
            MapPlaceCandidate(it.name, String.format(Locale.US, "ห่างประมาณ %.1f กม.", dKm), it.lat, it.lng)
        }
        _maps.update { it.copy(searchResults = candidates, showEvPins = true) }
    }

    private fun updateLiveRouteProgress(curLat: Double, curLng: Double) {
        if (!_maps.value.routeActive || activeRouteSteps.isEmpty()) return
        val step = activeRouteSteps.getOrNull(activeStepIdx) ?: return
        val distToStep = distanceMeters(curLat, curLng, step.lat, step.lng)
        if (distToStep < 38.0 && activeStepIdx < activeRouteSteps.lastIndex) {
            activeStepIdx++
            val next = activeRouteSteps[activeStepIdx]
            if (lastSpokenStepIdx != activeStepIdx) {
                lastSpokenStepIdx = activeStepIdx
                speakGuidance(next.instructionTh)
            }
        }
        val curStep = activeRouteSteps[activeStepIdx]
        val remDistM = distanceMeters(curLat, curLng, _maps.value.destLat, _maps.value.destLng)
        val remKm = remDistM / 1000.0
        val avgMps = (_maps.value.speedKmh / 3.6).coerceAtLeast(8.5)
        val remDurS = remDistM / avgMps
        _maps.update {
            it.copy(
                nextArrow = curStep.maneuverArrow,
                nextDistText = formatDistTh(distanceMeters(curLat, curLng, curStep.lat, curStep.lng)),
                nextRoadText = curStep.roadName,
                routeRemainKm = remKm,
                routeRemainMin = (remDurS / 60.0).roundToInt().coerceAtLeast(1),
                routeEtaTime = formatEtaTime(remDurS),
                arrivalSocPct = computeArrivalSoc(remKm)
            )
        }
    }

    private fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, out)
        return out[0].toDouble()
    }

    private fun arrowFromManeuver(m: String): String = when {
        m.contains("uturn") -> "↺"
        m.contains("left") && m.contains("slight") -> "↖"
        m.contains("right") && m.contains("slight") -> "↗"
        m.contains("left") -> "↰"
        m.contains("right") -> "↱"
        else -> "↑"
    }

    private fun thaiOsrmManeuver(type: String, mod: String, road: String): Pair<String, String> {
        val r = if (road.isNotBlank()) "เข้าสู่ $road" else ""
        return when (type) {
            "arrive" -> "🏁" to "ถึงจุดหมายปลายทางแล้ว"
            "depart" -> "↑" to (if (road.isNotBlank()) "เริ่มขับไปตาม $road" else "เริ่มออกเดินทาง")
            "turn", "end of road", "fork", "ramp" -> when {
                mod.contains("uturn") -> "↺" to "กลับรถ $r".trim()
                mod.contains("slight left") -> "↖" to "เบี่ยงซ้าย $r".trim()
                mod.contains("slight right") -> "↗" to "เบี่ยงขวา $r".trim()
                mod.contains("left") -> "↰" to "เลี้ยวซ้าย $r".trim()
                mod.contains("right") -> "↱" to "เลี้ยวขวา $r".trim()
                else -> "↑" to (if (road.isNotBlank()) "ตรงไปตาม $road" else "ตรงไป")
            }
            "roundabout" -> "⟳" to "เข้าวงเวียน $r".trim()
            else -> "↑" to (if (road.isNotBlank()) "ตรงไปตาม $road" else "ตรงไป")
        }
    }

    private fun decodeGooglePolyline(encoded: String): ArrayList<Pair<Double, Double>> {
        val poly = ArrayList<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0
        while (index < len) {
            var b: Int; var shift = 0; var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < len)
            lat += if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            shift = 0; result = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < len)
            lng += if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            poly.add((lat / 1E5) to (lng / 1E5))
        }
        return poly
    }

    private fun refreshMapsInstalled() {
        val installed = activity.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        _maps.update { it.copy(isMapsInstalled = installed) }
    }

    fun onMapsNavChangedFromService(jsonStr: String) {
        scope.launch {
            try {
                val o = JSONObject(jsonStr)
                _maps.update {
                    it.copy(
                        navActive = o.optBoolean("active", false),
                        navTitle = o.optString("title", ""),
                        navText = o.optString("text", ""),
                        navEta = o.optString("eta", "")
                    )
                }
            } catch (_: Exception) {}
        }
    }

    fun updateMapSearchQuery(q: String) {
        _maps.update { it.copy(searchQuery = q) }
    }

    fun saveHomeWorkLocations(homeDest: String, workDest: String, googleMapsApiKey: String = _maps.value.googleMapsApiKey) {
        val h = homeDest.trim()
        val w = workDest.trim()
        val key = googleMapsApiKey.trim()
        prefs.edit()
            .putString("nav_home_dest", h)
            .putString("nav_work_dest", w)
            .putString("google_maps_api_key", key)
            .apply()
        _maps.update { it.copy(homeDestination = h, workDestination = w, googleMapsApiKey = key) }
        showToast("บันทึกการตั้งค่าแผนที่แล้ว")
    }

    fun navigateQuickShortcut(type: String, windowedBounds: Rect? = null) {
        val m = _maps.value
        when (type) {
            "home" -> {
                if (m.homeDestination.isBlank()) {
                    showToast("ยังไม่ได้ตั้งค่าที่อยู่บ้าน — เปิดหน้าตั้งค่าให้แล้ว")
                    openDialog(ActiveDialog.HOME_WORK_CONFIG)
                } else {
                    launchMapsByPreferredMode(m.homeDestination, navigate = true, bounds = windowedBounds)
                }
            }
            "work" -> {
                if (m.workDestination.isBlank()) {
                    showToast("ยังไม่ได้ตั้งค่าที่อยู่ที่ทำงาน — เปิดหน้าตั้งค่าให้แล้ว")
                    openDialog(ActiveDialog.HOME_WORK_CONFIG)
                } else {
                    launchMapsByPreferredMode(m.workDestination, navigate = true, bounds = windowedBounds)
                }
            }
            "ev" -> {
                launchMapsByPreferredMode("สถานีชาร์จรถยนต์ไฟฟ้า EV charging station", navigate = false, bounds = windowedBounds)
            }
        }
    }

    private fun launchMapsByPreferredMode(query: String, navigate: Boolean, bounds: Rect?) {
        when (_maps.value.preferWindowMode) {
            "split" -> launchMapsSplitScreen(query, navigate)
            "fullscreen" -> launchMapsFullscreen(query, navigate)
            else -> if (bounds != null) launchMapsWindowed(bounds, query, navigate) else launchMapsFullscreen(query, navigate)
        }
    }

    private fun buildMapsIntent(query: String, navigate: Boolean): Intent? {
        val pm = activity.packageManager
        val q = query.trim()
        val hasMaps = pm.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        if (q.isNotEmpty()) {
            val uriStr = if (navigate) "google.navigation:q=${Uri.encode(q)}&mode=d" else "geo:0,0?q=${Uri.encode(q)}"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                if (hasMaps) setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(pm) != null) return intent
        }
        val base = pm.getLaunchIntentForPackage("com.google.android.apps.maps")
            ?: if (q.isNotEmpty()) Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${Uri.encode(q)}")) else null
        base?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return base
    }

    fun launchMapsFullscreen(query: String = _maps.value.searchQuery, navigate: Boolean = false) {
        val intent = buildMapsIntent(query, navigate)
        if (intent == null) {
            showToast("ไม่พบแอป Google Maps บนกล่อง AI Box")
            return
        }
        try {
            val opts = ActivityOptions.makeBasic()
            try {
                val m = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                m.invoke(opts, 1) // WINDOWING_MODE_FULLSCREEN
            } catch (_: Exception) {}
            activity.startActivity(intent, opts.toBundle())
            _maps.update { it.copy(mapsLaunchedMode = "fullscreen") }
            showOverlayReturnPill()
            showToast(if (query.isNotBlank()) "เปิด Google Maps จริงเต็มจอ: \"$query\"" else "เปิดแอป Google Maps จริงเต็มจอแล้ว")
        } catch (e: Exception) {
            showToast("เปิด Google Maps ไม่สำเร็จ: ${e.message}")
        }
    }

    fun launchMapsWindowed(bounds: Rect, query: String = _maps.value.searchQuery, navigate: Boolean = false) {
        val intent = buildMapsIntent(query, navigate)
        if (intent == null) {
            showToast("ไม่พบแอป Google Maps บนกล่อง AI Box")
            return
        }
        val freeform = hasFreeformSupport()
        _maps.update { it.copy(supportsFreeform = freeform) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && freeform) {
            try {
                val loc = IntArray(2)
                activity.window.decorView.getLocationOnScreen(loc)
                val screenRect = Rect(
                    bounds.left + loc[0],
                    bounds.top + loc[1],
                    bounds.right + loc[0],
                    bounds.bottom + loc[1]
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                val opts = ActivityOptions.makeBasic().setLaunchBounds(screenRect)
                try {
                    val m = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                    m.invoke(opts, 5) // WINDOWING_MODE_FREEFORM
                } catch (_: Exception) {}
                activity.startActivity(intent, opts.toBundle())
                _maps.update { it.copy(mapsLaunchedMode = "freeform") }
                showOverlayReturnPill()
                showToast("เปิด Google Maps จริงในกรอบกลาง (แตะปุ่มลอยด้านบนเพื่อกลับโฮม)")
                return
            } catch (_: Exception) {}
        }
        // Clean fallback when AI Box firmware blocks Freeform windowing
        if (SplitScreenAccessibilityService.instance != null) {
            launchMapsSplitScreen(query, navigate)
        } else {
            launchMapsFullscreen(query, navigate)
        }
    }

    fun launchMapsSplitScreen(query: String = _maps.value.searchQuery, navigate: Boolean = false) {
        val intent = buildMapsIntent(query, navigate)
        if (intent == null) {
            showToast("ไม่พบแอป Google Maps บนกล่อง AI Box")
            return
        }
        val a11y = SplitScreenAccessibilityService.instance
        if (a11y != null) {
            a11y.triggerSplitDock()
            mainHandler.postDelayed({
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    activity.startActivity(intent)
                    _maps.update { it.copy(mapsLaunchedMode = "split") }
                    showOverlayReturnPill()
                    showToast("เปิด Google Maps จริงแบบแบ่งจอคู่แล้ว")
                } catch (e: Exception) {
                    showToast("เปิดแบ่งจอไม่สำเร็จ — ลองเต็มจอ: ${e.message}")
                }
            }, 180L)
        } else {
            showToast("ยังไม่เปิดสิทธิ์ Accessibility — เปิด Google Maps เต็มจอแทน")
            launchMapsFullscreen(query, navigate)
        }
    }

    // ==================== GPS Speed & Trip A / Trip B ====================

    @SuppressLint("MissingPermission")
    private fun startLocationUpdatesIfAllowed() {
        val granted = activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted || locationListener != null) return
        val lm = activity.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                if (_maps.value.mockDriveActive) return
                val prev = lastGpsLocation
                lastGpsLocation = loc
                val kmh = if (loc.hasSpeed()) (loc.speed * 3.6f).coerceAtLeast(0f) else 0f
                val heading = if (loc.hasBearing()) loc.bearing else _maps.value.headingDeg
                _maps.update {
                    it.copy(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        hasGps = true,
                        speedKmh = kmh,
                        headingDeg = heading
                    )
                }
                if (_maps.value.routeActive) {
                    updateLiveRouteProgress(loc.latitude, loc.longitude)
                }
                if (prev != null) {
                    val distMeters = prev.distanceTo(loc)
                    val dtSec = ((loc.time - prev.time) / 1000L).coerceIn(0L, 60L)
                    if (distMeters in 5f..600f) {
                        accumulateTrip(distMeters / 1000.0, dtSec, kmh.roundToInt())
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        locationListener = listener
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1500L, 3f, listener, Looper.getMainLooper())
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 15f, listener, Looper.getMainLooper())
            }
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { last ->
                _maps.update { it.copy(lat = last.latitude, lng = last.longitude, hasGps = true) }
                fetchWeatherAsync(last.latitude, last.longitude, "พิกัดรถ")
            }
        } catch (_: Exception) {}
    }

    private fun stopLocationUpdates() {
        val listener = locationListener ?: return
        locationListener = null
        try {
            val lm = activity.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm?.removeUpdates(listener)
        } catch (_: Exception) {}
    }

    fun toggleMockDrive() {
        val next = !_maps.value.mockDriveActive
        _maps.update { it.copy(mockDriveActive = next) }
        mockDriveJob?.cancel()
        if (next) {
            showToast("เริ่มจำลองการขับขี่ (ทดสอบความเร็ว GPS & Trip A/B)")
            mockDriveJob = scope.launch {
                var phase = 0.0
                while (isActive) {
                    phase += 0.12
                    val speed = (68.0 + sin(phase) * 28.0 + cos(phase * 1.9) * 9.0).coerceIn(0.0, 125.0)
                    val deltaKm = (speed / 3600.0) * 0.5
                    val eff = (13.4 + (speed / 120.0) * 3.1)
                    if (cachedRouteCoords.size > 1) {
                        mockRouteCursor = (mockRouteCursor + 1).coerceAtMost(cachedRouteCoords.lastIndex)
                        val (rLat, rLng) = cachedRouteCoords[mockRouteCursor]
                        _maps.update {
                            it.copy(
                                lat = rLat,
                                lng = rLng,
                                speedKmh = speed.toFloat(),
                                headingDeg = ((it.headingDeg + 1.8f) % 360f)
                            )
                        }
                        updateLiveRouteProgress(rLat, rLng)
                    } else {
                        _maps.update {
                            it.copy(
                                speedKmh = speed.toFloat(),
                                headingDeg = ((it.headingDeg + 1.8f) % 360f)
                            )
                        }
                    }
                    _vehicle.update { it.copy(consumptionKwh100 = (eff * 10).roundToInt() / 10.0) }
                    accumulateTrip(deltaKm, 1L, speed.roundToInt())
                    delay(500L)
                }
            }
        } else {
            _maps.update { it.copy(speedKmh = 0f) }
            persistTripSlots()
            showToast("หยุดจำลองการขับขี่แล้ว")
        }
    }

    private fun accumulateTrip(deltaKm: Double, deltaSec: Long, speedKmh: Int) {
        _tripA.update {
            it.copy(
                distanceKm = it.distanceKm + deltaKm,
                durationSec = it.durationSec + if (speedKmh > 0 || deltaKm > 0) deltaSec else 0L,
                maxSpeedKmh = maxOf(it.maxSpeedKmh, speedKmh)
            )
        }
        _tripB.update {
            it.copy(
                distanceKm = it.distanceKm + deltaKm,
                durationSec = it.durationSec + if (speedKmh > 0 || deltaKm > 0) deltaSec else 0L,
                maxSpeedKmh = maxOf(it.maxSpeedKmh, speedKmh)
            )
        }
        persistTripSlots()
    }

    private fun loadTripSlot(key: String, defDist: Double, defSec: Long, defMax: Int): TripSlot {
        val raw = prefs.getString("trip_slot_$key", null)
        if (!raw.isNullOrBlank()) {
            try {
                val o = JSONObject(raw)
                return TripSlot(
                    distanceKm = o.optDouble("distanceKm", defDist),
                    durationSec = o.optLong("durationSec", defSec),
                    maxSpeedKmh = o.optInt("maxSpeedKmh", defMax)
                )
            } catch (_: Exception) {}
        }
        return TripSlot(defDist, defSec, defMax)
    }

    private fun persistTripSlots() {
        fun encode(t: TripSlot) = JSONObject().apply {
            put("distanceKm", t.distanceKm)
            put("durationSec", t.durationSec)
            put("maxSpeedKmh", t.maxSpeedKmh)
        }.toString()
        prefs.edit()
            .putString("trip_slot_A", encode(_tripA.value))
            .putString("trip_slot_B", encode(_tripB.value))
            .apply()
    }

    private fun loadTripHistory(): List<SavedTripEntry> {
        val raw = prefs.getString("trip_history_v2", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<SavedTripEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    SavedTripEntry(
                        id = o.optString("id", "t_$i"),
                        slotName = o.optString("slotName", "Trip A"),
                        distanceKm = o.optDouble("distanceKm", 0.0),
                        durationSec = o.optLong("durationSec", 0L),
                        consumptionKwh100 = o.optDouble("consumptionKwh100", 14.2),
                        savedAt = o.optString("savedAt", "")
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveTripHistory(list: List<SavedTripEntry>) {
        val arr = JSONArray()
        list.take(50).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("slotName", e.slotName)
                put("distanceKm", e.distanceKm)
                put("durationSec", e.durationSec)
                put("consumptionKwh100", e.consumptionKwh100)
                put("savedAt", e.savedAt)
            })
        }
        prefs.edit().putString("trip_history_v2", arr.toString()).commit()
    }

    fun resetTrip(slot: String) {
        if (slot == "A") _tripA.value = TripSlot() else _tripB.value = TripSlot()
        persistTripSlots()
        showToast("รีเซ็ต Trip $slot เป็น 0.0 กม. แล้ว")
    }

    fun saveTrip(slot: String) {
        val src = if (slot == "A") _tripA.value else _tripB.value
        val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val entry = SavedTripEntry(
            id = "trip_${System.currentTimeMillis()}",
            slotName = "Trip $slot",
            distanceKm = src.distanceKm,
            durationSec = src.durationSec,
            consumptionKwh100 = _vehicle.value.consumptionKwh100,
            savedAt = stamp
        )
        val updated = listOf(entry) + _tripHistory.value
        _tripHistory.value = updated
        saveTripHistory(updated)
        showToast("บันทึก Trip $slot (${String.format(Locale.US, "%.1f", src.distanceKm)} กม.) ลงประวัติถาวรแล้ว")
    }

    fun clearTripHistory() {
        _tripHistory.value = emptyList()
        saveTripHistory(emptyList())
        showToast("ล้างประวัติ Trip A/B ทั้งหมดแล้ว")
    }

    // ==================== Network Monitor & Switcher ====================

    fun refreshNetworkFromJson(jsonStr: String) {
        try {
            val o = JSONObject(jsonStr)
            _network.update {
                it.copy(
                    online = o.optBoolean("online", false),
                    validated = o.optBoolean("validated", false),
                    transport = o.optString("transport", "none"),
                    networkName = o.optString("networkName", ""),
                    cellularGen = o.optString("cellularGen", ""),
                    signalLevel = o.optInt("signalLevel", -1),
                    linkDownMbps = o.optDouble("linkDownMbps", 0.0),
                    preferredMode = o.optString("preferredMode", "auto"),
                    boundTransport = o.optString("boundTransport", "none"),
                    wifiEnabled = o.optBoolean("wifiEnabled", false),
                    wifiAvailable = o.optBoolean("wifiAvailable", false),
                    hasTelephony = o.optBoolean("hasTelephony", false),
                    simReady = o.optBoolean("simReady", false),
                    canToggleWifi = o.optBoolean("canToggleWifi", false),
                    androidRelease = o.optString("androidRelease", "")
                )
            }
        } catch (_: Exception) {}
    }

    fun onNetworkSwitchResult(jsonStr: String) {
        try {
            val o = JSONObject(jsonStr)
            _network.update {
                it.copy(
                    switchPhase = o.optString("result", "idle"),
                    switchMessage = o.optString("message", ""),
                    preferredMode = o.optString("preferredMode", it.preferredMode)
                )
            }
            val msg = o.optString("message", "")
            if (msg.isNotBlank()) showToast(msg)
        } catch (_: Exception) {}
    }

    fun requestNetworkMode(mode: String) {
        val raw = networkMonitor.requestMode(mode)
        onNetworkSwitchResult(raw)
        refreshNetworkFromJson(networkMonitor.getStatusJson())
    }

    fun openNetworkSettings(section: String) {
        networkMonitor.openNetworkSettings(section)
    }

    // ==================== Setup Wizard & Accessibility Shortcut ====================

    fun refreshWizardStatus() {
        val locationGranted = activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val overlayGranted = Settings.canDrawOverlays(activity)
        val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryOk = pm?.isIgnoringBatteryOptimizations(activity.packageName) == true
        val nm = activity.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val notifOk = (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            (nm?.areNotificationsEnabled() != false)
        val a11yOk = SplitScreenAccessibilityService.instance != null
        val mediaOk = MediaPlaybackListenerService.isListenerEnabled(activity)
        val homeOk = isDefaultHome()
        val gacOk = gacClient.isAuthenticated()
        val restrictedOk = Build.VERSION.SDK_INT < 33 ||
            prefs.getBoolean("restricted_settings_ack", false) ||
            overlayGranted || a11yOk || mediaOk

        _wizardSteps.value = listOf(
            WizardStepStatus(
                "location", "WI-01", "สิทธิ์พิกัด GPS ความแม่นยำสูง", "GPS",
                "ใช้อ่านความเร็วรถจริง, คำนวณระยะทาง Trip A/B และสภาพอากาศสดตามตำแหน่งรถ",
                "กดเปิดหน้าต่างขอสิทธิ์ แล้วเลือก \"ขณะใช้งานแอป\"",
                locationGranted
            ),
            WizardStepStatus(
                "restricted", "WI-02", "ปลดล็อก Restricted Settings (Android 13+)", "Restricted",
                "จำเป็นสำหรับแอปที่ติดตั้งด้วย APK ก่อนเปิด Accessibility และ Notification Listener",
                "เปิดหน้า App Info -> กดเมนู ⋮ มุมขวาบน -> เลือก Allow restricted settings",
                restrictedOk
            ),
            WizardStepStatus(
                "a11y", "WI-03", "Accessibility Shortcut (Home & Back) + Split", "Accessibility",
                "ผูกปุ่มทางลัด Home / Back / Split เข้ากับปุ่ม Accessibility ของระบบ Android แทนปุ่มลอยแยก",
                "เปิดสวิตช์ \"AION V Quick Assist & Split\" และเปิดสวิตช์ Shortcut ด้านล่าง",
                a11yOk
            ),
            WizardStepStatus(
                "media", "WI-04", "Notification Listener (Spotify / Maps HUD)", "Media & Maps",
                "ดึงชื่อเพลง ปกอัลบั้ม ปุ่มควบคุม Spotify/YT Music และสถานะนำทาง/ETA จาก Google Maps จริง",
                "เปิดสวิตช์อนุญาต \"AION V Media Bridge\"",
                mediaOk
            ),
            WizardStepStatus(
                "overlay", "WI-05", "แสดงผลทับแอปอื่น (Multi-Window)", "Overlay",
                "ช่วยให้เปิดคู่แอป Split-Screen และหน้าต่าง Google Maps กรอบกลางบน AI Box ได้ราบรื่น",
                "เปิดสวิตช์ Display over other apps สำหรับ AION V Launcher",
                overlayGranted
            ),
            WizardStepStatus(
                "battery", "WI-06", "ยกเว้นจำกัดแบตเตอรี่เบื้องหลัง", "Battery",
                "ป้องกันระบบ AI Box ปิด Launcher ขณะเปิดแผนที่หรือเพลงทิ้งไว้นานๆ",
                "กดอนุญาต Unrestricted / Ignore battery optimizations",
                batteryOk
            ),
            WizardStepStatus(
                "notifications", "WI-07", "สิทธิ์แจ้งเตือนสถานะรถ (Android 13+)", "Notifications",
                "แจ้งเตือนเมื่อชาร์จแบตเตอรี่เต็มหรือมีความผิดปกติของรถ",
                "กด Allow บนหน้าต่างขอสิทธิ์การแจ้งเตือน",
                notifOk
            ),
            WizardStepStatus(
                "home", "WI-08", "ตั้งเป็นหน้าโฮมหลัก (Default Home)", "Home Role",
                "เมื่อสตาร์ทรถหรือกดปุ่ม Home ของระบบ จะเข้าสู่ AION V Cockpit ทันที",
                "เลือก \"AION V Launcher\" เป็นแอปหน้าโฮมเริ่มต้น",
                homeOk
            ),
            WizardStepStatus(
                "gac", "WI-09", "เข้าสู่ระบบ GAC Cloud (OTP + Snap Captcha)", "GAC Login",
                "เชื่อมข้อมูลรถจริง (SoC, ระยะทาง, TPMS, 12V, อุณหภูมิ, เลขไมล์) ด้วยเบอร์โทร + OTP",
                "กดเปิดหน้าล็อกอิน GAC -> กรอกเบอร์โทร -> เลื่อนจิ๊กซอว์ -> กรอก SMS OTP",
                gacOk
            )
        )
    }

    private fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = activity.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return rm.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = activity.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return ri?.activityInfo?.packageName == activity.packageName
    }

    fun triggerWizardStep(stepId: String) {
        val pkgUri = Uri.parse("package:${activity.packageName}")
        try {
            when (stepId) {
                "location" -> activity.requestPermissions(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    1001
                )
                "restricted" -> {
                    prefs.edit().putBoolean("restricted_settings_ack", true).apply()
                    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    refreshWizardStatus()
                }
                "a11y" -> activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "media" -> activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "overlay" -> activity.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "battery" -> {
                    @SuppressLint("BatteryLife")
                    val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(i)
                }
                "notifications" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002)
                    } else {
                        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                "home" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val rm = activity.getSystemService(RoleManager::class.java)
                        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                            activity.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 1005)
                            return
                        }
                    }
                    activity.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                "gac" -> openDialog(ActiveDialog.GAC_LOGIN)
            }
        } catch (_: Exception) {
            try {
                activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {}
        }
    }

    fun triggerAccessibilityShortcut() {
        val svc = SplitScreenAccessibilityService.instance
        if (svc != null) {
            svc.toggleQuickAssistMenu()
        } else {
            triggerWizardStep("a11y")
            showToast("กรุณาเปิด \"AION V Quick Assist & Split\" และสวิตช์ Shortcut ในหน้า Accessibility")
        }
    }

    // ==================== GAC Cloud Login (Phone + Snap Captcha + OTP ONLY) ====================

    private fun loadInitialGacAuth(): GacAuthUiState {
        val s = JSONObject(gacClient.getSessionStatusJson())
        val regCode = s.optString("region", "TH")
        val cfg = gacClient.getRegionInfo(regCode)
        val vehicles = parseGacVehicles(s.optJSONArray("vehicles"))
        return GacAuthUiState(
            authenticated = s.optBoolean("authenticated", false),
            region = cfg.code,
            telCode = cfg.tel,
            mainHost = cfg.mainHost,
            clientAppVersion = s.optString("clientAppVersion", gacClient.getClientAppVersion()),
            phone = s.optString("mobile", ""),
            activeVin = s.optString("vin", ""),
            vehicles = vehicles
        )
    }

    fun getSupportedGacRegions(): List<GacConnectNativeClient.RegionConfig> =
        gacClient.getSupportedRegions()

    private fun parseGacVehicles(arr: JSONArray?): List<GacVehicleOption> {
        if (arr == null) return emptyList()
        val out = mutableListOf<GacVehicleOption>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                GacVehicleOption(
                    vin = o.optString("vin", ""),
                    plate = o.optString("plate", ""),
                    model = o.optString("model", "AION V"),
                    color = o.optString("color", "")
                )
            )
        }
        return out
    }

    private fun syncGacSessionToUi() {
        val s = JSONObject(gacClient.getSessionStatusJson())
        val authed = s.optBoolean("authenticated", false)
        val regCode = s.optString("region", _gacAuth.value.region)
        val cfg = gacClient.getRegionInfo(regCode)
        val vehicles = parseGacVehicles(s.optJSONArray("vehicles"))
        val activeVin = s.optString("vin", _gacAuth.value.activeVin)
        _gacAuth.update {
            it.copy(
                authenticated = authed,
                region = cfg.code,
                telCode = cfg.tel,
                mainHost = cfg.mainHost,
                clientAppVersion = s.optString("clientAppVersion", gacClient.getClientAppVersion()),
                activeVin = activeVin,
                vehicles = vehicles
            )
        }
        val activeVehicle = vehicles.firstOrNull { it.vin == activeVin } ?: vehicles.firstOrNull()
        _vehicle.update {
            it.copy(
                vin = activeVin.ifBlank { it.vin },
                modelName = activeVehicle?.model?.takeIf { m -> m.isNotBlank() } ?: it.modelName,
                isCloudConnected = authed,
                modeLabel = if (authed) "GAC Cloud" else "Demo"
            )
        }
    }

    private fun matchColorCodeFromApi(apiColor: String): String? {
        val c = apiColor.trim().lowercase(Locale.US)
        if (c.isEmpty()) return null
        return when {
            c.contains("orange") || c.contains("ส้ม") -> "VOLCANO_ORANGE"
            c.contains("grey") || c.contains("gray") || c.contains("เทา") -> "ICELAND_GREY"
            c.contains("sand") || c.contains("gold") || c.contains("beige") || c.contains("ทราย") -> "SAHARA_SAND"
            c.contains("silver") || c.contains("เงิน") -> "AURORA_SILVER"
            c.contains("white") || c.contains("ขาว") -> "ALPINE_WHITE"
            c.contains("black") || c.contains("ดำ") -> "ONYX_BLACK"
            else -> null
        }
    }

    fun updateGacRegion(region: String) {
        val cfg = gacClient.getRegionInfo(region)
        _gacAuth.update {
            it.copy(
                region = cfg.code,
                telCode = cfg.tel,
                mainHost = cfg.mainHost
            )
        }
    }

    fun updateGacPhone(phone: String) {
        _gacAuth.update { it.copy(phone = phone) }
    }

    fun updateGacClientAppVersion(version: String) {
        gacClient.setClientAppVersion(version)
        _gacAuth.update { it.copy(clientAppVersion = version) }
    }

    fun updateGacOtp(code: String) {
        _gacAuth.update { it.copy(otpCode = code) }
    }

    fun updateCaptchaSlider(x: Int) {
        _gacAuth.update { it.copy(captchaSliderX = x.coerceIn(0, 263)) }
    }

    private fun decodeBase64Image(b64: String): ImageBitmap? {
        if (b64.isBlank()) return null
        return try {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun startGacCaptcha(isRetry: Boolean = false) {
        val reg = _gacAuth.value.region
        _gacAuth.update {
            it.copy(
                captchaLoading = true,
                statusMessage = if (isRetry) "กำลังโหลดภาพจิ๊กซอว์ชุดใหม่..." else "กำลังโหลดภาพ Snap Captcha จาก GAC ($reg)...",
                isError = false
            )
        }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.startCaptcha(reg)
            if (res.optBoolean("ok", false)) {
                val bg = decodeBase64Image(res.optString("background", ""))
                val piece = decodeBase64Image(res.optString("piece", ""))
                _gacAuth.update { cur ->
                    val nextAttempt = if (isRetry) cur.captchaAttempt + 1 else 1
                    cur.copy(
                        captchaLoading = false,
                        captchaBackground = bg,
                        captchaPiece = piece,
                        captchaSliderX = 0,
                        captchaAttempt = nextAttempt,
                        statusMessage = if (nextAttempt > 1) {
                            "ตำแหน่งยังไม่ตรง — ภาพชุดใหม่พร้อมแล้ว (ครั้งที่ $nextAttempt)"
                        } else {
                            "เลื่อนชิ้นจิ๊กซอว์ให้ตรงช่องว่าง แล้วกด \"ยืนยัน Captcha & ส่ง OTP\""
                        },
                        isError = false
                    )
                }
            } else {
                _gacAuth.update {
                    it.copy(
                        captchaLoading = false,
                        statusMessage = res.optString("error", "โหลดภาพ Snap Captcha ไม่สำเร็จ"),
                        isError = true
                    )
                }
            }
        }
    }

    fun submitGacCaptchaAndSendOtp() {
        val st = _gacAuth.value
        if (st.phone.trim().length < 6) {
            _gacAuth.update { it.copy(statusMessage = "กรุณากรอกเบอร์มือถือบัญชี AION ก่อน", isError = true) }
            return
        }
        if (st.captchaBackground == null) {
            startGacCaptcha(isRetry = false)
            return
        }
        _gacAuth.update { it.copy(busy = true, statusMessage = "กำลังตรวจตำแหน่งจิ๊กซอว์และส่ง SMS OTP...", isError = false) }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.requestSms(st.region, st.phone, st.captchaSliderX)
            if (res.optBoolean("ok", false)) {
                _gacAuth.update {
                    it.copy(
                        busy = false,
                        otpRequested = true,
                        statusMessage = res.optString("message", "ส่งรหัส SMS OTP สำเร็จแล้ว"),
                        isError = false
                    )
                }
                showToast("ส่งรหัส SMS OTP แล้ว")
            } else if (res.optBoolean("retryPuzzle", false)) {
                val newCap = res.optJSONObject("newCaptcha")
                if (newCap != null && newCap.optBoolean("ok", false)) {
                    val bg = decodeBase64Image(newCap.optString("background", ""))
                    val piece = decodeBase64Image(newCap.optString("piece", ""))
                    _gacAuth.update { cur ->
                        val nextAttempt = cur.captchaAttempt + 1
                        cur.copy(
                            busy = false,
                            captchaBackground = bg,
                            captchaPiece = piece,
                            captchaSliderX = 0,
                            captchaAttempt = nextAttempt,
                            statusMessage = "ตำแหน่งจิ๊กซอว์ยังไม่ตรงช่อง — โหลดภาพชุดใหม่แล้ว (ครั้งที่ $nextAttempt)",
                            isError = true
                        )
                    }
                } else {
                    _gacAuth.update {
                        it.copy(
                            busy = false,
                            statusMessage = res.optString("error", "ตรวจสอบ Captcha ไม่สำเร็จ"),
                            isError = true
                        )
                    }
                    startGacCaptcha(isRetry = true)
                }
            } else {
                _gacAuth.update {
                    it.copy(
                        busy = false,
                        statusMessage = res.optString("error", "ตรวจสอบ Captcha / ส่ง OTP ไม่สำเร็จ"),
                        isError = true
                    )
                }
            }
        }
    }

    fun verifyGacOtpAndLogin() {
        val st = _gacAuth.value
        if (st.otpCode.trim().length < 4) {
            _gacAuth.update { it.copy(statusMessage = "กรุณากรอกรหัส OTP ที่ได้รับจาก SMS", isError = true) }
            return
        }
        _gacAuth.update { it.copy(busy = true, statusMessage = "กำลังยืนยัน OTP และเชื่อมโยงบัญชีรถ GAC...", isError = false) }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.loginSms(st.region, st.phone, st.otpCode)
            if (res.optBoolean("ok", false)) {
                syncGacSessionToUi()
                _gacAuth.update {
                    it.copy(
                        busy = false,
                        captchaBackground = null,
                        captchaPiece = null,
                        otpRequested = false,
                        statusMessage = res.optString("message", "เข้าสู่ระบบ GAC Cloud สำเร็จ!"),
                        isError = false
                    )
                }
                refreshWizardStatus()
                fetchGacVehicleStatusNow()
                showToast("เชื่อมต่อ GAC AION Cloud สำเร็จแล้ว")
            } else {
                _gacAuth.update {
                    it.copy(
                        busy = false,
                        statusMessage = res.optString("error", "ยืนยัน OTP ไม่สำเร็จ"),
                        isError = true
                    )
                }
            }
        }
    }

    fun selectGacVehicle(vin: String) {
        gacClient.selectVin(vin)
        val picked = _gacAuth.value.vehicles.firstOrNull { it.vin == vin }
        val matchedColor = picked?.color?.let { matchColorCodeFromApi(it) }
        _gacAuth.update { it.copy(activeVin = vin) }
        _vehicle.update { cur ->
            cur.copy(
                vin = vin,
                modelName = picked?.model?.takeIf { it.isNotBlank() } ?: cur.modelName,
                colorCode = matchedColor ?: cur.colorCode
            )
        }
        if (matchedColor != null) {
            prefs.edit().putString("vehicle_color_code", matchedColor).apply()
        }
        fetchGacVehicleStatusNow()
    }

    fun logoutGac() {
        gacClient.clearSession()
        syncGacSessionToUi()
        _gacAuth.update {
            it.copy(
                authenticated = false,
                vehicles = emptyList(),
                otpCode = "",
                otpRequested = false,
                captchaBackground = null,
                captchaPiece = null,
                statusMessage = "ออกจากระบบ GAC Cloud แล้ว (กลับสู่โหมดจำลอง Demo)",
                isError = false
            )
        }
        refreshWizardStatus()
        showToast("ออกจากระบบ GAC Cloud แล้ว")
    }

    fun fetchGacVehicleStatusNow() {
        if (!gacClient.isAuthenticated()) {
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _vehicle.update { it.copy(lastSyncText = "Demo • $stamp", isCloudConnected = false, modeLabel = "Demo") }
            showToast("กำลังใช้งานโหมดจำลอง (Demo) — แตะ GAC เพื่อล็อกอินรถจริง")
            return
        }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.getStatus(_gacAuth.value.activeVin)
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            if (res.optBoolean("ok", false)) {
                val s = res.optJSONObject("status") ?: return@launch
                val tpms = s.optJSONObject("tpms")
                fun parseTire(key: String, old: TireData): TireData {
                    val t = tpms?.optJSONObject(key) ?: return old
                    return TireData(
                        psi = if (t.has("psi")) t.optDouble("psi", old.psi) else old.psi,
                        tempC = if (t.has("tempC")) t.optInt("tempC", old.tempC) else old.tempC
                    )
                }
                _vehicle.update { cur ->
                    cur.copy(
                        vin = s.optString("vin", cur.vin),
                        socPct = if (s.has("soc")) s.optDouble("soc", cur.socPct) else cur.socPct,
                        rangeKm = if (s.has("rangeKm")) s.optInt("rangeKm", cur.rangeKm) else cur.rangeKm,
                        isCharging = if (s.has("isCharging")) s.optBoolean("isCharging", cur.isCharging) else cur.isCharging,
                        chargePowerKw = if (s.has("chargePowerKw")) s.optDouble("chargePowerKw", cur.chargePowerKw) else cur.chargePowerKw,
                        odometerKm = if (s.has("odometerKm")) s.optLong("odometerKm", cur.odometerKm) else cur.odometerKm,
                        consumptionKwh100 = if (s.has("consumptionKwh100")) s.optDouble("consumptionKwh100", cur.consumptionKwh100) else cur.consumptionKwh100,
                        aux12v = if (s.has("auxVoltage")) s.optDouble("auxVoltage", cur.aux12v) else cur.aux12v,
                        batteryTempC = if (s.has("batteryTempC")) s.optDouble("batteryTempC", cur.batteryTempC) else cur.batteryTempC,
                        outsideTempC = if (s.has("outsideTempC")) s.optDouble("outsideTempC", cur.outsideTempC) else cur.outsideTempC,
                        cabinTempC = if (s.has("cabinTempC")) s.optDouble("cabinTempC", cur.cabinTempC) else cur.cabinTempC,
                        fl = parseTire("fl", cur.fl),
                        fr = parseTire("fr", cur.fr),
                        rl = parseTire("rl", cur.rl),
                        rr = parseTire("rr", cur.rr),
                        lastSyncText = "อัปเดต $stamp",
                        isCloudConnected = true,
                        modeLabel = "GAC Cloud"
                    )
                }
            } else {
                _vehicle.update { cur ->
                    val stillAuthed = gacClient.isAuthenticated()
                    val text = when {
                        res.optBoolean("authExpired", false) || !stillAuthed -> "กรุณาล็อกอินใหม่ • $stamp"
                        res.optBoolean("rateLimited", false) -> "จำกัดความถี่ • รอ ${res.optLong("retryAfterSec", 60)}วิ"
                        else -> "รอกล่องต่อเน็ต • $stamp"
                    }
                    cur.copy(
                        lastSyncText = text,
                        isCloudConnected = stillAuthed,
                        modeLabel = if (stillAuthed) "GAC Cloud" else "Demo"
                    )
                }
            }
        }
    }

    private fun startGacPollingLoop() {
        scope.launch {
            while (isActive) {
                if (gacClient.isAuthenticated()) {
                    fetchGacVehicleStatusNow()
                } else {
                    val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                    _vehicle.update { it.copy(lastSyncText = "Demo • $stamp") }
                }
                delay(30_000L)
            }
        }
    }

    // ==================== Git App Updater ====================

    private fun loadInitialUpdaterState(): GitUpdaterUiState {
        val cfg = JSONObject(gitUpdater.getConfigJson())
        val st = JSONObject(gitUpdater.getStatusJson())
        return GitUpdaterUiState(
            currentVersion = gitUpdater.getCurrentVersionName(),
            owner = cfg.optString("owner", GitAppUpdater.DEFAULT_OWNER),
            repo = cfg.optString("repo", GitAppUpdater.DEFAULT_REPO),
            branch = cfg.optString("branch", GitAppUpdater.DEFAULT_BRANCH),
            token = cfg.optString("token", ""),
            autoCheckIntervalMin = cfg.optInt("autoCheckIntervalMin", 0),
            canInstallPackages = st.optBoolean("canInstallPackages", true),
            hasDownloadedApk = st.optBoolean("hasDownloadedApk", false),
            downloadedApkName = st.optString("downloadedApkName", "")
        )
    }

    fun refreshUpdaterStatus() {
        val st = JSONObject(gitUpdater.getStatusJson())
        _updater.update {
            it.copy(
                currentVersion = gitUpdater.getCurrentVersionName(),
                canInstallPackages = st.optBoolean("canInstallPackages", true),
                hasDownloadedApk = st.optBoolean("hasDownloadedApk", false),
                downloadedApkName = st.optString("downloadedApkName", "")
            )
        }
    }

    fun saveUpdaterConfig(owner: String, repo: String, branch: String, token: String, intervalMin: Int) {
        val obj = JSONObject().apply {
            put("owner", owner.trim().ifEmpty { GitAppUpdater.DEFAULT_OWNER })
            put("repo", repo.trim().ifEmpty { GitAppUpdater.DEFAULT_REPO })
            put("branch", branch.trim().ifEmpty { GitAppUpdater.DEFAULT_BRANCH })
            put("token", token.trim())
            put("autoCheckIntervalMin", intervalMin)
        }
        gitUpdater.saveConfigJson(obj.toString())
        _updater.update {
            it.copy(
                owner = obj.optString("owner"),
                repo = obj.optString("repo"),
                branch = obj.optString("branch"),
                token = obj.optString("token"),
                autoCheckIntervalMin = intervalMin
            )
        }
        scheduleGitAutoCheck()
        showToast("บันทึกตั้งค่า Git (${obj.optString("owner")}/${obj.optString("repo")}) แล้ว")
    }

    fun checkGitUpdate(silent: Boolean = false) {
        val u = _updater.value
        if (!silent) {
            _updater.update { it.copy(status = "checking", message = "กำลังตรวจสอบเวอร์ชันล่าสุดบน ${u.owner}/${u.repo}...") }
        }
        val override = JSONObject().apply {
            put("owner", u.owner)
            put("repo", u.repo)
            put("branch", u.branch)
            put("token", u.token)
            put("autoCheckIntervalMin", u.autoCheckIntervalMin)
        }.toString()
        scope.launch(Dispatchers.IO) {
            val res = gitUpdater.checkUpdateSync(override)
            val hasUpd = res.optBoolean("hasUpdate", false)
            _updater.update {
                it.copy(
                    status = res.optString("status", "error"),
                    source = res.optString("source", ""),
                    latestVersion = res.optString("latestVersion", ""),
                    hasUpdate = hasUpd,
                    isMock = false,
                    releaseNotes = res.optString("releaseNotes", ""),
                    publishedAt = res.optString("publishedAt", ""),
                    htmlUrl = res.optString("htmlUrl", ""),
                    apkDownloadUrl = res.optString("apkDownloadUrl", ""),
                    apkApiAssetUrl = res.optString("apkApiAssetUrl", ""),
                    apkFileName = res.optString("apkFileName", ""),
                    apkSizeBytes = res.optLong("apkSizeBytes", 0L),
                    canInstallPackages = res.optBoolean("canInstallPackages", it.canInstallPackages),
                    message = res.optString("message", "")
                )
            }
            if (!silent) {
                showToast(res.optString("message", "เช็กอัปเดตเสร็จสิ้น"))
            } else if (hasUpd) {
                showToast("พบอัปเดตใหม่ v${res.optString("latestVersion")} — แตะ v${u.currentVersion} ด้านบน")
            }
        }
    }

    fun triggerMockGitUpdate() {
        val cur = _updater.value.currentVersion
        val next = "2.4.0"
        _updater.update {
            it.copy(
                status = "update_available",
                source = "mock_preview",
                latestVersion = next,
                hasUpdate = true,
                isMock = true,
                releaseNotes = "• [Mock] ทดสอบอัปเดต AION V Cockpit Launcher v$next\n• ปรับปรุงความลื่นไหลของ Jetpack Compose บนจอ 14.6 นิ้ว\n• ทดสอบแถบดาวน์โหลด (%) โดยไม่ติดตั้งไฟล์ทับเครื่อง",
                apkFileName = "AION-V-Cockpit-Launcher-v$next.apk",
                apkSizeBytes = 3_200_000L,
                htmlUrl = "https://github.com/${it.owner}/${it.repo}/releases",
                message = "จำลองพบเวอร์ชันใหม่ v$next (Mock)"
            )
        }
        showToast("จำลองพบอัปเดต v$next (จาก v$cur)")
    }

    fun startGitApkDownload() {
        val u = _updater.value
        if (u.isMock) {
            scope.launch {
                _updater.update { it.copy(downloading = true, downloadPercent = 0, message = "[Mock] กำลังดาวน์โหลด ${u.apkFileName}...") }
                for (p in listOf(18, 36, 58, 79, 95, 100)) {
                    delay(260L)
                    _updater.update {
                        it.copy(
                            downloadPercent = p,
                            downloadedBytes = (u.apkSizeBytes * p) / 100,
                            totalBytes = u.apkSizeBytes,
                            message = if (p < 100) "[Mock] กำลังดาวน์โหลด ${u.apkFileName} ($p%)" else "จำลองดาวน์โหลดเสร็จสิ้น (100%)"
                        )
                    }
                }
                _updater.update { it.copy(downloading = false, status = "up_to_date") }
                showToast("จำลองดาวน์โหลด APK เสร็จสิ้น (บนกล่องจริงจะเปิดหน้าติดตั้งอัตโนมัติ)")
            }
            return
        }
        val res = gitUpdater.startDownloadAndInstall(u.apkDownloadUrl, u.apkApiAssetUrl, u.apkFileName, u.token)
        if (!res.optBoolean("ok", false)) {
            showToast(res.optString("message", "เริ่มดาวน์โหลดไม่สำเร็จ"))
        }
    }

    fun onUpdaterProgressFromService(jsonStr: String) {
        try {
            val o = JSONObject(jsonStr)
            val state = o.optString("state", "")
            val isBusy = state == "starting" || state == "downloading"
            _updater.update {
                it.copy(
                    downloading = isBusy,
                    downloadPercent = o.optInt("percent", it.downloadPercent).coerceIn(0, 100),
                    downloadedBytes = o.optLong("downloadedBytes", it.downloadedBytes),
                    totalBytes = o.optLong("totalBytes", it.totalBytes),
                    canInstallPackages = o.optBoolean("canInstallPackages", it.canInstallPackages),
                    status = when (state) {
                        "needs_install_permission" -> "needs_perm"
                        "error" -> "error"
                        "installer_launched" -> "up_to_date"
                        else -> it.status
                    },
                    message = o.optString("message", it.message)
                )
            }
            if (!isBusy) refreshUpdaterStatus()
        } catch (_: Exception) {}
    }

    fun cancelGitApkDownload() {
        gitUpdater.cancelDownload()
    }

    fun installPendingApk() {
        val res = gitUpdater.installLastDownloadedApk()
        showToast(res.optString("message", "กำลังเปิดหน้าติดตั้ง..."))
        refreshUpdaterStatus()
    }

    fun openUnknownSourcesSettings() {
        gitUpdater.openUnknownSourcesSettings()
    }

    fun openExternalUrl(url: String) {
        if (!gitUpdater.openExternalUrl(url)) {
            showToast("ไม่สามารถเปิดลิงก์ได้")
        }
    }

    private fun scheduleGitAutoCheck() {
        autoCheckJob?.cancel()
        val intervalMin = _updater.value.autoCheckIntervalMin
        if (intervalMin == -1) {
            autoCheckJob = scope.launch {
                delay(4500L)
                checkGitUpdate(silent = true)
            }
        } else if (intervalMin > 0) {
            autoCheckJob = scope.launch {
                delay(6000L)
                while (isActive) {
                    checkGitUpdate(silent = true)
                    delay(intervalMin * 60_000L)
                }
            }
        }
    }
}
