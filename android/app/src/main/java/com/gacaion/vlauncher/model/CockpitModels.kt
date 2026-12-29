package com.gacaion.vlauncher.model

import androidx.compose.ui.graphics.ImageBitmap

const val SELF_LAUNCHER_PKG = "com.gacaion.vlauncher"
const val SELF_LAUNCHER_LABEL = "GAC Cockpit ข้อมูลรถ"
const val AION_V_BATTERY_CAPACITY_KWH = 75.3

const val TARIFF_TOU_OFF_PEAK = "tou_offpeak" // ~3.00 THB/kWh (2.6369 + Ft 0.1623 + VAT 7%)
const val TARIFF_TOU_ON_PEAK = "tou_onpeak"   // ~6.38 THB/kWh (5.7982 + Ft 0.1623 + VAT 7%)
const val TARIFF_DC_FAST = "dc_fast"          // ~8.00 THB/kWh (Thai DC public avg 7.50-9.50)
const val TARIFF_CUSTOM = "custom"

data class ElectricityTariffState(
    val mode: String = TARIFF_TOU_OFF_PEAK,
    val customRateBaht: Double = 4.50
) {
    val rateBahtPerKwh: Double
        get() = when (mode) {
            TARIFF_TOU_OFF_PEAK -> 3.00
            TARIFF_TOU_ON_PEAK -> 6.38
            TARIFF_DC_FAST -> 8.00
            else -> customRateBaht.coerceIn(0.50, 30.00)
        }

    val modeLabel: String
        get() = when (mode) {
            TARIFF_TOU_OFF_PEAK -> "TOU Off-Peak"
            TARIFF_TOU_ON_PEAK -> "TOU On-Peak"
            TARIFF_DC_FAST -> "DC Fast Charge"
            else -> "กำหนดเอง"
        }

    val shortChipLabel: String
        get() = when (mode) {
            TARIFF_TOU_OFF_PEAK -> "🌙 ${String.format(java.util.Locale.US, "%.2f", rateBahtPerKwh)}฿"
            TARIFF_TOU_ON_PEAK -> "☀️ ${String.format(java.util.Locale.US, "%.2f", rateBahtPerKwh)}฿"
            TARIFF_DC_FAST -> "⚡ ${String.format(java.util.Locale.US, "%.2f", rateBahtPerKwh)}฿"
            else -> "✏️ ${String.format(java.util.Locale.US, "%.2f", rateBahtPerKwh)}฿"
        }
}

data class SelfSplitUiState(
    val activeInMainActivity: Boolean = false,
    val splitActivityForeground: Boolean = false,
    val lastPartnerPkg: String = "com.google.android.apps.maps",
    val lastPartnerName: String = "Google Maps",
    val launcherOnRight: Boolean = true, // RHD default: partner left, AION V telemetry right near driver
    val leftPercent: Int = 60            // Default 60% Maps (left) / 40% AION V (right)
) {
    val ratioLabel: String get() = "$leftPercent/${100 - leftPercent}"
}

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
    val artwork: ImageBitmap? = null
)

data class GpsDriveState(
    val lat: Double = 13.7563,
    val lng: Double = 100.5018,
    val hasGps: Boolean = false,
    val speedKmh: Float = 0f,
    val headingDeg: Float = 0f
)

data class TireData(
    val psi: Double,
    val tempC: Int
)

