package com.gacaion.vlauncher

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Accessibility service that provides:
 * 1. Android System Accessibility Shortcut / Floating Accessibility Button binding
 *    with a TYPE_ACCESSIBILITY_OVERLAY Home / Back / Split quick panel (works over any app
 *    without requiring SYSTEM_ALERT_WINDOW).
 * 2. Optional split-screen dock action (`GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN`).
 */
class SplitScreenAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: SplitScreenAccessibilityService? = null
            private set

        @Volatile
        var isShortcutAvailable: Boolean = false
            private set
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var quickMenuView: LinearLayout? = null
    private var mapsReturnPillView: LinearLayout? = null
    private var a11yButtonController: AccessibilityButtonController? = null
    private var a11yButtonCallback: AccessibilityButtonController.AccessibilityButtonCallback? = null

    private val autoHideRunnable = Runnable {
        hideQuickAssistMenu()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        registerAccessibilityShortcutCallback()
    }

    private fun registerAccessibilityShortcutCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val controller = accessibilityButtonController
            a11yButtonController = controller
            isShortcutAvailable = controller.isAccessibilityButtonAvailable

            val callback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: AccessibilityButtonController) {
                    mainHandler.post {
                        if (!toggleQuickAssistMenu()) {
                            performHomeAction()
                        }
                    }
                }

                override fun onAvailabilityChanged(
                    controller: AccessibilityButtonController,
                    available: Boolean
                ) {
                    isShortcutAvailable = available
                }
            }
            a11yButtonCallback = callback
            controller.registerAccessibilityButtonCallback(callback, mainHandler)
        } catch (_: Exception) {
            isShortcutAvailable = false
        }
    }

    private fun unregisterAccessibilityShortcutCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val cb = a11yButtonCallback
            if (cb != null) {
                a11yButtonController?.unregisterAccessibilityButtonCallback(cb)
            }
        } catch (_: Exception) {
        } finally {
            a11yButtonCallback = null
            a11yButtonController = null
            isShortcutAvailable = false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No window content or event inspection needed
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hideQuickAssistMenu()
        hideMapsReturnPill()
        unregisterAccessibilityShortcutCallback()
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideQuickAssistMenu()
        hideMapsReturnPill()
        unregisterAccessibilityShortcutCallback()
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun toggleQuickAssistMenu(): Boolean {
        return try {
            if (quickMenuView != null) {
                hideQuickAssistMenu()
                true
            } else {
                showQuickAssistMenu()
            }
        } catch (e: Exception) {
            Log.w("AionSplitA11y", "toggleQuickAssistMenu failed: ${e.message}")
            false
        }
    }

    private fun showQuickAssistMenu(): Boolean {
        val wm = windowManager ?: (getSystemService(Context.WINDOW_SERVICE) as? WindowManager) ?: return false
        windowManager = wm
        hideQuickAssistMenu()

        val dp = resources.displayMetrics.density
        val padH = (12 * dp).toInt()
        val padV = (10 * dp).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE141A21"))
                cornerRadius = 28 * dp
                setStroke((1.5f * dp).toInt(), Color.parseColor("#7AD0E8"))
            }
            elevation = 14 * dp
        }

        fun makeActionChip(
            label: String,
            bgHex: String,
            textHex: String,
            onClick: () -> Unit
        ): TextView {
            return TextView(this).apply {
                text = label
                setTextColor(Color.parseColor(textHex))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding((14 * dp).toInt(), (9 * dp).toInt(), (14 * dp).toInt(), (9 * dp).toInt())
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = 20 * dp
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * dp).toInt()
                }
                setOnClickListener {
                    mainHandler.removeCallbacks(autoHideRunnable)
                    onClick()
                }
            }
        }

        container.addView(
            makeActionChip("◁ Back", "#263038", "#E3E9EE") {
                hideQuickAssistMenu()
                performBackAction()
            }
        )
        container.addView(
            makeActionChip("⌂ Home", "#7AD0E8", "#003544") {
                hideQuickAssistMenu()
                VehicleSplitActivity.finishIfRunning()
                performHomeAction()
            }
        )
        val inVehicleSplit = VehicleSplitActivity.activeInstance != null
        container.addView(
            makeActionChip(if (inVehicleSplit) "⊞ ออก Split" else "⊞ Split", "#263038", "#7AD0E8") {
                hideQuickAssistMenu()
                if (VehicleSplitActivity.activeInstance != null) {
                    val ctrl = MainActivity.activeController
                    if (ctrl != null) {
                        mainHandler.post { ctrl.exitSelfSplitMode() }
                    } else {
                        VehicleSplitActivity.finishIfRunning()
                        performHomeAction()
                    }
                } else {
                    triggerSplitDock()
                }
            }
        )
        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#BAC5CC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt())
            setOnClickListener {
                hideQuickAssistMenu()
            }
        }
        container.addView(closeBtn)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.BOTTOM
            x = (24 * dp).toInt()
            y = (76 * dp).toInt()
        }

        container.setOnTouchListener { _: View, event: MotionEvent ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                hideQuickAssistMenu()
                true
            } else {
                false
            }
        }

        return try {
            wm.addView(container, params)
            quickMenuView = container
            mainHandler.removeCallbacks(autoHideRunnable)
            mainHandler.postDelayed(autoHideRunnable, 7000L)
            true
        } catch (e: Exception) {
            quickMenuView = null
            Log.w("AionSplitA11y", "Quick assist overlay blocked by firmware: ${e.message}")
            false
        }
    }

    fun hideQuickAssistMenu() {
        mainHandler.removeCallbacks(autoHideRunnable)
        val view = quickMenuView ?: return
        quickMenuView = null
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: Exception) {
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {}
        }
    }

    fun showMapsReturnPill(): Boolean {
        return try {
            mainHandler.post {
                val wm = windowManager ?: (getSystemService(Context.WINDOW_SERVICE) as? WindowManager) ?: return@post
                windowManager = wm
                hideMapsReturnPillInternal()

                val dp = resources.displayMetrics.density
                val container = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((10 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#E60D1722"))
                        cornerRadius = 24 * dp
                        setStroke((1.5f * dp).toInt(), Color.parseColor("#29E3FF"))
                    }
                    elevation = 16 * dp
                }

                fun makePillBtn(label: String, bgHex: String, textHex: String, addMarginEnd: Boolean, onClick: () -> Unit): TextView {
                    return TextView(this).apply {
                        text = label
                        setTextColor(Color.parseColor(textHex))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                        setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor(bgHex))
                            cornerRadius = 18 * dp
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            if (addMarginEnd) marginEnd = (6 * dp).toInt()
                        }
                        setOnClickListener { onClick() }
                    }
                }

                container.addView(
                    makePillBtn("⌂ กลับโฮม AION V", "#29E3FF", "#002B38", true) {
                        hideMapsReturnPill()
                        bringLauncherToFront()
                    }
                )
                container.addView(
                    makePillBtn("⊞ แบ่งจอ", "#223244", "#E3E9EE", true) {
                        triggerSplitDock()
                    }
                )
                container.addView(
                    makePillBtn("✕", "#1B2632", "#A9B8C6", false) {
                        hideMapsReturnPill()
                    }
                )

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = (10 * dp).toInt()
                }

                try {
                    wm.addView(container, params)
                    mapsReturnPillView = container
                } catch (e: Exception) {
                    mapsReturnPillView = null
                    Log.w("AionSplitA11y", "Maps return pill overlay blocked by firmware: ${e.message}")
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hideMapsReturnPill() {
        mainHandler.post { hideMapsReturnPillInternal() }
    }

    private fun hideMapsReturnPillInternal() {
        val view = mapsReturnPillView ?: return
        mapsReturnPillView = null
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: Exception) {
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {}
        }
    }

    private fun bringLauncherToFront() {
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            startActivity(intent)
        } catch (_: Exception) {
            performHomeAction()
        }
    }

    fun triggerSplitDock(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        return try {
            performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        } catch (e: Exception) {
            Log.w("AionSplitA11y", "GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN unavailable: ${e.message}")
            false
        }
    }

    fun performBackAction(): Boolean {
        return try {
            performGlobalAction(GLOBAL_ACTION_BACK)
        } catch (_: Exception) {
            false
        }
    }

    fun performHomeAction(): Boolean {
        val globalOk = try {
            performGlobalAction(GLOBAL_ACTION_HOME)
        } catch (_: Exception) {
            false
        }
        if (globalOk) return true
        return try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            startActivity(homeIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
