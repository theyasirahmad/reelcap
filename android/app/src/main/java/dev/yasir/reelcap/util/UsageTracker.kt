package dev.yasir.reelcap.util

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.domain.UsageAggregator
import dev.yasir.reelcap.domain.UsageEventLite
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads today's foreground time from UsageStatsManager (needs Usage access).
 * Nothing polls: callers ask when they need a fresh number.
 */
@Singleton
class UsageTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: LimitsRepository,
) {
    private val usm = context.getSystemService(UsageStatsManager::class.java)

    fun hasAccess(): Boolean = Permissions.hasUsageAccess(context)

    /** Foreground ms per package since local midnight; empty without Usage access. */
    fun todayByPackage(packages: Set<String>): Map<String, Long> {
        if (packages.isEmpty() || !hasAccess()) return emptyMap()
        val now = System.currentTimeMillis()
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val events = runCatching { usm.queryEvents(dayStart, now) }.getOrNull() ?: return emptyMap()

        val list = ArrayList<UsageEventLite>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            val kind = when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventLite.Kind.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventLite.Kind.PAUSED
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventLite.Kind.SCREEN_OFF
                else -> null
            } ?: continue
            list += UsageEventLite(e.packageName ?: "", kind, e.timeStamp)
        }
        return UsageAggregator.aggregate(list, packages, dayStart, now)
    }

    /** Package of the most recently resumed activity in the last minute, if any. */
    fun currentForeground(): String? {
        if (!hasAccess()) return null
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(now - 60_000L, now) }.getOrNull() ?: return null
        var last: String? = null
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) last = e.packageName
        }
        return last
    }

    /** Recomputes today's totals for enabled apps and caches them for the dashboard. */
    suspend fun refreshToday(): Long {
        val enabled = repository.getEnabledApps().map { it.packageName }.toSet()
        val byPkg = todayByPackage(enabled)
        if (byPkg.isNotEmpty() || hasAccess()) repository.replaceTodayUsage(byPkg)
        return byPkg.values.sum()
    }
}
