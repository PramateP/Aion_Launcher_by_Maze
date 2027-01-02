package com.gacaion.vlauncher.model

import androidx.compose.ui.graphics.ImageBitmap
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

const val SELF_LAUNCHER_PKG = "com.gacaion.vlauncher"
const val SELF_LAUNCHER_LABEL = "ข้อมูลรถ GAC"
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
    val artwork: ImageBitmap? = null,
    val shuffleEnabled: Boolean = false,
    val shuffleSupported: Boolean = true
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
        get() = effectiveSocPctForCapacity(AION_V_BATTERY_CAPACITY_KWH)

    fun effectiveSocPctForCapacity(capacityKwh: Double): Double {
        val cap = capacityKwh.coerceAtLeast(10.0)
        return if (usedSocPct > 0.001) usedSocPct else ((effectiveEnergyKwh / cap) * 100.0)
    }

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
    val lastSyncText: String = "โหมดตัวอย่าง",
    val lastUpdatedEpochMs: Long = 0L,
    val isCloudConnected: Boolean = false,
    val modeLabel: String = "ตัวอย่าง",
    val gacSessionState: String = "demo", // "demo" | "connected" | "offline" | "auth_expired"
    val chargingMode: String = "",
    val chargeWindowStart: String = "",
    val chargeWindowStop: String = "",
    val chargeWeeklyMask: Int = 0,
    val chargeEndType: Int = 0
)

data class ChargingPlannerState(
    val targetSocPct: Int = 90,
    val chargerKw: Double = 7.0,
    val useLiveCarPower: Boolean = false,
    val includeObcLoss: Boolean = true,
    val startMode: String = "now", // "now" | "tou_22" | "custom"
    val customStartHour: Int = 22,
    val customStartMinute: Int = 0,
    val sending: Boolean = false,
    val statusMessage: String = "",
    val isError: Boolean = false
)

data class ChargingPlanEstimate(
    val currentSocPct: Double,
    val targetSocPct: Int,
    val deltaSocPct: Double,
    val batteryCapacityKwh: Double,
    val energyToBatteryKwh: Double,
    val gridEnergyKwh: Double,
    val effectiveBatteryKw: Double,
    val obcEfficiency: Double,
    val baseMinutes: Int,
    val taperMinutes: Int,
    val totalMinutes: Int,
    val startHour: Int,
    val startMinute: Int,
    val stopHour: Int,
    val stopMinute: Int,
    val startHHmm: String,
    val stopHHmm: String,
    val crossesMidnight: Boolean,
    val estimatedCostBaht: Double
) {
    val durationLabel: String
        get() {
            if (totalMinutes <= 0) return "ถึงเป้าหมายแล้ว"
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            return when {
                h > 0 && m > 0 -> "$h ชม. $m นาที"
                h > 0 -> "$h ชม."
                else -> "$m นาที"
            }
        }
}

