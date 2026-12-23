package com.gacaion.vlauncher.model

import androidx.compose.ui.graphics.ImageBitmap

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap? = null,
    val resizable: Boolean = true,
    val isSystemApp: Boolean = false
)

data class SplitPresetItem(
    val id: String,
    val label: String,
    val leftPkg: String,
    val rightPkg: String,
    val leftName: String,
    val rightName: String,
    val leftPercent: Int = 50
) {
    val ratioLabel: String get() = "$leftPercent/${100 - leftPercent}"
}

data class WeatherState(
    val tempC: Int = 32,
    val rainProbPct: Int = 20,
    val tomorrowMinC: Int = 25,
    val tomorrowMaxC: Int = 34,
    val conditionLabel: String = "มีเมฆบางส่วน",
    val emoji: String = "⛅",
    val locationName: String = "กรุงเทพฯ",
    val updatedAt: String = ""
)

data class MediaSourceOption(
    val id: String,
    val label: String,
    val packageName: String,
    val installed: Boolean = false,
    val hasActiveSession: Boolean = false,
    val selected: Boolean = false
)

data class MediaState(
    val hasSession: Boolean = false,
    val permissionGranted: Boolean = false,
    val packageName: String = "",
    val selectedSourcePkg: String = "com.spotify.music",
    val sources: List<MediaSourceOption> = emptyList(),
    val sourceName: String = "SPOTIFY / YT MUSIC",
    val title: String = "พร้อมเล่นเพลง",
    val artist: String = "แตะเพื่อเปิด Spotify หรือ YouTube Music",
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 210_000L,
    val artwork: ImageBitmap? = null,
    val volumePercent: Int = 65,
    val volumeMode: String = "stream"
)

data class MapPlaceCandidate(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double
)

data class NavRouteStep(
    val instructionTh: String,
    val maneuverArrow: String,
    val roadName: String,
    val distanceMeters: Double,
    val lat: Double,
    val lng: Double
)

data class EvStationPin(
    val name: String,
    val lat: Double,
    val lng: Double
)

data class MapsNavState(
    val isMapsInstalled: Boolean = false,
    val supportsFreeform: Boolean = false,
    val preferWindowMode: String = "center",
    val mapsLaunchedMode: String = "idle",
    val googleMapsApiKey: String = "",
    val searchQuery: String = "",
    val searching: Boolean = false,
    val searchResults: List<MapPlaceCandidate> = emptyList(),
    val homeLabel: String = "บ้าน",
    val homeDestination: String = "",
    val workLabel: String = "ที่ทำงาน",
    val workDestination: String = "",
    val navActive: Boolean = false,
    val navTitle: String = "",
    val navText: String = "",
    val navEta: String = "",
    val routeActive: Boolean = false,
    val routeLoading: Boolean = false,
    val destName: String = "",
    val destLat: Double = 0.0,
    val destLng: Double = 0.0,
    val routeRemainKm: Double = 0.0,
    val routeRemainMin: Int = 0,
    val routeEtaTime: String = "",
    val arrivalSocPct: Int? = null,
    val nextArrow: String = "↑",
    val nextDistText: String = "",
    val nextRoadText: String = "",
    val routePointsJson: String = "[]",
    val routeSeq: Int = 0,
    val evPinsJson: String = "[]",
    val showEvPins: Boolean = true,
    val voiceMuted: Boolean = false,
    val followCar: Boolean = true,
    val northUp: Boolean = false,
    val zoomLevel: Float = 15.5f,
    val mapCommandSeq: Int = 0,
    val mapCommand: String = "",
    val lat: Double = 13.7563,
    val lng: Double = 100.5018,
    val hasGps: Boolean = false,
    val speedKmh: Float = 0f,
    val headingDeg: Float = 0f,
    val mockDriveActive: Boolean = false
)

data class TireData(
    val psi: Double,
    val tempC: Int
)

data class TripSlot(
    val distanceKm: Double = 0.0,
    val durationSec: Long = 0L,
    val maxSpeedKmh: Int = 0
)

data class SavedTripEntry(
    val id: String,
    val slotName: String,
    val distanceKm: Double,
    val durationSec: Long,
    val consumptionKwh100: Double,
    val savedAt: String
)

data class VehicleColorSpec(
    val code: String,
    val nameTh: String,
    val swatchHex: Long,
    val assetPath: String,
    val tintMatrix: FloatArray? = null
)

