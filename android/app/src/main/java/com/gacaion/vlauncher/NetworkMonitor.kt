package com.gacaion.vlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.TelephonyManager
import org.json.JSONObject

/**
 * Real-time network monitor + connection switcher for the AION V Launcher on Android AI Boxes.
 *
 * Android limits handled here:
 *  - Android 10+ (API 29): apps can no longer toggle the Wi-Fi radio -> open Settings.Panel.ACTION_WIFI instead.
 *  - Mobile data on/off requires MODIFY_PHONE_STATE (system apps only) -> open mobile network settings instead.
 *  - What a normal app CAN do: request a specific transport (Wi-Fi / Cellular) with CHANGE_NETWORK_STATE and
 *    bind its own process traffic to it (bindProcessToNetwork). The launcher's GAC Cloud API calls then use
 *    the selected transport without touching system-wide settings.
 */
class NetworkMonitor(
    private val activity: Activity,
    private val onStatusChanged: (String) -> Unit,
    private val onSwitchResult: (String) -> Unit
) {
    companion object {
        private const val SWITCH_TIMEOUT_MS = 10_000
        private const val PUSH_DEBOUNCE_MS = 400L
        const val MODE_AUTO = "auto"
        const val MODE_WIFI = "wifi"
        const val MODE_CELLULAR = "cellular"
    }

    private val appContext: Context = activity.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var preferredMode = MODE_AUTO
    @Volatile private var started = false
    @Volatile private var switchCallback: ConnectivityManager.NetworkCallback? = null

    private val pushRunnable = Runnable { onStatusChanged(getStatusJson()) }

    private val watchCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshSoon()
        override fun onLost(network: Network) = refreshSoon()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshSoon()
    }

    private val defaultCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshSoon()
        override fun onLost(network: Network) = refreshSoon()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshSoon()
    }

    // ==================== Lifecycle ====================

    fun start() {
        if (started) return
        try {
            cm.registerNetworkCallback(NetworkRequest.Builder().build(), watchCallback)
            cm.registerDefaultNetworkCallback(defaultCallback)
            started = true
        } catch (e: Exception) {
            // Missing ACCESS_NETWORK_STATE or OEM restriction: the web side still polls getNetworkStatus()
        }
        refreshSoon()
    }

    fun stop() {
        mainHandler.removeCallbacks(pushRunnable)
        if (started) {
            try { cm.unregisterNetworkCallback(watchCallback) } catch (e: Exception) { }
            try { cm.unregisterNetworkCallback(defaultCallback) } catch (e: Exception) { }
            started = false
        }
        releaseSwitchRequest()
        safeBind(null)
    }

    /** Debounced push: NetworkCallback fires often (signal strength changes), so coalesce updates. */
    fun refreshSoon() {
        mainHandler.removeCallbacks(pushRunnable)
        mainHandler.postDelayed(pushRunnable, PUSH_DEBOUNCE_MS)
    }

    // ==================== Status Snapshot ====================

    private fun hasPermission(permission: String): Boolean =
        activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun transportOf(caps: NetworkCapabilities?): String = when {
        caps == null -> "none"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "vpn"
        else -> "other"
    }

    private fun generationOf(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE,
        TelephonyManager.NETWORK_TYPE_IWLAN -> "4G"
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_UMTS,
        TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A,
        TelephonyManager.NETWORK_TYPE_EVDO_B,
        TelephonyManager.NETWORK_TYPE_EHRPD,
        TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
        TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_1xRTT,
        TelephonyManager.NETWORK_TYPE_IDEN,
        TelephonyManager.NETWORK_TYPE_GSM -> "2G"
        else -> ""
    }

    @SuppressLint("MissingPermission")
    fun getStatusJson(): String {
        val json = JSONObject()
        try {
            val active = cm.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            val transport = transportOf(caps)
            val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

            var wifiAvailable = false
            var cellularAvailable = false
            @Suppress("DEPRECATION")
            val allNetworks = cm.allNetworks
            for (n in allNetworks) {
                val c = cm.getNetworkCapabilities(n) ?: continue
                if (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifiAvailable = true
                if (c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) cellularAvailable = true
            }

            val bound = cm.boundNetworkForProcess
            val boundTransport = if (bound != null) transportOf(cm.getNetworkCapabilities(bound)) else "none"

            // Wi-Fi: SSID needs ACCESS_FINE_LOCATION + system location ON (Android 8.1+), else "<unknown ssid>"
            var ssid = ""
            var wifiLevel = -1
            val wifiEnabled = try { wifiManager?.isWifiEnabled == true } catch (e: Exception) { false }
            if (wifiAvailable || transport == "wifi") {
                @Suppress("DEPRECATION")
                val info = try { wifiManager?.connectionInfo } catch (e: Exception) { null }
                if (info != null) {
                    ssid = (info.ssid ?: "").trim('"')
                    if (ssid.equals("<unknown ssid>", ignoreCase = true) || ssid == "0x") ssid = ""
                    val rssi = info.rssi
                    if (rssi > -127 && rssi < 0) {
                        wifiLevel = WifiManager.calculateSignalLevel(rssi, 5)
                    }
                }
            }

            // Cellular: carrier name & signal need no permission; data network type (4G/5G) needs READ_PHONE_STATE
            val hasTelephony = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
            val tm = telephonyManager
            val simReady = hasTelephony && tm?.simState == TelephonyManager.SIM_STATE_READY
            val carrier = if (hasTelephony) (tm?.networkOperatorName ?: "") else ""
            var cellularGen = ""
            if (hasTelephony && tm != null && hasPermission(Manifest.permission.READ_PHONE_STATE)) {
                cellularGen = try { generationOf(tm.dataNetworkType) } catch (e: SecurityException) { "" }
            }
            var cellLevel = -1
            if (hasTelephony && tm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cellLevel = try { tm.signalStrength?.level ?: -1 } catch (e: Exception) { -1 }
            }

            val signalLevel = when (transport) {
                "wifi" -> wifiLevel
                "cellular" -> cellLevel
                "ethernet" -> 4
                else -> -1
            }
            val networkName = when (transport) {
                "wifi" -> ssid
                "cellular" -> carrier
                "ethernet" -> "Ethernet"
                else -> ""
            }
            val linkDownMbps = (caps?.linkDownstreamBandwidthKbps ?: 0) / 1000.0
            val metered = caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

            json.put("source", "native")
            json.put("online", online)
            json.put("validated", validated)
            json.put("transport", transport)
            json.put("networkName", networkName)
            json.put("carrier", carrier)
            json.put("cellularGen", cellularGen)
            json.put("signalLevel", signalLevel)
            json.put("linkDownMbps", linkDownMbps)
            json.put("metered", metered)
            json.put("wifiEnabled", wifiEnabled)
            json.put("wifiAvailable", wifiAvailable)
            json.put("cellularAvailable", cellularAvailable)
            json.put("hasTelephony", hasTelephony)
            json.put("simReady", simReady)
            json.put("preferredMode", preferredMode)
            json.put("boundTransport", boundTransport)
            json.put("ssidHidden", transport == "wifi" && ssid.isEmpty())
            json.put("locationGranted", hasPermission(Manifest.permission.ACCESS_FINE_LOCATION))
            json.put("canToggleWifi", Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
            json.put("canToggleMobileData", false)
            json.put("sdkInt", Build.VERSION.SDK_INT)
            json.put("androidRelease", Build.VERSION.RELEASE ?: "")
            json.put("updatedAt", System.currentTimeMillis())
        } catch (e: Exception) {
            json.put("source", "native")
            json.put("error", e.message ?: "network status error")
        }
        return json.toString()
    }

    // ==================== Connection Switching ====================

    /**
     * Returns JSON {mode, result, message, preferredMode}
     * result: "switching" | "success" | "settings_required" | "unsupported" | "error"
     * Final async outcome of "switching" is pushed later via onSwitchResult.
     */
    fun requestMode(mode: String): String {
        return when (mode.lowercase()) {
            MODE_AUTO -> {
                releaseSwitchRequest()
                safeBind(null)
                preferredMode = MODE_AUTO
                refreshSoon()
                resultJson(MODE_AUTO, "success", "กลับไปใช้เครือข่ายอัตโนมัติตามระบบ Android แล้ว")
            }
            MODE_WIFI -> requestWifi()
            MODE_CELLULAR -> requestCellular()
            else -> resultJson(mode, "error", "ไม่รู้จักโหมดเครือข่าย: $mode")
        }
    }

    private fun requestWifi(): String {
        val wm = wifiManager ?: return resultJson(MODE_WIFI, "unsupported", "กล่องนี้ไม่มีฮาร์ดแวร์ Wi-Fi")

        val enabled = try { wm.isWifiEnabled } catch (e: Exception) { false }
        if (!enabled) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                val turnedOn = try { wm.setWifiEnabled(true) } catch (e: Exception) { false }
                if (turnedOn && startTransportRequest(MODE_WIFI, NetworkCapabilities.TRANSPORT_WIFI)) {
                    return resultJson(MODE_WIFI, "switching", "กำลังเปิด Wi-Fi และรอเชื่อมต่อเครือข่าย...")
                }
            }
            openNetworkSettings("WIFI_PANEL")
            return resultJson(
                MODE_WIFI,
                "settings_required",
                "Android ${Build.VERSION.RELEASE} ไม่อนุญาตให้แอปเปิด Wi-Fi เอง — เปิดหน้าตั้งค่า Wi-Fi ให้แล้ว"
            )
        }

        return if (startTransportRequest(MODE_WIFI, NetworkCapabilities.TRANSPORT_WIFI)) {
            resultJson(MODE_WIFI, "switching", "กำลังสลับเส้นทางข้อมูลของ Launcher ไปใช้ Wi-Fi...")
        } else {
            resultJson(MODE_WIFI, "error", "ระบบปฏิเสธคำขอใช้เครือข่าย Wi-Fi")
        }
    }

    private fun requestCellular(): String {
        val hasTelephony = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        if (!hasTelephony || telephonyManager == null) {
            return resultJson(MODE_CELLULAR, "unsupported", "กล่องนี้ไม่มีโมดูล 4G/5G หรือช่องใส่ซิมการ์ด")
        }
        if (telephonyManager.simState != TelephonyManager.SIM_STATE_READY) {
            openNetworkSettings("MOBILE_DATA")
            return resultJson(
                MODE_CELLULAR,
                "settings_required",
                "ไม่พบซิมการ์ดที่พร้อมใช้งาน — เปิดหน้าตั้งค่าเครือข่ายมือถือให้แล้ว"
            )
        }
        return if (startTransportRequest(MODE_CELLULAR, NetworkCapabilities.TRANSPORT_CELLULAR)) {
            resultJson(MODE_CELLULAR, "switching", "กำลังเปิดเส้นทาง Cellular / Mobile Data ให้ Launcher...")
        } else {
            resultJson(MODE_CELLULAR, "error", "ระบบปฏิเสธคำขอใช้เครือข่าย Cellular")
        }
    }

    private fun startTransportRequest(mode: String, transport: Int): Boolean {
        releaseSwitchRequest()
        preferredMode = mode
        val label = if (mode == MODE_WIFI) "Wi-Fi" else "Cellular"
        val settingsSection = if (mode == MODE_WIFI) "WIFI_PANEL" else "MOBILE_DATA"

        val request = NetworkRequest.Builder()
            .addTransportType(transport)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                safeBind(network)
                emitSwitch(mode, "success", "สลับเส้นทางข้อมูลของ Launcher ไปใช้ $label สำเร็จ")
                refreshSoon()
            }

            override fun onUnavailable() {
                if (switchCallback === this) switchCallback = null
                preferredMode = MODE_AUTO
                safeBind(null)
                openNetworkSettings(settingsSection)
                emitSwitch(
                    mode,
                    "settings_required",
                    "ไม่พบเครือข่าย $label ที่ใช้งานได้ภายใน ${SWITCH_TIMEOUT_MS / 1000} วินาที — เปิดหน้าตั้งค่าให้แล้ว"
                )
                refreshSoon()
            }

            override fun onLost(network: Network) {
                if (cm.boundNetworkForProcess == network) safeBind(null)
                emitSwitch(mode, "error", "การเชื่อมต่อ $label หลุด — ระบบใช้เครือข่ายอัตโนมัติชั่วคราว")
                refreshSoon()
            }
        }

        return try {
            switchCallback = callback
            cm.requestNetwork(request, callback, SWITCH_TIMEOUT_MS)
            true
        } catch (e: Exception) {
            switchCallback = null
            preferredMode = MODE_AUTO
            false
        }
    }

    private fun releaseSwitchRequest() {
        val cb = switchCallback ?: return
        switchCallback = null
        try { cm.unregisterNetworkCallback(cb) } catch (e: Exception) { }
    }

    private fun safeBind(network: Network?) {
        try { cm.bindProcessToNetwork(network) } catch (e: Exception) { }
    }

    private fun resultJson(mode: String, result: String, message: String): String =
        JSONObject().apply {
            put("mode", mode)
            put("result", result)
            put("message", message)
            put("preferredMode", preferredMode)
        }.toString()

    private fun emitSwitch(mode: String, result: String, message: String) {
        val payload = resultJson(mode, result, message)
        mainHandler.post { onSwitchResult(payload) }
    }

    // ==================== System Settings Fallbacks ====================

    /**
     * Opens the most specific network settings screen available on this AI Box, falling back gracefully.
     * Sections: WIFI_PANEL, WIFI, MOBILE_DATA, INTERNET_PANEL, NETWORK
     */
    fun openNetworkSettings(section: String): Boolean {
        val isQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val actions = mutableListOf<String>()
        when (section.uppercase()) {
            "WIFI_PANEL" -> {
                if (isQ) actions.add(Settings.Panel.ACTION_WIFI)
                actions.add(Settings.ACTION_WIFI_SETTINGS)
            }
            "WIFI" -> actions.add(Settings.ACTION_WIFI_SETTINGS)
            "MOBILE_DATA" -> {
                actions.add(Settings.ACTION_DATA_ROAMING_SETTINGS)
                actions.add(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
            }
            "INTERNET_PANEL" -> {
                if (isQ) actions.add(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            }
        }
        actions.add(Settings.ACTION_WIRELESS_SETTINGS)
        actions.add(Settings.ACTION_SETTINGS)

        val pm = activity.packageManager
        for (action in actions) {
            val intent = Intent(action)
            if (intent.resolveActivity(pm) != null) {
                mainHandler.post {
                    try { activity.startActivity(intent) } catch (e: Exception) { }
                }
                return true
            }
        }
        return false
    }
}
