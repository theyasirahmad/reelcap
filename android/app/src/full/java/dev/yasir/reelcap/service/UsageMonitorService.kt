package dev.yasir.reelcap.service

import android.app.Notification
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import dev.yasir.reelcap.R
import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.flavor.FlavorFeatures
import dev.yasir.reelcap.ui.LockOverlayActivity
import dev.yasir.reelcap.util.Notifications
import dev.yasir.reelcap.util.UsageTracker
import dev.yasir.reelcap.vpn.ReelcapVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * FULL FLAVOR ONLY. Fallback daily-limit monitor for users who don't enable
 * the AccessibilityService. It also stops the DNS filter once the day rolls over.
 *
 * Polls every few seconds while the screen is on and holds no wake lock.
 * When the accessibility engine is connected, this service only manages the VPN.
 */
@AndroidEntryPoint
class UsageMonitorService : Service() {

    @Inject lateinit var repository: LimitsRepository
    @Inject lateinit var usageTracker: UsageTracker

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var config = BlockConfig()
    private var enabled = emptySet<String>()
    private var screenOn = true
    private var lastLockAt = 0L
    private val graceUntil = HashMap<String, Long>()

    private val tick = object : Runnable {
        override fun run() {
            if (screenOn) check()
            handler.postDelayed(this, POLL_MS)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenOn = intent.action != Intent.ACTION_SCREEN_OFF
        }
    }

    override fun onCreate() {
        super.onCreate()
        ServiceCompat.startForeground(
            this, Notifications.ID_MONITOR, buildNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        ContextCompat.registerReceiver(
            this, screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        scope.launch { repository.observeConfig().collect { config = it } }
        scope.launch { repository.observeEnabledApps().collect { apps -> enabled = apps.map { it.packageName }.toSet() } }
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_GRACE) {
            intent.getStringExtra(EXTRA_PKG)?.let {
                graceUntil[it] = SystemClock.elapsedRealtime() + GRACE_MS
            }
        }
        return START_STICKY
    }

    private fun check() {
        if (!config.isActive || enabled.isEmpty() || !usageTracker.hasAccess()) return
        scope.launch {
            val (front, used) = withContext(Dispatchers.IO) {
                usageTracker.currentForeground() to usageTracker.todayByPackage(enabled).values.sum()
            }
            val limitMs = config.poolLimitMinutes * 60_000L

            if (used < limitMs && ReelcapVpnService.isRunning) ReelcapVpnService.stop(this@UsageMonitorService)

            // The accessibility engine owns enforcement whenever it's running.
            if (ReelcapAccessibilityService.connected.value) return@launch
            if (front == null || front !in enabled || used < limitMs) return@launch
            val now = SystemClock.elapsedRealtime()
            if (now < (graceUntil[front] ?: 0L) || now - lastLockAt < LOCK_THROTTLE_MS) return@launch
            if (!FlavorFeatures.canDrawOverlays(this@UsageMonitorService)) return@launch

            lastLockAt = now
            FlavorFeatures.onDailyLimitReached(this@UsageMonitorService, config.vpnEnabled)
            startActivity(
                Intent(this@UsageMonitorService, LockOverlayActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(LockOverlayActivity.EXTRA_PKG, front)
                    .putExtra(LockOverlayActivity.EXTRA_USED_MS, used)
                    .putExtra(LockOverlayActivity.EXTRA_LIMIT_MS, limitMs)
            )
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Notifications.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_monitor_text))
            .setContentIntent(Notifications.openAppIntent(this))
            .setOngoing(true)
            .setSilent(true)
            .build()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(screenReceiver) }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val POLL_MS = 3_000L
        private const val LOCK_THROTTLE_MS = 3_000L
        private const val GRACE_MS = 5 * 60_000L
        const val ACTION_GRACE = "dev.yasir.reelcap.action.GRACE"
        const val EXTRA_PKG = "pkg"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, UsageMonitorService::class.java))
        }

        fun grace(context: Context, pkg: String) {
            context.startService(
                Intent(context, UsageMonitorService::class.java).setAction(ACTION_GRACE).putExtra(EXTRA_PKG, pkg)
            )
        }
    }
}
