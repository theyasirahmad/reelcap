package dev.yasir.reelcap.domain

import dev.yasir.reelcap.data.model.BlockConfig

/**
 * Commitment lock: while a reel cooldown runs, or after the daily limit is
 * reached (until midnight), any setting change that weakens limits is refused.
 * Strengthening is always allowed.
 *
 * The rules are enforced in the data layer (CommitmentGuard), not just the UI.
 * The PIN doesn't bypass them, and nothing in the app ends a running cooldown
 * early: its end time is stored when it starts and no setting changes it.
 */
object CommitmentLock {

    /** How long weakening changes stay blocked, in ms; 0 means unlocked. */
    fun remainingMs(cooldownRemainingMs: Long, dailyLimitReached: Boolean, msUntilMidnight: Long): Long =
        maxOf(cooldownRemainingMs.coerceAtLeast(0L), if (dailyLimitReached) msUntilMidnight.coerceAtLeast(0L) else 0L)

    fun isWeakening(old: BlockConfig, new: BlockConfig): Boolean =
        (old.isActive && !new.isActive) ||
            (old.reelCountingEnabled && !new.reelCountingEnabled) ||
            new.reelLimitCount > old.reelLimitCount ||
            new.poolLimitMinutes > old.poolLimitMinutes ||
            new.cooldownMinutes < old.cooldownMinutes ||
            (!old.allowLongFormDuringCooldown && new.allowLongFormDuringCooldown) ||
            new.longFormMinDurationSeconds < old.longFormMinDurationSeconds ||
            (old.vpnEnabled && !new.vpnEnabled) ||
            (old.pinEnabled && !new.pinEnabled)

    /** Removing an app from the limited list weakens limits; adding one doesn't. */
    fun isWeakeningAppChange(wasEnabled: Boolean, enable: Boolean): Boolean = wasEnabled && !enable

    /** Applies [new] unless it weakens limits while locked; returns the config to store. */
    fun resolve(old: BlockConfig, new: BlockConfig, lockRemainingMs: Long): BlockConfig =
        if (lockRemainingMs > 0 && isWeakening(old, new)) old else new

    /** Range a slider may move within: only toward stricter values while locked. */
    fun allowedRange(full: IntRange, current: Int, stricterIsLower: Boolean, locked: Boolean): IntRange {
        if (!locked) return full
        val c = current.coerceIn(full.first, full.last)
        return if (stricterIsLower) full.first..c else c..full.last
    }

    /** Whole minutes for "Available again in N min", rounded up. */
    fun minutesLeft(lockRemainingMs: Long): Int = ((lockRemainingMs + 59_999) / 60_000).toInt()
}
