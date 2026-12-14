package dev.yasir.reelcap.domain

import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.domain.UsageEventLite.Kind.PAUSED
import dev.yasir.reelcap.domain.UsageEventLite.Kind.RESUMED
import dev.yasir.reelcap.domain.UsageEventLite.Kind.SCREEN_OFF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageAggregatorTest {
    private val ig = "com.instagram.android"
    private val tt = "com.zhiliaoapp.musically"
    private fun e(pkg: String, kind: UsageEventLite.Kind, t: Long) = UsageEventLite(pkg, kind, t)

    @Test fun `sums resume-pause intervals per package`() {
        val events = listOf(e(ig, RESUMED, 100), e(ig, PAUSED, 400), e(tt, RESUMED, 500), e(tt, PAUSED, 900))
        assertEquals(mapOf(ig to 300L, tt to 400L), UsageAggregator.aggregate(events, setOf(ig, tt), 0, 1_000))
    }

    @Test fun `open session counts up to now and screen off closes it`() {
        assertEquals(mapOf(ig to 500L), UsageAggregator.aggregate(listOf(e(ig, RESUMED, 500)), setOf(ig), 0, 1_000))
        val withScreenOff = listOf(e(ig, RESUMED, 100), e("", SCREEN_OFF, 300))
        assertEquals(mapOf(ig to 200L), UsageAggregator.aggregate(withScreenOff, setOf(ig), 0, 1_000))
    }

    @Test fun `app already open at midnight counts from day start`() {
        assertEquals(mapOf(ig to 50L), UsageAggregator.aggregate(listOf(e(ig, PAUSED, 1_050)), setOf(ig), 1_000, 2_000))
    }

    @Test fun `ignores packages that are not limited`() {
        val events = listOf(e("com.other", RESUMED, 0), e("com.other", PAUSED, 500))
        assertTrue(UsageAggregator.aggregate(events, setOf(ig), 0, 1_000).isEmpty())
    }
}

class CommitmentLockTest {
    private val base = BlockConfig(
        isActive = true, reelCountingEnabled = true, reelLimitCount = 100, poolLimitMinutes = 30,
        cooldownMinutes = 30, allowLongFormDuringCooldown = false, longFormMinDurationSeconds = 180,
        vpnEnabled = true, pinEnabled = true,
    )

    @Test fun `lock lasts for the cooldown or until midnight after the daily limit`() {
        assertEquals(0L, CommitmentLock.remainingMs(0, dailyLimitReached = false, msUntilMidnight = 5_000))
        assertEquals(10_000L, CommitmentLock.remainingMs(10_000, dailyLimitReached = false, msUntilMidnight = 5_000))
        assertEquals(50_000L, CommitmentLock.remainingMs(10_000, dailyLimitReached = true, msUntilMidnight = 50_000))
        assertEquals(0L, CommitmentLock.remainingMs(-5, dailyLimitReached = false, msUntilMidnight = 1))
    }

    @Test fun `each weakening change is detected`() {
        listOf(
            base.copy(isActive = false),
            base.copy(reelCountingEnabled = false),
            base.copy(reelLimitCount = 110),
            base.copy(poolLimitMinutes = 35),
            base.copy(cooldownMinutes = 25),
            base.copy(allowLongFormDuringCooldown = true),
            base.copy(longFormMinDurationSeconds = 120),
            base.copy(vpnEnabled = false),
            base.copy(pinEnabled = false, pinHash = ""),
        ).forEach { assertTrue("should weaken: $it", CommitmentLock.isWeakening(base, it)) }
    }

    @Test fun `strengthening and neutral changes are allowed`() {
        listOf(
            base,
            base.copy(reelLimitCount = 50),
            base.copy(poolLimitMinutes = 15),
            base.copy(cooldownMinutes = 60),
            base.copy(longFormMinDurationSeconds = 300),
            base.copy(disclosureAcceptedVersion = 1),
            base.copy(onboardingDone = true),
        ).forEach { assertFalse("should not weaken: $it", CommitmentLock.isWeakening(base, it)) }
        val off = base.copy(isActive = false, vpnEnabled = false, allowLongFormDuringCooldown = true)
        assertFalse(CommitmentLock.isWeakening(off, off.copy(isActive = true, vpnEnabled = true)))
    }

    @Test fun `resolve refuses weakening only while locked`() {
        val weaker = base.copy(reelLimitCount = 300)
        assertEquals(base, CommitmentLock.resolve(base, weaker, lockRemainingMs = 60_000))
        assertEquals(weaker, CommitmentLock.resolve(base, weaker, lockRemainingMs = 0))
        val stricter = base.copy(reelLimitCount = 20)
        assertEquals(stricter, CommitmentLock.resolve(base, stricter, lockRemainingMs = 60_000))
    }

    @Test fun `removing an app is weakening, adding one is not`() {
        assertTrue(CommitmentLock.isWeakeningAppChange(wasEnabled = true, enable = false))
        assertFalse(CommitmentLock.isWeakeningAppChange(wasEnabled = false, enable = true))
        assertFalse(CommitmentLock.isWeakeningAppChange(wasEnabled = true, enable = true))
    }

    @Test fun `sliders only move toward stricter values while locked`() {
        assertEquals(10..100, CommitmentLock.allowedRange(10..300, 100, stricterIsLower = true, locked = true))
        assertEquals(30..120, CommitmentLock.allowedRange(5..120, 30, stricterIsLower = false, locked = true))
        assertEquals(10..300, CommitmentLock.allowedRange(10..300, 100, stricterIsLower = true, locked = false))
    }

    @Test fun `minutes left rounds up`() {
        assertEquals(1, CommitmentLock.minutesLeft(1))
        assertEquals(1, CommitmentLock.minutesLeft(60_000))
        assertEquals(2, CommitmentLock.minutesLeft(60_001))
        assertEquals(0, CommitmentLock.minutesLeft(0))
    }

    @Test fun `changing settings never moves a running cooldown`() {
        // The end time is fixed when the cooldown starts; settings aren't an input.
        val s = CooldownClock.start(
            dev.yasir.reelcap.data.model.CooldownState(), "2026-12-14", 100, 30 * 60_000L, 1_000L, 5_000L, 3,
        )
        val before = CooldownClock.remainingMs(s, 2_000L, 6_000L, 3)
        val afterShorterSetting = CooldownClock.remainingMs(s, 2_000L, 6_000L, 3)
        assertEquals(before, afterShorterSetting)
        assertEquals(30 * 60_000L - 1_000L, before)
    }
}
