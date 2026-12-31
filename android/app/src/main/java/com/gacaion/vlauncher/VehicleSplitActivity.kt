package com.gacaion.vlauncher

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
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
import com.gacaion.vlauncher.model.GacVehicleCatalog
import com.gacaion.vlauncher.ui.AionCockpitTheme
import com.gacaion.vlauncher.ui.GacVehicleSplitScreen

/**
 * Standard resizable Activity (`ACTIVITY_TYPE_STANDARD`) dedicated to hosting
 * the GAC Vehicle-Only Split-Screen pane alongside any partner app (Google Maps,
 * Spotify, YouTube Music, etc.) on AI Box firmwares that block `CATEGORY_HOME`
 * activities from entering Android Split Stage.
 */
class VehicleSplitActivity : ComponentActivity() {

    companion object {
        @Volatile
        var activeInstance: VehicleSplitActivity? = null
            private set

        fun finishIfRunning() {
            val inst = activeInstance ?: return
            inst.runOnUiThread {
                try {
                    if (!inst.isFinishing && !inst.isDestroyed) {
                        inst.finishAndRemoveTask()
                    }
                } catch (_: Exception) {
                    try {
                        inst.finish()
                    } catch (_: Exception) {}
                }
            }
        }
    }

    private lateinit var controller: CockpitController
    private var ownsFallbackController = false
    private var fallbackNetworkMonitor: NetworkMonitor? = null
    private var fallbackGitUpdater: GitAppUpdater? = null
    private var hasEnteredMultiWindow = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activeInstance = this

        val shared = MainActivity.activeController
        if (shared != null) {
            controller = shared
            ownsFallbackController = false
        } else {
            val gacClient = GacConnectNativeClient(this)
            val updater = GitAppUpdater(this) { json ->
                if (::controller.isInitialized) controller.onUpdaterProgressFromService(json)
            }
            val netMon = NetworkMonitor(
                this,
                onStatusChanged = { json ->
                    if (::controller.isInitialized) controller.refreshNetworkFromJson(json)
                },
                onSwitchResult = { json ->
                    if (::controller.isInitialized) controller.onNetworkSwitchResult(json)
                }
            )
            fallbackGitUpdater = updater
            fallbackNetworkMonitor = netMon
            controller = CockpitController(
                activity = this,
                gacClient = gacClient,
                networkMonitor = netMon,
                gitUpdater = updater
            )
            ownsFallbackController = true
            netMon.start()
            controller.start()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (controller.activeDialog.value != ActiveDialog.NONE ||
                    controller.appActionTarget.value != null
                ) {
                    controller.closeDialogs()
                } else {
                    controller.exitSelfSplitMode()
                }
            }
        })

        setContent {
            val isDark by controller.darkTheme.collectAsState()
            val ownerProfile by controller.ownerProfile.collectAsState()
            val modelDefaultSwatch = GacVehicleCatalog.byId(ownerProfile.modelId).defaultAccentPalette
            AionCockpitTheme(
                darkTheme = isDark,
                swatch = ownerProfile.themeSwatch,
                modelDefaultSwatch = modelDefaultSwatch
            ) {
                GacVehicleSplitScreen(
                    controller = controller,
                    hostActivity = this@VehicleSplitActivity,
                    renderDialogs = true
                )
            }
        }

        if (isInMultiWindowMode) {
            hasEnteredMultiWindow = true
        }
        window.decorView.post {
            enableCompactImmersiveMode()
            checkSplitExpansionState(isInMultiWindowMode)
        }
        handleDebugIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDebugIntent(intent)
    }

    private fun handleDebugIntent(intent: Intent?) {
        if (intent == null || !::controller.isInitialized) return
        if (intent.hasExtra("mock_speed_kmh")) {
            val spd = intent.getFloatExtra("mock_speed_kmh", 0f)
            val hdg = intent.getFloatExtra("mock_heading_deg", 0f)
            controller.applyDebugMockSpeed(spd, hdg)
        }
    }

    override fun onResume() {
        super.onResume()
        activeInstance = this
        controller.setSplitActivityForeground(true)
        enableCompactImmersiveMode()
        if (isInMultiWindowMode) {
            hasEnteredMultiWindow = true
        }
        if (ownsFallbackController) {
            controller.onResume()
        }
    }

    override fun onStop() {
        super.onStop()
        if (activeInstance === this) {
            controller.setSplitActivityForeground(false)
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode) {
            hasEnteredMultiWindow = true
        } else {
            checkSplitExpansionState(false)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isInMultiWindowMode) {
            hasEnteredMultiWindow = true
        } else {
            checkSplitExpansionState(false)
        }
    }

    private fun checkSplitExpansionState(inMultiWindow: Boolean) {
        if (!hasEnteredMultiWindow || inMultiWindow) return
        val fullW = getFullDisplayWidthPx()
        val curW = getCurrentWindowWidthPx()
        val expandedFull = fullW <= 0 || curW >= (fullW * 0.85f).toInt()
        if (expandedFull) {
            window.decorView.post {
                if (!isFinishing && !isDestroyed) {
                    controller.exitSelfSplitMode()
                }
            }
        }
    }

    private fun getFullDisplayWidthPx(): Int {
        return try {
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
    }

    private fun getCurrentWindowWidthPx(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                windowManager.currentWindowMetrics.bounds.width()
            } else {
                resources.displayMetrics.widthPixels
            }
        } catch (_: Exception) {
            resources.displayMetrics.widthPixels
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            controller.setSplitActivityForeground(false)
            activeInstance = null
        }
        if (ownsFallbackController) {
            fallbackNetworkMonitor?.stop()
            fallbackGitUpdater?.shutdown()
            controller.destroy()
        }
        super.onDestroy()
    }

    private fun enableCompactImmersiveMode() {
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
