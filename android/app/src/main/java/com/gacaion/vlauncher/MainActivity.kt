package com.gacaion.vlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {

    lateinit var webView: WebView
        private set

    lateinit var networkMonitor: NetworkMonitor
        private set

    lateinit var gacNativeClient: GacConnectNativeClient
        private set

    lateinit var gitUpdater: GitAppUpdater
        private set

    val gacExecutor: ExecutorService = Executors.newCachedThreadPool()

    private lateinit var rootLayout: FrameLayout
    private var bootOverlay: LinearLayout? = null
    private var bootTitleView: TextView? = null
    private var bootStatusText: TextView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var webReady = false
    @Volatile private var usingFileFallback = false
    @Volatile var lastPermissionPromptAtMs: Long = 0L
        internal set
    @Volatile var lastPromptedStepKey: String = ""
        internal set

    companion object {
        private const val TAG = "AionLauncher"
        const val REQ_LOCATION = 1001
        const val REQ_NOTIFICATIONS = 1002
        const val REQ_OVERLAY = 1003
        const val REQ_BATTERY = 1004
        const val REQ_HOME_ROLE = 1005
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            val savedTheme = getSharedPreferences("aion_v_launcher_prefs", Context.MODE_PRIVATE)
                .getString("theme_mode", "dark") ?: "dark"
            val isLight = savedTheme == "light"
            val bgColor = if (isLight) Color.parseColor("#F5FAFC") else Color.parseColor("#0F1417")
            val titleColor = if (isLight) Color.parseColor("#171C1F") else Color.parseColor("#DFE3E7")
            val subColor = if (isLight) Color.parseColor("#00677E") else Color.parseColor("#7AD0E8")

            rootLayout = FrameLayout(this).apply {
                setBackgroundColor(bgColor)
            }

            webView = WebView(this)
            rootLayout.addView(
                webView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            bootStatusText = TextView(this).apply {
                text = "กำลังเปิด AION V Cockpit HMI..."
                setTextColor(subColor)
                textSize = 16f
                gravity = Gravity.CENTER
            }
            bootTitleView = TextView(this).apply {
                text = "AION V COCKPIT LAUNCHER"
                setTextColor(titleColor)
                textSize = 22f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 16)
            }
            bootOverlay = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(bgColor)
                setPadding(48, 48, 48, 48)
                addView(bootTitleView)
                addView(bootStatusText)
            }
            rootLayout.addView(
                bootOverlay,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            // Attach content view BEFORE manipulating WindowInsetsController (prevents Android 11/12 mDecor NPE)
            setContentView(rootLayout)
            window.decorView.post { enableImmersiveCockpitMode() }

            webView.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                // Allows direct HTTPS calls from local file:///android_asset to GAC Cloud servers without CORS blocks
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
            }

            webView.setBackgroundColor(bgColor)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val url = request?.url ?: return super.shouldInterceptRequest(view, request)
                    val host = url.host
                    if (host == "appassets.androidplatform.net" || host == "aionlauncher.local") {
                        val rawPath = (url.path ?: "").trimStart('/')
                        val assetPath = when {
                            rawPath.isEmpty() || rawPath == "assets" || rawPath == "assets/web" || rawPath == "web" ->
                                "web/index.html"
                            rawPath.startsWith("assets/web/") -> rawPath.removePrefix("assets/")
                            rawPath.startsWith("assets/") -> "web/" + rawPath.removePrefix("assets/")
                            rawPath.startsWith("web/") -> rawPath
                            else -> "web/$rawPath"
                        }
                        val ext = assetPath.substringAfterLast('.', "").lowercase()
                        val mimeType = when (ext) {
                            "html" -> "text/html"
                            "css" -> "text/css"
                            "js" -> "application/javascript"
                            "json" -> "application/json"
                            "webmanifest" -> "application/manifest+json"
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            "jpg", "jpeg" -> "image/jpeg"
                            "svg" -> "image/svg+xml"
                            else -> "application/octet-stream"
                        }
                        val encoding = if (ext in setOf("html", "css", "js", "json", "webmanifest", "svg")) {
                            "UTF-8"
                        } else {
                            null
                        }
                        return try {
                            val inputStream = assets.open(assetPath)
                            WebResourceResponse(
                                mimeType,
                                encoding,
                                200,
                                "OK",
                                mapOf("Access-Control-Allow-Origin" to "*"),
                                inputStream
                            )
                        } catch (e: Exception) {
                            WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                404,
                                "Not Found",
                                mapOf("Access-Control-Allow-Origin" to "*"),
                                ByteArrayInputStream("404 Not Found: $assetPath".toByteArray(Charsets.UTF_8))
                            )
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true && !usingFileFallback) {
                        val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            error?.description?.toString() ?: "error"
                        } else {
                            "legacy error"
                        }
                        loadFileAssetFallback("onReceivedError: $desc")
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    Log.e(TAG, "WebView render process gone (didCrash=${detail?.didCrash()})")
                    if (!isFinishing && !isDestroyed) {
                        showFatalDiagnosticView(RuntimeException("WebView renderer exited unexpectedly"))
                    }
                    return true
                }
            }
            webView.webChromeClient = object : WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    callback?.invoke(origin, true, false)
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        Log.d(
                            TAG,
                            "[Web:${consoleMessage.messageLevel()}] ${consoleMessage.message()} (${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})"
                        )
                    }
                    return super.onConsoleMessage(consoleMessage)
                }
            }

            gacNativeClient = GacConnectNativeClient(this)

            gitUpdater = GitAppUpdater(this) { json ->
                dispatchToWeb("aion-git-update-progress", json)
            }

            networkMonitor = NetworkMonitor(
                this,
                onStatusChanged = { json -> dispatchToWeb("aion-network-changed", json) },
                onSwitchResult = { json -> dispatchToWeb("aion-network-switch-result", json) }
            )

            webView.addJavascriptInterface(AionAndroidBridge(this), "AionAndroid")
            webView.loadUrl("https://appassets.androidplatform.net/assets/web/index.html")
            networkMonitor.start()
            MediaPlaybackListenerService.onMediaUpdateListener = { json ->
                dispatchToWeb("aion-media-changed", json)
            }
            // Legacy separate FloatingQuickAssistService is superseded by SplitScreenAccessibilityService shortcut
            try {
                stopService(Intent(this, FloatingQuickAssistService::class.java))
            } catch (_: Exception) {}

            // Watchdog 1: if web JS hasn't reported ready within 4s, switch to file:///android_asset fallback
            mainHandler.postDelayed({
                if (!webReady && !isFinishing && !isDestroyed && !usingFileFallback) {
                    loadFileAssetFallback("startup watchdog 4000ms")
                }
            }, 4000L)

            // Watchdog 2: after 8s, reveal WebView even if boot callback failed so screen is never trapped black
            mainHandler.postDelayed({
                if (!webReady && !isFinishing && !isDestroyed) {
                    markWebReady()
                }
            }, 8000L)
        } catch (t: Throwable) {
            Log.e(TAG, "Fatal startup error", t)
            showFatalDiagnosticView(t)
        }
    }

    private fun loadFileAssetFallback(reason: String) {
        Log.w(TAG, "Switching to file:///android_asset fallback: $reason")
        usingFileFallback = true
        mainHandler.post {
            bootStatusText?.text = "กำลังเปิดโหมดสำรองภายในเครื่อง (Offline Fallback)..."
            if (::webView.isInitialized) {
                webView.loadUrl("file:///android_asset/web/index.html")
            }
        }
    }

    fun markWebReady() {
        webReady = true
        mainHandler.post {
            bootOverlay?.visibility = View.GONE
        }
    }

    fun applyNativeThemeBackground(mode: String) {
        val isLight = mode == "light"
        val bgColor = if (isLight) Color.parseColor("#F5FAFC") else Color.parseColor("#0F1417")
        val titleColor = if (isLight) Color.parseColor("#171C1F") else Color.parseColor("#DFE3E7")
        val subColor = if (isLight) Color.parseColor("#00677E") else Color.parseColor("#7AD0E8")
        mainHandler.post {
            if (::rootLayout.isInitialized) rootLayout.setBackgroundColor(bgColor)
            if (::webView.isInitialized) webView.setBackgroundColor(bgColor)
            bootOverlay?.setBackgroundColor(bgColor)
            bootTitleView?.setTextColor(titleColor)
            bootStatusText?.setTextColor(subColor)
        }
    }

    fun markPermissionPromptStarted(stepKey: String) {
        lastPermissionPromptAtMs = SystemClock.elapsedRealtime()
        lastPromptedStepKey = stepKey
    }

    private fun showFatalDiagnosticView(t: Throwable) {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
            setPadding(40, 40, 40, 40)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val header = TextView(this).apply {
            text = "AION V Launcher — โหมดตรวจสอบข้อผิดพลาด"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 20f
            setPadding(0, 0, 0, 16)
        }
        val msg = TextView(this).apply {
            text = "${t.javaClass.simpleName}: ${t.message ?: "Unknown error"}\n\n${Log.getStackTraceString(t)}"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            setPadding(0, 0, 0, 24)
        }
        val btnSettings = Button(this).apply {
            text = "เปิดการตั้งค่าแอป (App Settings)"
            setOnClickListener {
                try {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                    try {
                        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {}
                }
            }
        }
        val btnRetry = Button(this).apply {
            text = "ลองเปิด Launcher ใหม่"
            setOnClickListener { recreate() }
        }
        box.addView(header)
        box.addView(btnSettings)
        box.addView(btnRetry)
        box.addView(msg)
        scroll.addView(box)
        setContentView(scroll)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        MediaPlaybackListenerService.onMediaUpdateListener = null
        if (::networkMonitor.isInitialized) networkMonitor.stop()
        if (::gitUpdater.isInitialized) gitUpdater.shutdown()
        try {
            gacExecutor.shutdownNow()
        } catch (_: Exception) {}
        super.onDestroy()
    }

    /** Pushes a JSON payload into the web UI as a window CustomEvent (must be called on the main thread). */
    internal fun dispatchToWeb(eventName: String, json: String) {
        if (!::webView.isInitialized) return
        val js = "window.dispatchEvent(new CustomEvent('$eventName',{detail:JSON.parse(${JSONObject.quote(json)})}));"
        mainHandler.post {
            if (::webView.isInitialized) {
                webView.evaluateJavascript(js, null)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveCockpitMode()
        // Returning from Wi-Fi / Mobile Data / Accessibility settings: push fresh status
        if (::networkMonitor.isInitialized) networkMonitor.refreshSoon()
        val a11yStatus = JSONObject().apply {
            val connected = SplitScreenAccessibilityService.instance != null
            put("serviceConnected", connected)
            put("shortcutAvailable", connected && SplitScreenAccessibilityService.isShortcutAvailable)
        }.toString()
        dispatchToWeb("aion-accessibility-changed", a11yStatus)
        if (::gitUpdater.isInitialized) {
            dispatchToWeb("aion-updater-status", gitUpdater.getStatusJson())
        }
        // Push fresh MediaSession snapshot & notify Web UI whenever returning from Android Settings
        if (::webView.isInitialized) {
            dispatchToWeb("aion-media-changed", MediaPlaybackListenerService.getStatusJson(this))
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('aion-permissions-updated'));",
                null
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val elapsed = SystemClock.elapsedRealtime() - lastPermissionPromptAtMs
        val hasDenied = grantResults.isEmpty() || grantResults.any { it != PackageManager.PERMISSION_GRANTED }
        if (hasDenied && elapsed in 1..379 && lastPromptedStepKey.isNotEmpty()) {
            val step = lastPromptedStepKey
            lastPromptedStepKey = ""
            Log.w(TAG, "Permission popup suppressed ($elapsed ms) for $step — opening App Info fallback")
            val openedFallback = tryOpenAppDetailsFallbackInternal()
            val payload = JSONObject().apply {
                put("stepKey", step)
                put("suppressed", true)
                put("fallbackOpened", openedFallback)
                put("message", "ระบบปิดหน้าต่างขอสิทธิ์อัตโนมัติ (Don't ask again) — เปิดหน้า App Info ให้กดอนุญาตด้วยตนเองแล้ว")
            }.toString()
            dispatchToWeb("aion-permission-jump-result", payload)
        } else {
            lastPromptedStepKey = ""
        }
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('aion-permissions-updated'));",
                null
            )
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val elapsed = SystemClock.elapsedRealtime() - lastPermissionPromptAtMs
        if (requestCode == REQ_HOME_ROLE && lastPromptedStepKey == "defaultHome") {
            lastPromptedStepKey = ""
            val isHomeNow = checkIsDefaultHomeLauncherInternal()
            if (!isHomeNow && elapsed in 1..399) {
                Log.w(TAG, "RoleManager Home popup suppressed ($elapsed ms) — opening Home/Default Apps settings fallback")
                val fallbacks = listOf(
                    Intent(Settings.ACTION_HOME_SETTINGS),
                    Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                    Intent(Settings.ACTION_SETTINGS)
                )
                for (intent in fallbacks) {
                    try {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        break
                    } catch (_: Exception) {}
                }
            }
        }
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('aion-permissions-updated'));",
                null
            )
        }
    }

    internal fun checkIsDefaultHomeLauncherInternal(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == packageName
    }

    internal fun tryOpenAppDetailsFallbackInternal(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
            Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                return true
            } catch (_: Exception) {}
        }
        return false
    }

    // Prevent Back button from closing the Home Launcher on Android AI Box
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized) {
            webView.evaluateJavascript(
                "document.querySelectorAll('.modal-backdrop').forEach(function(m){m.classList.add('hidden');});",
                null
            )
        }
    }

    private fun enableImmersiveCockpitMode() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
            }
        } catch (e: Exception) {
            Log.w(TAG, "enableImmersiveCockpitMode skipped", e)
        }
    }
}

