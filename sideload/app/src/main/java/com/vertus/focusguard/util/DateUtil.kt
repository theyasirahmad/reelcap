package com.vertus.focusguard.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object DateUtil {
    private val FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun todayKey(): String = LocalDate.now().format(FMT)

    fun daysAgoKey(days: Long): String = LocalDate.now().minusDays(days).format(FMT)

    fun formatMillis(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours   = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            hours > 0   -> "%dh %02dm".format(hours, minutes)
            minutes > 0 -> "%dm %02ds".format(minutes, seconds)
            else        -> "${seconds}s"
        }
    }

    fun formatMillisShort(millis: Long): String {
        val totalMinutes = millis / 60_000
        val hours   = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "%dh %dm".format(hours, minutes) else "%dm".format(minutes)
    }
}