object AionVColors {
    val ALL: List<VehicleColorSpec> = listOf(
        VehicleColorSpec(
            code = "VOLCANO_ORANGE",
            nameTh = "สีส้ม Volcano Orange",
            swatchHex = 0xFFE04F26,
            assetPath = "vehicles/aion-v-orange-34.png"
        ),
        VehicleColorSpec(
            code = "ICELAND_GREY",
            nameTh = "สีเทา Iceland Grey",
            swatchHex = 0xFF697B94,
            assetPath = "vehicles/aion-v-grey-34.webp"
        ),
        VehicleColorSpec(
            code = "SAHARA_SAND",
            nameTh = "สีน้ำตาลทราย Sahara Sand",
            swatchHex = 0xFFB9A793,
            assetPath = "vehicles/aion-v-grey-34.webp",
            tintMatrix = floatArrayOf(
                1.08f, 0.08f, 0.02f, 0f, 10f,
                0.06f, 0.96f, 0.02f, 0f, 4f,
                0.02f, 0.04f, 0.78f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        VehicleColorSpec(
            code = "AURORA_SILVER",
            nameTh = "สีเงิน Aurora Silver",
            swatchHex = 0xFFC4CCD4,
            assetPath = "vehicles/aion-v-grey-34.webp",
            tintMatrix = floatArrayOf(
                1.15f, 0.05f, 0.05f, 0f, 14f,
                0.05f, 1.15f, 0.05f, 0f, 14f,
                0.05f, 0.05f, 1.18f, 0f, 16f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        VehicleColorSpec(
            code = "ALPINE_WHITE",
            nameTh = "สีขาว Alpine White",
            swatchHex = 0xFFF1F5F9,
            assetPath = "vehicles/aion-v-grey-34.webp",
            tintMatrix = floatArrayOf(
                1.30f, 0.06f, 0.06f, 0f, 22f,
                0.06f, 1.30f, 0.06f, 0f, 22f,
                0.06f, 0.06f, 1.32f, 0f, 24f,
                0f, 0f, 0f, 1f, 0f
            )
        ),
        VehicleColorSpec(
            code = "ONYX_BLACK",
            nameTh = "สีดำ Onyx Black",
            swatchHex = 0xFF1E242B,
            assetPath = "vehicles/aion-v-grey-34.webp",
            tintMatrix = floatArrayOf(
                0.56f, 0f, 0f, 0f, -12f,
                0f, 0.56f, 0f, 0f, -12f,
                0f, 0f, 0.58f, 0f, -12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )

    fun find(code: String): VehicleColorSpec =
        ALL.firstOrNull { it.code == code } ?: ALL.first()
}

data class VehicleState(
    val vin: String = "LGWEE4A50R0088168",
    val modelName: String = "AION V 602 Luxury",
    val colorCode: String = "VOLCANO_ORANGE",
    val socPct: Double = 82.0,
    val rangeKm: Int = 494,
    val isCharging: Boolean = false,
    val chargePowerKw: Double = 0.0,
    val odometerKm: Long = 4286L,
    val consumptionKwh100: Double = 14.2,
    val aux12v: Double = 12.6,
    val batteryTempC: Double = 31.2,
    val outsideTempC: Double = 32.0,
    val cabinTempC: Double = 24.5,
    val tpmsUnit: String = "PSI",
    val fl: TireData = TireData(36.2, 33),
    val fr: TireData = TireData(36.0, 33),
    val rl: TireData = TireData(36.5, 32),
    val rr: TireData = TireData(35.8, 32),
    val lastSyncText: String = "โหมดจำลอง (Demo)",
    val isCloudConnected: Boolean = false,
    val modeLabel: String = "Demo"
)

data class NetworkUiState(
    val online: Boolean = true,
    val validated: Boolean = true,
    val transport: String = "wifi",
    val networkName: String = "กำลังตรวจสอบ...",
    val cellularGen: String = "",
    val signalLevel: Int = 3,
    val linkDownMbps: Double = 0.0,
    val preferredMode: String = "auto",
    val boundTransport: String = "none",
    val wifiEnabled: Boolean = true,
    val wifiAvailable: Boolean = false,
    val hasTelephony: Boolean = false,
    val simReady: Boolean = false,
    val canToggleWifi: Boolean = false,
    val androidRelease: String = "",
    val switchPhase: String = "idle",
    val switchMessage: String = ""
)

data class WizardStepStatus(
    val id: String,
    val code: String,
    val title: String,
    val shortLabel: String,
    val why: String,
    val howTo: String,
    val granted: Boolean
)

data class GacVehicleOption(
    val vin: String,
    val plate: String,
    val model: String,
    val color: String
)

data class GacAuthUiState(
    val authenticated: Boolean = false,
    val region: String = "TH",
    val telCode: String = "+66",
    val mainHost: String = "sg-app-api.gac-international.com",
    val clientAppVersion: String = "2.0.33",
    val phone: String = "",
    val otpCode: String = "",
    val activeVin: String = "",
    val vehicles: List<GacVehicleOption> = emptyList(),
    val captchaLoading: Boolean = false,
    val captchaBackground: ImageBitmap? = null,
    val captchaPiece: ImageBitmap? = null,
    val captchaSliderX: Int = 0,
    val captchaAttempt: Int = 0,
    val otpRequested: Boolean = false,
    val busy: Boolean = false,
    val statusMessage: String = "",
    val isError: Boolean = false
)

data class GitUpdaterUiState(
    val currentVersion: String = "2.3.1",
    val owner: String = "PramateP",
    val repo: String = "Aion_Launcher_by_Maze",
    val branch: String = "main",
    val token: String = "",
    val autoCheckIntervalMin: Int = 0,
    val status: String = "idle",
    val latestVersion: String = "",
    val source: String = "",
    val hasUpdate: Boolean = false,
    val isMock: Boolean = false,
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val htmlUrl: String = "",
    val apkDownloadUrl: String = "",
    val apkApiAssetUrl: String = "",
    val apkFileName: String = "",
    val apkSizeBytes: Long = 0L,
    val downloading: Boolean = false,
    val downloadPercent: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val canInstallPackages: Boolean = true,
    val hasDownloadedApk: Boolean = false,
    val downloadedApkName: String = "",
    val message: String = "กด \"เช็กอัปเดตตอนนี้\" เพื่อตรวจสอบเวอร์ชันล่าสุดบน Git"
)

enum class ActiveDialog {
    NONE,
    APP_DRAWER,
    QUICK_APP_PICKER,
    SPLIT_MANAGER,
    HOME_WORK_CONFIG,
    TRIP_HISTORY,
    NETWORK_SWITCHER,
    GAC_LOGIN,
    SETUP_WIZARD,
    GIT_UPDATER
}