fun resolveChargingStartClock(
    planner: ChargingPlannerState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Int, Int> {
    return when (planner.startMode) {
        "tou_22" -> 22 to 0
        "custom" -> planner.customStartHour.coerceIn(0, 23) to planner.customStartMinute.coerceIn(0, 59)
        else -> {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis + 60_000L
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
        }
    }
}

fun computeChargingPlan(
    currentSocPct: Double,
    targetSocPct: Int,
    batteryCapacityKwh: Double,
    chargerKw: Double,
    useLiveCarPower: Boolean,
    includeObcLoss: Boolean,
    startHour: Int,
    startMinute: Int,
    tariffRateBahtPerKwh: Double,
    nowMillis: Long = System.currentTimeMillis()
): ChargingPlanEstimate {
    val clampedTarget = targetSocPct.coerceIn(50, 100)
    val safeSoc = currentSocPct.coerceIn(0.0, 100.0)
    val safeCap = batteryCapacityKwh.coerceAtLeast(10.0)
    val deltaSoc = (clampedTarget.toDouble() - safeSoc).coerceAtLeast(0.0)
    val energyToBattery = safeCap * (deltaSoc / 100.0)
    val obcEfficiency = if (useLiveCarPower || !includeObcLoss) 1.0 else 0.92
    val safeChargerKw = chargerKw.coerceIn(1.0, 250.0)
    val effectiveKw = safeChargerKw * obcEfficiency
    val baseMinDouble = if (deltaSoc <= 0.0) 0.0 else (energyToBattery / effectiveKw) * 60.0
    val taperMinDouble = if (deltaSoc > 0.0 && clampedTarget > 95 && safeChargerKw >= 5.0) {
        ((clampedTarget - 95) / 5.0) * 12.0
    } else 0.0
    val totalMin = if (deltaSoc <= 0.0) 0 else ceil(baseMinDouble + taperMinDouble).toInt().coerceAtLeast(1)
    val gridEnergy = energyToBattery / obcEfficiency
    val costBaht = gridEnergy * tariffRateBahtPerKwh

    val startCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, startHour.coerceIn(0, 23))
        set(Calendar.MINUTE, startMinute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val stopCal = (startCal.clone() as Calendar).apply {
        add(Calendar.MINUTE, totalMin)
    }
    val crossesMidnight = stopCal.get(Calendar.DAY_OF_YEAR) != startCal.get(Calendar.DAY_OF_YEAR) ||
        stopCal.get(Calendar.YEAR) != startCal.get(Calendar.YEAR)

    return ChargingPlanEstimate(
        currentSocPct = safeSoc,
        targetSocPct = clampedTarget,
        deltaSocPct = deltaSoc,
        batteryCapacityKwh = safeCap,
        energyToBatteryKwh = energyToBattery,
        gridEnergyKwh = gridEnergy,
        effectiveBatteryKw = effectiveKw,
        obcEfficiency = obcEfficiency,
        baseMinutes = ceil(baseMinDouble).toInt(),
        taperMinutes = ceil(taperMinDouble).toInt(),
        totalMinutes = totalMin,
        startHour = startCal.get(Calendar.HOUR_OF_DAY),
        startMinute = startCal.get(Calendar.MINUTE),
        stopHour = stopCal.get(Calendar.HOUR_OF_DAY),
        stopMinute = stopCal.get(Calendar.MINUTE),
        startHHmm = String.format(Locale.US, "%02d:%02d", startCal.get(Calendar.HOUR_OF_DAY), startCal.get(Calendar.MINUTE)),
        stopHHmm = String.format(Locale.US, "%02d:%02d", stopCal.get(Calendar.HOUR_OF_DAY), stopCal.get(Calendar.MINUTE)),
        crossesMidnight = crossesMidnight,
        estimatedCostBaht = costBaht
    )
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
    val clientAppVersion: String = "2.0.36",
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
    val currentVersion: String = "2.22.0",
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
    val message: String = "กด \"เช็กอัปเดต\" เพื่อตรวจสอบเวอร์ชันล่าสุด"
)

data class FeedbackUiState(
    val category: String = "feature", // "feature" | "bug" | "crash" | "review"
    val rating: Int = 5,
    val message: String = "",
    val contact: String = "",
    val includeDiagnostics: Boolean = true,
    val hasCrashReport: Boolean = false,
    val crashSummary: String = "",
    val recentErrorCount: Int = 0,
    val queuedCount: Int = 0,
    val sending: Boolean = false,
    val statusMessage: String = "",
    val isError: Boolean = false
)

enum class ActiveDialog {
    NONE,
    APP_DRAWER,
    QUICK_APP_PICKER,
    SPLIT_MANAGER,
    TRIP_HISTORY,
    NETWORK_SWITCHER,
    GAC_LOGIN,
    SETUP_WIZARD,
    GIT_UPDATER,
    SYSTEM_TOOLS,
    SELF_SPLIT_PICKER,
    TARIFF_SETTINGS,
    VEHICLE_PERSONALIZE,
    SETTINGS_HUB,
    CHARGING_PLANNER,
    FEEDBACK_REPORT
}

// ==================== UNIVERSAL GAC MULTI-MODEL CATALOG & PERSONALIZATION ====================

enum class GacBrandLine(val label: String) {
    AION("AION"),
    HYPTEC("HYPTEC"),
    GAC("GAC")
}

enum class CockpitThemeSwatch(
    val id: String,
    val labelTh: String,
    val subtitleTh: String,
    val previewHexDark: Long,
    val previewHexLight: Long
) {
    AUTO_MODEL("auto_model", "ตามรุ่นรถ (Auto)", "เลือกสไตล์ห้องโดยสารตามรุ่นรถอัตโนมัติ", 0xFF38BDF8, 0xFF818CF8),
    M3_MINIMAL("m3_minimal", "M3 Minimal", "Material 3 แท้ เรียบคลีน รองรับสว่าง/มืด", 0xFFE4E4E7, 0xFF52525B),
    CYBER_NEON("cyber_neon", "Cyber Neon", "หลอดนีออนฟ้า Cyan เรืองแสงคมชัด + ตารางเลเซอร์", 0xFF00F5FF, 0xFF00B8E6),
    LUXURY_EXECUTIVE("luxury_gold", "Executive Gold", "ออบซิเดียนขัดเงา ขอบทองแชมเปญ 24K สองชั้น", 0xFFD4AF37, 0xFFFDE68A),
    SPORT_TRACK("sport_carbon", "RS Track Carbon", "ลายคาร์บอนไฟเบอร์ มุมตัด 45° สปอร์ตเรซซิ่ง", 0xFFFF3B1D, 0xFFFFB800),
    AERO_GLASS("aero_glass", "Aero Glass HUD", "กระจกฝ้าโปร่งแสง ออโรร่าโฮโลแกรม สว่าง/มืด", 0xFF38BDF8, 0xFF818CF8);

    companion object {
        fun fromId(id: String?): CockpitThemeSwatch = when (id?.lowercase(java.util.Locale.US)) {
            "auto_model" -> AUTO_MODEL
            "m3_minimal", "pure_minimal", "titanium_slate" -> M3_MINIMAL
            "cyber_neon", "nebula_purple" -> CYBER_NEON
            "luxury_gold", "hyptec_champagne" -> LUXURY_EXECUTIVE
            "sport_carbon", "sunset_orange" -> SPORT_TRACK
            "aero_glass", "aion_cyan", "emerald_mint" -> AERO_GLASS
            else -> AUTO_MODEL
        }
    }
}

enum class ThemeBrightnessMode(val id: String, val labelTh: String) {
    DARK("dark", "มืด"),
    LIGHT("light", "สว่าง"),
    AUTO("auto", "อัตโนมัติ");

    companion object {
        fun fromId(id: String?): ThemeBrightnessMode =
            values().firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DARK
    }
}

enum class VehicleLogoStyle(val id: String, val labelTh: String) {
    OFFICIAL_LOCKUP("official_lockup", "โลโก้ทางการ"),
    BRAND_WORDMARK("brand_wordmark", "Wordmark รุ่น"),
    MINIMAL_BADGE("minimal_badge", "มินิมอล");

    companion object {
        fun fromId(id: String?): VehicleLogoStyle =
            values().firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OFFICIAL_LOCKUP
    }
}

data class SupportedVehicleFeatures(
    val hasRemoteLock: Boolean = true,
    val hasClimateControl: Boolean = true,
    val hasTailgateControl: Boolean = true,
    val hasSmartFridge: Boolean = false,
    val hasGullwingDoors: Boolean = false,
    val hasSlidingDoors: Boolean = false,
    val hasTpms: Boolean = true,
    val hasChargePortControl: Boolean = true
)

data class VehicleColorOption(
    val code: String,
    val nameTh: String,
    val swatchHex: Long,
    val assetPath: String?,
    val tintHex: Long? = null
)

data class VehicleBrandProfile(
    val modelId: String,
    val brandLine: GacBrandLine,
    val displayName: String,
    val shortCode: String,
    val defaultTrimBadges: List<String>,
    val batteryCapacityKwh: Double,
    val defaultAccentPalette: CockpitThemeSwatch,
    val vehicleHeroAsset: String?,
    val colorOptions: List<VehicleColorOption>,
    val supportedFeatures: SupportedVehicleFeatures,
    val apiKeywords: List<String>
)

data class OwnerVehicleCustomization(
    val vin: String = "DEMO_LOCAL",
    val confirmed: Boolean = false,
    val modelId: String = "AION_V",
    val trimBadge: String = "602 Luxury",
    val colorCode: String = "VOLCANO_ORANGE",
    val logoStyle: VehicleLogoStyle = VehicleLogoStyle.OFFICIAL_LOCKUP,
    val themeSwatch: CockpitThemeSwatch = CockpitThemeSwatch.AUTO_MODEL,
    val carNickname: String = "",
    val licensePlate: String = "",
    val plateProvince: String = "กรุงเทพมหานคร",
    val plateMasked: Boolean = false,
    val customCarImagePath: String = ""
)

data class RemoteCommandUiState(
    val activeCommand: String? = null,
    val phase: String = "idle", // "idle" | "sending" | "done" | "error"
    val label: String = ""
)

object GacVehicleCatalog {
    val THAI_PROVINCES: List<String> = listOf(
        "กรุงเทพมหานคร", "นนทบุรี", "ปทุมธานี", "สมุทรปราการ", "สมุทรสาคร", "นครปฐม",
        "ชลบุรี", "ระยอง", "ฉะเชิงเทรา", "พระนครศรีอยุธยา", "เชียงใหม่", "เชียงราย",
        "ขอนแก่น", "นครราชสีมา", "อุดรธานี", "อุบลราชธานี", "ภูเก็ต", "สงขลา",
        "สุราษฎร์ธานี", "ประจวบคีรีขันธ์", "กาญจนบุรี", "ราชบุรี", "เพชรบุรี", "นครสวรรค์",
        "พิษณุโลก", "ลำปาง", "สระบุรี", "ลพบุรี", "สุพรรณบุรี", "จันทบุรี", "ตรัง", "กระบี่"
    )

    private val AION_V_COLORS = listOf(
        VehicleColorOption("VOLCANO_ORANGE", "ส้ม Volcano Orange", 0xFFE04F26, "vehicles/aion-v-orange-34.png"),
        VehicleColorOption("ICELAND_GREY", "เทา Iceland Grey", 0xFF697B94, "vehicles/aion-v-grey-34.webp"),
        VehicleColorOption("SAHARA_SAND", "น้ำตาล Sahara Sand", 0xFFB9A793, "vehicles/aion-v-grey-34.webp", 0xFFD0B89E),
        VehicleColorOption("AURORA_SILVER", "เงิน Aurora Silver", 0xFFC4CCD4, "vehicles/aion-v-grey-34.webp", 0xFFE2E8F0),
        VehicleColorOption("ALPINE_WHITE", "ขาว Alpine White", 0xFFF1F5F9, "vehicles/aion-v-grey-34.webp", 0xFFF8FAFC),
        VehicleColorOption("ONYX_BLACK", "ดำ Onyx Black", 0xFF1E242B, "vehicles/aion-v-grey-34.webp", 0xFF334155)
    )

    private val I60_COLORS = listOf(
        VehicleColorOption("GLACIER_WHITE", "ขาว Glacier White", 0xFFF1F5F9, null, 0xFFE2E8F0),
        VehicleColorOption("TITANIUM_GREY", "เทา Titanium Grey", 0xFF64748B, null, 0xFF64748B),
        VehicleColorOption("AURORA_SILVER", "เงิน Aurora Silver", 0xFFC4CCD4, null, 0xFFE2E8F0),
        VehicleColorOption("ONYX_BLACK", "ดำ Onyx Black", 0xFF1E242B, null, 0xFF334155)
    )

    private val Y_PLUS_COLORS = listOf(
        VehicleColorOption("GLACIER_WHITE", "ขาว Glacier White", 0xFFF1F5F9, "vehicles/aion-y-plus-34.png"),
        VehicleColorOption("SPEED_SILVER", "เงิน Speed Silver", 0xFF94A3B8, "vehicles/aion-y-plus-34.png", 0xFFCBD5E1),
        VehicleColorOption("LUCID_BLUE", "ฟ้า Lucid Blue", 0xFF38BDF8, "vehicles/aion-y-plus-34.png", 0xFF7DD3FC),
        VehicleColorOption("NIGHT_SHADOW", "ดำ Night Shadow", 0xFF1E242B, "vehicles/aion-y-plus-34.png", 0xFF475569)
    )

    private val UT_COLORS = listOf(
        VehicleColorOption("MINT_GREEN", "เขียว Mint Green", 0xFF34D399, "vehicles/aion-ut-34.png"),
        VehicleColorOption("CREAM_WHITE", "ขาว Cream White", 0xFFF8FAFC, "vehicles/aion-ut-34.png", 0xFFF1F5F9),
        VehicleColorOption("SILVER_GREY", "เงิน Silver Grey", 0xFF94A3B8, "vehicles/aion-ut-34.png", 0xFFCBD5E1),
        VehicleColorOption("OBSIDIAN_BLACK", "ดำ Obsidian", 0xFF1E293B, "vehicles/aion-ut-34.png", 0xFF334155)
    )

    private val ES_COLORS = listOf(
        VehicleColorOption("PEARL_WHITE", "ขาว Pearl White", 0xFFF1F5F9, null, 0xFFE2E8F0),
        VehicleColorOption("TITANIUM_GREY", "เทา Titanium Grey", 0xFF64748B, null, 0xFF64748B),
        VehicleColorOption("OBSIDIAN_BLACK", "ดำ Obsidian Black", 0xFF18181B, null, 0xFF27272A),
        VehicleColorOption("DEEP_BLUE", "น้ำเงิน Deep Blue", 0xFF1D4ED8, null, 0xFF2563EB)
    )

    private val HT_COLORS = listOf(
        VehicleColorOption("MOONSTONE_GREY", "เทา Moonstone Grey", 0xFF94A3B8, "vehicles/hyptec-ht-34.png"),
        VehicleColorOption("CHAMPAGNE_GOLD", "ทอง Champagne Gold", 0xFFD4AF37, "vehicles/hyptec-ht-34.png", 0xFFE2C978),
        VehicleColorOption("STARLIGHT_WHITE", "ขาว Starlight White", 0xFFF8FAFC, "vehicles/hyptec-ht-34.png", 0xFFF8FAFC),
        VehicleColorOption("CARBON_BLACK", "ดำ Carbon Black", 0xFF18181B, "vehicles/hyptec-ht-34.png", 0xFF334155)
    )

    private val SSR_COLORS = listOf(
        VehicleColorOption("FLAME_ORANGE", "ส้ม Flame Orange", 0xFFEA580C, null, 0xFFEA580C),
        VehicleColorOption("STEALTH_BLACK", "ดำ Stealth Black", 0xFF18181B, null, 0xFF27272A),
        VehicleColorOption("CRYSTAL_WHITE", "ขาว Crystal White", 0xFFF1F5F9, null, 0xFFE2E8F0),
        VehicleColorOption("TITANIUM_SILVER", "เงิน Titanium Silver", 0xFF94A3B8, null, 0xFF94A3B8)
    )

    private val M8_COLORS = listOf(
        VehicleColorOption("ONYX_BLACK", "ดำ Onyx Black", 0xFF18181B, null, 0xFF27272A),
        VehicleColorOption("IVORY_WHITE", "ขาว Ivory White", 0xFFF5F5F4, null, 0xFFE7E5E4),
        VehicleColorOption("CHAMPAGNE_BRONZE", "ทอง Champagne", 0xFFB8965A, null, 0xFFD4AF37),
        VehicleColorOption("SLATE_GREY", "เทา Slate Grey", 0xFF64748B, null, 0xFF64748B)
    )

    val MODELS: List<VehicleBrandProfile> = listOf(
        VehicleBrandProfile(
            modelId = "AION_V",
            brandLine = GacBrandLine.AION,
            displayName = "AION V",
            shortCode = "V",
            defaultTrimBadges = listOf("602 Luxury", "500 Premium"),
            batteryCapacityKwh = 75.3,
            defaultAccentPalette = CockpitThemeSwatch.AERO_GLASS,
            vehicleHeroAsset = "vehicles/aion-v-orange-34.png",
            colorOptions = AION_V_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = true,
                hasGullwingDoors = false,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("aion v", "v 602", "602 luxury", "500 premium", "ay5", "aionv")
        ),
        VehicleBrandProfile(
            modelId = "AION_I60",
            brandLine = GacBrandLine.AION,
            displayName = "AION i60",
            shortCode = "i60",
            defaultTrimBadges = listOf("MAX", "602 MAX"),
            batteryCapacityKwh = 77.6,
            defaultAccentPalette = CockpitThemeSwatch.AERO_GLASS,
            vehicleHeroAsset = null,
            colorOptions = I60_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = false,
                hasGullwingDoors = false,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("aion i60", "i60")
        ),
        VehicleBrandProfile(
            modelId = "AION_Y_PLUS",
            brandLine = GacBrandLine.AION,
            displayName = "AION Y Plus",
            shortCode = "Y PLUS",
            defaultTrimBadges = listOf("490 Premium", "490 Elite", "410 Premium"),
            batteryCapacityKwh = 63.2,
            defaultAccentPalette = CockpitThemeSwatch.CYBER_NEON,
            vehicleHeroAsset = "vehicles/aion-y-plus-34.png",
            colorOptions = Y_PLUS_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = false,
                hasGullwingDoors = false,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("aion y", "y plus", "ay2", "490 elite", "490 premium", "410")
        ),
        VehicleBrandProfile(
            modelId = "AION_UT",
            brandLine = GacBrandLine.AION,
            displayName = "AION UT",
            shortCode = "UT",
            defaultTrimBadges = listOf("500 Ultra", "420 Standard"),
            batteryCapacityKwh = 60.0,
            defaultAccentPalette = CockpitThemeSwatch.AERO_GLASS,
            vehicleHeroAsset = "vehicles/aion-ut-34.png",
            colorOptions = UT_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = false,
                hasSmartFridge = false,
                hasGullwingDoors = false,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("aion ut", "ut ")
        ),
        VehicleBrandProfile(
            modelId = "AION_ES",
            brandLine = GacBrandLine.AION,
            displayName = "AION ES",
            shortCode = "ES",
            defaultTrimBadges = listOf("442 Sedan", "Executive"),
            batteryCapacityKwh = 55.2,
            defaultAccentPalette = CockpitThemeSwatch.M3_MINIMAL,
            vehicleHeroAsset = null,
            colorOptions = ES_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = false,
                hasGullwingDoors = false,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("aion es", "es 442", "es")
        ),
        VehicleBrandProfile(
            modelId = "HYPTEC_HT",
            brandLine = GacBrandLine.HYPTEC,
            displayName = "HYPTEC HT",
            shortCode = "HT",
            defaultTrimBadges = listOf("620 Gullwing", "620 Luxury"),
            batteryCapacityKwh = 83.3,
            defaultAccentPalette = CockpitThemeSwatch.LUXURY_EXECUTIVE,
            vehicleHeroAsset = "vehicles/hyptec-ht-34.png",
            colorOptions = HT_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = false,
                hasGullwingDoors = true,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("hyptec ht", "hyper ht", "ah8", "gullwing", "ht 620")
        ),
        VehicleBrandProfile(
            modelId = "HYPTEC_SSR",
            brandLine = GacBrandLine.HYPTEC,
            displayName = "HYPTEC SSR",
            shortCode = "SSR",
            defaultTrimBadges = listOf("Ultimate Track", "Sprint"),
            batteryCapacityKwh = 74.7,
            defaultAccentPalette = CockpitThemeSwatch.SPORT_TRACK,
            vehicleHeroAsset = null,
            colorOptions = SSR_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = false,
                hasSmartFridge = false,
                hasGullwingDoors = true,
                hasSlidingDoors = false,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("hyptec ssr", "hyper ssr", "ssr")
        ),
        VehicleBrandProfile(
            modelId = "GAC_M8",
            brandLine = GacBrandLine.GAC,
            displayName = "M8 PHEV",
            shortCode = "M8 PHEV",
            defaultTrimBadges = listOf("Master", "GX Lounge"),
            batteryCapacityKwh = 25.6,
            defaultAccentPalette = CockpitThemeSwatch.LUXURY_EXECUTIVE,
            vehicleHeroAsset = null,
            colorOptions = M8_COLORS,
            supportedFeatures = SupportedVehicleFeatures(
                hasRemoteLock = true,
                hasClimateControl = true,
                hasTailgateControl = true,
                hasSmartFridge = false,
                hasGullwingDoors = false,
                hasSlidingDoors = true,
                hasTpms = true,
                hasChargePortControl = true
            ),
            apiKeywords = listOf("gac m8", "trumpchi m8", "m8 phev", "gn8", "m8")
        )
    )

    fun byId(modelId: String?): VehicleBrandProfile =
        MODELS.firstOrNull { it.modelId.equals(modelId, ignoreCase = true) } ?: MODELS.first()

    fun resolveColor(profile: VehicleBrandProfile, colorCode: String?): VehicleColorOption =
        profile.colorOptions.firstOrNull { it.code.equals(colorCode, ignoreCase = true) }
            ?: profile.colorOptions.first()

    fun matchProfileFromApi(rawModel: String?, rangeKm: Int = 0): Pair<VehicleBrandProfile, String> {
        val norm = rawModel.orEmpty().trim().lowercase(java.util.Locale.US)
        if (norm.contains("ssr")) return byId("HYPTEC_SSR") to byId("HYPTEC_SSR").defaultTrimBadges.first()
        if (norm.contains("hyptec") || norm.contains("hyper")) {
            val p = byId("HYPTEC_HT")
            val trim = if (norm.contains("gullwing")) "620 Gullwing" else "620 Luxury"
            return p to trim
        }
        if (norm.contains("i60")) return byId("AION_I60") to byId("AION_I60").defaultTrimBadges.first()
        if (norm.contains("m8") || norm.contains("gn8")) return byId("GAC_M8") to byId("GAC_M8").defaultTrimBadges.first()
        if (norm.contains("y plus") || norm.contains("aion y") || norm == "ay2") {
            val p = byId("AION_Y_PLUS")
            val trim = when {
                norm.contains("elite") -> "490 Elite"
                norm.contains("410") -> "410 Premium"
                else -> "490 Premium"
            }
            return p to trim
        }
        if (norm.contains("aion ut") || norm == "ut") {
            val p = byId("AION_UT")
            val trim = if (norm.contains("420") || norm.contains("standard")) "420 Standard" else "500 Ultra"
            return p to trim
        }
        if (norm.contains("aion es") || norm == "es") {
            val p = byId("AION_ES")
            val trim = if (norm.contains("exec")) "Executive" else "442 Sedan"
            return p to trim
        }
        val aionV = byId("AION_V")
        val trim = when {
            norm.contains("500") || (rangeKm in 100..515) -> "500 Premium"
            else -> "602 Luxury"
        }
        return aionV to trim
    }

    fun matchColorFromApi(profile: VehicleBrandProfile, rawColor: String?): String {
        val norm = rawColor.orEmpty().trim().lowercase(java.util.Locale.US)
        if (norm.isBlank()) return profile.colorOptions.first().code
        return profile.colorOptions.firstOrNull { opt ->
            val name = opt.nameTh.lowercase(java.util.Locale.US)
            opt.code.lowercase(java.util.Locale.US).contains(norm) ||
                name.contains(norm) ||
                (norm.contains("orange") || norm.contains("ส้ม")) && opt.code.contains("ORANGE") ||
                (norm.contains("grey") || norm.contains("gray") || norm.contains("เทา")) && opt.code.contains("GREY") ||
                (norm.contains("white") || norm.contains("ขาว")) && opt.code.contains("WHITE") ||
                (norm.contains("black") || norm.contains("ดำ")) && opt.code.contains("BLACK") ||
                (norm.contains("silver") || norm.contains("เงิน")) && opt.code.contains("SILVER") ||
                (norm.contains("sand") || norm.contains("gold") || norm.contains("ทราย") || norm.contains("ทอง")) &&
                (opt.code.contains("SAND") || opt.code.contains("CHAMPAGNE") || opt.code.contains("GOLD")) ||
                (norm.contains("blue") || norm.contains("ฟ้า") || norm.contains("น้ำเงิน")) && opt.code.contains("BLUE") ||
                (norm.contains("green") || norm.contains("mint") || norm.contains("เขียว")) && opt.code.contains("GREEN")
        }?.code ?: profile.colorOptions.first().code
    }
}
