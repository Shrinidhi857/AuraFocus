package com.example.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * AuraFocus Accessibility Service — Full App Blocking Logic.
 *
 * When a monitored app is opened and has exceeded its daily usage limit (isBlocked=true),
 * this service:
 *   1. Immediately navigates the user back to the home screen.
 *   2. Launches MainActivity with a Shield route flag so the user sees the breathing screen.
 *
 * This is the industry-standard approach used by all major screen-time apps.
 */
class AuraAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var database: AppDatabase

    // Track last-seen package to avoid redundant blocking on each frame
    private var lastBlockedPackage: String? = null
    private var lastEventPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        database = AppDatabase.getDatabase(applicationContext)
        Log.d(TAG, "AuraFocus Accessibility Service connected and active.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return

        // Avoid processing our own app or system UI frames
        if (packageName == applicationContext.packageName) return
        if (packageName == "com.android.systemui") return
        if (packageName == lastEventPackage) return // same app, no change

        lastEventPackage = packageName

        serviceScope.launch {
            try {
                val flow = database.auraDao().getFlowByPackage(packageName)
                if (flow != null && flow.isBlocked && flow.isActive) {
                    Log.d(TAG, "BLOCKED: $packageName has exceeded its limit. Intercepting.")
                    lastBlockedPackage = packageName
                    triggerShieldIntervention(packageName, flow.appName)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking block status for $packageName", e)
            }
        }
    }

    /**
     * Pushes user back to home screen immediately, then routes to AuraFocus Shield screen.
     */
    private fun triggerShieldIntervention(packageName: String, appName: String) {
        // Action 1: Immediately go back to home screen
        performGlobalAction(GLOBAL_ACTION_HOME)

        // Small delay to let home screen settle before launching Shield
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            // Action 2: Launch AuraFocus with Shield intent
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_NAVIGATE_TO_SHIELD, true)
                putExtra(MainActivity.EXTRA_BLOCKED_APP_NAME, appName)
                putExtra(MainActivity.EXTRA_BLOCKED_PACKAGE, packageName)
            }
            applicationContext.startActivity(intent)
        }, 300)
    }

    override fun onInterrupt() {
        Log.d(TAG, "AuraFocus Accessibility Service interrupted.")
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "AuraAccessibilityService"
    }
}
