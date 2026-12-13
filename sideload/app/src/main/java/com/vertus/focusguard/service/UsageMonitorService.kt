package com.vertus.focusguard.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.app.usage.UsageStatsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.vertus.focusguard.R
import com.vertus.focusguard.data.db.FocusRepository
import com.vertus.focusguard.data.model.BlockConfig
import com.vertus.focusguard.ui.screens.LockOverlayActivity
import com.vertus.focusguard.vpn.FocusVpnService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class UsageMonitorService : Service() {

    @Inject lateinit var repository: FocusRepository

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var usageStatsManager: UsageStatsManager

    // State
    private var blockedPackages   = setOf<String>()
    private var config            = BlockConfig()
    private var isLocked          = false
    private var lastForegroundPkg = ""
    private var lastPollEpoch     = SystemClock.elapsedRealtime()

    companion object {
        private const val TAG             = "UsageMonitor"
        private const val POLL_MS         = 900L
        private const val CHANNEL_ID      = "focusguard_monitor"
        private const val NOTIF_ID        = 1001
        const val ACTION_START            = "START"
        const val ACTION_STOP             = "STOP"
        const val ACTION_UNLOCK_TEMP      = "UNLOCK_TEMP"
        const val EXTRA_UNLOCK_PKG        = "pkg"

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    // Packages temporarily unlocked (grace period)
    private val tempUnlocked = mutableMapOf<String, Long>() // pkg -> unlock-until epoch ms

    private val pollRunnable = object : Runnable {
        override fun run() {
            checkForeground()
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusGuard:Monitor")

        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification("Monitoring started…"))

        // Observe config and blocked apps reactively
        serviceScope.launch {
            repository.observeConfig().collect { cfg ->
                config = cfg
                // Sync VPN state
                if (cfg.vpnEnabled && isLocked) {
                    FocusVpnService.start(this@UsageMonitorService)
                }
            }
        }
        serviceScope.launch {
            repository.observeEnabledApps().collect { apps ->
                blockedPackages = apps.map { it.packageName }.toSet()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (!wakeLock.isHeld) wakeLock.acquire(10 * 60 * 1000L) // 10 min rolling
                handler.post(pollRunnable)
                Log.d(TAG, "Monitor started")
            }
            ACTION_STOP -> {
                handler.removeCallbacks(pollRunnable)
                if (wakeLock.isHeld) wakeLock.release()
                stopSelf()
            }
            ACTION_UNLOCK_TEMP -> {
                val pkg = intent.getStringExtra(EXTRA_UNLOCK_PKG) ?: return START_STICKY
                tempUnlocked[pkg] = System.currentTimeMillis() + 5 * 60_000L // 5 min grace
                isLocked = false
                FocusVpnService.stop(this)
                Log.d(TAG, "Temp unlock granted for $pkg")
            }
        }
        return START_STICKY
    }

    private fun checkForeground() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val deltaSinceLastPoll = nowElapsed - lastPollEpoch
        lastPollEpoch = nowElapsed

        val foreground = getForegroundPackage() ?: return

        // Skip our own app
        if (foreground == packageName) return

        // Not a blocked app — nothing to do
        if (foreground !in blockedPackages) {
            lastForegroundPkg = foreground
            return
        }

        val now = System.currentTimeMillis()

        // Check temp unlock
        val unlockUntil = tempUnlocked[foreground] ?: 0L
        if (now < unlockUntil) {
            // Within grace period — track usage but don't block
            serviceScope.launch { repository.incrementUsage(foreground, deltaSinceLastPoll) }
            lastForegroundPkg = foreground
            return
        }

        // Accumulate usage
        if (foreground == lastForegroundPkg) {
            serviceScope.launch {
                repository.incrementUsage(foreground, deltaSinceLastPoll)

                // Check if limit exceeded
                val totalUsed = repository.observeTotalUsedTodayMillis().first()
                val limitMs   = config.poolLimitMinutes * 60_000L

                if (totalUsed >= limitMs && !isLocked) {
                    isLocked = true
                    triggerLock(foreground)
                }
            }
        }

        lastForegroundPkg = foreground
    }

    private fun triggerLock(blockedPkg: String) {
        Log.d(TAG, "LIMIT EXCEEDED — locking $blockedPkg")

        // Start VPN DNS blocking
        if (config.vpnEnabled) {
            FocusVpnService.start(this)
        }

        // Show overlay lock screen
        val lockIntent = Intent(this, LockOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(LockOverlayActivity.EXTRA_BLOCKED_PKG, blockedPkg)
        }
        startActivity(lockIntent)

        // Update notification
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification("🔒 Limit reached — apps blocked"))
    }

    private fun getForegroundPackage(): String? {
        val end   = System.currentTimeMillis()
        val begin = end - 2000L
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, begin, end
        )
        return stats?.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "FocusGuard Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitors app usage to enforce focus limits"
            setShowBadge(false)
        }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FocusGuard")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        handler.removeCallbacks(pollRunnable)
        if (::wakeLock.isInitialized && wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