data class TripSlot(
    val distanceKm: Double = 0.0,
    val durationSec: Long = 0L,
    val maxSpeedKmh: Int = 0,
    val usedSocPct: Double = 0.0,
    val usedEnergyKwh: Double = 0.0,
    val lastObservedSocPct: Double = -1.0
) {
    val effectiveEnergyKwh: Double
        get() = if (usedEnergyKwh > 0.001) usedEnergyKwh else (distanceKm * 14.2 / 100.0)

    val effectiveSocPct: Double
        get() = if (usedSocPct > 0.001) usedSocPct else ((effectiveEnergyKwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0)

    val tripKwhPer100Km: Double
        get() = if (distanceKm >= 0.1 && effectiveEnergyKwh > 0.001) {
            ((effectiveEnergyKwh / distanceKm) * 100.0).coerceIn(5.0, 60.0)
        } else 0.0

    val tripKmPerKwh: Double
        get() = if (effectiveEnergyKwh > 0.005 && distanceKm >= 0.1) {
            (distanceKm / effectiveEnergyKwh).coerceIn(1.0, 20.0)
        } else 0.0

    fun estimatedCostBaht(rateBahtPerKwh: Double): Double = effectiveEnergyKwh * rateBahtPerKwh

    fun costPerKmBaht(rateBahtPerKwh: Double): Double =
        if (distanceKm >= 0.1) (estimatedCostBaht(rateBahtPerKwh) / distanceKm) else 0.0
}

data class SavedTripEntry(
    val id: String,
    val slotName: String,
    val distanceKm: Double,
    val durationSec: Long,
    val consumptionKwh100: Double,
    val savedAt: String,
    val usedSocPct: Double = 0.0,
    val usedEnergyKwh: Double = 0.0,
    val tripCostBaht: Double = 0.0,
    val rateBahtPerKwh: Double = 3.00,
    val tariffLabel: String = "TOU Off-Peak"
)

data class VehicleState(
    val vin: String = "LGWEE4A50R0088168",
    val modelName: String = "AION V 602 Luxury",
    val socPct: Double = 82.0,
    val rangeKm: Int = 494,
    val isCharging: Boolean = false,
    val pluggedIn: Boolean = false,
    val chargePowerKw: Double = 0.0,
    val chargeRemainMin: Int = 0,
    val hvVoltage: Double = 396.4,
    val odometerKm: Long = 4286L,
    val consumptionKwh100: Double = 14.2,
    val aux12v: Double = 12.6,
    val batteryTempC: Double = 31.2,
    val outsideTempC: Double = 32.0,
    val cabinTempC: Double = 24.5,
    val isLocked: Boolean = true,
    val anyDoorOpen: Boolean = false,
    val trunkOpen: Boolean = false,
    val acOn: Boolean = false,
    val tpmsUnit: String = "PSI",
    val fl: TireData = TireData(36.2, 33),
    val fr: TireData = TireData(36.0, 33),
    val rl: TireData = TireData(36.5, 32),
    val rr: TireData = TireData(35.8, 32),
    val lastSyncText: String = "โหมดจำลอง (Demo)",
    val isCloudConnected: Boolean = false,
    val modeLabel: String = "Demo",
    val gacSessionState: String = "demo" // "demo" | "connected" | "offline" | "auth_expired"
)

enum class VehicleBrandLine { AION, HYPTEC, GAC }

enum class CockpitThemeMode { LIGHT, DARK, AUTO }

enum class CockpitThemeSwatch {
    AUTO_MODEL,
    PURE_MINIMAL,
    AION_CYAN,
    SUNSET_ORANGE,
    HYPTEC_CHAMPAGNE,
    EMERALD_MINT,
    TITANIUM_SLATE,
    NEBULA_PURPLE
}

data class VehicleFeatureSupport(
    val remoteClimate: Boolean = true,
    val charging: Boolean = true,
    val batteryPreconditioning: Boolean = false,
    val smartFridge: Boolean = false,
    val tpms: Boolean = true,
    val doors: Boolean = true,
    val trunk: Boolean = true
)

data class VehicleBrandProfile(
    val modelId: String,
    val brandLine: VehicleBrandLine,
    val displayName: String,
    val defaultTrimBadges: List<String>,
    val defaultTrimText: String,
    val vehicleHeroImage: String?,
    val defaultAccentPalette: Long,
    val supportedFeatures: VehicleFeatureSupport
)

data class OwnerVehicleProfile(
    val vin: String = "",
    val modelId: String = "AION_V_602",
    val trimText: String = "602 Luxury",
    val carNickname: String = "",
    val licensePlate: String = "",
    val plateProvince: String = "",
    val vehicleColor: String = "",
    val customVehicleImage: String = "",
    val themeSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    val confirmed: Boolean = false
)

object VehicleBrandProfiles {
    val all = listOf(
        VehicleBrandProfile(
            "AION_V_602", VehicleBrandLine.AION, "AION V",
            listOf("602 Luxury", "500 Premium"), "602 Luxury",
            "vehicles/aion-v-orange-34.png", 0xFF38BDF8,
            VehicleFeatureSupport(batteryPreconditioning = true, smartFridge = true)
        ),
        VehicleBrandProfile(
            "AION_V_500", VehicleBrandLine.AION, "AION V",
            listOf("500 Premium", "602 Luxury"), "500 Premium",
            "vehicles/aion-v-grey-34.webp", 0xFF38BDF8,
            VehicleFeatureSupport(batteryPreconditioning = true)
        ),
        VehicleBrandProfile(
            "AION_Y_PLUS", VehicleBrandLine.AION, "AION Y Plus",
            listOf("490 Premium", "410 Premium"), "490 Premium",
            "vehicles/aion-y-plus-34.png", 0xFF38BDF8,
            VehicleFeatureSupport()
        ),
        VehicleBrandProfile(
            "AION_UT", VehicleBrandLine.AION, "AION UT",
            listOf("Standard", "Premium"), "Premium",
            "vehicles/aion-ut-34.png", 0xFF38BDF8,
            VehicleFeatureSupport()
        ),
        VehicleBrandProfile(
            "AION_ES", VehicleBrandLine.AION, "AION ES",
            listOf("Standard", "Premium"), "Standard",
            null, 0xFF38BDF8, VehicleFeatureSupport()
        ),
        VehicleBrandProfile(
            "HYPTEC_HT", VehicleBrandLine.HYPTEC, "HYPTEC HT",
            listOf("620 Luxury", "Gullwing"), "620 Luxury",
            "vehicles/hyptec-ht-34.png", 0xFFD4AF37,
            VehicleFeatureSupport(batteryPreconditioning = true)
        ),
        VehicleBrandProfile(
            "HYPTEC_SSR", VehicleBrandLine.HYPTEC, "HYPTEC SSR",
            listOf("Ultimate", "Gullwing"), "Ultimate",
            null, 0xFFD4AF37,
            VehicleFeatureSupport(batteryPreconditioning = true, trunk = false)
        ),
        VehicleBrandProfile(
            "GAC_M8", VehicleBrandLine.GAC, "GAC M8",
            listOf("Luxury", "Premium"), "Luxury",
            null, 0xFF94A3B8,
            VehicleFeatureSupport(charging = false, batteryPreconditioning = false)
        )
    )

    fun byId(modelId: String): VehicleBrandProfile =
        all.firstOrNull { it.modelId == modelId } ?: all.first()

    fun match(modelName: String?): VehicleBrandProfile {
        val model = modelName.orEmpty().uppercase()
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
        return when {
            "SSR" in model -> byId("HYPTEC_SSR")
            "HYPTEC" in model && "HT" in model -> byId("HYPTEC_HT")
            "HYPTEC" in model -> byId("HYPTEC_HT")
            "M8" in model -> byId("GAC_M8")
            "AION ES" in model -> byId("AION_ES")
            "AION UT" in model || model == "UT" -> byId("AION_UT")
            "Y PLUS" in model || "AION Y" in model -> byId("AION_Y_PLUS")
            "500" in model && ("V" in model || "PREMIUM" in model) -> byId("AION_V_500")
            else -> byId("AION_V_602")
        }
    }
}

data class SyncSettingsState(
    val autoRefreshOnReconnect: Boolean = true,
    val cellularPollIntervalSec: Int = 90, // 30, 90, 180, 0 (manual)
    val lastAutoRefreshNote: String = ""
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
    val currentVersion: String = "2.10.0",
    val owner: String = "PramateP",
    val repo: String = "Aion_Launcher_by_Maze",
    val branch: String = "main",
    val token: String = "",
    val autoCheckIntervalMin: Int = 0,
    val status: String = "idle",
    val latestVersion: String = "",
    val source: String = "",
    val hasUpdate: Boolean = false,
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
    TRIP_HISTORY,
    NETWORK_SWITCHER,
    GAC_LOGIN,
    VEHICLE_CONFIRMATION,
    SETTINGS,
    SETUP_WIZARD,
    GIT_UPDATER,
    SYSTEM_TOOLS,
    SELF_SPLIT_PICKER,
    TARIFF_SETTINGS
}
