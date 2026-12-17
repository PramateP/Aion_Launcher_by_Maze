package com.gacaion.vlauncher

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Lightweight optional helper service used solely to invoke Android's global
 * split-screen dock action (`GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN`) on AI Box firmwares
 * that ignore `FLAG_ACTIVITY_LAUNCH_ADJACENT` when launching from the home screen.
 */
class SplitScreenAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: SplitScreenAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No window content or event inspection needed
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun triggerSplitDock(): Boolean {
        return try {
            performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        } catch (e: Exception) {
            false
        }
    }

    fun performBackAction(): Boolean {
        return try {
            performGlobalAction(GLOBAL_ACTION_BACK)
        } catch (e: Exception) {
            false
        }
    }

    fun performHomeAction(): Boolean {
        return try {
            performGlobalAction(GLOBAL_ACTION_HOME)
        } catch (e: Exception) {
            false
        }
    }
}