class AionAndroidBridge(private val activity: MainActivity) {

    private val uiHandler = Handler(Looper.getMainLooper())

    private fun <T> runOnUiSync(timeoutMs: Long = 1500L, fallback: T, block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return try { block() } catch (_: Exception) { fallback }
        }
        val task = FutureTask {
            try { block() } catch (_: Exception) { fallback }
        }
        uiHandler.post(task)
        return try {
            task.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: Exception) {
            fallback
        }
    }

    @JavascriptInterface
    fun notifyWebReady() {
        activity.markWebReady()
    }

    /**
     * Returns live status of all 6 Android AI Box permissions/capabilities as JSON
     */
    @JavascriptInterface
    fun getPermissionsStatus(): String {
        val locationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true

        val lm = activity.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val locationServiceOn = try {
            if (lm == null) true
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled
            else lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) { true }

        val overlayGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(activity)
        } else true

        val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm?.isIgnoringBatteryOptimizations(activity.packageName) == true
        } else true

        val nm = activity.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val notifRuntimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val notifEnabled = try { nm?.areNotificationsEnabled() ?: true } catch (_: Exception) { true }
        val notificationsGranted = notifRuntimeGranted && notifEnabled

        val isDefaultHome = checkIsDefaultHomeLauncher()
        val splitHelperGranted = SplitScreenAccessibilityService.instance != null
        val mediaListenerGranted = MediaPlaybackListenerService.isListenerEnabled(activity)
        val restrictedSettingsAck = Build.VERSION.SDK_INT < 33 ||
            prefs.getBoolean("restricted_settings_ack", false) ||
            overlayGranted ||
            splitHelperGranted ||
            mediaListenerGranted

        return JSONObject().apply {
            put("location", locationGranted)
            put("locationServiceOn", locationServiceOn)
            put("restrictedSettings", restrictedSettingsAck)
            put("overlay", overlayGranted)
            put("battery", batteryUnrestricted)
            put("notifications", notificationsGranted)
            put("defaultHome", isDefaultHome)
            put("splitHelper", splitHelperGranted)
            put("mediaListener", mediaListenerGranted)
            put("gacLogin", activity.gacNativeClient.isAuthenticated())
            put("androidSdkInt", Build.VERSION.SDK_INT)
        }.toString()
    }

    private fun launchFirstWorkingIntent(candidates: List<Intent>, resultCode: Int? = null): Boolean {
        for (intent in candidates) {
            try {
                if (resultCode != null) {
                    activity.startActivityForResult(intent, resultCode)
                } else {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(intent)
                }
                return true
            } catch (_: Exception) {
                if (resultCode != null) {
                    try {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        activity.startActivity(intent)
                        return true
                    } catch (_: Exception) {}
                }
            }
        }
        return false
    }

    @JavascriptInterface
    fun openAppDetailsFallback(): Boolean {
        return runOnUiSync(fallback = false) {
            activity.tryOpenAppDetailsFallbackInternal()
        }
    }

    /**
     * Triggers the native Android permission dialog or specific system settings page for a given step
     */
    @JavascriptInterface
    fun requestPermissionStepDetailed(stepKey: String): String {
        val pkgUri = Uri.parse("package:${activity.packageName}")
        val fallbackErr = JSONObject().apply {
            put("ok", false)
            put("opened", false)
            put("mode", "error")
            put("message", "ไม่สามารถเรียกหน้าตั้งค่าของระบบได้ กรุณากดปุ่ม 'เปิดหน้า App Info ของระบบ'")
        }.toString()

        return runOnUiSync(fallback = fallbackErr) {
            try {
                when (stepKey) {
                    "location" -> {
                        val fineOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        } else true
                        if (!fineOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            activity.markPermissionPromptStarted("location")
                            activity.requestPermissions(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ),
                                MainActivity.REQ_LOCATION
                            )
                            JSONObject().apply {
                                put("ok", true)
                                put("opened", true)
                                put("mode", "runtime_dialog")
                                put("message", "เปิดหน้าต่างขอสิทธิ์ตำแหน่ง (GPS) แล้ว")
                            }.toString()
                        } else {
                            val opened = launchFirstWorkingIntent(
                                listOf(
                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                                    Intent(Settings.ACTION_SETTINGS)
                                )
                            )
                            JSONObject().apply {
                                put("ok", opened)
                                put("opened", opened)
                                put("mode", "settings_screen")
                                put("fallbackUsed", true)
                                put("message", if (opened) "เปิดหน้าตั้งค่า GPS / สิทธิ์ตำแหน่งของกล่องแล้ว" else "ไม่พบหน้าตั้งค่า GPS บนกล่อง")
                            }.toString()
                        }
                    }
                    "restrictedSettings" -> {
                        prefs.edit().putBoolean("restricted_settings_ack", true).apply()
                        val opened = launchFirstWorkingIntent(
                            listOf(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                                Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
                                Intent(Settings.ACTION_SETTINGS)
                            )
                        )
                        JSONObject().apply {
                            put("ok", opened)
                            put("opened", opened)
                            put("mode", "app_info_restricted")
                            put("message", if (opened) "เปิดหน้า App Info แล้ว (แตะเมนู ⋮ มุมขวาบน -> Allow restricted settings)" else "เปิดหน้า App Info ไม่สำเร็จ")
                        }.toString()
                    }
                    "overlay" -> {
                        val candidates = mutableListOf<Intent>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            candidates.add(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri))
                            candidates.add(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }
                        candidates.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                        candidates.add(Intent(Settings.ACTION_SETTINGS))
                        val opened = launchFirstWorkingIntent(candidates, MainActivity.REQ_OVERLAY)
                        JSONObject().apply {
                            put("ok", opened)
                            put("opened", opened)
                            put("mode", "settings_screen")
                            put("message", if (opened) "เปิดหน้า Display over other apps แล้ว" else "เปิดหน้าตั้งค่าซ้อนทับไม่สำเร็จ")
                        }.toString()
                    }
                    "battery" -> {
                        @SuppressLint("BatteryLife")
                        val candidates = mutableListOf<Intent>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            candidates.add(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
                            candidates.add(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                        candidates.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                        candidates.add(Intent(Settings.ACTION_SETTINGS))
                        val opened = launchFirstWorkingIntent(candidates, MainActivity.REQ_BATTERY)
                        JSONObject().apply {
                            put("ok", opened)
                            put("opened", opened)
                            put("mode", "settings_screen")
                            put("message", if (opened) "เปิดหน้ายกเว้นประหยัดแบตเตอรี่แล้ว" else "เปิดหน้าตั้งค่าแบตเตอรี่ไม่สำเร็จ")
                        }.toString()
                    }
                    "notifications" -> {
                        val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        } else true
                        if (!runtimeOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            activity.markPermissionPromptStarted("notifications")
                            activity.requestPermissions(
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                MainActivity.REQ_NOTIFICATIONS
                            )
                            JSONObject().apply {
                                put("ok", true)
                                put("opened", true)
                                put("mode", "runtime_dialog")
                                put("message", "เปิดหน้าต่างขอสิทธิ์แจ้งเตือนแล้ว")
                            }.toString()
                        } else {
                            val candidates = mutableListOf<Intent>()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                candidates.add(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                                    }
                                )
                            }
                            candidates.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                            candidates.add(Intent(Settings.ACTION_SETTINGS))
                            val opened = launchFirstWorkingIntent(candidates, MainActivity.REQ_NOTIFICATIONS)
                            JSONObject().apply {
                                put("ok", opened)
                                put("opened", opened)
                                put("mode", "settings_screen")
                                put("fallbackUsed", true)
                                put("message", if (opened) "เปิดหน้าตั้งค่าการแจ้งเตือนของแอปแล้ว" else "เปิดหน้าตั้งค่าการแจ้งเตือนไม่สำเร็จ")
                            }.toString()
                        }
                    }
                    "defaultHome" -> {
                        var triggered = false
                        var mode = "settings_screen"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val roleManager = activity.getSystemService(RoleManager::class.java)
                            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                try {
                                    activity.markPermissionPromptStarted("defaultHome")
                                    val roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                    activity.startActivityForResult(roleIntent, MainActivity.REQ_HOME_ROLE)
                                    triggered = true
                                    mode = "role_dialog"
                                } catch (_: Exception) {}
                            }
                        }
                        if (!triggered) {
                            triggered = launchFirstWorkingIntent(
                                listOf(
                                    Intent(Settings.ACTION_HOME_SETTINGS),
                                    Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                                    Intent(Settings.ACTION_SETTINGS)
                                ),
                                MainActivity.REQ_HOME_ROLE
                            )
                        }
                        JSONObject().apply {
                            put("ok", triggered)
                            put("opened", triggered)
                            put("mode", mode)
                            put("message", if (triggered) "เปิดหน้าตั้งค่า Home App (Launcher หลัก) แล้ว" else "เปิดหน้าตั้งค่า Home App ไม่สำเร็จ")
                        }.toString()
                    }
                    "splitHelper" -> {
                        val opened = launchFirstWorkingIntent(
                            listOf(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                                Intent(Settings.ACTION_SETTINGS)
                            )
                        )
                        JSONObject().apply {
                            put("ok", opened)
                            put("opened", opened)
                            put("mode", "accessibility_settings")
                            put("message", if (opened) "เปิดหน้า Accessibility ของกล่อง AI Box แล้ว" else "เปิดหน้า Accessibility ไม่สำเร็จ")
                        }.toString()
                    }
                    "mediaListener" -> {
                        val opened = launchFirstWorkingIntent(
                            listOf(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
                                Intent(Settings.ACTION_SETTINGS)
                            )
                        )
                        JSONObject().apply {
                            put("ok", opened)
                            put("opened", opened)
                            put("mode", "notification_listener_settings")
                            put("message", if (opened) "เปิดหน้า Notification Access (สิทธิ์ควบคุม Spotify / YT Music) แล้ว" else "เปิดหน้า Notification Access ไม่สำเร็จ")
                        }.toString()
                    }
                    else -> JSONObject().apply {
                        put("ok", false)
                        put("opened", false)
                        put("mode", "unknown")
                        put("message", "ไม่รู้จักขั้นตอนสิทธิ์: $stepKey")
                    }.toString()
                }
            } catch (e: Exception) {
                JSONObject().apply {
                    put("ok", false)
                    put("opened", false)
                    put("mode", "error")
                    put("message", "เกิดข้อผิดพลาด: ${e.message ?: "unknown"}")
                }.toString()
            }
        }
    }

    @JavascriptInterface
    fun requestPermissionStep(stepKey: String): Boolean {
        return try {
            JSONObject(requestPermissionStepDetailed(stepKey)).optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    private fun checkIsDefaultHomeLauncher(): Boolean = activity.checkIsDefaultHomeLauncherInternal()

    private val prefs
        get() = activity.getSharedPreferences("aion_v_launcher_prefs", Context.MODE_PRIVATE)

    private fun isActivityResizable(activityInfo: android.content.pm.ActivityInfo?): Boolean {
        if (activityInfo == null) return true
        return try {
            val field = android.content.pm.ActivityInfo::class.java.getDeclaredField("resizeMode")
            field.isAccessible = true
            val mode = field.getInt(activityInfo)
            mode != 0 // 0 == RESIZE_MODE_UNRESIZEABLE
        } catch (_: Exception) {
            true
        }
    }

    @JavascriptInterface
    fun getInstalledApps(): String {
        val pm = activity.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val seen = HashSet<String>()
        val items = mutableListOf<Triple<String, String, JSONObject>>()

        for (ri in resolveInfos) {
            val pkgName = ri.activityInfo?.packageName ?: continue
            if (pkgName == activity.packageName || !seen.add(pkgName)) continue

            val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkgName
            val iconBase64 = drawableToBase64(ri.loadIcon(pm))
            val resizable = isActivityResizable(ri.activityInfo)

            val obj = JSONObject().apply {
                put("packageName", pkgName)
                put("label", label)
                put("iconBase64", iconBase64)
                put("installed", true)
                put("resizable", resizable)
            }
            items.add(Triple(label.lowercase(), pkgName, obj))
        }

        items.sortBy { it.first }
        val arr = JSONArray()
        for (entry in items) {
            arr.put(entry.third)
        }
        return arr.toString()
    }

    @JavascriptInterface
    fun launchPackage(packageName: String): Boolean {
        return runOnUiSync(fallback = false) {
            val launchIntent = activity.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(launchIntent)
                true
            } else {
                false
            }
        }
    }

    @Volatile private var lastSplitLeftPkg: String = ""
    @Volatile private var lastSplitRightPkg: String = ""
    @Volatile private var lastSplitLeftPct: Int = 50

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = activity.windowManager.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val dm = activity.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun computeSplitBounds(leftPercent: Int): Pair<Rect, Rect> {
        val pct = leftPercent.coerceIn(25, 75)
        val (w, h) = getScreenSize()
        val splitX = ((w * pct) / 100.0).toInt().coerceIn(1, (w - 1).coerceAtLeast(1))
        return Rect(0, 0, splitX, h) to Rect(splitX, 0, w, h)
    }

    @JavascriptInterface
    fun isGoogleMapsInstalled(): Boolean {
        return try {
            activity.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        } catch (_: Exception) {
            false
        }
    }

    private fun buildGoogleMapsIntent(query: String, startNavigation: Boolean): Intent? {
        val pm = activity.packageManager
        val q = query.trim()
        val hasMaps = pm.getLaunchIntentForPackage("com.google.android.apps.maps") != null
        if (q.isNotEmpty()) {
            val uriStr = if (startNavigation) {
                "google.navigation:q=${Uri.encode(q)}&mode=d"
            } else {
                "geo:0,0?q=${Uri.encode(q)}"
            }
            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                if (hasMaps) setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (mapIntent.resolveActivity(pm) != null) return mapIntent
        }
        val baseIntent = pm.getLaunchIntentForPackage("com.google.android.apps.maps")
            ?: if (q.isNotEmpty()) {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=${Uri.encode(q)}"))
            } else null
        baseIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return baseIntent
    }

    @JavascriptInterface
    fun launchMapsFullscreen(query: String, startNavigation: Boolean): String {
        return try {
            val intent = buildGoogleMapsIntent(query, startNavigation)
                ?: return JSONObject().apply {
                    put("ok", false)
                    put("mode", "not_installed")
                    put("message", "ไม่พบแอป Google Maps บนกล่อง AI Box")
                }.toString()
            activity.startActivity(intent)
            JSONObject().apply {
                put("ok", true)
                put("mode", "fullscreen")
                put("message", if (query.isNotBlank()) "เปิด Google Maps นำทางไป \"$query\" เต็มจอแล้ว" else "เปิดแอป Google Maps เต็มจอแล้ว")
            }.toString()
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("mode", "error")
                put("message", e.message ?: "ไม่สามารถเปิด Google Maps ได้")
            }.toString()
        }
    }

    @JavascriptInterface
    fun launchMapsInCenterBounds(
        leftCss: Int,
        topCss: Int,
        rightCss: Int,
        bottomCss: Int,
        dpr: Float,
        query: String,
        startNavigation: Boolean
    ): String {
        return try {
            val intent = buildGoogleMapsIntent(query, startNavigation)
                ?: return JSONObject().apply {
                    put("ok", false)
                    put("mode", "not_installed")
                    put("message", "ไม่พบแอป Google Maps ในเครื่อง — ใช้แผนที่เว็บคอลัมน์กลางแทน")
                }.toString()

            val scale = dpr.coerceIn(0.5f, 4.0f)
            val bounds = runOnUiSync(fallback = null as Rect?) {
                val loc = IntArray(2)
                activity.webView.getLocationOnScreen(loc)
                val maxW = activity.webView.width.coerceAtLeast(100)
                val maxH = activity.webView.height.coerceAtLeast(100)
                val l = (loc[0] + (leftCss * scale).toInt()).coerceIn(0, loc[0] + maxW - 120)
                val t = (loc[1] + (topCss * scale).toInt()).coerceIn(0, loc[1] + maxH - 120)
                val r = (loc[0] + (rightCss * scale).toInt()).coerceIn(l + 120, loc[0] + maxW)
                val b = (loc[1] + (bottomCss * scale).toInt()).coerceIn(t + 120, loc[1] + maxH)
                Rect(l, t, r, b)
            }

            if (bounds != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                    val opts = ActivityOptions.makeBasic()
                    opts.setLaunchBounds(bounds)
                    // Best-effort Freeform windowing mode (5); ROMs without freeform ignore silently
                    try {
                        val method = ActivityOptions::class.java.getMethod(
                            "setLaunchWindowingMode",
                            Int::class.javaPrimitiveType
                        )
                        method.invoke(opts, 5)
                    } catch (_: Exception) {}
                    activity.startActivity(intent, opts.toBundle())
                    return JSONObject().apply {
                        put("ok", true)
                        put("mode", "freeform_bounds")
                        put("bounds", "${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}")
                        put("message", "สั่งเปิด Google Maps ในกรอบกลางหน้าจอแล้ว (หากกล่องไม่รองรับ Freeform จะขยายเป็นหน้าต่างหลักอัตโนมัติ)")
                    }.toString()
                } catch (_: Exception) {}
            }

            activity.startActivity(intent)
            JSONObject().apply {
                put("ok", true)
                put("mode", "fullscreen_fallback")
                put("message", "เฟิร์มแวร์กล่องไม่รองรับ Freeform Window — เปิด Google Maps เต็มจอแทนให้แล้ว")
            }.toString()
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("mode", "error")
                put("message", e.message ?: "ไม่สามารถเปิด Google Maps ได้")
            }.toString()
        }
    }

    private fun startActivityWithBounds(intent: Intent, bounds: Rect?) {
        if (bounds != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                val opts = ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()
                activity.startActivity(intent, opts)
                return
            } catch (_: Exception) {
            }
        }
        activity.startActivity(intent)
    }

    @JavascriptInterface
    fun launchSplitScreen(leftPkg: String, rightPkg: String): Boolean {
        return try {
            val res = JSONObject(launchSplitScreenWithRatio(leftPkg, rightPkg, 50))
            res.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun launchSplitScreenDetailed(leftPkg: String, rightPkg: String): String =
        launchSplitScreenWithRatio(leftPkg, rightPkg, 50)

    @JavascriptInterface
    fun launchSplitScreenWithRatio(leftPkg: String, rightPkg: String, leftPercent: Int): String {
        val pct = leftPercent.coerceIn(25, 75)
        val ratioStr = "$pct:${100 - pct}"
        return try {
            val pm = activity.packageManager
            val leftIntent = pm.getLaunchIntentForPackage(leftPkg)
            val rightIntent = pm.getLaunchIntentForPackage(rightPkg)

            if (leftIntent == null && rightIntent == null) {
                return JSONObject().apply {
                    put("ok", false)
                    put("result", "missing_both")
                    put("requestedRatio", ratioStr)
                    put("leftPercent", pct)
                    put("message", "ไม่พบทั้ง 2 แอปบนกล่อง AI Box กรุณาติดตั้งแอปก่อน")
                }.toString()
            }

            if (leftIntent == null || rightIntent == null) {
                val installedIntent = (leftIntent ?: rightIntent)!!
                val launchedPkg = if (leftIntent != null) leftPkg else rightPkg
                val missingPkg = if (leftIntent == null) leftPkg else rightPkg
                installedIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.window.decorView.post {
                    try { activity.startActivity(installedIntent) } catch (_: Exception) {}
                }
                return JSONObject().apply {
                    put("ok", true)
                    put("result", "fallback_single")
                    put("launchedPkg", launchedPkg)
                    put("missingPkg", missingPkg)
                    put("requestedRatio", ratioStr)
                    put("leftPercent", pct)
                    put("message", "ไม่พบแอป $missingPkg บนกล่อง — เปิดแอปที่ติดตั้งอยู่แบบเต็มจอแทนแล้ว")
                }.toString()
            }

            val leftRi = pm.resolveActivity(leftIntent, PackageManager.MATCH_DEFAULT_ONLY)
            val rightRi = pm.resolveActivity(rightIntent, PackageManager.MATCH_DEFAULT_ONLY)
            val unresizablePkg = when {
                !isActivityResizable(leftRi?.activityInfo) -> leftPkg
                !isActivityResizable(rightRi?.activityInfo) -> rightPkg
                else -> null
            }

            lastSplitLeftPkg = leftPkg
            lastSplitRightPkg = rightPkg
            lastSplitLeftPct = pct

            val supportsFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
            val (leftBounds, rightBounds) = computeSplitBounds(pct)

            leftIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            rightIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )

            val helper = SplitScreenAccessibilityService.instance
            activity.window.decorView.post {
                try {
                    startActivityWithBounds(leftIntent, leftBounds)
                    if (helper != null) {
                        activity.window.decorView.postDelayed({
                            helper.triggerSplitDock()
                            activity.window.decorView.postDelayed({
                                try {
                                    startActivityWithBounds(rightIntent, rightBounds)
                                } catch (_: Exception) {
                                }
                            }, 450)
                        }, 500)
                    } else {
                        activity.window.decorView.postDelayed({
                            try {
                                startActivityWithBounds(rightIntent, rightBounds)
                            } catch (_: Exception) {
                            }
                        }, 450)
                    }
                } catch (_: Exception) {
                }
            }

            val resultCode = when {
                unresizablePkg != null -> "warn_unresizable"
                helper != null -> "split_docked"
                else -> "split_adjacent"
            }
            val firmwareLocks5050 = !supportsFreeform && pct != 50
            val ratioNote = if (firmwareLocks5050) {
                "เฟิร์มแวร์กล่อง AI Box อาจล็อกสัดส่วนเริ่มต้นของระบบไว้ที่ 50/50 (เปิดคู่แอปตามปกติแล้ว สามารถเลื่อนเส้นแบ่งกลางจอเพิ่มเติมได้)"
            } else {
                ""
            }
            val baseMsg = when (resultCode) {
                "warn_unresizable" ->
                    "กำลังเปิดคู่แอป ($pct/${100 - pct}) แต่ $unresizablePkg ตั้งค่าไม่รองรับการแบ่งจอ (แนะนำเปิด 'Force activities to be resizable' ใน Developer options)"
                "split_docked" ->
                    "เปิดคู่แอปแบบแบ่ง 2 หน้าจอ ($pct/${100 - pct}) แล้ว"
                else ->
                    "ส่งคำสั่งเปิดคู่แอปแบบ Multi-Window ($pct/${100 - pct}) แล้ว (หากกล่องไม่แบ่งจออัตโนมัติ แนะนำเปิด AION V Split-Screen Helper)"
            }
            val msg = if (ratioNote.isNotEmpty()) "$baseMsg • $ratioNote" else baseMsg

            JSONObject().apply {
                put("ok", true)
                put("result", resultCode)
                put("usedAccessibility", helper != null)
                put("unresizablePkg", unresizablePkg ?: "")
                put("requestedRatio", ratioStr)
                put("leftPercent", pct)
                put("firmwareLocks5050", firmwareLocks5050)
                put("ratioNote", ratioNote)
                put("message", msg)
            }.toString()
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("result", "error")
                put("requestedRatio", ratioStr)
                put("leftPercent", pct)
                put("message", "ไม่สามารถเปิดโหมดแบ่งหน้าจอได้: ${e.message ?: "unknown error"}")
            }.toString()
        }
    }

    @JavascriptInterface
    fun swapSplitScreenNow(leftPkg: String, rightPkg: String, leftPercent: Int, forceRelaunch: Boolean): String {
        val pct = leftPercent.coerceIn(25, 75)
        val inMultiWin = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInMultiWindowMode
        return if (forceRelaunch || inMultiWin) {
            val res = JSONObject(launchSplitScreenWithRatio(leftPkg, rightPkg, pct))
            res.put("relaunched", true)
            res.toString()
        } else {
            lastSplitLeftPkg = leftPkg
            lastSplitRightPkg = rightPkg
            lastSplitLeftPct = pct
            JSONObject().apply {
                put("ok", true)
                put("relaunched", false)
                put("result", "swapped_saved")
                put("requestedRatio", "$pct:${100 - pct}")
                put("leftPercent", pct)
                put("message", "สลับฝั่งซ้าย-ขวาเป็นสัดส่วน $pct/${100 - pct} แล้ว (กดที่ปุ่มคู่แอปเพื่อเปิดใช้งานทันที)")
            }.toString()
        }
    }

    // ==================== Custom Split-Screen Presets & Layout Persistence ====================

    @JavascriptInterface
    fun getSplitPresets(): String = prefs.getString("split_presets_v1", "") ?: ""

    @JavascriptInterface
    fun saveSplitPresets(jsonStr: String): Boolean {
        return try {
            prefs.edit().putString("split_presets_v1", jsonStr).commit()
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun getAppVersion(): String = activity.gitUpdater.getCurrentVersionName()

    @JavascriptInterface
    fun getVehicleColor(): String = prefs.getString("vehicle_color_code", "") ?: ""

    @JavascriptInterface
    fun saveVehicleColor(colorCode: String): Boolean {
        return try {
            prefs.edit().putString("vehicle_color_code", colorCode.trim()).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun getQuickApps(): String = prefs.getString("quick_apps_v1", "") ?: ""

    @JavascriptInterface
    fun saveQuickApps(jsonStr: String): Boolean {
        return try {
            prefs.edit().putString("quick_apps_v1", jsonStr).commit()
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun getTripData(): String = prefs.getString("trip_data_v1", "") ?: ""

    @JavascriptInterface
    fun saveTripData(jsonStr: String): Boolean {
        return try {
            prefs.edit().putString("trip_data_v1", jsonStr).commit()
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun uninstallPackage(packageName: String): Boolean {
        if (packageName.isBlank() || packageName == activity.packageName) return false
        return runOnUiSync(fallback = false) {
            launchFirstWorkingIntent(
                listOf(
                    Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")),
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                )
            )
        }
    }

    // ==================== Accessibility Shortcut Quick Assist (Home / Back / Split) ====================

    @JavascriptInterface
    fun isFloatingAssistRunning(): Boolean = SplitScreenAccessibilityService.instance != null

    @JavascriptInterface
    fun isFloatingAssistEnabled(): Boolean {
        val serviceConnected = SplitScreenAccessibilityService.instance != null
        return serviceConnected && prefs.getBoolean("floating_assist_enabled", true)
    }

    @JavascriptInterface
    fun getAccessibilityShortcutStatus(): String {
        val serviceConnected = SplitScreenAccessibilityService.instance != null
        val shortcutAvailable = serviceConnected && SplitScreenAccessibilityService.isShortcutAvailable
        val enabled = serviceConnected && prefs.getBoolean("floating_assist_enabled", true)
        return JSONObject().apply {
            put("serviceConnected", serviceConnected)
            put("shortcutAvailable", shortcutAvailable)
            put("enabled", enabled)
        }.toString()
    }

    @JavascriptInterface
    fun triggerAccessibilityQuickMenu(): Boolean {
        return SplitScreenAccessibilityService.instance?.toggleQuickAssistMenu() == true
    }

    @JavascriptInterface
    fun setFloatingAssistEnabled(enabled: Boolean): String {
        return runOnUiSync(fallback = "{\"ok\":false,\"message\":\"UI error\"}") {
            try {
                activity.stopService(Intent(activity, FloatingQuickAssistService::class.java))
            } catch (_: Exception) {}

            val service = SplitScreenAccessibilityService.instance
            if (!enabled) {
                prefs.edit().putBoolean("floating_assist_enabled", false).apply()
                service?.hideQuickAssistMenu()
                JSONObject().apply {
                    put("ok", true)
                    put("enabled", false)
                    put("running", false)
                    put("shortcutAvailable", false)
                    put("message", "ปิดแถบทางลัด Accessibility (Home / Back) แล้ว")
                }.toString()
            } else if (service == null) {
                launchFirstWorkingIntent(
                    listOf(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}"))
                    )
                )
                JSONObject().apply {
                    put("ok", false)
                    put("enabled", false)
                    put("needsAccessibility", true)
                    put("shortcutAvailable", false)
                    put("message", "กรุณาเปิดบริการ 'AION V Quick Assist & Split' และเปิดสวิตช์ทางลัด (Shortcut) ในหน้า Accessibility")
                }.toString()
            } else {
                prefs.edit().putBoolean("floating_assist_enabled", true).apply()
                service.toggleQuickAssistMenu()
                val shortcutReady = SplitScreenAccessibilityService.isShortcutAvailable
                JSONObject().apply {
                    put("ok", true)
                    put("enabled", true)
                    put("running", true)
                    put("shortcutAvailable", shortcutReady)
                    put(
                        "message",
                        if (shortcutReady) {
                            "เปิดปุ่มทางลัด Accessibility (Home / Back / Split) แล้ว"
                        } else {
                            "เปิดแผง Home / Back แล้ว — แนะนำเปิดสวิตช์ Shortcut ในหน้า Accessibility เพื่อแสดงปุ่มลอยระบบทุกหน้าจอ"
                        }
                    )
                }.toString()
            }
        }
    }

    @JavascriptInterface
    fun performBackAction(): Boolean {
        return SplitScreenAccessibilityService.instance?.performBackAction() == true
    }

    @JavascriptInterface
    fun goHome(): Boolean {
        val helperOk = SplitScreenAccessibilityService.instance?.performHomeAction() == true
        if (helperOk) return true
        return runOnUiSync(fallback = false) {
            launchFirstWorkingIntent(
                listOf(
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                    }
                )
            )
        }
    }

    // ==================== Real Media Playback Bridge (Spotify / YT Music) ====================

    @JavascriptInterface
    fun getMediaState(): String = MediaPlaybackListenerService.getStatusJson(activity)

    @JavascriptInterface
    fun mediaControl(action: String): Boolean = MediaPlaybackListenerService.controlPlayback(activity, action)

    @JavascriptInterface
    fun setMediaVolume(percent: Int): Int = MediaPlaybackListenerService.setVolumePercent(activity, percent)

    @JavascriptInterface
    fun adjustMediaVolume(direction: Int): Int = MediaPlaybackListenerService.adjustVolume(activity, direction)

    @JavascriptInterface
    fun getThemeMode(): String = prefs.getString("theme_mode", "dark") ?: "dark"

    @JavascriptInterface
    fun saveThemeMode(mode: String): Boolean {
        return try {
            val normalized = if (mode == "light") "light" else "dark"
            prefs.edit().putString("theme_mode", normalized).apply()
            activity.applyNativeThemeBackground(normalized)
            true
        } catch (_: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun isSplitHelperEnabled(): Boolean = SplitScreenAccessibilityService.instance != null

    @JavascriptInterface
    fun openAccessibilitySettings(): Boolean {
        return runOnUiSync(fallback = false) {
            launchFirstWorkingIntent(
                listOf(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
            )
        }
    }

    @JavascriptInterface
    fun openSystemSetting(section: String) {
        runOnUiSync(fallback = false) {
            val action = when (section.uppercase()) {
                "WIFI" -> Settings.ACTION_WIFI_SETTINGS
                "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS
                "HOME" -> Settings.ACTION_HOME_SETTINGS
                else -> Settings.ACTION_SETTINGS
            }
            launchFirstWorkingIntent(listOf(Intent(action), Intent(Settings.ACTION_SETTINGS)))
        }
    }

    // ==================== Native GAC International Protocol Bridge (wattferry/gac-connect) ====================

    @JavascriptInterface
    fun isGacNativeSupported(): Boolean = true

    @JavascriptInterface
    fun getGacSessionStatus(): String = activity.gacNativeClient.getSessionStatusJson()

    @JavascriptInterface
    fun gacAsyncRequest(requestId: String, action: String, payloadJson: String) {
        activity.gacExecutor.execute {
            val resultObj: JSONObject = try {
                val req = if (payloadJson.isNotBlank()) JSONObject(payloadJson) else JSONObject()
                when (action) {
                    "startCaptcha" -> activity.gacNativeClient.startCaptcha(req.optString("region", "TH"))
                    "requestSms" -> activity.gacNativeClient.requestSms(
                        req.optString("region", "TH"),
                        req.optString("phone", ""),
                        req.optInt("x", 0)
                    )
                    "loginSms" -> activity.gacNativeClient.loginSms(
                        req.optString("region", "TH"),
                        req.optString("phone", ""),
                        req.optString("code", "")
                    )
                    "listVehicles" -> activity.gacNativeClient.listVehicles()
                    "getStatus" -> activity.gacNativeClient.getStatus(req.optString("vin", ""))
                    "sendCommand" -> activity.gacNativeClient.sendCommand(
                        req.optString("vin", ""),
                        req.optString("command", ""),
                        req.optJSONObject("params")
                    )
                    "logout" -> {
                        activity.gacNativeClient.clearSession()
                        JSONObject().apply {
                            put("ok", true)
                            put("message", "ออกจากระบบ GAC Cloud เรียบร้อยแล้ว")
                        }
                    }
                    "sessionStatus" -> JSONObject(activity.gacNativeClient.getSessionStatusJson()).apply {
                        put("ok", true)
                    }
                    else -> JSONObject().apply {
                        put("ok", false)
                        put("error", "Unknown native GAC action: $action")
                    }
                }
            } catch (e: Exception) {
                JSONObject().apply {
                    put("ok", false)
                    put("error", e.message ?: "Native GAC bridge error")
                }
            }
            val envelope = JSONObject().apply {
                put("requestId", requestId)
                put("result", resultObj)
            }
            activity.dispatchToWeb("aion-gac-native-reply", envelope.toString())
        }
    }

    // ==================== Git App Updater (OTA Check, Download & FileProvider Install) ====================

    @JavascriptInterface
    fun getGitUpdaterConfig(): String = activity.gitUpdater.getConfigJson()

    @JavascriptInterface
    fun saveGitUpdaterConfig(jsonStr: String): Boolean = activity.gitUpdater.saveConfigJson(jsonStr)

    @JavascriptInterface
    fun canRequestPackageInstalls(): Boolean = activity.gitUpdater.canInstallPackages()

    @JavascriptInterface
    fun getGitUpdaterStatus(): String = activity.gitUpdater.getStatusJson()

    @JavascriptInterface
    fun openInstallUnknownAppsSettings(): Boolean = activity.gitUpdater.openUnknownSourcesSettings()

    @JavascriptInterface
    fun checkGitUpdateAsync(requestId: String, configJson: String) {
        activity.gacExecutor.execute {
            val result = try {
                activity.gitUpdater.checkUpdateSync(configJson)
            } catch (e: Exception) {
                JSONObject().apply {
                    put("ok", false)
                    put("status", "error")
                    put("error", e.message ?: "Git update check error")
                    put("message", e.message ?: "เช็กอัปเดตไม่สำเร็จ")
                }
            }
            val envelope = JSONObject().apply {
                put("requestId", requestId)
                put("result", result)
            }
            activity.dispatchToWeb("aion-git-update-check-result", envelope.toString())
        }
    }

    @JavascriptInterface
    fun downloadAndInstallGitApk(
        downloadUrl: String,
        apiAssetUrl: String,
        fileName: String,
        token: String
    ): String {
        return activity.gitUpdater.startDownloadAndInstall(downloadUrl, apiAssetUrl, fileName, token).toString()
    }

    @JavascriptInterface
    fun cancelGitApkDownload(): Boolean = activity.gitUpdater.cancelDownload()

    @JavascriptInterface
    fun installPendingGitApk(): String = activity.gitUpdater.installLastDownloadedApk().toString()

    @JavascriptInterface
    fun openExternalBrowserUrl(url: String): Boolean = activity.gitUpdater.openExternalUrl(url)

    // ==================== Network Status & Connection Switcher ====================

    @JavascriptInterface
    fun getNetworkStatus(): String = activity.networkMonitor.getStatusJson()

    @JavascriptInterface
    fun requestNetworkMode(mode: String): String = activity.networkMonitor.requestMode(mode)

    @JavascriptInterface
    fun openNetworkSettings(section: String): Boolean = activity.networkMonitor.openNetworkSettings(section)

    @JavascriptInterface
    fun httpRequest(urlStr: String, method: String, headersJson: String, body: String): String {
        var conn: HttpURLConnection? = null
        return try {
            val upperMethod = if (method.isBlank()) "GET" else method.uppercase()
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = upperMethod
                connectTimeout = 12000
                readTimeout = 12000
            }

            if (headersJson.isNotBlank()) {
                val headersObj = JSONObject(headersJson)
                val keys = headersObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = headersObj.optString(k, "")
                    if (v.isNotBlank()) {
                        conn.setRequestProperty(k, v)
                    }
                }
            }

            if (upperMethod == "POST" && body.isNotEmpty()) {
                conn.doOutput = true
                conn.outputStream.use { os ->
                    os.write(body.toByteArray(Charsets.UTF_8))
                }
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            JSONObject().apply {
                put("ok", status in 200..299)
                put("status", status)
                put("statusText", conn.responseMessage ?: "")
                put("body", responseText)
            }.toString()
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("status", 0)
                put("error", e.message ?: "Unknown network error")
            }.toString()
        } finally {
            conn?.disconnect()
        }
    }

    private fun drawableToBase64(drawable: Drawable?): String {
        if (drawable == null) return ""
        return try {
            val size = 96
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
            Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            ""
        }
    }
}
