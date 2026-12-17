package com.gacaion.vlauncher

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * Draggable Material Design 3 Floating Quick Assist overlay for Carlinkit / Android AI Boxes.
 * Provides instant one-tap Home (ACTION_MAIN + CATEGORY_HOME) and Back (GLOBAL_ACTION_BACK)
 * shortcuts on top of navigation or media apps.
 */
class FloatingQuickAssistService : Service() {

    companion object {
        private const val TAG = "FloatingAssist"

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var menuPanel: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var menuExpanded = false

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission missing; stopping FloatingQuickAssistService")
            stopSelf()
            return
        }
        isRunning = true
        createOverlayWidget()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (rootView == null) {
            createOverlayWidget()
        }
        return START_STICKY
    }

    private fun createOverlayWidget() {
        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            windowManager = wm

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(24)
                y = dp(180)
            }
            layoutParams = params

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val orbSize = dp(52)
            val orbBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E6004E60"))
                setStroke(dp(2), Color.parseColor("#7AD0E8"))
            }

            val orbBtn = TextView(this).apply {
                text = "\u2726" // ✦ Quick Assist symbol
                textSize = 22f
                setTextColor(Color.parseColor("#B7EAFF"))
                gravity = Gravity.CENTER
                background = orbBg
                elevation = dp(6).toFloat()
            }

            val pillBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#F0171C20"))
                setStroke(dp(1), Color.parseColor("#3A4348"))
            }

            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pillBg
                setPadding(dp(8), dp(6), dp(8), dp(6))
                visibility = View.GONE
                elevation = dp(6).toFloat()
            }

            val backBtn = makePillActionButton("\u25C1 Back", "#252B2F", "#DFE3E7") {
                handleBackTap()
                collapseMenu()
            }
            val homeBtn = makePillActionButton("\u2302 Home", "#004E60", "#B7EAFF") {
                handleHomeTap()
                collapseMenu()
            }

            val gapParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(6)
            }
            panel.addView(backBtn, gapParams)
            panel.addView(homeBtn)
            menuPanel = panel

            val orbParams = LinearLayout.LayoutParams(orbSize, orbSize).apply {
                marginEnd = dp(8)
            }
            container.addView(orbBtn, orbParams)
            container.addView(panel)

            var downRawX = 0f
            var downRawY = 0f
            var startX = 0
            var startY = 0
            var dragging = false
            val slop = dp(10)

            orbBtn.setOnTouchListener { _, ev ->
                val lp = layoutParams ?: return@setOnTouchListener false
                when (ev.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        startX = lp.x
                        startY = lp.y
                        dragging = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - downRawX
                        val dy = ev.rawY - downRawY
                        if (abs(dx) > slop || abs(dy) > slop) {
                            dragging = true
                        }
                        if (dragging) {
                            lp.x = (startX + dx.toInt()).coerceAtLeast(0)
                            lp.y = (startY + dy.toInt()).coerceAtLeast(0)
                            try {
                                windowManager?.updateViewLayout(container, lp)
                            } catch (_: Exception) {}
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!dragging) {
                            toggleMenu()
                        }
                        true
                    }
                    else -> false
                }
            }

            rootView = container
            wm.addView(container, params)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Floating Quick Assist overlay", e)
            stopSelf()
        }
    }

    private fun makePillActionButton(
        label: String,
        bgHex: String,
        fgHex: String,
        onClick: () -> Unit
    ): TextView {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(20).toFloat()
            setColor(Color.parseColor(bgHex))
        }
        return TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.parseColor(fgHex))
            background = bg
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener { onClick() }
        }
    }

    private fun toggleMenu() {
        menuExpanded = !menuExpanded
        menuPanel?.visibility = if (menuExpanded) View.VISIBLE else View.GONE
    }

    private fun collapseMenu() {
        menuExpanded = false
        menuPanel?.visibility = View.GONE
    }

    private fun handleHomeTap() {
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            startActivity(homeIntent)
        } catch (e: Exception) {
            SplitScreenAccessibilityService.instance?.performHomeAction()
        }
    }

    private fun handleBackTap() {
        val svc = SplitScreenAccessibilityService.instance
        if (svc != null && svc.performBackAction()) {
            return
        }
        Toast.makeText(
            this,
            "กรุณาเปิดสิทธิ์ Accessibility 'AION V Split-Screen Helper' เพื่อใช้ปุ่ม Back",
            Toast.LENGTH_LONG
        ).show()
        try {
            val a11yIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(a11yIntent)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        isRunning = false
        try {
            val rv = rootView
            if (rv != null) {
                windowManager?.removeViewImmediate(rv)
            }
        } catch (_: Exception) {}
        rootView = null
        menuPanel = null
        super.onDestroy()
    }
}
