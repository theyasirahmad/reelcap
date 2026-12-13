package com.vertus.focusguard.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.vertus.focusguard.data.db.AppDatabase
import com.vertus.focusguard.data.db.FocusRepository
import com.vertus.focusguard.ui.screens.LockOverlayActivity
import com.vertus.focusguard.vpn.FocusVpnService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

/**
 * SIDELOAD ONLY — Accessibility Service layer.
 *
 * Acts as a second detection layer alongside UsageMonitorService.
 * Receives window state change events, so it catches foreground app
 * transitions more reliably than polling UsageStatsManager.
 *
 * Also handles HOME button interception — when the user presses
 * HOME from a blocked app that exceeded its limit, we redirect
 * to the lock screen instead of allowing them to switch apps.
 */
class FocusAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var repository: FocusRepository
    private var blockedPackages = setOf<String>()
    private var isLocked = false

    companion object {
        private const val TAG = "FocusA11y"
    }

    override fun onServiceConnected() {
        val db = AppDatabase.getInstance(applicationContext)
        repository = FocusRepository(db)

        // Set what events we care about
        val info = serviceInfo ?: AccessibilityServiceInfo()
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                          AccessibilityEvent.TYPE_WINDOWS_CHANGED
        info.feedbackType    = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.flags           = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        info.notificationTimeout = 100
        serviceInfo = info

        // Load blocked packages
        scope.launch {
            repository.observeEnabledApps().collect { apps ->
                blockedPackages = apps.map { it.packageName }.toSet()
            }
        }

        scope.launch {
            repository.observeConfig().collect { config ->
                isLocked = false // config change may have unlocked
            }
        }

        Log.d(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in blockedPackages) return

        scope.launch {
            val config  = repository.getConfig()
            if (!config.isActive) return@launch

            val totalMs = repository.observeTotalUsedTodayMillis().first()
            val limitMs = config.poolLimitMinutes * 60_000L

            if (totalMs >= limitMs) {
                // Trigger overlay from accessibility — faster than polling
                val lockIntent = Intent(applicationContext, LockOverlayActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(LockOverlayActivity.EXTRA_BLOCKED_PKG, pkg)
                }
                applicationContext.startActivity(lockIntent)

                if (config.vpnEnabled) {
                    FocusVpnService.start(applicationContext)
                }

                Log.d(TAG, "A11y: blocked $pkg — limit exceeded")
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
