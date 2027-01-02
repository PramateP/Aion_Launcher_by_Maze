package com.gacaion.vlauncher

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.gacaion.vlauncher.model.ActiveDialog
import com.gacaion.vlauncher.model.CockpitThemeSwatch
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.model.ThemeBrightnessMode
import com.gacaion.vlauncher.ui.AionCockpitTheme
import com.gacaion.vlauncher.ui.CockpitScreen
import com.gacaion.vlauncher.ui.GacVehicleSplitScreen

/**
 * Native Kotlin + Jetpack Compose Home Launcher Activity (`android.intent.category.HOME`)
 * for the 14.6-inch RHD AION V Android AI Box display (v2.10.0).
 */
class MainActivity : ComponentActivity() {

    companion object {
        @Volatile
        var activeController: CockpitController? = null
            private set
    }

    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var gacNativeClient: GacConnectNativeClient
    private lateinit var gitUpdater: GitAppUpdater
    private lateinit var controller: CockpitController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FeedbackReporter.installCrashHandler(applicationContext)

        gacNativeClient = GacConnectNativeClient(this)
        gitUpdater = GitAppUpdater(this) { json ->
            if (::controller.isInitialized) controller.onUpdaterProgressFromService(json)
        }
        networkMonitor = NetworkMonitor(
            this,
            onStatusChanged = { json ->
                if (::controller.isInitialized) controller.refreshNetworkFromJson(json)
            },
            onSwitchResult = { json ->
                if (::controller.isInitialized) controller.onNetworkSwitchResult(json)
            }
        )
        controller = CockpitController(
            activity = this,
            gacClient = gacNativeClient,
            networkMonitor = networkMonitor,
            gitUpdater = gitUpdater
        )
        activeController = controller

        MediaPlaybackListenerService.onMediaUpdateListener = { json ->
            controller.onMediaChangedFromService(json)
        }

        // Prevent Back button from closing the Home Launcher; dismiss open dialogs instead
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (controller.activeDialog.value != ActiveDialog.NONE ||
                    controller.appActionTarget.value != null
                ) {
                    controller.closeDialogs()
                }
            }
        })

        setContent {
            val isDark by controller.darkTheme.collectAsState()
            val selfSplit by controller.selfSplit.collectAsState()
            val ownerProfile by controller.ownerProfile.collectAsState()
            val modelDefaultSwatch = GacVehicleCatalog.byId(ownerProfile.modelId).defaultAccentPalette
            AionCockpitTheme(
                darkTheme = isDark,
                swatch = ownerProfile.themeSwatch,
                modelDefaultSwatch = modelDefaultSwatch
            ) {
                if (selfSplit.activeInMainActivity) {
                    GacVehicleSplitScreen(
                        controller = controller,
                        hostActivity = this@MainActivity,
                        renderDialogs = !selfSplit.splitActivityForeground
                    )
                } else {
                    CockpitScreen(
                        controller = controller,
                        renderDialogs = !selfSplit.splitActivityForeground
                    )
                }
            }
        }

        window.decorView.post {
            enableImmersiveCockpitMode()
            syncMultiWindowState(isInMultiWindowMode)
        }
        networkMonitor.start()
        controller.start()
        handleDebugIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val isDebugCmd = intent.hasExtra("mock_speed_kmh") ||
            intent.getBooleanExtra("launch_self_split", false) ||
            intent.hasExtra("mock_theme") ||
            intent.hasExtra("mock_swatch")
        if (!isDebugCmd && ::controller.isInitialized &&
            SystemClock.elapsedRealtime() - controller.lastSelfSplitLaunchElapsedMs > 2500L
        ) {
            VehicleSplitActivity.finishIfRunning()
        }
        handleDebugIntent(intent)
    }

    private fun handleDebugIntent(intent: Intent?) {
        if (intent == null || !::controller.isInitialized) return
        intent.getStringExtra("mock_theme")?.takeIf { it.isNotBlank() }?.let { modeId ->
            controller.setThemeBrightnessMode(ThemeBrightnessMode.fromId(modeId))
        }
        intent.getStringExtra("mock_swatch")?.takeIf { it.isNotBlank() }?.let { swId ->
            controller.setThemeSwatch(CockpitThemeSwatch.fromId(swId))
        }
        if (intent.hasExtra("mock_speed_kmh")) {
            val spd = intent.getFloatExtra("mock_speed_kmh", 0f)
            val hdg = intent.getFloatExtra("mock_heading_deg", 0f)
            controller.applyDebugMockSpeed(spd, hdg)
        }
        if (intent.getBooleanExtra("launch_self_split", false)) {
            val partner = intent.getStringExtra("split_partner_pkg").orEmpty().ifBlank { "com.google.android.apps.maps" }
            window.decorView.postDelayed({
                controller.launchSelfSplitWithPartner(partner)
            }, 550L)
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveCockpitMode()
        syncMultiWindowState(isInMultiWindowMode)
        if (::controller.isInitialized) controller.onResume()
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        syncMultiWindowState(isInMultiWindowMode)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncMultiWindowState(isInMultiWindowMode)
    }

    private fun syncMultiWindowState(inMultiWindow: Boolean) {
        if (!::controller.isInitialized) return
        val fullW = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                windowManager.maximumWindowMetrics.bounds.width()
            } else {
                val dm = DisplayMetrics()
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.getRealMetrics(dm)
                dm.widthPixels
            }
        } catch (_: Exception) {
            resources.displayMetrics.widthPixels
        }
        val curW = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                windowManager.currentWindowMetrics.bounds.width()
            } else {
                resources.displayMetrics.widthPixels
            }
        } catch (_: Exception) {
            resources.displayMetrics.widthPixels
        }
        controller.updateMainActivityMultiWindowState(inMultiWindow, curW, fullW)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveCockpitMode()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (::controller.isInitialized) controller.onResume()
    }

    override fun onDestroy() {
        MediaPlaybackListenerService.onMediaUpdateListener = null
        if (::networkMonitor.isInitialized) networkMonitor.stop()
        if (::gitUpdater.isInitialized) gitUpdater.shutdown()
        if (::controller.isInitialized) {
            if (activeController === controller) activeController = null
            controller.destroy()
        }
        super.onDestroy()
    }

    private fun enableImmersiveCockpitMode() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.let { c ->
                    c.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    c.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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
        } catch (_: Exception) {}
    }
}
