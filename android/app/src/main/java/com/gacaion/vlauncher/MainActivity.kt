package com.gacaion.vlauncher

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.gacaion.vlauncher.model.ActiveDialog
import com.gacaion.vlauncher.ui.AionCockpitTheme
import com.gacaion.vlauncher.ui.CockpitScreen

/**
 * Native Kotlin + Jetpack Compose Home Launcher Activity (`android.intent.category.HOME`)
 * for the 14.6-inch RHD AION V Android AI Box display (v2.2.0).
 */
class MainActivity : ComponentActivity() {

    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var gacNativeClient: GacConnectNativeClient
    private lateinit var gitUpdater: GitAppUpdater
    private lateinit var controller: CockpitController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        MediaPlaybackListenerService.onMediaUpdateListener = { json ->
            controller.onMediaChangedFromService(json)
        }
        MediaPlaybackListenerService.onMapsNavUpdateListener = { json ->
            controller.onMapsNavChangedFromService(json)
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
            AionCockpitTheme(darkTheme = isDark) {
                CockpitScreen(controller = controller)
            }
        }

        window.decorView.post { enableImmersiveCockpitMode() }
        networkMonitor.start()
        controller.start()
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveCockpitMode()
        if (::controller.isInitialized) controller.onResume()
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
        MediaPlaybackListenerService.onMapsNavUpdateListener = null
        if (::networkMonitor.isInitialized) networkMonitor.stop()
        if (::gitUpdater.isInitialized) gitUpdater.shutdown()
        if (::controller.isInitialized) controller.destroy()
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
