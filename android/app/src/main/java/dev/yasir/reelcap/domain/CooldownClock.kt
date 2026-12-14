package dev.yasir.reelcap.domain

import dev.yasir.reelcap.data.model.CooldownState

/**
 * Cooldown timing that survives wall-clock changes and reboots.
 *
 *  - Normal case (same boot): compare against `elapsedRealtime`, which the user
 *    cannot change from Settings.
 *  - After a reboot `elapsedRealtime` restarts from zero, so the stored value
 *    is meaningless; fall back to the stored wall-clock end. Moving the clock
 *    forward can end a cooldown early only across a reboot. That's an accepted
 *    trade-off, since nothing in the app requires root.
 */
object CooldownClock {

    fun start(
        state: CooldownState,
        dateKey: String,
        totalReelsToday: Int,
        durationMs: Long,
        nowElapsed: Long,
        nowWall: Long,
        bootCount: Int,
    ): CooldownState = state.copy(
        dateKey = dateKey,
        reelsAtLastCooldown = totalReelsToday,
        untilElapsedRealtime = nowElapsed + durationMs,
        untilWallClock = nowWall + durationMs,
        bootCount = bootCount,
    )

    /** Remaining cooldown in ms, never negative. */
    fun remainingMs(
        state: CooldownState,
        nowElapsed: Long,
        nowWall: Long,
        bootCount: Int,
    ): Long {
        if (state.untilElapsedRealtime <= 0L && state.untilWallClock <= 0L) return 0L
        val sameBoot = state.bootCount >= 0 && bootCount >= 0 && state.bootCount == bootCount
        val remaining = if (sameBoot) {
            state.untilElapsedRealtime - nowElapsed
        } else {
            state.untilWallClock - nowWall
        }
        return remaining.coerceAtLeast(0L)
    }

    fun isActive(state: CooldownState, nowElapsed: Long, nowWall: Long, bootCount: Int): Boolean =
        remainingMs(state, nowElapsed, nowWall, bootCount) > 0L
}

/** When to warn and when to start a cooldown. */
object ReelPolicy {

    /** Reels counted since the last cooldown started today. */
    fun reelsSinceLastCooldown(totalToday: Int, state: CooldownState, todayKey: String): Int {
        val baseline = if (state.dateKey == todayKey) state.reelsAtLastCooldown else 0
        return (totalToday - baseline).coerceAtLeast(0)
    }

    fun shouldStartCooldown(sinceLast: Int, limit: Int, cooldownActive: Boolean): Boolean =
        !cooldownActive && limit > 0 && sinceLast >= limit

    /** Warn once, when the count crosses 80 % of the limit. */
    fun shouldWarn(before: Int, after: Int, limit: Int): Boolean {
        if (limit < 5) return false
        val at = warnAt(limit)
        return before < at && after >= at && after < limit
    }

    fun warnAt(limit: Int): Int = (limit * 0.8).toInt()
}

/**
 * Collapses the burst of scroll events produced by one swipe into one count.
 * Not thread-safe; call it from the accessibility service's main thread.
 */
class ReelDebouncer(private val windowMs: Long = DEFAULT_WINDOW_MS) {
    private val lastCounted = HashMap<String, Long>()

    fun shouldCount(packageName: String, nowMs: Long): Boolean {
        val last = lastCounted[packageName]
        if (last != null && nowMs - last in 0 until windowMs) return false
        lastCounted[packageName] = nowMs
        return true
    }

    fun reset() = lastCounted.clear()

    companion object {
        const val DEFAULT_WINDOW_MS = 600L
    }
}
