package dev.yasir.reelcap.util

import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object DateUtil {
    private val FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    /** Day key in the device's current time zone, e.g. "2026-12-14". */
    fun todayKey(clock: Clock = Clock.systemDefaultZone()): String = LocalDate.now(clock).format(FMT)

    fun daysAgoKey(days: Long, clock: Clock = Clock.systemDefaultZone()): String =
        LocalDate.now(clock).minusDays(days).format(FMT)

    /** "1h 05m", "12m 30s", "45s". */
    fun formatMillis(millis: Long): String {
        val totalSeconds = millis.coerceAtLeast(0L) / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            hours > 0 -> "%dh %02dm".format(hours, minutes)
            minutes > 0 -> "%dm %02ds".format(minutes, seconds)
            else -> "${seconds}s"
        }
    }

    /** "1h 5m" or "12m". */
    fun formatMillisShort(millis: Long): String {
        val totalMinutes = millis.coerceAtLeast(0L) / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "%dh %dm".format(hours, minutes) else "%dm".format(minutes)
    }

    /** "12:05" style countdown. */
    fun formatCountdown(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999) / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
        else "%d:%02d".format(minutes, seconds)
    }
}
