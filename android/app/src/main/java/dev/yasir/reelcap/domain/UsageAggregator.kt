package dev.yasir.reelcap.domain

/** Minimal, Android-free view of a UsageEvents.Event. */
data class UsageEventLite(val packageName: String, val kind: Kind, val timestampMs: Long) {
    enum class Kind { RESUMED, PAUSED, SCREEN_OFF }
}

/**
 * Turns a day's usage events into foreground time per package — the same
 * signal Digital Wellbeing uses, so totals match what the user sees there.
 *
 * Rules:
 *  - RESUMED opens an interval for that package (ignored if already open).
 *  - PAUSED closes it. A PAUSED with no earlier event for the package means
 *    the app was already open at [dayStartMs], so the interval starts there.
 *  - SCREEN_OFF closes every open interval.
 *  - Intervals still open at [nowMs] are counted up to [nowMs].
 */
object UsageAggregator {

    fun aggregate(
        events: List<UsageEventLite>,
        packages: Set<String>,
        dayStartMs: Long,
        nowMs: Long,
    ): Map<String, Long> {
        val open = HashMap<String, Long>()
        val seen = HashSet<String>()
        val totals = HashMap<String, Long>()

        fun close(pkg: String, at: Long) {
            val start = open.remove(pkg) ?: return
            val clampedStart = start.coerceAtLeast(dayStartMs)
            val clampedEnd = at.coerceAtMost(nowMs)
            if (clampedEnd > clampedStart) {
                totals[pkg] = (totals[pkg] ?: 0L) + (clampedEnd - clampedStart)
            }
        }

        for (e in events.sortedBy { it.timestampMs }) {
            when (e.kind) {
                UsageEventLite.Kind.SCREEN_OFF -> open.keys.toList().forEach { close(it, e.timestampMs) }
                UsageEventLite.Kind.RESUMED -> {
                    if (e.packageName !in packages) continue
                    seen += e.packageName
                    open.putIfAbsent(e.packageName, e.timestampMs)
                }
                UsageEventLite.Kind.PAUSED -> {
                    if (e.packageName !in packages) continue
                    if (e.packageName !in seen && e.packageName !in open) {
                        open[e.packageName] = dayStartMs
                    }
                    seen += e.packageName
                    close(e.packageName, e.timestampMs)
                }
            }
        }
        open.keys.toList().forEach { close(it, nowMs) }
        return totals
    }
}
