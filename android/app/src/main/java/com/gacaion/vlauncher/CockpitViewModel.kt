package com.gacaion.vlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.util.DisplayMetrics
import java.io.File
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
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

/**
 * Central state & platform controller for the Native Jetpack Compose GAC Multi-Model Cockpit Launcher (v2.22.0).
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

    private val _themeBrightnessMode = MutableStateFlow(
        ThemeBrightnessMode.fromId(prefs.getString("theme_brightness_mode", prefs.getString("theme_mode", "dark")))
    )
    val themeBrightnessMode: StateFlow<ThemeBrightnessMode> = _themeBrightnessMode.asStateFlow()

    private val _darkTheme = MutableStateFlow(evaluateEffectiveDark(_themeBrightnessMode.value))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val vinProfilesMap: MutableMap<String, OwnerVehicleCustomization> = loadVinProfilesMap()

    private val _ownerProfile = MutableStateFlow(loadInitialOwnerProfile())
    val ownerProfile: StateFlow<OwnerVehicleCustomization> = _ownerProfile.asStateFlow()

    private val _commandState = MutableStateFlow(RemoteCommandUiState())
    val commandState: StateFlow<RemoteCommandUiState> = _commandState.asStateFlow()

    val activeBrandProfile: VehicleBrandProfile
        get() = GacVehicleCatalog.byId(_ownerProfile.value.modelId)

    private val _dockVisible = MutableStateFlow(prefs.getBoolean("bottom_dock_visible", true))
    val dockVisible: StateFlow<Boolean> = _dockVisible.asStateFlow()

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

    private val _selfLauncherApp = MutableStateFlow(
        InstalledAppInfo(
            packageName = SELF_LAUNCHER_PKG,
            label = SELF_LAUNCHER_LABEL,
            icon = null,
            resizable = true,
            isSystemApp = false
        )
    )
    val selfLauncherApp: StateFlow<InstalledAppInfo> = _selfLauncherApp.asStateFlow()

    private val _splitSelectableApps = MutableStateFlow<List<InstalledAppInfo>>(listOf(_selfLauncherApp.value))
    val splitSelectableApps: StateFlow<List<InstalledAppInfo>> = _splitSelectableApps.asStateFlow()

    private val _selfSplit = MutableStateFlow(loadSelfSplitState())
    val selfSplit: StateFlow<SelfSplitUiState> = _selfSplit.asStateFlow()

    @Volatile
    var lastSelfSplitLaunchElapsedMs: Long = 0L

    private val _quickAppSlots = MutableStateFlow<List<String>>(loadQuickAppSlots())
    val quickAppSlots: StateFlow<List<String>> = _quickAppSlots.asStateFlow()

    private val _pickingQuickSlotIndex = MutableStateFlow<Int?>(null)
    val pickingQuickSlotIndex: StateFlow<Int?> = _pickingQuickSlotIndex.asStateFlow()

    private val _splitPresets = MutableStateFlow<List<SplitPresetItem>>(loadSplitPresets())
    val splitPresets: StateFlow<List<SplitPresetItem>> = _splitPresets.asStateFlow()

    private val _media = MutableStateFlow(MediaState())
    val media: StateFlow<MediaState> = _media.asStateFlow()

    private val _gps = MutableStateFlow(GpsDriveState())
    val gps: StateFlow<GpsDriveState> = _gps.asStateFlow()

    private val _vehicle = MutableStateFlow(
        VehicleState(
            isCloudConnected = gacClient.isAuthenticated(),
            modeLabel = if (gacClient.isAuthenticated()) "GAC Cloud" else "ตัวอย่าง"
        )
    )
    val vehicle: StateFlow<VehicleState> = _vehicle.asStateFlow()

    private val _tripA = MutableStateFlow(loadTripSlot("A", 18.4, 1140L, 64))
    val tripA: StateFlow<TripSlot> = _tripA.asStateFlow()

    private val _tripB = MutableStateFlow(loadTripSlot("B", 142.8, 7620L, 108))
    val tripB: StateFlow<TripSlot> = _tripB.asStateFlow()

    private val _tripHistory = MutableStateFlow<List<SavedTripEntry>>(loadTripHistory())
    val tripHistory: StateFlow<List<SavedTripEntry>> = _tripHistory.asStateFlow()

    private val _tariff = MutableStateFlow(loadElectricityTariff())
    val tariff: StateFlow<ElectricityTariffState> = _tariff.asStateFlow()

    private val _chargingPlanner = MutableStateFlow(loadChargingPlannerPrefs())
    val chargingPlanner: StateFlow<ChargingPlannerState> = _chargingPlanner.asStateFlow()

    private val _network = MutableStateFlow(NetworkUiState())
    val network: StateFlow<NetworkUiState> = _network.asStateFlow()

    private val _wizardSteps = MutableStateFlow<List<WizardStepStatus>>(emptyList())
    val wizardSteps: StateFlow<List<WizardStepStatus>> = _wizardSteps.asStateFlow()

    private val _gacAuth = MutableStateFlow(loadInitialGacAuth())
    val gacAuth: StateFlow<GacAuthUiState> = _gacAuth.asStateFlow()

    private val _updater = MutableStateFlow(loadInitialUpdaterState())
    val updater: StateFlow<GitUpdaterUiState> = _updater.asStateFlow()

    private val _appActionTarget = MutableStateFlow<InstalledAppInfo?>(null)
    val appActionTarget: StateFlow<InstalledAppInfo?> = _appActionTarget.asStateFlow()

    private val _syncSettings = MutableStateFlow(loadSyncSettings())
    val syncSettings: StateFlow<SyncSettingsState> = _syncSettings.asStateFlow()

    private val _recentPackages = MutableStateFlow<List<String>>(emptyList())
    val recentPackages: StateFlow<List<String>> = _recentPackages.asStateFlow()

    private val _backupStatus = MutableStateFlow("")
    val backupStatus: StateFlow<String> = _backupStatus.asStateFlow()

    private val _feedback = MutableStateFlow(FeedbackUiState())
    val feedback: StateFlow<FeedbackUiState> = _feedback.asStateFlow()

    private var lastGpsLocation: Location? = null
    private var locationListener: LocationListener? = null
    private var toastJob: Job? = null
    private var packageReceiverRegistered = false
    private var autoCheckJob: Job? = null
    private var mockCaptchaTargetX: Int = 148
    private var lastSplitLeftPct: Int = 60
    private var wasNetworkOnline: Boolean = true
    private var lastAutoRefreshMs: Long = 0L
    private var gpsSocAccumSinceGacSyncA: Double = 0.0
    private var gpsSocAccumSinceGacSyncB: Double = 0.0
    private val gacFetchInFlight = AtomicBoolean(false)
    @Volatile private var gacConsecutiveFailures: Int = 0
    @Volatile private var gacBackoffUntilMs: Long = 0L
    @Volatile private var gacRateLimitUntilMs: Long = 0L
    private val pendingSplitRunnables = mutableListOf<Runnable>()

    private enum class BoundsLaunchResult {
        LAUNCHED_WITH_BOUNDS,
        LAUNCHED_STANDARD_FALLBACK,
        FAILED
    }

    private fun resetGacTransientBackoff() {
        gacConsecutiveFailures = 0
        gacBackoffUntilMs = 0L
    }

    private fun cancelPendingSplitSequence() {
        pendingSplitRunnables.forEach { mainHandler.removeCallbacks(it) }
        pendingSplitRunnables.clear()
    }

    private fun postSplitStep(delayMs: Long, host: Activity = activity, block: () -> Unit) {
        lateinit var runnable: Runnable
        runnable = Runnable {
            pendingSplitRunnables.remove(runnable)
            if (host.isFinishing || host.isDestroyed) return@Runnable
            try {
                block()
            } catch (_: Exception) {}
        }
        pendingSplitRunnables.add(runnable)
        mainHandler.postDelayed(runnable, delayMs)
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadInstalledAppsAsync()
        }
    }

    fun start() {
        loadInstalledAppsAsync()
        registerPackageReceiver()
        syncGacSessionToUi(promptConfirmIfUnconfirmed = true)
        refreshWizardStatus()
        refreshMediaSnapshot()
        refreshNetworkFromJson(networkMonitor.getStatusJson())
        refreshUpdaterStatus()
        startClockLoop()
        startMediaProgressTicker()
        startLocationUpdatesIfAllowed()
        fetchWeatherAsync(_gps.value.lat, _gps.value.lng)
        startGacPollingLoop()
        scheduleGitAutoCheck()
        refreshFeedbackState()
        if (FeedbackReporter.consumeUnpromptedCrashFlag(activity)) {
            val crash = FeedbackReporter.getLastCrash(activity)
            _feedback.update {
                it.copy(
                    category = "crash",
                    message = "แอปปิดตัวผิดปกติในการใช้งานครั้งก่อน (แนบข้อมูลข้อผิดพลาดอัตโนมัติ)",
                    includeDiagnostics = true,
                    hasCrashReport = crash != null,
                    crashSummary = crash?.summary.orEmpty(),
                    statusMessage = "",
                    isError = false
                )
            }
            _activeDialog.value = ActiveDialog.FEEDBACK_REPORT
        }
        scope.launch(Dispatchers.IO) {
            delay(5000L)
            val remaining = FeedbackReporter.flushPendingQueue(activity)
            _feedback.update { it.copy(queuedCount = remaining) }
        }
    }

    fun onResume() {
        networkMonitor.refreshSoon()
        refreshWizardStatus()
        refreshMediaSnapshot()
        refreshUpdaterStatus()
        startLocationUpdatesIfAllowed()
        val now = System.currentTimeMillis()
        if (_syncSettings.value.autoRefreshOnReconnect && _network.value.online && now - lastAutoRefreshMs >= 20_000L) {
            triggerAutoRefresh("ฟื้นจากพักเครื่อง")
        }
    }

    fun destroy() {
        cancelPendingSplitSequence()
        autoCheckJob?.cancel()
        toastJob?.cancel()
        scope.cancel()
        stopLocationUpdates()
        if (packageReceiverRegistered) {
            try {
                activity.unregisterReceiver(packageReceiver)
            } catch (_: Exception) {}
            packageReceiverRegistered = false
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
        if (dialog == ActiveDialog.SETTINGS_HUB || dialog == ActiveDialog.FEEDBACK_REPORT) refreshFeedbackState()
        if (dialog == ActiveDialog.GAC_LOGIN) syncGacSessionToUi()
        if (dialog == ActiveDialog.CHARGING_PLANNER) {
            _chargingPlanner.update { cur ->
                val curSocCeil = ceil(_vehicle.value.socPct).toInt().coerceIn(50, 100)
                val target = if (cur.targetSocPct < curSocCeil && curSocCeil < 99) curSocCeil else cur.targetSocPct
                cur.copy(targetSocPct = target, statusMessage = "", isError = false)
            }
        }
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
        val nextMode = when (_themeBrightnessMode.value) {
            ThemeBrightnessMode.DARK -> ThemeBrightnessMode.LIGHT
            ThemeBrightnessMode.LIGHT -> ThemeBrightnessMode.AUTO
            ThemeBrightnessMode.AUTO -> ThemeBrightnessMode.DARK
        }
        setThemeBrightnessMode(nextMode)
    }

    fun setThemeBrightnessMode(mode: ThemeBrightnessMode) {
        _themeBrightnessMode.value = mode
        val effDark = evaluateEffectiveDark(mode)
        _darkTheme.value = effDark
        prefs.edit()
            .putString("theme_brightness_mode", mode.id)
            .putString("theme_mode", if (effDark) "dark" else "light")
            .apply()
    }

    private fun evaluateEffectiveDark(mode: ThemeBrightnessMode): Boolean {
        return when (mode) {
            ThemeBrightnessMode.DARK -> true
            ThemeBrightnessMode.LIGHT -> false
            ThemeBrightnessMode.AUTO -> {
                val cal = Calendar.getInstance()
                val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                // Daylight 06:30..18:29 -> Light, else Dark
                minutes !in (6 * 60 + 30)..(18 * 60 + 29)
            }
        }
    }

    fun setThemeSwatch(swatch: CockpitThemeSwatch) {
        val updated = _ownerProfile.value.copy(themeSwatch = swatch)
        saveOwnerVehicleCustomization(updated, closeModal = false)
    }

    fun toggleLicensePlateMask() {
        val updated = _ownerProfile.value.copy(plateMasked = !_ownerProfile.value.plateMasked)
        _ownerProfile.value = updated
        persistOwnerProfile(updated)
    }

    fun saveOwnerVehicleCustomization(updated: OwnerVehicleCustomization, closeModal: Boolean = true) {
        val vinKey = updated.vin.ifBlank { activeProfileVinKey() }
        val normalized = updated.copy(
            vin = vinKey,
            carNickname = updated.carNickname.trim(),
            licensePlate = updated.licensePlate.trim(),
            plateProvince = updated.plateProvince.trim().ifBlank { "กรุงเทพมหานคร" }
        )
        _ownerProfile.value = normalized
        persistOwnerProfile(normalized)

        val brand = GacVehicleCatalog.byId(normalized.modelId)
        val displayTitle = buildString {
            append(brand.displayName)
            if (normalized.trimBadge.isNotBlank()) {
                append(" ")
                append(normalized.trimBadge.trim())
            }
        }
        _vehicle.update { it.copy(modelName = displayTitle) }
        val newSelfLabel = "${brand.displayName} ข้อมูลรถ"
        _selfLauncherApp.update { it.copy(label = newSelfLabel) }
        _splitSelectableApps.update { list ->
            list.map { if (it.packageName == SELF_LAUNCHER_PKG) it.copy(label = newSelfLabel) else it }
        }
        if (closeModal && _activeDialog.value == ActiveDialog.VEHICLE_PERSONALIZE) {
            _activeDialog.value = ActiveDialog.NONE
        }
    }

    fun importCustomCarImageFromUri(uri: Uri) {
        val vinKey = activeProfileVinKey().replace(Regex("[^A-Za-z0-9_]"), "_")
        scope.launch(Dispatchers.IO) {
            try {
                val outFile = File(activity.filesDir, "custom_car_$vinKey.png")
                activity.contentResolver.openInputStream(uri)?.use { input ->
                    val bmp = BitmapFactory.decodeStream(input)
                    if (bmp != null) {
                        val maxW = 1280
                        val scaled = if (bmp.width > maxW) {
                            val ratio = maxW.toFloat() / bmp.width.toFloat()
                            Bitmap.createScaledBitmap(bmp, maxW, (bmp.height * ratio).roundToInt(), true)
                        } else bmp
                        outFile.outputStream().use { os ->
                            scaled.compress(Bitmap.CompressFormat.PNG, 92, os)
                        }
                        if (scaled !== bmp) scaled.recycle()
                        bmp.recycle()
                    }
                }
                if (outFile.exists() && outFile.length() > 0L) {
                    val pathWithStamp = outFile.absolutePath
                    mainHandler.post {
                        saveOwnerVehicleCustomization(
                            _ownerProfile.value.copy(customCarImagePath = pathWithStamp),
                            closeModal = false
                        )
                        showToast("บันทึกรูปรถของคุณเรียบร้อยแล้ว")
                    }
                }
            } catch (_: Exception) {
                mainHandler.post { showToast("ไม่สามารถโหลดรูปภาพนี้ได้") }
            }
        }
    }

    fun clearCustomCarImage() {
        val cur = _ownerProfile.value
        if (cur.customCarImagePath.isNotBlank()) {
            try { File(cur.customCarImagePath).delete() } catch (_: Exception) {}
        }
        saveOwnerVehicleCustomization(cur.copy(customCarImagePath = ""), closeModal = false)
    }

    private fun activeProfileVinKey(): String =
        _gacAuth.value.activeVin.ifBlank { "DEMO_LOCAL" }

    private fun loadVinProfilesMap(): MutableMap<String, OwnerVehicleCustomization> {
        val map = mutableMapOf<String, OwnerVehicleCustomization>()
        val raw = prefs.getString("vin_owner_profiles_v1", null) ?: return map
        try {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val vinKey = keys.next()
                val o = root.optJSONObject(vinKey) ?: continue
                map[vinKey] = OwnerVehicleCustomization(
                    vin = vinKey,
                    confirmed = o.optBoolean("confirmed", false),
                    modelId = o.optString("modelId", "AION_V"),
                    trimBadge = o.optString("trimBadge", "602 Luxury"),
                    colorCode = o.optString("colorCode", "VOLCANO_ORANGE"),
                    logoStyle = VehicleLogoStyle.fromId(o.optString("logoStyle", "official_lockup")),
                    themeSwatch = CockpitThemeSwatch.fromId(o.optString("themeSwatch", "auto_model")),
                    carNickname = o.optString("carNickname", ""),
                    licensePlate = o.optString("licensePlate", ""),
                    plateProvince = o.optString("plateProvince", "กรุงเทพมหานคร"),
                    plateMasked = o.optBoolean("plateMasked", false),
                    customCarImagePath = o.optString("customCarImagePath", "")
                )
            }
        } catch (_: Exception) {}
        return map
    }

    private fun loadInitialOwnerProfile(): OwnerVehicleCustomization {
        val authVin = JSONObject(gacClient.getSessionStatusJson()).optString("vin", "").ifBlank { "DEMO_LOCAL" }
        return vinProfilesMap[authVin] ?: vinProfilesMap["DEMO_LOCAL"] ?: OwnerVehicleCustomization(
            vin = authVin,
            confirmed = authVin == "DEMO_LOCAL",
            modelId = "AION_V",
            trimBadge = "602 Luxury",
            colorCode = "VOLCANO_ORANGE"
        )
    }

    private fun persistOwnerProfile(profile: OwnerVehicleCustomization) {
        vinProfilesMap[profile.vin] = profile
        val root = JSONObject()
        for ((k, v) in vinProfilesMap) {
            root.put(k, JSONObject().apply {
                put("confirmed", v.confirmed)
                put("modelId", v.modelId)
                put("trimBadge", v.trimBadge)
                put("colorCode", v.colorCode)
                put("logoStyle", v.logoStyle.id)
                put("themeSwatch", v.themeSwatch.id)
                put("carNickname", v.carNickname)
                put("licensePlate", v.licensePlate)
                put("plateProvince", v.plateProvince)
                put("plateMasked", v.plateMasked)
                put("customCarImagePath", v.customCarImagePath)
            })
        }
        prefs.edit().putString("vin_owner_profiles_v1", root.toString()).apply()
    }

    fun sendVehicleQuickCommand(command: String, labelTh: String) {
        if (_commandState.value.phase == "sending") return
        _commandState.value = RemoteCommandUiState(activeCommand = command, phase = "sending", label = "กำลังส่ง: $labelTh...")
        scope.launch(Dispatchers.IO) {
            val resultOk: Boolean
            val doneLabel: String
            if (gacClient.isAuthenticated()) {
                val res = gacClient.sendCommand(_gacAuth.value.activeVin, command, null)
                resultOk = res.optBoolean("ok", false)
                doneLabel = if (resultOk) "สำเร็จ: $labelTh" else res.optString("error", "สั่งงานไม่สำเร็จ")
            } else {
                delay(450L)
                resultOk = true
                doneLabel = "จำลองสำเร็จ: $labelTh"
                _vehicle.update { cur ->
                    when (command) {
                        "lock" -> cur.copy(isLocked = true)
                        "unlock" -> cur.copy(isLocked = false)
                        "aircon-on" -> cur.copy(acOn = true)
                        "aircon-off" -> cur.copy(acOn = false)
                        "tailgate-open" -> cur.copy(trunkOpen = true)
                        "tailgate-close" -> cur.copy(trunkOpen = false)
                        else -> cur
                    }
                }
            }
            mainHandler.post {
                _commandState.value = RemoteCommandUiState(
                    activeCommand = command,
                    phase = if (resultOk) "done" else "error",
                    label = doneLabel
                )
                if (resultOk && gacClient.isAuthenticated()) {
                    mainHandler.postDelayed({ fetchGacVehicleStatusNow(silent = true) }, 1600L)
                }
                mainHandler.postDelayed({
                    if (_commandState.value.activeCommand == command) {
                        _commandState.value = RemoteCommandUiState()
                    }
                }, 2400L)
            }
        }
    }

    fun toggleBottomDock() {
        val next = !_dockVisible.value
        _dockVisible.value = next
        prefs.edit().putBoolean("bottom_dock_visible", next).apply()
    }

    // ==================== Clock & Live Weather ====================

    private fun startClockLoop() {
        val thFullDays = arrayOf("อาทิตย์", "จันทร์", "อังคาร", "พุธ", "พฤหัสบดี", "ศุกร์", "เสาร์")
        val thFullMonths = arrayOf(
            "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
            "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม"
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
                val yearBe = cal.get(Calendar.YEAR) + 543
                _clockDate.value = "วัน${thFullDays[dow.coerceIn(0, 6)]}ที่ $dom ${thFullMonths[mon.coerceIn(0, 11)]} $yearBe"
                if (_themeBrightnessMode.value == ThemeBrightnessMode.AUTO) {
                    val autoDark = evaluateEffectiveDark(ThemeBrightnessMode.AUTO)
                    if (_darkTheme.value != autoDark) _darkTheme.value = autoDark
                }
                delay(1000L)
            }
        }
    }

    fun refreshWeatherNow() {
        val g = _gps.value
        fetchWeatherAsync(g.lat, g.lng, if (g.hasGps) "พิกัดรถ" else "กรุงเทพฯ")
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
                ModernTlsHelper.configure(conn, activity)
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

    // ==================== Vehicle Telemetry Units ====================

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
            val selfBmp = try {
                drawableToBitmap(pm.getApplicationIcon(activity.packageName))?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
            val selfInfo = InstalledAppInfo(
                packageName = SELF_LAUNCHER_PKG,
                label = SELF_LAUNCHER_LABEL,
                icon = selfBmp,
                resizable = true,
                isSystemApp = false
            )
            _selfLauncherApp.value = selfInfo
            _installedApps.value = list
            _splitSelectableApps.value = listOf(selfInfo) + list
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
            "com.xatori.plugshare",
            "",
            ""
        )
        val raw = prefs.getString("quick_apps_compose_v2", null)
            ?: prefs.getString("quick_apps_v1", null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val out = MutableList(8) { "" }
                for (i in 0 until minOf(8, arr.length())) {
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
        slots.take(8).forEach { arr.put(it) }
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
                recordRecentPackage(packageName)
                activity.startActivity(intent)
            } else {
                showToast("ไม่พบแอป $packageName บนกล่อง AI Box")
            }
        } catch (e: Exception) {
            showToast("เปิดแอปไม่สำเร็จ: ${e.message}")
        }
    }

    private fun recordRecentPackage(pkg: String) {
        if (pkg.isBlank() || pkg == activity.packageName) return
        _recentPackages.update { cur -> (listOf(pkg) + cur.filterNot { it == pkg }).take(6) }
    }

    fun returnToLauncherHome() {
        cancelPendingSplitSequence()
        closeDialogs()
        VehicleSplitActivity.finishIfRunning()
        _selfSplit.update { it.copy(activeInMainActivity = false, splitActivityForeground = false) }
        val homeActionOk = try {
            SplitScreenAccessibilityService.instance?.performHomeAction() == true
        } catch (_: Exception) {
            false
        }
        try {
            val homeIntent = Intent(activity, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            activity.startActivity(homeIntent)
        } catch (_: Exception) {
            if (!homeActionOk) {
                try {
                    val fallbackHome = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    activity.startActivity(fallbackHome)
                } catch (_: Exception) {}
            }
        }
        showToast("กลับหน้าหลัก GAC Cockpit แล้ว")
    }

    fun restartApp(packageName: String) {
        if (packageName.isBlank() || packageName == activity.packageName) return
        val label = _installedApps.value.firstOrNull { it.packageName == packageName }?.label ?: packageName
        try {
            val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.killBackgroundProcesses(packageName)
        } catch (_: Exception) {}
        try {
            val intent = activity.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                )
                recordRecentPackage(packageName)
                activity.startActivity(intent)
                showToast("รีสตาร์ทแอป $label แล้ว")
            } else {
                openForceStopAppInfo(packageName)
            }
        } catch (_: Exception) {
            openForceStopAppInfo(packageName)
        }
    }

    fun openForceStopAppInfo(packageName: String) {
        if (packageName.isBlank() || packageName == activity.packageName) return
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
            showToast("เปิดหน้า App Info แล้ว — แตะ 'บังคับหยุด (Force Stop)' เพื่อปิดแอปค้าง")
        } catch (_: Exception) {
            showToast("ไม่สามารถเปิดหน้าตั้งค่าแอปนี้ได้")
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

    private fun loadSelfSplitState(): SelfSplitUiState {
        val partnerPkg = prefs.getString("self_split_partner_pkg", "com.google.android.apps.maps")
            ?.takeIf { it.isNotBlank() && it != SELF_LAUNCHER_PKG } ?: "com.google.android.apps.maps"
        val partnerName = prefs.getString("self_split_partner_name", "Google Maps")
            ?.takeIf { it.isNotBlank() } ?: "Google Maps"
        val onRight = prefs.getBoolean("self_split_launcher_right", true)
        val pct = prefs.getInt("self_split_left_pct", 60).let {
            when {
                it >= 55 -> 60
                it <= 45 -> 40
                else -> 50
            }
        }
        return SelfSplitUiState(
            lastPartnerPkg = partnerPkg,
            lastPartnerName = partnerName,
            launcherOnRight = onRight,
            leftPercent = pct
        )
    }

    private fun persistSelfSplitPrefs(state: SelfSplitUiState) {
        prefs.edit()
            .putString("self_split_partner_pkg", state.lastPartnerPkg)
            .putString("self_split_partner_name", state.lastPartnerName)
            .putBoolean("self_split_launcher_right", state.launcherOnRight)
            .putInt("self_split_left_pct", state.leftPercent)
            .apply()
    }

    fun updateMainActivityMultiWindowState(isMultiWindow: Boolean, windowWidthPx: Int, fullWidthPx: Int) {
        val isNarrowSplit = fullWidthPx > 0 && windowWidthPx in 1 until (fullWidthPx * 0.78f).toInt()
        val active = isMultiWindow || isNarrowSplit
        if (_selfSplit.value.activeInMainActivity != active) {
            _selfSplit.update { it.copy(activeInMainActivity = active) }
        }
    }

    fun setSplitActivityForeground(active: Boolean) {
        if (_selfSplit.value.splitActivityForeground != active) {
            _selfSplit.update { it.copy(splitActivityForeground = active) }
        }
    }

    fun updateSelfSplitConfig(launcherOnRight: Boolean? = null, leftPercent: Int? = null) {
        val cur = _selfSplit.value
        val nextRight = launcherOnRight ?: cur.launcherOnRight
        val nextPct = (leftPercent ?: cur.leftPercent).let {
            when {
                it >= 55 -> 60
                it <= 45 -> 40
                else -> 50
            }
        }
        val next = cur.copy(launcherOnRight = nextRight, leftPercent = nextPct)
        _selfSplit.value = next
        persistSelfSplitPrefs(next)
    }

    fun resolveAppLabel(pkg: String): String {
        if (pkg == SELF_LAUNCHER_PKG) return SELF_LAUNCHER_LABEL
        _installedApps.value.firstOrNull { it.packageName == pkg }?.let { return it.label }
        return when (pkg) {
            "com.google.android.apps.maps" -> "Google Maps"
            "com.spotify.music" -> "Spotify"
            "com.google.android.apps.youtube.music" -> "YT Music"
            "com.google.android.youtube" -> "YouTube"
            "com.xatori.plugshare" -> "PlugShare"
            "com.android.chrome" -> "Chrome"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase(Locale.getDefault()) }
        }
    }

    fun launchSelfSplitWithPartner(
        partnerPkg: String,
        launcherOnRight: Boolean = _selfSplit.value.launcherOnRight,
        leftPercent: Int = _selfSplit.value.leftPercent,
        hostActivity: Activity = activity
    ) {
        if (partnerPkg.isBlank() || partnerPkg == SELF_LAUNCHER_PKG) {
            showToast("กรุณาเลือกแอปคู่ให้ต่างจาก $SELF_LAUNCHER_LABEL")
            return
        }
        val pm = activity.packageManager
        val partnerIntent = pm.getLaunchIntentForPackage(partnerPkg)
        val partnerLabel = resolveAppLabel(partnerPkg)
        if (partnerIntent == null) {
            showToast("ไม่พบแอป $partnerLabel บนกล่อง AI Box กรุณาติดตั้งแอปก่อน")
            return
        }

        val clampedPct = when {
            leftPercent >= 55 -> 60
            leftPercent <= 45 -> 40
            else -> 50
        }
        val nextState = _selfSplit.value.copy(
            lastPartnerPkg = partnerPkg,
            lastPartnerName = partnerLabel,
            launcherOnRight = launcherOnRight,
            leftPercent = clampedPct
        )
        _selfSplit.value = nextState
        persistSelfSplitPrefs(nextState)
        lastSplitLeftPct = clampedPct
        recordRecentPackage(partnerPkg)
        closeDialogs()
        cancelPendingSplitSequence()
        lastSelfSplitLaunchElapsedMs = SystemClock.elapsedRealtime()

        val bounds = getScreenBounds()
        val splitX = (bounds.width() * clampedPct / 100.0).toInt().coerceIn(1, (bounds.width() - 1).coerceAtLeast(1))
        val leftRect = Rect(0, 0, splitX, bounds.height())
        val rightRect = Rect(splitX, 0, bounds.width(), bounds.height())

        val selfSplitIntent = Intent(activity, VehicleSplitActivity::class.java)
        val partnerSideRect = if (launcherOnRight) leftRect else rightRect
        val activeSplitHost = VehicleSplitActivity.activeInstance
        val alreadyMultiWindow = hostActivity.isInMultiWindowMode || activeSplitHost?.isInMultiWindowMode == true

        // Fast path: replace partner app directly when already docked in multi-window on same side
        if (alreadyMultiWindow && activeSplitHost != null && hostActivity === activeSplitHost) {
            partnerIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            val result = startWithBounds(partnerIntent, partnerSideRect, activeSplitHost)
            when (result) {
                BoundsLaunchResult.FAILED ->
                    showToast("เปิดแอป $partnerLabel ไม่สำเร็จ (เฟิร์มแวร์กล่องจำกัดการเปิดหน้าต่าง)")
                BoundsLaunchResult.LAUNCHED_STANDARD_FALLBACK ->
                    showToast("เปิด $partnerLabel แบบปกติแทนแล้ว (เฟิร์มแวร์จำกัด Multi-Window)")
                BoundsLaunchResult.LAUNCHED_WITH_BOUNDS ->
                    showToast("เปลี่ยนแอปคู่เป็น $partnerLabel ($clampedPct/${100 - clampedPct}) แล้ว")
            }
            return
        }

        val leftIntent = if (launcherOnRight) partnerIntent else selfSplitIntent
        val rightIntent = if (launcherOnRight) selfSplitIntent else partnerIntent
        leftIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        rightIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )

        val helper = SplitScreenAccessibilityService.instance
        val firstResult = startWithBounds(leftIntent, leftRect, hostActivity)
        if (firstResult == BoundsLaunchResult.FAILED) {
            showToast("เปิดแอป $partnerLabel ไม่สำเร็จ (เฟิร์มแวร์กล่องจำกัดการเปิดหน้าต่าง)")
            return
        }
        val launchSecond: (Boolean) -> Unit = { splitTriggered ->
            val secondResult = startWithBounds(rightIntent, rightRect, hostActivity)
            if (secondResult == BoundsLaunchResult.FAILED) {
                showToast("เปิดแอปคู่ไม่สำเร็จ — คงหน้าต่างหลักไว้ตามปกติ")
            } else if (!splitTriggered && secondResult == BoundsLaunchResult.LAUNCHED_STANDARD_FALLBACK) {
                showToast("เฟิร์มแวร์กล่องไม่รองรับแบ่งจออัตโนมัติ — เปิดแอปแบบปกติแทนแล้ว")
            }
        }
        if (helper != null) {
            postSplitStep(450L, hostActivity) {
                val docked = helper.triggerSplitDock()
                postSplitStep(420L, hostActivity) {
                    launchSecond(docked)
                }
            }
        } else {
            postSplitStep(420L, hostActivity) {
                launchSecond(false)
            }
        }

        val supportsFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        val partnerRi = pm.resolveActivity(partnerIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val sideNote = if (launcherOnRight) "ข้อมูลรถอยู่ขวา RHD" else "ข้อมูลรถอยู่ซ้าย"
        val msg = when {
            !isActivityResizable(partnerRi?.activityInfo) ->
                "เปิดแบ่งจอกับ $partnerLabel ($clampedPct/${100 - clampedPct}) — แอปนี้อาจล็อกขนาดหน้าจอ"
            helper != null ->
                "แบ่งจอ $partnerLabel + $SELF_LAUNCHER_LABEL ($clampedPct/${100 - clampedPct} • $sideNote)"
            !supportsFreeform ->
                "ส่งคำสั่งแบ่งจอกับ $partnerLabel แล้ว (แนะนำเปิดสิทธิ์ปุ่มทางลัด ขั้นที่ 3 เพื่อช่วยจัดหน้าต่าง)"
            else ->
                "เปิดโหมดแบ่งจอกับ $partnerLabel ($clampedPct/${100 - clampedPct}) แล้ว"
        }
        showToast(msg)
    }

    fun swapActiveSelfSplitSide(hostActivity: Activity = activity) {
        val cur = _selfSplit.value
        val newLauncherRight = !cur.launcherOnRight
        val newLeftPct = 100 - cur.leftPercent
        val next = cur.copy(launcherOnRight = newLauncherRight, leftPercent = newLeftPct)
        _selfSplit.value = next
        persistSelfSplitPrefs(next)
        cancelPendingSplitSequence()
        lastSelfSplitLaunchElapsedMs = SystemClock.elapsedRealtime()

        val bounds = getScreenBounds()
        val splitX = (bounds.width() * newLeftPct / 100.0).toInt().coerceIn(1, (bounds.width() - 1).coerceAtLeast(1))
        val leftRect = Rect(0, 0, splitX, bounds.height())
        val rightRect = Rect(splitX, 0, bounds.width(), bounds.height())
        val partnerIntent = activity.packageManager.getLaunchIntentForPackage(cur.lastPartnerPkg)
        if (partnerIntent == null) {
            showToast("ไม่พบแอป ${cur.lastPartnerName} สำหรับสลับฝั่ง")
            return
        }
        val selfSplitIntent = Intent(activity, VehicleSplitActivity::class.java)
        val leftIntent = if (newLauncherRight) partnerIntent else selfSplitIntent
        val rightIntent = if (newLauncherRight) selfSplitIntent else partnerIntent
        leftIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        rightIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        val firstResult = startWithBounds(leftIntent, leftRect, hostActivity)
        if (firstResult == BoundsLaunchResult.FAILED) {
            showToast("สลับฝั่งไม่สำเร็จ (เฟิร์มแวร์กล่องจำกัดการเปิดหน้าต่าง)")
            return
        }
        postSplitStep(380L, hostActivity) {
            val secondResult = startWithBounds(rightIntent, rightRect, hostActivity)
            if (secondResult == BoundsLaunchResult.FAILED) {
                showToast("เปิดแอปคู่หลังสลับฝั่งไม่สำเร็จ")
            }
        }
        showToast(
            if (newLauncherRight) "สลับฝั่ง: ${cur.lastPartnerName} ซ้าย | ข้อมูลรถขวา RHD ($newLeftPct/${100 - newLeftPct})"
            else "สลับฝั่ง: ข้อมูลรถซ้าย | ${cur.lastPartnerName} ขวา ($newLeftPct/${100 - newLeftPct})"
        )
    }

    fun saveCurrentSelfSplitAsPreset(partnerPkg: String = _selfSplit.value.lastPartnerPkg) {
        if (partnerPkg.isBlank() || partnerPkg == SELF_LAUNCHER_PKG) return
        val s = _selfSplit.value
        val partnerLabel = resolveAppLabel(partnerPkg)
        val leftPkg = if (s.launcherOnRight) partnerPkg else SELF_LAUNCHER_PKG
        val rightPkg = if (s.launcherOnRight) SELF_LAUNCHER_PKG else partnerPkg
        val leftName = if (s.launcherOnRight) partnerLabel else SELF_LAUNCHER_LABEL
        val rightName = if (s.launcherOnRight) SELF_LAUNCHER_LABEL else partnerLabel
        val presetId = "self_${partnerPkg.replace('.', '_')}"
        upsertSplitPreset(
            SplitPresetItem(
                id = presetId,
                label = "$partnerLabel + ข้อมูลรถ",
                leftPkg = leftPkg,
                rightPkg = rightPkg,
                leftName = leftName,
                rightName = rightName,
                leftPercent = s.leftPercent
            )
        )
    }

    fun exitSelfSplitMode() {
        cancelPendingSplitSequence()
        closeDialogs()
        val wasMainInSplit = _selfSplit.value.activeInMainActivity
        _selfSplit.update { it.copy(activeInMainActivity = false, splitActivityForeground = false) }
        VehicleSplitActivity.finishIfRunning()
        try {
            if (wasMainInSplit) {
                SplitScreenAccessibilityService.instance?.triggerSplitDock()
            }
            val homeIntent = Intent(activity, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            activity.startActivity(homeIntent)
        } catch (_: Exception) {}
        showToast("ออกจากโหมด Split-Screen กลับหน้าโฮมเต็มจอแล้ว")
    }

    private fun defaultSplitPresets(): List<SplitPresetItem> = listOf(
        SplitPresetItem(
            id = "maps_aion_vehicle",
            label = "นำทาง + ข้อมูลรถ",
            leftPkg = "com.google.android.apps.maps",
            rightPkg = SELF_LAUNCHER_PKG,
            leftName = "Google Maps",
            rightName = SELF_LAUNCHER_LABEL,
            leftPercent = 60
        ),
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
        if (preset.leftPkg == SELF_LAUNCHER_PKG && preset.rightPkg == SELF_LAUNCHER_PKG) {
            showToast("กรุณาเลือกแอปคู่ให้ต่างจาก $SELF_LAUNCHER_LABEL")
            return
        }
        if (preset.leftPkg == SELF_LAUNCHER_PKG) {
            launchSelfSplitWithPartner(
                partnerPkg = preset.rightPkg,
                launcherOnRight = false,
                leftPercent = preset.leftPercent
            )
            return
        }
        if (preset.rightPkg == SELF_LAUNCHER_PKG) {
            launchSelfSplitWithPartner(
                partnerPkg = preset.leftPkg,
                launcherOnRight = true,
                leftPercent = preset.leftPercent
            )
            return
        }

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

        recordRecentPackage(preset.leftPkg)
        recordRecentPackage(preset.rightPkg)
        cancelPendingSplitSequence()
        val helper = SplitScreenAccessibilityService.instance
        val firstResult = startWithBounds(leftIntent, leftRect)
        if (firstResult == BoundsLaunchResult.FAILED) {
            showToast("เปิดแอป ${preset.leftName} ไม่สำเร็จ (เฟิร์มแวร์กล่องจำกัดการเปิดหน้าต่าง)")
            return
        }
        val launchSecond: (Boolean) -> Unit = { splitTriggered ->
            val secondResult = startWithBounds(rightIntent, rightRect)
            if (secondResult == BoundsLaunchResult.FAILED) {
                showToast("เปิดแอป ${preset.rightName} ไม่สำเร็จ — คงหน้าต่างแรกไว้ตามปกติ")
            } else if (!splitTriggered && secondResult == BoundsLaunchResult.LAUNCHED_STANDARD_FALLBACK) {
                showToast("เฟิร์มแวร์กล่องไม่รองรับแบ่งจออัตโนมัติ — เปิดแอปแบบปกติแทนแล้ว")
            }
        }
        if (helper != null) {
            postSplitStep(460L) {
                val docked = helper.triggerSplitDock()
                postSplitStep(420L) {
                    launchSecond(docked)
                }
            }
        } else {
            postSplitStep(420L) {
                launchSecond(false)
            }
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
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.windowManager.maximumWindowMetrics.bounds
            } else {
                val dm = DisplayMetrics()
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay.getRealMetrics(dm)
                Rect(0, 0, dm.widthPixels, dm.heightPixels)
            }
        } catch (_: Exception) {
            val dm = activity.resources.displayMetrics
            Rect(0, 0, dm.widthPixels.coerceAtLeast(1), dm.heightPixels.coerceAtLeast(1))
        }
    }

    private fun startWithBounds(intent: Intent, bounds: Rect?, host: Activity = activity): BoundsLaunchResult {
        if (host.isFinishing || host.isDestroyed) return BoundsLaunchResult.FAILED
        if (bounds != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                val opts = ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()
                host.startActivity(intent, opts)
                return BoundsLaunchResult.LAUNCHED_WITH_BOUNDS
            } catch (_: Exception) {}
        }
        try {
            host.startActivity(intent)
            return BoundsLaunchResult.LAUNCHED_STANDARD_FALLBACK
        } catch (_: Exception) {}
        return try {
            val safeIntent = Intent(intent).apply {
                flags = flags and Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT.inv() and Intent.FLAG_ACTIVITY_MULTIPLE_TASK.inv()
            }
            host.startActivity(safeIntent)
            BoundsLaunchResult.LAUNCHED_STANDARD_FALLBACK
        } catch (_: Exception) {
            BoundsLaunchResult.FAILED
        }
    }

    // ==================== MediaSession Bridge ====================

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
            shuffleEnabled = json.optBoolean("shuffleEnabled", false),
            shuffleSupported = json.optBoolean("shuffleSupported", false)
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
        if (action.equals("shuffle", ignoreCase = true)) {
            val res = MediaPlaybackListenerService.toggleShuffleDetailed(activity)
            if (!res.optBoolean("ok", false)) {
                showToast(res.optString("message", "ไม่สามารถสั่งสุ่มเพลงได้"))
                return
            }
            val targetEnabled = res.optBoolean("targetEnabled", !_media.value.shuffleEnabled)
            val hasReported = res.optBoolean("hasReportedState", false)
            mainHandler.postDelayed({ refreshMediaSnapshot() }, 260L)
            mainHandler.postDelayed({
                refreshMediaSnapshot()
                val cur = _media.value
                val msg = when {
                    !hasReported -> if (cur.shuffleEnabled) "🔀 สั่งเปิดสุ่มเพลงแล้ว" else "➡️ สั่งปิดสุ่มเพลงแล้ว"
                    cur.shuffleEnabled == targetEnabled ->
                        if (cur.shuffleEnabled) "🔀 เปิดสุ่มเพลง (Shuffle ON)" else "➡️ ปิดสุ่มเพลง (เล่นตามลำดับ)"
                    else -> "ส่งคำสั่งสุ่มเพลงแล้ว — แอปสื่ออาจล็อกโหมดสุ่มในเพลย์ลิสต์หรือบัญชีนี้"
                }
                showToast(msg)
            }, 620L)
            return
        }
        MediaPlaybackListenerService.controlPlayback(activity, action)
        mainHandler.postDelayed({ refreshMediaSnapshot() }, 250L)
    }

    fun openActiveMediaApp() {
        val ok = MediaPlaybackListenerService.openActiveMediaApp(activity)
        if (!ok) {
            showToast("ไม่พบ Spotify / YouTube Music บนกล่อง AI Box")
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
                val prev = lastGpsLocation
                lastGpsLocation = loc
                val kmh = if (loc.hasSpeed()) (loc.speed * 3.6f).coerceAtLeast(0f) else 0f
                val heading = if (loc.hasBearing()) loc.bearing else _gps.value.headingDeg
                _gps.update {
                    it.copy(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        hasGps = true,
                        speedKmh = kmh,
                        headingDeg = heading
                    )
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
                _gps.update { it.copy(lat = last.latitude, lng = last.longitude, hasGps = true) }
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

    fun applyDebugMockSpeed(speedKmh: Float, headingDeg: Float = 0f) {
        _gps.update {
            it.copy(
                speedKmh = speedKmh.coerceIn(0f, 220f),
                headingDeg = headingDeg
            )
        }
    }

    private fun accumulateTrip(deltaKm: Double, deltaSec: Long, speedKmh: Int) {
        val safeKm = deltaKm.coerceAtLeast(0.0)
        val rateKwh100 = _vehicle.value.consumptionKwh100.takeIf { it in 5.0..45.0 } ?: 14.2
        val capKwh = activeBrandProfile.batteryCapacityKwh.coerceAtLeast(10.0)
        val deltaKwh = safeKm * (rateKwh100 / 100.0)
        val deltaSoc = (deltaKwh / capKwh) * 100.0
        gpsSocAccumSinceGacSyncA += deltaSoc
        gpsSocAccumSinceGacSyncB += deltaSoc

        _tripA.update {
            it.copy(
                distanceKm = it.distanceKm + safeKm,
                durationSec = it.durationSec + if (speedKmh > 0 || safeKm > 0) deltaSec else 0L,
                maxSpeedKmh = maxOf(it.maxSpeedKmh, speedKmh),
                usedEnergyKwh = it.effectiveEnergyKwh + deltaKwh,
                usedSocPct = it.effectiveSocPct + deltaSoc,
                lastObservedSocPct = if (it.lastObservedSocPct < 0.0) _vehicle.value.socPct else it.lastObservedSocPct
            )
        }
        _tripB.update {
            it.copy(
                distanceKm = it.distanceKm + safeKm,
                durationSec = it.durationSec + if (speedKmh > 0 || safeKm > 0) deltaSec else 0L,
                maxSpeedKmh = maxOf(it.maxSpeedKmh, speedKmh),
                usedEnergyKwh = it.effectiveEnergyKwh + deltaKwh,
                usedSocPct = it.effectiveSocPct + deltaSoc,
                lastObservedSocPct = if (it.lastObservedSocPct < 0.0) _vehicle.value.socPct else it.lastObservedSocPct
            )
        }
        persistTripSlots()
    }

    private fun reconcileTripWithLiveSoc(newSoc: Double, isCharging: Boolean) {
        fun updateSlot(slot: TripSlot, gpsAccum: Double): TripSlot {
            if (slot.lastObservedSocPct < 0.0) {
                return slot.copy(lastObservedSocPct = newSoc)
            }
            if (!isCharging && newSoc < slot.lastObservedSocPct) {
                val realDrop = (slot.lastObservedSocPct - newSoc).coerceAtLeast(0.0)
                if (realDrop in 0.1..25.0 && realDrop > gpsAccum) {
                    val extraSoc = realDrop - gpsAccum
                    val extraKwh = (extraSoc / 100.0) * activeBrandProfile.batteryCapacityKwh.coerceAtLeast(10.0)
                    return slot.copy(
                        usedSocPct = slot.effectiveSocPct + extraSoc,
                        usedEnergyKwh = slot.effectiveEnergyKwh + extraKwh,
                        lastObservedSocPct = newSoc
                    )
                }
                return slot.copy(lastObservedSocPct = newSoc)
            }
            return if (newSoc > slot.lastObservedSocPct) {
                // Recharged mid-trip: update anchor without erasing energy already consumed
                slot.copy(lastObservedSocPct = newSoc)
            } else slot
        }

        _tripA.update { updateSlot(it, gpsSocAccumSinceGacSyncA) }
        _tripB.update { updateSlot(it, gpsSocAccumSinceGacSyncB) }
        gpsSocAccumSinceGacSyncA = 0.0
        gpsSocAccumSinceGacSyncB = 0.0
        persistTripSlots()
    }

    private fun loadTripSlot(key: String, defDist: Double, defSec: Long, defMax: Int): TripSlot {
        val raw = prefs.getString("trip_slot_$key", null)
        if (!raw.isNullOrBlank()) {
            try {
                val o = JSONObject(raw)
                val dist = o.optDouble("distanceKm", defDist)
                val derivedKwh = dist * 14.2 / 100.0
                val derivedSoc = (derivedKwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0
                val kwh = o.optDouble("usedEnergyKwh", if (dist > 0.0) derivedKwh else 0.0)
                val soc = o.optDouble("usedSocPct", if (dist > 0.0) derivedSoc else 0.0)
                return TripSlot(
                    distanceKm = dist,
                    durationSec = o.optLong("durationSec", defSec),
                    maxSpeedKmh = o.optInt("maxSpeedKmh", defMax),
                    usedSocPct = soc,
                    usedEnergyKwh = kwh,
                    lastObservedSocPct = o.optDouble("lastObservedSocPct", -1.0)
                )
            } catch (_: Exception) {}
        }
        val defKwh = defDist * 14.2 / 100.0
        val defSoc = (defKwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0
        return TripSlot(defDist, defSec, defMax, defSoc, defKwh, -1.0)
    }

    private fun persistTripSlots() {
        fun encode(t: TripSlot) = JSONObject().apply {
            put("distanceKm", t.distanceKm)
            put("durationSec", t.durationSec)
            put("maxSpeedKmh", t.maxSpeedKmh)
            put("usedSocPct", t.usedSocPct)
            put("usedEnergyKwh", t.usedEnergyKwh)
            put("lastObservedSocPct", t.lastObservedSocPct)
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
                val dist = o.optDouble("distanceKm", 0.0)
                val cons = o.optDouble("consumptionKwh100", 14.2)
                val fallbackKwh = dist * cons / 100.0
                val fallbackSoc = (fallbackKwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0
                out.add(
                    SavedTripEntry(
                        id = o.optString("id", "t_$i"),
                        slotName = o.optString("slotName", "Trip A"),
                        distanceKm = dist,
                        durationSec = o.optLong("durationSec", 0L),
                        consumptionKwh100 = cons,
                        savedAt = o.optString("savedAt", ""),
                        usedSocPct = o.optDouble("usedSocPct", fallbackSoc),
                        usedEnergyKwh = o.optDouble("usedEnergyKwh", fallbackKwh),
                        tripCostBaht = o.optDouble("tripCostBaht", fallbackKwh * 3.00),
                        rateBahtPerKwh = o.optDouble("rateBahtPerKwh", 3.00),
                        tariffLabel = o.optString("tariffLabel", "TOU Off-Peak")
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
                put("usedSocPct", e.usedSocPct)
                put("usedEnergyKwh", e.usedEnergyKwh)
                put("tripCostBaht", e.tripCostBaht)
                put("rateBahtPerKwh", e.rateBahtPerKwh)
                put("tariffLabel", e.tariffLabel)
            })
        }
        prefs.edit().putString("trip_history_v2", arr.toString()).commit()
    }

    private fun loadElectricityTariff(): ElectricityTariffState {
        val mode = prefs.getString("elec_tariff_mode", TARIFF_TOU_OFF_PEAK) ?: TARIFF_TOU_OFF_PEAK
        val validMode = if (mode in setOf(TARIFF_TOU_OFF_PEAK, TARIFF_TOU_ON_PEAK, TARIFF_DC_FAST, TARIFF_CUSTOM)) mode else TARIFF_TOU_OFF_PEAK
        val custom = prefs.getFloat("elec_tariff_custom_rate", 4.50f).toDouble().coerceIn(0.50, 30.00)
        return ElectricityTariffState(mode = validMode, customRateBaht = custom)
    }

    fun setElectricityTariff(mode: String, customRateBaht: Double? = null) {
        val validMode = if (mode in setOf(TARIFF_TOU_OFF_PEAK, TARIFF_TOU_ON_PEAK, TARIFF_DC_FAST, TARIFF_CUSTOM)) mode else TARIFF_TOU_OFF_PEAK
        val custom = (customRateBaht ?: _tariff.value.customRateBaht).coerceIn(0.50, 30.00)
        val next = ElectricityTariffState(mode = validMode, customRateBaht = custom)
        _tariff.value = next
        prefs.edit()
            .putString("elec_tariff_mode", next.mode)
            .putFloat("elec_tariff_custom_rate", next.customRateBaht.toFloat())
            .apply()
        showToast("ตั้งเรทค่าไฟ: ${next.modeLabel} (${String.format(Locale.US, "%.2f", next.rateBahtPerKwh)} บาท/kWh)")
    }

    // ==================== Charging Time Calculator & Direct GAC Schedule ====================

    private fun loadChargingPlannerPrefs(): ChargingPlannerState {
        val target = prefs.getInt("chg_plan_target_soc", 90).coerceIn(50, 100)
        val kw = prefs.getFloat("chg_plan_power_kw", 7.0f).toDouble().coerceIn(1.0, 250.0)
        val loss = prefs.getBoolean("chg_plan_include_loss", true)
        val mode = prefs.getString("chg_plan_start_mode", "now") ?: "now"
        val validMode = if (mode in setOf("now", "tou_22", "custom")) mode else "now"
        val hour = prefs.getInt("chg_plan_start_hour", 22).coerceIn(0, 23)
        val minute = prefs.getInt("chg_plan_start_minute", 0).coerceIn(0, 59)
        return ChargingPlannerState(
            targetSocPct = target,
            chargerKw = kw,
            includeObcLoss = loss,
            startMode = validMode,
            customStartHour = hour,
            customStartMinute = minute
        )
    }

    private fun persistChargingPlannerPrefs(st: ChargingPlannerState) {
        prefs.edit()
            .putInt("chg_plan_target_soc", st.targetSocPct)
            .putFloat("chg_plan_power_kw", st.chargerKw.toFloat())
            .putBoolean("chg_plan_include_loss", st.includeObcLoss)
            .putString("chg_plan_start_mode", st.startMode)
            .putInt("chg_plan_start_hour", st.customStartHour)
            .putInt("chg_plan_start_minute", st.customStartMinute)
            .apply()
    }

    fun updateChargingTargetSoc(pct: Int) {
        val next = _chargingPlanner.value.copy(targetSocPct = pct.coerceIn(50, 100), statusMessage = "", isError = false)
        _chargingPlanner.value = next
        persistChargingPlannerPrefs(next)
    }

    fun updateChargingPowerKw(kw: Double, useLive: Boolean = false) {
        val next = _chargingPlanner.value.copy(
            chargerKw = kw.coerceIn(1.0, 250.0),
            useLiveCarPower = useLive,
            statusMessage = "",
            isError = false
        )
        _chargingPlanner.value = next
        persistChargingPlannerPrefs(next)
    }

    fun setChargingIncludeObcLoss(include: Boolean) {
        val next = _chargingPlanner.value.copy(includeObcLoss = include, statusMessage = "", isError = false)
        _chargingPlanner.value = next
        persistChargingPlannerPrefs(next)
    }

    fun setChargingStartMode(mode: String) {
        val valid = if (mode in setOf("now", "tou_22", "custom")) mode else "now"
        val next = _chargingPlanner.value.copy(startMode = valid, statusMessage = "", isError = false)
        _chargingPlanner.value = next
        persistChargingPlannerPrefs(next)
    }

    fun adjustChargingCustomStart(deltaMinutes: Int) {
        val cur = _chargingPlanner.value
        val baseTotal = if (cur.startMode == "tou_22") 22 * 60 else cur.customStartHour * 60 + cur.customStartMinute
        val wrapped = ((baseTotal + deltaMinutes) % 1440 + 1440) % 1440
        val next = cur.copy(
            startMode = "custom",
            customStartHour = wrapped / 60,
            customStartMinute = wrapped % 60,
            statusMessage = "",
            isError = false
        )
        _chargingPlanner.value = next
        persistChargingPlannerPrefs(next)
    }

    fun applyCalculatedChargeSchedule(loopDaily: Boolean) {
        if (!gacClient.isAuthenticated()) {
            _chargingPlanner.update {
                it.copy(statusMessage = "กรุณาล็อกอินบัญชี GAC Cloud ก่อนส่งคำสั่งลงรถ", isError = true)
            }
            openDialog(ActiveDialog.GAC_LOGIN)
            return
        }
        val st = _chargingPlanner.value
        val veh = _vehicle.value
        val effectiveKw = if (st.useLiveCarPower && veh.isCharging && veh.chargePowerKw >= 0.5) veh.chargePowerKw else st.chargerKw
        val (sh, sm) = resolveChargingStartClock(st)
        val plan = computeChargingPlan(
            currentSocPct = veh.socPct,
            targetSocPct = st.targetSocPct,
            batteryCapacityKwh = activeBrandProfile.batteryCapacityKwh,
            chargerKw = effectiveKw,
            useLiveCarPower = st.useLiveCarPower && veh.isCharging && veh.chargePowerKw >= 0.5,
            includeObcLoss = st.includeObcLoss,
            startHour = sh,
            startMinute = sm,
            tariffRateBahtPerKwh = _tariff.value.rateBahtPerKwh
        )
        if (plan.totalMinutes <= 0) {
            _chargingPlanner.update { it.copy(statusMessage = "แบตเตอรี่ปัจจุบันถึงเป้าหมาย ${st.targetSocPct}% แล้ว", isError = false) }
            showToast("แบตเตอรี่ปัจจุบันถึงเป้าหมายแล้ว")
            return
        }
        val cmdName = if (loopDaily) "charge-schedule-loop" else "charge-schedule-once"
        val params = JSONObject().apply {
            put("startHour", plan.startHour)
            put("startMinute", plan.startMinute)
            put("stopHour", plan.stopHour)
            put("stopMinute", plan.stopMinute)
            if (loopDaily) put("weekly", 127)
        }
        _chargingPlanner.update {
            it.copy(sending = true, statusMessage = "กำลังส่งตารางชาร์จ ${plan.startHHmm}–${plan.stopHHmm} น. ไปยังรถ...", isError = false)
        }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.sendCommand(_gacAuth.value.activeVin, cmdName, params)
            val ok = res.optBoolean("ok", false)
            val msg = if (ok) {
                if (loopDaily) "ตั้งเวลาชาร์จซ้ำทุกวัน ${plan.startHHmm}–${plan.stopHHmm} น. ลงรถสำเร็จแล้ว"
                else "ตั้งเวลาชาร์จครั้งเดียว ${plan.startHHmm}–${plan.stopHHmm} น. ลงรถสำเร็จแล้ว"
            } else {
                res.optString("error", "ตั้งเวลาชาร์จลงรถไม่สำเร็จ")
            }
            _chargingPlanner.update {
                it.copy(sending = false, statusMessage = msg, isError = !ok)
            }
            showToast(msg)
            if (ok) {
                delay(1500)
                fetchGacVehicleStatusNow(silent = true)
            }
        }
    }

    fun setChargeNowOnVehicle() {
        if (!gacClient.isAuthenticated()) {
            openDialog(ActiveDialog.GAC_LOGIN)
            return
        }
        _chargingPlanner.update {
            it.copy(sending = true, statusMessage = "กำลังส่งคำสั่งเปิดชาร์จทันที (ปิดตารางเวลา)...", isError = false)
        }
        scope.launch(Dispatchers.IO) {
            val res = gacClient.sendCommand(_gacAuth.value.activeVin, "charge-now", null)
            val ok = res.optBoolean("ok", false)
            val msg = if (ok) "ส่งคำสั่งชาร์จทันที (Free Mode) เรียบร้อยแล้ว"
            else res.optString("error", "ส่งคำสั่งชาร์จทันทีไม่สำเร็จ")
            _chargingPlanner.update {
                it.copy(sending = false, statusMessage = msg, isError = !ok)
            }
            showToast(msg)
            if (ok) {
                delay(1500)
                fetchGacVehicleStatusNow(silent = true)
            }
        }
    }

    fun resetTrip(slot: String) {
        val fresh = TripSlot(lastObservedSocPct = _vehicle.value.socPct)
        if (slot == "A") {
            _tripA.value = fresh
            gpsSocAccumSinceGacSyncA = 0.0
        } else {
            _tripB.value = fresh
            gpsSocAccumSinceGacSyncB = 0.0
        }
        persistTripSlots()
        showToast("รีเซ็ตทริป $slot เป็น 0.0 กม. / 0.0% แล้ว")
    }

    fun saveTrip(slot: String) {
        val src = if (slot == "A") _tripA.value else _tripB.value
        val capKwh = activeBrandProfile.batteryCapacityKwh.coerceAtLeast(10.0)
        val usedKwh = src.effectiveEnergyKwh
        val usedSoc = src.effectiveSocPctForCapacity(capKwh)
        val t = _tariff.value
        val costBaht = src.estimatedCostBaht(t.rateBahtPerKwh)
        val tripCons = if (src.tripKwhPer100Km > 0.0) src.tripKwhPer100Km else _vehicle.value.consumptionKwh100
        val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val entry = SavedTripEntry(
            id = "trip_${System.currentTimeMillis()}",
            slotName = "ทริป $slot",
            distanceKm = src.distanceKm,
            durationSec = src.durationSec,
            consumptionKwh100 = tripCons,
            savedAt = stamp,
            usedSocPct = usedSoc,
            usedEnergyKwh = usedKwh,
            tripCostBaht = costBaht,
            rateBahtPerKwh = t.rateBahtPerKwh,
            tariffLabel = t.modeLabel
        )
        val updated = listOf(entry) + _tripHistory.value
        _tripHistory.value = updated
        saveTripHistory(updated)
        showToast(
            "บันทึกทริป $slot (${String.format(Locale.US, "%.1f", src.distanceKm)} กม. • ⚡ ${String.format(Locale.US, "%.1f", usedKwh)} kWh • 💰 ${String.format(Locale.US, "%.2f", costBaht)}฿) แล้ว"
        )
    }

    fun clearTripHistory() {
        _tripHistory.value = emptyList()
        saveTripHistory(emptyList())
        showToast("ล้างประวัติ Trip A/B ทั้งหมดแล้ว")
    }

    // ==================== Network Monitor, Auto-Refresh & Cellular Data-Saver ====================

    private fun loadSyncSettings(): SyncSettingsState {
        return SyncSettingsState(
            autoRefreshOnReconnect = prefs.getBoolean("auto_refresh_reconnect", true),
            cellularPollIntervalSec = prefs.getInt("cellular_poll_sec", 90)
        )
    }

    fun setAutoRefreshOnReconnect(enabled: Boolean) {
        prefs.edit().putBoolean("auto_refresh_reconnect", enabled).apply()
        _syncSettings.update { it.copy(autoRefreshOnReconnect = enabled) }
        showToast(if (enabled) "เปิดรีเฟรชอัตโนมัติหลังต่อเน็ตแล้ว" else "ปิดรีเฟรชอัตโนมัติแล้ว")
    }

    fun setCellularPollIntervalSec(sec: Int) {
        val allowed = if (sec in listOf(0, 30, 90, 180)) sec else 90
        prefs.edit().putInt("cellular_poll_sec", allowed).apply()
        _syncSettings.update { it.copy(cellularPollIntervalSec = allowed) }
        val label = if (allowed == 0) "กดซิงค์เอง" else if (allowed >= 60) "ทุก ${allowed / 60} นาที" else "ทุก $allowed วิ"
        showToast("ตั้งค่าซิงค์บน Cellular: $label")
    }

    private fun triggerAutoRefresh(reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastAutoRefreshMs < 10_000L) return
        lastAutoRefreshMs = now
        resetGacTransientBackoff()
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        _syncSettings.update { it.copy(lastAutoRefreshNote = "$reason • $stamp") }
        fetchWeatherAsync(_gps.value.lat, _gps.value.lng, if (_gps.value.hasGps) "พิกัดรถ" else "กรุงเทพฯ")
        if (gacClient.isAuthenticated()) {
            fetchGacVehicleStatusNow(silent = true)
        }
        scope.launch(Dispatchers.IO) {
            val remaining = FeedbackReporter.flushPendingQueue(activity)
            _feedback.update { it.copy(queuedCount = remaining) }
        }
    }

    fun refreshNetworkFromJson(jsonStr: String) {
        try {
            val o = JSONObject(jsonStr)
            val nowOnline = o.optBoolean("online", false) && o.optString("transport", "none") != "none"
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
            if (!wasNetworkOnline && nowOnline && _syncSettings.value.autoRefreshOnReconnect) {
                triggerAutoRefresh("ต่อเน็ตสำเร็จ")
            }
            wasNetworkOnline = nowOnline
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
                "location", "ขั้นที่ 1", "สิทธิ์ตำแหน่ง GPS ความแม่นยำสูง", "ตำแหน่ง GPS",
                "ใช้อ่านความเร็วรถจริง คำนวณระยะทางทริป A/B และสภาพอากาศสดตามตำแหน่งรถ",
                "กดเปิดหน้าต่างขอสิทธิ์ แล้วเลือก \"ขณะใช้งานแอป\"",
                locationGranted
            ),
            WizardStepStatus(
                "restricted", "ขั้นที่ 2", "อนุญาตการตั้งค่าเพิ่มเติม (Android 13+)", "ปลดล็อกสิทธิ์",
                "จำเป็นก่อนเปิดใช้งานปุ่มทางลัดระบบและการดึงข้อมูลเพลง",
                "เปิดหน้าข้อมูลแอป -> กดเมนู ⋮ มุมขวาบน -> เลือก Allow restricted settings",
                restrictedOk
            ),
            WizardStepStatus(
                "a11y", "ขั้นที่ 3", "ปุ่มทางลัดระบบ & แบ่ง 2 หน้าจอ", "ปุ่มทางลัด",
                "ใช้เรียกปุ่มทางลัด Home / Back / แบ่งหน้าจอผ่านปุ่มช่วยการเข้าถึงของระบบ",
                "เปิดสวิตช์แอปนี้และเปิดสวิตช์ Shortcut ด้านล่าง",
                a11yOk
            ),
            WizardStepStatus(
                "media", "ขั้นที่ 4", "เชื่อมต่อข้อมูลเพลง (Spotify / YouTube Music)", "ควบคุมเพลง",
                "ดึงชื่อเพลง ปกอัลบั้ม ปุ่มเล่น/หยุด ข้ามเพลง และสุ่มเพลงจากแอปสื่อที่กำลังเปิดอยู่",
                "เปิดสวิตช์อนุญาตการเข้าถึงการแจ้งเตือนสำหรับแอปนี้",
                mediaOk
            ),
            WizardStepStatus(
                "overlay", "ขั้นที่ 5", "แสดงผลร่วมกับแอปอื่น (Split-Screen)", "แบ่งหน้าจอ",
                "ช่วยให้เปิดคู่แอปแบ่ง 2 หน้าจอบนกล่อง AI Box ได้ราบรื่น",
                "เปิดสวิตช์อนุญาตให้แสดงทับแอปอื่นสำหรับแอปนี้",
                overlayGranted
            ),
            WizardStepStatus(
                "battery", "ขั้นที่ 6", "ทำงานต่อเนื่องโดยไม่ถูกประหยัดพลังงานตัด", "ทำงานเบื้องหลัง",
                "ป้องกันระบบปิดแอปขณะเปิดเพลงหรือแบ่งหน้าจอทิ้งไว้นานๆ",
                "กดอนุญาตให้ทำงานเบื้องหลังแบบไม่จำกัด",
                batteryOk
            ),
            WizardStepStatus(
                "notifications", "ขั้นที่ 7", "การแจ้งเตือนสถานะรถ", "การแจ้งเตือน",
                "แจ้งเตือนเมื่อชาร์จแบตเตอรี่เต็มหรือมีความผิดปกติของรถ",
                "กดอนุญาตบนหน้าต่างขอสิทธิ์การแจ้งเตือน",
                notifOk
            ),
            WizardStepStatus(
                "home", "ขั้นที่ 8", "ตั้งเป็นหน้าจอโฮมหลักอัตโนมัติ", "หน้าจอหลัก",
                "เมื่อสตาร์ทรถหรือกดปุ่ม Home ของระบบ จะเข้าสู่หน้าจอนี้ทันที",
                "เลือกแอปนี้เป็นแอปหน้าจอหลักเริ่มต้น",
                homeOk
            ),
            WizardStepStatus(
                "gac", "ขั้นที่ 9", "เชื่อมต่อข้อมูลรถของคุณ", "บัญชีรถ GAC",
                "ดึงข้อมูลรถจริง (แบตเตอรี่ ระยะทาง ลมยาง อุณหภูมิ เลขไมล์) ด้วยเบอร์โทรและรหัส OTP",
                "เปิดหน้าเข้าสู่ระบบ -> กรอกเบอร์มือถือ -> เลื่อนภาพยืนยัน -> กรอกรหัส SMS OTP",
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
            val opened = svc.toggleQuickAssistMenu()
            if (!opened) {
                returnToLauncherHome()
                showToast("เฟิร์มแวร์กล่องจำกัด Overlay ทางลัด — กลับหน้าโฮมให้แทนแล้ว")
            }
        } else {
            triggerWizardStep("a11y")
            showToast("กรุณาเปิด \"GAC Cockpit Quick Assist & Split\" และสวิตช์ Shortcut ในหน้าการเข้าถึง")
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

    private fun syncGacSessionToUi(promptConfirmIfUnconfirmed: Boolean = false) {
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
        val effectiveVin = activeVin.ifBlank { if (authed) activeVehicle?.vin.orEmpty() else "DEMO_LOCAL" }
        val existingProfile = vinProfilesMap[effectiveVin]
        val resolvedProfile = if (existingProfile != null) {
            existingProfile
        } else {
            val (matchedModel, matchedTrim) = GacVehicleCatalog.matchProfileFromApi(activeVehicle?.model, _vehicle.value.rangeKm)
            val matchedColor = GacVehicleCatalog.matchColorFromApi(matchedModel, activeVehicle?.color)
            OwnerVehicleCustomization(
                vin = effectiveVin,
                confirmed = !authed,
                modelId = matchedModel.modelId,
                trimBadge = matchedTrim,
                colorCode = matchedColor,
                logoStyle = VehicleLogoStyle.OFFICIAL_LOCKUP,
                themeSwatch = _ownerProfile.value.themeSwatch,
                licensePlate = activeVehicle?.plate.orEmpty()
            )
        }
        _ownerProfile.value = resolvedProfile
        val brand = GacVehicleCatalog.byId(resolvedProfile.modelId)
        val displayTitle = "${brand.displayName} ${resolvedProfile.trimBadge}".trim()
        val newSelfLabel = "${brand.displayName} ข้อมูลรถ"
        _selfLauncherApp.update { it.copy(label = newSelfLabel) }
        _splitSelectableApps.update { list ->
            list.map { if (it.packageName == SELF_LAUNCHER_PKG) it.copy(label = newSelfLabel) else it }
        }
        _vehicle.update {
            it.copy(
                vin = activeVin.ifBlank { it.vin },
                modelName = displayTitle,
                isCloudConnected = authed,
                modeLabel = if (authed) "GAC Cloud" else "ตัวอย่าง",
                gacSessionState = if (authed) "connected" else "demo"
            )
        }
        if (promptConfirmIfUnconfirmed && authed && effectiveVin.isNotBlank() && effectiveVin != "DEMO_LOCAL" && !resolvedProfile.confirmed) {
            _activeDialog.value = ActiveDialog.VEHICLE_PERSONALIZE
        }
    }

    private fun formatAionModelDisplayName(rawModel: String?): String {
        val clean = rawModel?.trim().orEmpty()
        if (clean.isBlank()) return "AION V 602 Luxury"
        val upper = clean.uppercase(Locale.US).replace("-", " ").replace(Regex("\\s+"), " ")
        return when {
            upper == "AION V" || upper == "GAC AION V" || upper == "AIONV" -> "AION V 602 Luxury"
            upper.startsWith("602") -> "AION V $clean"
            else -> clean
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
                statusMessage = if (isRetry) "กำลังโหลดภาพยืนยันชุดใหม่..." else "กำลังโหลดภาพยืนยัน...",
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
                            "เลื่อนชิ้นจิ๊กซอว์ให้ตรงช่องว่าง แล้วกด \"ยืนยันและรับรหัส OTP\""
                        },
                        isError = false
                    )
                }
            } else {
                val errMsg = res.optString("error", "โหลดภาพ Snap Captcha ไม่สำเร็จ")
                FeedbackReporter.recordNonFatalError(activity, "GAC Captcha", errMsg)
                _gacAuth.update {
                    it.copy(
                        captchaLoading = false,
                        statusMessage = errMsg,
                        isError = true
                    )
                }
            }
        }
    }

    fun submitGacCaptchaAndSendOtp() {
        val st = _gacAuth.value
        if (st.phone.trim().length < 6) {
            _gacAuth.update { it.copy(statusMessage = "กรุณากรอกเบอร์มือถือที่ผูกกับรถก่อน", isError = true) }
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
                    val errText = res.optString("error", "").trim()
                    val isVersionRefused = res.optBoolean("versionRefused", false)
                    _gacAuth.update { cur ->
                        val nextAttempt = cur.captchaAttempt + 1
                        cur.copy(
                            busy = false,
                            captchaBackground = bg,
                            captchaPiece = piece,
                            captchaSliderX = 0,
                            captchaAttempt = nextAttempt,
                            statusMessage = if (isVersionRefused && errText.isNotBlank()) {
                                errText
                            } else {
                                errText.ifBlank { "ตำแหน่งจิ๊กซอว์ยังไม่ตรงช่อง — โหลดภาพชุดใหม่แล้ว (ครั้งที่ $nextAttempt)" }
                            },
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
                val errMsg = res.optString("error", "ตรวจสอบ Captcha / ส่ง OTP ไม่สำเร็จ")
                FeedbackReporter.recordNonFatalError(activity, "GAC OTP", errMsg)
                _gacAuth.update {
                    it.copy(
                        busy = false,
                        statusMessage = errMsg,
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
                resetGacTransientBackoff()
                gacRateLimitUntilMs = 0L
                syncGacSessionToUi(promptConfirmIfUnconfirmed = true)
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
                fetchGacVehicleStatusNow(silent = true)
                showToast("เชื่อมต่อ GAC Cloud สำเร็จ — กรุณายืนยันรุ่นรถและข้อมูลตกแต่ง")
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
        syncGacSessionToUi(promptConfirmIfUnconfirmed = true)
        fetchGacVehicleStatusNow(silent = true)
    }

    fun logoutGac() {
        resetGacTransientBackoff()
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
                statusMessage = "ออกจากระบบบัญชีรถแล้ว (กลับสู่โหมดตัวอย่าง)",
                isError = false
            )
        }
        refreshWizardStatus()
        showToast("ออกจากระบบ GAC Cloud แล้ว")
    }

    fun fetchGacVehicleStatusNow(silent: Boolean = false) {
        if (!gacClient.isAuthenticated()) {
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _vehicle.update { cur ->
                val expired = cur.gacSessionState == "auth_expired"
                cur.copy(
                    lastSyncText = if (expired) "กรุณายืนยันบัญชีใหม่" else "ตัวอย่าง • $stamp",
                    isCloudConnected = false,
                    modeLabel = if (expired) "หมดอายุ" else "ตัวอย่าง"
                )
            }
            if (!silent) {
                showToast("กำลังใช้งานโหมดตัวอย่าง — เข้าสู่ระบบบัญชีรถเพื่อดูข้อมูลจริง")
            }
            return
        }
        val net = _network.value
        val isOffline = !net.online || net.transport == "none"
        if (isOffline) {
            _vehicle.update { cur ->
                val elapsedMin = if (cur.lastUpdatedEpochMs > 0L) {
                    ((System.currentTimeMillis() - cur.lastUpdatedEpochMs) / 60_000L).coerceAtLeast(1L)
                } else 0L
                cur.copy(
                    lastSyncText = if (elapsedMin > 0L) "ออฟไลน์ • อัปเดต ${elapsedMin} นาทีที่แล้ว" else "ออฟไลน์ • รอเครือข่าย",
                    isCloudConnected = true,
                    modeLabel = "ออฟไลน์",
                    gacSessionState = "offline"
                )
            }
            if (!silent) {
                showToast("ไม่มีการเชื่อมต่อเครือข่าย — แสดงข้อมูลล่าสุดที่บันทึกไว้")
            }
            return
        }
        val now = System.currentTimeMillis()
        val clientRlUntil = now + gacClient.getRateLimitRemainingSec() * 1000L
        val rlUntil = maxOf(gacRateLimitUntilMs, clientRlUntil)
        if (rlUntil > now) {
            val waitSec = ((rlUntil - now + 999L) / 1000L).coerceAtLeast(1L)
            _vehicle.update { cur ->
                cur.copy(
                    lastSyncText = "จำกัดความถี่ • รอ ${waitSec} วิ",
                    isCloudConnected = true,
                    modeLabel = "รอซิงค์",
                    gacSessionState = "rate_limited"
                )
            }
            if (!silent) {
                showToast("GAC จำกัดความถี่ชั่วคราว — กรุณารออีก $waitSec วินาที")
            }
            return
        }
        if (silent && now < gacBackoffUntilMs) {
            return
        }
        if (!gacFetchInFlight.compareAndSet(false, true)) {
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                val res = gacClient.getStatus(_gacAuth.value.activeVin)
                if (res.optBoolean("ok", false)) {
                    resetGacTransientBackoff()
                    gacRateLimitUntilMs = 0L
                    val s = res.optJSONObject("status") ?: return@launch
                    val tpms = s.optJSONObject("tpms")
                    fun parseTire(key: String, old: TireData): TireData {
                        val t = tpms?.optJSONObject(key) ?: return old
                        return TireData(
                            psi = if (t.has("psi")) t.optDouble("psi", old.psi) else old.psi,
                            tempC = if (t.has("tempC")) t.optInt("tempC", old.tempC) else old.tempC
                        )
                    }
                    val doorsObj = s.optJSONObject("doors")
                    val anyDoor = doorsObj != null && (
                        doorsObj.optBoolean("fl", false) ||
                            doorsObj.optBoolean("fr", false) ||
                            doorsObj.optBoolean("rl", false) ||
                            doorsObj.optBoolean("rr", false)
                        )
                    val trunkOpen = doorsObj?.optBoolean("trunk", false) ?: false
                    _vehicle.update { cur ->
                        cur.copy(
                            vin = s.optString("vin", cur.vin),
                            socPct = if (s.has("soc")) s.optDouble("soc", cur.socPct) else cur.socPct,
                            rangeKm = if (s.has("rangeKm")) s.optInt("rangeKm", cur.rangeKm) else cur.rangeKm,
                            isCharging = if (s.has("isCharging")) s.optBoolean("isCharging", cur.isCharging) else cur.isCharging,
                            pluggedIn = if (s.has("pluggedIn")) s.optBoolean("pluggedIn", cur.pluggedIn) else cur.pluggedIn,
                            chargePowerKw = if (s.has("chargePowerKw")) s.optDouble("chargePowerKw", cur.chargePowerKw) else cur.chargePowerKw,
                            chargeRemainMin = if (s.has("chargeRemainMin")) s.optInt("chargeRemainMin", cur.chargeRemainMin) else cur.chargeRemainMin,
                            chargingMode = if (s.has("chargingMode")) s.optString("chargingMode", cur.chargingMode) else cur.chargingMode,
                            chargeWindowStart = if (s.has("chargeWindowStart")) s.optString("chargeWindowStart", cur.chargeWindowStart) else cur.chargeWindowStart,
                            chargeWindowStop = if (s.has("chargeWindowStop")) s.optString("chargeWindowStop", cur.chargeWindowStop) else cur.chargeWindowStop,
                            chargeWeeklyMask = if (s.has("chargeWeekly")) s.optInt("chargeWeekly", cur.chargeWeeklyMask) else cur.chargeWeeklyMask,
                            chargeEndType = if (s.has("chargeEndType")) s.optInt("chargeEndType", cur.chargeEndType) else cur.chargeEndType,
                            hvVoltage = if (s.has("hvVoltage")) s.optDouble("hvVoltage", cur.hvVoltage) else cur.hvVoltage,
                            odometerKm = if (s.has("odometerKm")) s.optLong("odometerKm", cur.odometerKm) else cur.odometerKm,
                            consumptionKwh100 = if (s.has("consumptionKwh100")) s.optDouble("consumptionKwh100", cur.consumptionKwh100) else cur.consumptionKwh100,
                            aux12v = if (s.has("auxVoltage")) s.optDouble("auxVoltage", cur.aux12v) else cur.aux12v,
                            batteryTempC = if (s.has("batteryTempC")) s.optDouble("batteryTempC", cur.batteryTempC) else cur.batteryTempC,
                            outsideTempC = if (s.has("outsideTempC")) s.optDouble("outsideTempC", cur.outsideTempC) else cur.outsideTempC,
                            cabinTempC = if (s.has("cabinTempC")) s.optDouble("cabinTempC", cur.cabinTempC) else cur.cabinTempC,
                            isLocked = if (s.has("isLocked")) s.optBoolean("isLocked", cur.isLocked) else cur.isLocked,
                            anyDoorOpen = anyDoor,
                            trunkOpen = trunkOpen,
                            acOn = if (s.has("acOn")) s.optBoolean("acOn", cur.acOn) else cur.acOn,
                            fl = parseTire("fl", cur.fl),
                            fr = parseTire("fr", cur.fr),
                            rl = parseTire("rl", cur.rl),
                            rr = parseTire("rr", cur.rr),
                            lastSyncText = "Online • เมื่อสักครู่",
                            lastUpdatedEpochMs = System.currentTimeMillis(),
                            isCloudConnected = true,
                            modeLabel = "GAC Cloud",
                            gacSessionState = "connected"
                        )
                    }
                    reconcileTripWithLiveSoc(_vehicle.value.socPct, _vehicle.value.isCharging)
                } else {
                    val rateLimited = res.optBoolean("rateLimited", false)
                    val retryAfterSec = res.optLong("retryAfterSec", 60L).coerceIn(10L, 3600L)
                    val stillAuthed = gacClient.isAuthenticated()
                    val authExpired = !rateLimited && (res.optBoolean("authExpired", false) || !stillAuthed)
                    when {
                        rateLimited -> {
                            val until = System.currentTimeMillis() + retryAfterSec * 1000L
                            gacRateLimitUntilMs = maxOf(gacRateLimitUntilMs, until)
                            gacBackoffUntilMs = maxOf(gacBackoffUntilMs, gacRateLimitUntilMs)
                            _vehicle.update { cur ->
                                cur.copy(
                                    lastSyncText = "รอ ${retryAfterSec} วิ (จำกัดความถี่)",
                                    isCloudConnected = true,
                                    modeLabel = "รอซิงค์",
                                    gacSessionState = "rate_limited"
                                )
                            }
                            if (!silent) {
                                showToast("GAC จำกัดความถี่ชั่วคราว — กรุณารออีก $retryAfterSec วินาที")
                            }
                        }
                        authExpired -> {
                            resetGacTransientBackoff()
                            _vehicle.update { cur ->
                                cur.copy(
                                    lastSyncText = "กรุณายืนยันบัญชีใหม่",
                                    isCloudConnected = false,
                                    modeLabel = "หมดอายุ",
                                    gacSessionState = "auth_expired"
                                )
                            }
                            if (!silent) {
                                showToast("เซสชัน GAC หมดอายุ — กรุณายืนยันบัญชีใหม่")
                            }
                        }
                        else -> {
                            gacConsecutiveFailures += 1
                            val shift = (gacConsecutiveFailures - 1).coerceAtMost(4)
                            val backoffSec = minOf(300L, 30L shl shift)
                            gacBackoffUntilMs = System.currentTimeMillis() + backoffSec * 1000L
                            _vehicle.update { cur ->
                                val elapsedMin = if (cur.lastUpdatedEpochMs > 0L) {
                                    ((System.currentTimeMillis() - cur.lastUpdatedEpochMs) / 60_000L).coerceAtLeast(1L)
                                } else 0L
                                val text = if (elapsedMin > 0L) {
                                    "อัปเดต ${elapsedMin} นาทีที่แล้ว • รอ ${backoffSec} วิ"
                                } else {
                                    "ออฟไลน์ • ลองใหม่ใน ${backoffSec} วิ"
                                }
                                cur.copy(
                                    lastSyncText = text,
                                    isCloudConnected = true,
                                    modeLabel = "ออฟไลน์",
                                    gacSessionState = "offline"
                                )
                            }
                        }
                    }
                    // Quiet inline status only — avoid intrusive error popups/toasts during background polling
                }
            } finally {
                gacFetchInFlight.set(false)
            }
        }
    }

    private fun startGacPollingLoop() {
        scope.launch {
            while (isActive) {
                val isCellular = _network.value.transport == "cellular"
                val cellInterval = _syncSettings.value.cellularPollIntervalSec
                val shouldPoll = !isCellular || cellInterval > 0
                if (shouldPoll) {
                    if (gacClient.isAuthenticated()) {
                        fetchGacVehicleStatusNow(silent = true)
                    } else if (_vehicle.value.gacSessionState != "auth_expired") {
                        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                        _vehicle.update { it.copy(lastSyncText = "ตัวอย่าง • $stamp") }
                    }
                }
                val nextDelayMs = when {
                    isCellular && cellInterval == 0 -> 15_000L
                    isCellular -> cellInterval * 1000L
                    else -> 30_000L
                }
                delay(nextDelayMs)
            }
        }
    }

    // ==================== Backup & Restore (Quick Apps, Split Presets, Trips, Sync Settings) ====================

    fun buildBackupJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("appVersion", gitUpdater.getCurrentVersionName())
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
        root.put("darkTheme", _darkTheme.value)
        root.put("themeBrightnessMode", _themeBrightnessMode.value.id)
        root.put("dockVisible", _dockVisible.value)

        val profilesObj = JSONObject()
        for ((k, v) in vinProfilesMap) {
            profilesObj.put(k, JSONObject().apply {
                put("confirmed", v.confirmed)
                put("modelId", v.modelId)
                put("trimBadge", v.trimBadge)
                put("colorCode", v.colorCode)
                put("logoStyle", v.logoStyle.id)
                put("themeSwatch", v.themeSwatch.id)
                put("carNickname", v.carNickname)
                put("licensePlate", v.licensePlate)
                put("plateProvince", v.plateProvince)
                put("plateMasked", v.plateMasked)
            })
        }
        root.put("ownerProfiles", profilesObj)

        val quickArr = JSONArray()
        _quickAppSlots.value.take(8).forEach { quickArr.put(it) }
        root.put("quickAppSlots", quickArr)

        val splitArr = JSONArray()
        _splitPresets.value.forEach { sp ->
            splitArr.put(JSONObject().apply {
                put("id", sp.id)
                put("label", sp.label)
                put("leftPkg", sp.leftPkg)
                put("rightPkg", sp.rightPkg)
                put("leftName", sp.leftName)
                put("rightName", sp.rightName)
                put("leftPercent", sp.leftPercent)
            })
        }
        root.put("splitPresets", splitArr)

        fun encodeTrip(t: TripSlot) = JSONObject().apply {
            put("distanceKm", t.distanceKm)
            put("durationSec", t.durationSec)
            put("maxSpeedKmh", t.maxSpeedKmh)
            put("usedSocPct", t.usedSocPct)
            put("usedEnergyKwh", t.usedEnergyKwh)
            put("lastObservedSocPct", t.lastObservedSocPct)
        }
        root.put("tripA", encodeTrip(_tripA.value))
        root.put("tripB", encodeTrip(_tripB.value))

        val histArr = JSONArray()
        _tripHistory.value.take(50).forEach { e ->
            histArr.put(JSONObject().apply {
                put("id", e.id)
                put("slotName", e.slotName)
                put("distanceKm", e.distanceKm)
                put("durationSec", e.durationSec)
                put("consumptionKwh100", e.consumptionKwh100)
                put("savedAt", e.savedAt)
                put("usedSocPct", e.usedSocPct)
                put("usedEnergyKwh", e.usedEnergyKwh)
                put("tripCostBaht", e.tripCostBaht)
                put("rateBahtPerKwh", e.rateBahtPerKwh)
                put("tariffLabel", e.tariffLabel)
            })
        }
        root.put("tripHistory", histArr)

        root.put("electricityTariff", JSONObject().apply {
            put("mode", _tariff.value.mode)
            put("customRateBaht", _tariff.value.customRateBaht)
        })

        root.put("syncSettings", JSONObject().apply {
            put("autoRefreshOnReconnect", _syncSettings.value.autoRefreshOnReconnect)
            put("cellularPollIntervalSec", _syncSettings.value.cellularPollIntervalSec)
        })
        root.put("selfSplit", JSONObject().apply {
            put("lastPartnerPkg", _selfSplit.value.lastPartnerPkg)
            put("lastPartnerName", _selfSplit.value.lastPartnerName)
            put("launcherOnRight", _selfSplit.value.launcherOnRight)
            put("leftPercent", _selfSplit.value.leftPercent)
        })
        return root.toString(2)
    }

    fun exportBackupToDevice() {
        scope.launch(Dispatchers.IO) {
            val fileName = "GAC_Cockpit_Launcher_Backup.json"
            val json = buildBackupJson()
            var savedLabel = ""
            try {
                // 1. Always save inside app-scoped external Documents (no permission needed)
                val docsDir = activity.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: activity.filesDir
                if (!docsDir.exists()) docsDir.mkdirs()
                File(docsDir, fileName).writeText(json, Charsets.UTF_8)
                savedLabel = "Documents/$fileName"

                // 2. Best-effort copy to public Downloads so user can find it easily after reinstall
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/json")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val resolver = activity.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        savedLabel = "Downloads/$fileName"
                    }
                }
            } catch (_: Exception) {}

            mainHandler.post {
                try {
                    val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("GAC_Cockpit_Backup", json))
                } catch (_: Exception) {}
                val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                val msg = if (savedLabel.isNotBlank()) "สำรองการตั้งค่าสำเร็จ: $savedLabel + คลิปบอร์ด ($stamp)" else "คัดลอกข้อมูลสำรองลงคลิปบอร์ดแล้ว ($stamp)"
                _backupStatus.value = msg
                showToast(msg)
            }
        }
    }

    fun importBackupFromDevice() {
        scope.launch(Dispatchers.IO) {
            val fileNames = listOf("GAC_Cockpit_Launcher_Backup.json", "AION_V_Launcher_Backup.json")
            var raw: String? = null
            var sourceLabel = ""
            val dirs = listOfNotNull(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                activity.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                activity.filesDir
            )
            val candidates = dirs.flatMap { dir -> fileNames.map { File(dir, it) } }
            for (f in candidates) {
                try {
                    if (f.exists() && f.canRead()) {
                        raw = f.readText(Charsets.UTF_8)
                        sourceLabel = f.name
                        break
                    }
                } catch (_: Exception) {}
            }
            mainHandler.post {
                if (!raw.isNullOrBlank()) {
                    importBackupJson(raw, sourceLabel)
                } else {
                    _backupStatus.value = "ไม่พบไฟล์สำรองในเครื่อง — กรุณากดสำรองการตั้งค่าก่อน หรือกู้คืนจากคลิปบอร์ด"
                    showToast("ไม่พบไฟล์สำรองในเครื่อง ลองกู้คืนจากคลิปบอร์ดแทน")
                }
            }
        }
    }

    fun importBackupFromClipboard() {
        try {
            val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = cb?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
            if (text.isNullOrBlank()) {
                showToast("คลิปบอร์ดว่างเปล่า กรุณาคัดลอกข้อมูลสำรองก่อน")
                return
            }
            importBackupJson(text, "คลิปบอร์ด")
        } catch (_: Exception) {
            showToast("อ่านข้อมูลจากคลิปบอร์ดไม่สำเร็จ")
        }
    }

    fun importBackupJson(rawJson: String, sourceLabel: String = "JSON"): Boolean {
        return try {
            val root = JSONObject(rawJson)
            root.optJSONArray("quickAppSlots")?.let { arr ->
                val list = MutableList(8) { "" }
                for (i in 0 until minOf(8, arr.length())) {
                    list[i] = arr.optString(i, "")
                }
                _quickAppSlots.value = list
                saveQuickAppSlots(list)
            }
            root.optJSONArray("splitPresets")?.let { arr ->
                val out = mutableListOf<SplitPresetItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    out.add(
                        SplitPresetItem(
                            id = o.optString("id", "preset_$i"),
                            label = o.optString("label", "Split ${i + 1}"),
                            leftPkg = o.optString("leftPkg", "com.google.android.apps.maps"),
                            rightPkg = o.optString("rightPkg", "com.spotify.music"),
                            leftName = o.optString("leftName", "Left"),
                            rightName = o.optString("rightName", "Right"),
                            leftPercent = o.optInt("leftPercent", 50).let {
                                when { it >= 55 -> 60; it <= 45 -> 40; else -> 50 }
                            }
                        )
                    )
                }
                if (out.isNotEmpty()) {
                    _splitPresets.value = out
                    saveSplitPresets(out)
                }
            }
            root.optJSONObject("tripA")?.let { o ->
                val dist = o.optDouble("distanceKm", 0.0)
                val kwh = o.optDouble("usedEnergyKwh", dist * 14.2 / 100.0)
                val soc = o.optDouble("usedSocPct", (kwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0)
                _tripA.value = TripSlot(dist, o.optLong("durationSec", 0L), o.optInt("maxSpeedKmh", 0), soc, kwh, o.optDouble("lastObservedSocPct", -1.0))
            }
            root.optJSONObject("tripB")?.let { o ->
                val dist = o.optDouble("distanceKm", 0.0)
                val kwh = o.optDouble("usedEnergyKwh", dist * 14.2 / 100.0)
                val soc = o.optDouble("usedSocPct", (kwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0)
                _tripB.value = TripSlot(dist, o.optLong("durationSec", 0L), o.optInt("maxSpeedKmh", 0), soc, kwh, o.optDouble("lastObservedSocPct", -1.0))
            }
            persistTripSlots()

            root.optJSONArray("tripHistory")?.let { arr ->
                val out = mutableListOf<SavedTripEntry>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dist = o.optDouble("distanceKm", 0.0)
                    val cons = o.optDouble("consumptionKwh100", 14.2)
                    val kwh = o.optDouble("usedEnergyKwh", dist * cons / 100.0)
                    val soc = o.optDouble("usedSocPct", (kwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0)
                    out.add(
                        SavedTripEntry(
                            id = o.optString("id", "t_$i"),
                            slotName = o.optString("slotName", "Trip A"),
                            distanceKm = dist,
                            durationSec = o.optLong("durationSec", 0L),
                            consumptionKwh100 = cons,
                            savedAt = o.optString("savedAt", ""),
                            usedSocPct = soc,
                            usedEnergyKwh = kwh,
                            tripCostBaht = o.optDouble("tripCostBaht", kwh * 3.00),
                            rateBahtPerKwh = o.optDouble("rateBahtPerKwh", 3.00),
                            tariffLabel = o.optString("tariffLabel", "TOU Off-Peak")
                        )
                    )
                }
                _tripHistory.value = out
                saveTripHistory(out)
            }
            root.optJSONObject("electricityTariff")?.let { o ->
                val mode = o.optString("mode", TARIFF_TOU_OFF_PEAK)
                val custom = o.optDouble("customRateBaht", 4.50).coerceIn(0.50, 30.00)
                val validMode = if (mode in setOf(TARIFF_TOU_OFF_PEAK, TARIFF_TOU_ON_PEAK, TARIFF_DC_FAST, TARIFF_CUSTOM)) mode else TARIFF_TOU_OFF_PEAK
                _tariff.value = ElectricityTariffState(validMode, custom)
                prefs.edit()
                    .putString("elec_tariff_mode", validMode)
                    .putFloat("elec_tariff_custom_rate", custom.toFloat())
                    .apply()
            }
            root.optJSONObject("syncSettings")?.let { o ->
                val ar = o.optBoolean("autoRefreshOnReconnect", true)
                val cp = o.optInt("cellularPollIntervalSec", 90)
                prefs.edit()
                    .putBoolean("auto_refresh_reconnect", ar)
                    .putInt("cellular_poll_sec", cp)
                    .apply()
                _syncSettings.value = SyncSettingsState(ar, cp, "กู้คืนแล้ว")
            }
            root.optJSONObject("selfSplit")?.let { o ->
                val pPkg = o.optString("lastPartnerPkg", "com.google.android.apps.maps")
                    .takeIf { it.isNotBlank() && it != SELF_LAUNCHER_PKG } ?: "com.google.android.apps.maps"
                val pName = o.optString("lastPartnerName", resolveAppLabel(pPkg))
                val onRight = o.optBoolean("launcherOnRight", true)
                val pct = o.optInt("leftPercent", 60).let {
                    when { it >= 55 -> 60; it <= 45 -> 40; else -> 50 }
                }
                val restored = _selfSplit.value.copy(
                    lastPartnerPkg = pPkg,
                    lastPartnerName = pName,
                    launcherOnRight = onRight,
                    leftPercent = pct
                )
                _selfSplit.value = restored
                persistSelfSplitPrefs(restored)
            }
            if (root.has("dockVisible")) {
                val dv = root.optBoolean("dockVisible", true)
                _dockVisible.value = dv
                prefs.edit().putBoolean("bottom_dock_visible", dv).apply()
            }
            if (root.has("themeBrightnessMode")) {
                setThemeBrightnessMode(ThemeBrightnessMode.fromId(root.optString("themeBrightnessMode", "dark")))
            } else if (root.has("darkTheme")) {
                val dt = root.optBoolean("darkTheme", true)
                setThemeBrightnessMode(if (dt) ThemeBrightnessMode.DARK else ThemeBrightnessMode.LIGHT)
            }
            root.optJSONObject("ownerProfiles")?.let { pObj ->
                val keys = pObj.keys()
                while (keys.hasNext()) {
                    val vinKey = keys.next()
                    val o = pObj.optJSONObject(vinKey) ?: continue
                    val restored = OwnerVehicleCustomization(
                        vin = vinKey,
                        confirmed = o.optBoolean("confirmed", true),
                        modelId = o.optString("modelId", "AION_V"),
                        trimBadge = o.optString("trimBadge", "602 Luxury"),
                        colorCode = o.optString("colorCode", "VOLCANO_ORANGE"),
                        logoStyle = VehicleLogoStyle.fromId(o.optString("logoStyle", "official_lockup")),
                        themeSwatch = CockpitThemeSwatch.fromId(o.optString("themeSwatch", "auto_model")),
                        carNickname = o.optString("carNickname", ""),
                        licensePlate = o.optString("licensePlate", ""),
                        plateProvince = o.optString("plateProvince", "กรุงเทพมหานคร"),
                        plateMasked = o.optBoolean("plateMasked", false)
                    )
                    persistOwnerProfile(restored)
                    if (vinKey == activeProfileVinKey()) {
                        saveOwnerVehicleCustomization(restored, closeModal = false)
                    }
                }
            }
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val msg = "กู้คืนค่าตั้งค่าจาก $sourceLabel สำเร็จแล้ว ($stamp)"
            _backupStatus.value = msg
            showToast(msg)
            true
        } catch (e: Exception) {
            val msg = "ไฟล์สำรองไม่ถูกต้อง: ${e.message}"
            _backupStatus.value = msg
            showToast(msg)
            false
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
        showToast("บันทึกการตั้งค่าอัปเดตแล้ว")
    }

    fun checkGitUpdate(silent: Boolean = false) {
        val u = _updater.value
        if (!silent) {
            _updater.update { it.copy(status = "checking", message = "กำลังตรวจสอบอัปเดตเวอร์ชันล่าสุด...") }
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
            if (res.optString("status") == "error") {
                FeedbackReporter.recordNonFatalError(activity, "OTA Check", res.optString("message", "error"))
            }
            if (!silent) {
                showToast(res.optString("message", "เช็กอัปเดตเสร็จสิ้น"))
            } else if (hasUpd) {
                showToast("พบอัปเดตใหม่ v${res.optString("latestVersion")} — เปิดตั้งค่าเพื่ออัปเดต")
            }
        }
    }

    fun startGitApkDownload() {
        val u = _updater.value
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
            if (state == "error") {
                FeedbackReporter.recordNonFatalError(activity, "OTA Download", o.optString("message", "error"))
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

    // ==================== User Feedback, Bug Report & Crash Diagnostics ====================

    fun refreshFeedbackState() {
        val crash = FeedbackReporter.getLastCrash(activity)
        val errors = FeedbackReporter.getRecentErrors(activity)
        val queued = FeedbackReporter.getPendingQueueSize(activity)
        _feedback.update {
            it.copy(
                hasCrashReport = crash != null,
                crashSummary = crash?.summary.orEmpty(),
                recentErrorCount = errors.size,
                queuedCount = queued
            )
        }
    }

    fun updateFeedbackCategory(cat: String) {
        val allowed = if (cat in setOf("feature", "bug", "crash", "review")) cat else "feature"
        _feedback.update { it.copy(category = allowed, statusMessage = "", isError = false) }
    }

    fun updateFeedbackRating(stars: Int) {
        _feedback.update { it.copy(rating = stars.coerceIn(1, 5), statusMessage = "", isError = false) }
    }

    fun updateFeedbackMessage(msg: String) {
        _feedback.update { it.copy(message = msg.take(1500), statusMessage = "", isError = false) }
    }

    fun appendFeedbackQuickTag(tag: String) {
        _feedback.update { cur ->
            val clean = cur.message.trim()
            val next = if (clean.isBlank()) "$tag: " else if (clean.contains(tag)) clean else "$clean\n$tag: "
            cur.copy(message = next.take(1500), statusMessage = "", isError = false)
        }
    }

    fun updateFeedbackContact(contact: String) {
        _feedback.update { it.copy(contact = contact.take(120), statusMessage = "", isError = false) }
    }

    fun setFeedbackIncludeDiagnostics(include: Boolean) {
        _feedback.update { it.copy(includeDiagnostics = include) }
    }

    fun clearStoredCrashReport() {
        FeedbackReporter.clearLastCrash(activity)
        refreshFeedbackState()
        _feedback.update {
            it.copy(
                category = if (it.category == "crash") "bug" else it.category,
                statusMessage = "ล้างข้อมูลข้อผิดพลาดครั้งก่อนแล้ว",
                isError = false
            )
        }
    }

    fun buildSanitizedDiagnosticsSummary(): String {
        val brand = activeBrandProfile
        val pkgInfo = try {
            activity.packageManager.getPackageInfo(activity.packageName, 0)
        } catch (_: Exception) {
            null
        }
        val verName = pkgInfo?.versionName ?: gitUpdater.getCurrentVersionName()
        val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo?.longVersionCode ?: 0L
        } else {
            @Suppress("DEPRECATION")
            (pkgInfo?.versionCode ?: 0).toLong()
        }
        val net = _network.value
        val granted = _wizardSteps.value.count { it.granted }
        val total = _wizardSteps.value.size
        val errs = FeedbackReporter.getRecentErrors(activity)
        return buildString {
            appendLine("App: v$verName ($verCode)")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
            appendLine("Car: ${brand.displayName} ${_ownerProfile.value.trimBadge}".trim())
            appendLine("Theme: ${_ownerProfile.value.themeSwatch.id} (dark=${_darkTheme.value})")
            appendLine("Network: online=${net.online}, type=${net.transport}")
            appendLine("GAC State: ${_vehicle.value.gacSessionState}")
            appendLine("Permissions: $granted/$total | Split: ${_selfSplit.value.activeInMainActivity}")
            if (errs.isNotEmpty()) {
                appendLine("Recent Errors:")
                errs.takeLast(5).forEach { appendLine(" - $it") }
            }
        }.trim()
    }

    private fun buildFeedbackPayload(): JSONObject {
        val st = _feedback.value
        val brand = activeBrandProfile
        val pkgInfo = try {
            activity.packageManager.getPackageInfo(activity.packageName, 0)
        } catch (_: Exception) {
            null
        }
        val verName = pkgInfo?.versionName ?: gitUpdater.getCurrentVersionName()
        val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo?.longVersionCode ?: 0L
        } else {
            @Suppress("DEPRECATION")
            (pkgInfo?.versionCode ?: 0).toLong()
        }
        val crash = if (st.includeDiagnostics) FeedbackReporter.getLastCrash(activity) else null
        return JSONObject().apply {
            put("source", "android_app")
            put("category", st.category)
            put("rating", st.rating)
            put("carModel", "${brand.displayName} ${_ownerProfile.value.trimBadge}".trim())
            put("appVersion", "v$verName ($verCode)")
            put("deviceInfo", "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            put("message", FeedbackReporter.sanitizePii(st.message.trim()))
            put("contact", st.contact.trim())
            put("diagnostics", if (st.includeDiagnostics) buildSanitizedDiagnosticsSummary() else "")
            put("crashTrace", crash?.stackTrace.orEmpty())
        }
    }

    fun copyFeedbackReportToClipboard() {
        val p = buildFeedbackPayload()
        val text = buildString {
            appendLine("[GAC Cockpit Feedback — ${p.optString("category").uppercase(Locale.US)}] (${p.optInt("rating")}/5)")
            appendLine("รุ่นรถ: ${p.optString("carModel")}")
            appendLine("แอป: ${p.optString("appVersion")}")
            appendLine("อุปกรณ์: ${p.optString("deviceInfo")}")
            if (p.optString("contact").isNotBlank()) appendLine("ติดต่อกลับ: ${p.optString("contact")}")
            appendLine()
            appendLine(p.optString("message").ifBlank { "(ยังไม่ได้กรอกรายละเอียด)" })
            if (p.optString("diagnostics").isNotBlank()) {
                appendLine()
                appendLine("--- ข้อมูลวินิจฉัย ---")
                appendLine(p.optString("diagnostics"))
            }
            if (p.optString("crashTrace").isNotBlank()) {
                appendLine()
                appendLine("--- Crash ---")
                appendLine(p.optString("crashTrace"))
            }
        }.trim()
        try {
            val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cb?.setPrimaryClip(ClipData.newPlainText("GAC_Cockpit_Feedback", text))
            showToast("คัดลอกข้อความรายงานแล้ว")
            _feedback.update { it.copy(statusMessage = "คัดลอกข้อความรายงานลงคลิปบอร์ดแล้ว", isError = false) }
        } catch (_: Exception) {
            showToast("คัดลอกไม่สำเร็จ")
        }
    }

    fun submitUserFeedback() {
        val st = _feedback.value
        val hasCrash = st.hasCrashReport && st.includeDiagnostics
        if (st.message.trim().length < 3 && !hasCrash) {
            _feedback.update {
                it.copy(statusMessage = "กรุณากรอกรายละเอียดข้อเสนอแนะหรือปัญหาที่พบก่อนส่ง", isError = true)
            }
            return
        }
        _feedback.update { it.copy(sending = true, statusMessage = "กำลังส่งข้อความ...", isError = false) }
        val payload = buildFeedbackPayload()
        scope.launch(Dispatchers.IO) {
            val res = FeedbackReporter.submitOrQueue(activity, payload, st.includeDiagnostics)
            val crashAfter = FeedbackReporter.getLastCrash(activity)
            _feedback.update { cur ->
                cur.copy(
                    sending = false,
                    message = if (res.deliveredNow || res.queued) "" else cur.message,
                    hasCrashReport = crashAfter != null,
                    crashSummary = crashAfter?.summary.orEmpty(),
                    queuedCount = res.queueSize,
                    statusMessage = res.message,
                    isError = false
                )
            }
            showToast(res.message)
        }
    }
}
