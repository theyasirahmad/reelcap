package dev.yasir.focusguard.data.db

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.yasir.focusguard.data.model.ReelConfig
import dev.yasir.focusguard.util.DateUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReelRepository @Inject constructor(
    private val reelSessionDao: ReelSessionDao,
    private val blockConfigDao: BlockConfigDao,
    @ApplicationContext private val context: Context
) {

    // ── Reel counting ─────────────────────────────────────────────────────────

    /**
     * Atomically increment the reel count for a given package + day.
     * Returns the new count after incrementing.
     */
    suspend fun incrementReelCount(packageName: String, dateKey: String): Int {
        val now = System.currentTimeMillis()
        // Ensure row exists (upsert pattern)
        reelSessionDao.insertIfAbsent(
            ReelSession(dateKey = dateKey, appPackage = packageName, updatedAt = now)
        )
        reelSessionDao.incrementReelCount(dateKey, packageName, now)
        return reelSessionDao.getSession(dateKey, packageName)?.reelCount ?: 0
    }

    /**
     * Total reels across all apps for a given day (pool mode).
     */
    suspend fun getTotalReelCountToday(dateKey: String): Int {
        return reelSessionDao.getTotalReelCount(dateKey) ?: 0
    }

    /**
     * Flow of total reel count — used to update the dashboard in real time.
     */
    fun observeTotalReelCount(dateKey: String): Flow<Int> {
        return reelSessionDao.observeTotalReelCount(dateKey).map { it ?: 0 }
    }

    // ── Cooldown management ───────────────────────────────────────────────────

    suspend fun setCooldown(packageName: String, dateKey: String, cooldownUntilElapsed: Long) {
        reelSessionDao.setCooldown(dateKey, packageName, cooldownUntilElapsed)
    }

    /**
     * Set cooldown on ALL reel-supported apps (used in pool mode).
     */
    suspend fun setGlobalReelCooldown(dateKey: String, cooldownUntilElapsed: Long) {
        reelSessionDao.setGlobalCooldown(dateKey, cooldownUntilElapsed)
    }

    /**
     * Returns true if any reel session for today is still in cooldown.
     */
    suspend fun isCooldownActive(): Boolean {
        val dateKey = DateUtil.todayKey()
        val until = reelSessionDao.getActiveCooldownUntil(dateKey) ?: return false
        return SystemClock.elapsedRealtime() < until
    }

    /**
     * Returns remaining cooldown in milliseconds, or 0 if not in cooldown.
     */
    suspend fun getCooldownRemainingMs(): Long {
        val dateKey = DateUtil.todayKey()
        val until = reelSessionDao.getActiveCooldownUntil(dateKey) ?: return 0L
        val remaining = until - SystemClock.elapsedRealtime()
        return if (remaining > 0L) remaining else 0L
    }

    /**
     * Flow of remaining cooldown ms — drives the countdown timer on the dashboard.
     */
    fun observeCooldownUntil(dateKey: String): Flow<Long?> {
        return reelSessionDao.observeCooldownUntil(dateKey)
    }

    // ── Config ────────────────────────────────────────────────────────────────

    suspend fun getReelConfig(): ReelConfig {
        val blockConfig = blockConfigDao.get()
        return ReelConfig(
            reelCountingEnabled = true,
            reelLimitPerDay = blockConfig.reelLimitCount,
            cooldownMinutes = blockConfig.cooldownMinutes,
            poolReelCounting = blockConfig.poolMode,
            allowLongFormDuringCooldown = blockConfig.allowLongFormDuringCooldown,
            longFormThresholdSeconds = blockConfig.longFormMinDurationSeconds,
            notifyAt = (blockConfig.reelLimitCount * 0.8).toInt()
        )
    }

    // ── Notifications ─────────────────────────────────────────────────────────

    fun sendReelWarningNotification(currentCount: Int, limit: Int) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reel Counter",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Warnings when you're approaching your reel limit"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Reel limit approaching")
            .setContentText("You've watched $currentCount of $limit reels today.")
            .setSubText("FocusGuard")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIF_ID_WARNING, notification)
    }

    fun sendCooldownStartedNotification(cooldownMinutes: Int) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reel Counter",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Cooldown alerts"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Reel cooldown started ⏱")
            .setContentText("Feed & reels are paused for $cooldownMinutes minutes. Long-form content is still available.")
            .setSubText("FocusGuard")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIF_ID_COOLDOWN, notification)
    }

    companion object {
        private const val CHANNEL_ID = "focusguard_reel_counter"
        private const val NOTIF_ID_WARNING = 1001
        private const val NOTIF_ID_COOLDOWN = 1002
    }
}
