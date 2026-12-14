package dev.yasir.reelcap.domain

import dev.yasir.reelcap.data.model.CooldownState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CooldownClockTest {

    private val thirtyMin = 30 * 60_000L

    private fun started(elapsed: Long = 1_000_000L, wall: Long = 1_700_000_000_000L, boot: Int = 7) =
        CooldownClock.start(CooldownState(), "2026-12-14", 100, thirtyMin, elapsed, wall, boot)

    @Test fun `remaining counts down with elapsedRealtime on the same boot`() {
        val s = started()
        assertEquals(thirtyMin, CooldownClock.remainingMs(s, 1_000_000L, 1_700_000_000_000L, 7))
        assertEquals(thirtyMin - 60_000L, CooldownClock.remainingMs(s, 1_060_000L, 1_700_000_000_000L, 7))
    }

    @Test fun `moving the wall clock forward does not shorten a cooldown on the same boot`() {
        val s = started()
        val tenHoursLater = 1_700_000_000_000L + 10 * 3_600_000L
        assertEquals(thirtyMin - 1_000L, CooldownClock.remainingMs(s, 1_001_000L, tenHoursLater, 7))
        assertTrue(CooldownClock.isActive(s, 1_001_000L, tenHoursLater, 7))
    }

    @Test fun `after a reboot falls back to the wall clock end`() {
        val s = started()
        // elapsedRealtime restarted near zero; boot count changed.
        val remaining = CooldownClock.remainingMs(s, 5_000L, 1_700_000_000_000L + 10 * 60_000L, 8)
        assertEquals(thirtyMin - 10 * 60_000L, remaining)
    }

    @Test fun `unknown boot count falls back to the wall clock`() {
        val s = started(boot = -1)
        assertEquals(thirtyMin, CooldownClock.remainingMs(s, 999_999_999L, 1_700_000_000_000L, -1))
    }

    @Test fun `expired cooldown is never negative`() {
        val s = started()
        assertEquals(0L, CooldownClock.remainingMs(s, 1_000_000L + thirtyMin + 5_000L, 0L, 7))
        assertFalse(CooldownClock.isActive(s, 1_000_000L + thirtyMin, 0L, 7))
    }

    @Test fun `default state is inactive`() {
        assertFalse(CooldownClock.isActive(CooldownState(), 123L, 456L, 1))
    }

    @Test fun `start records the reel baseline and day`() {
        val s = started()
        assertEquals(100, s.reelsAtLastCooldown)
        assertEquals("2026-12-14", s.dateKey)
        assertEquals(7, s.bootCount)
    }
}

class ReelPolicyTest {

    @Test fun `since-last-cooldown uses today's baseline only`() {
        val state = CooldownState(dateKey = "2026-12-14", reelsAtLastCooldown = 100)
        assertEquals(20, ReelPolicy.reelsSinceLastCooldown(120, state, "2026-12-14"))
        assertEquals(120, ReelPolicy.reelsSinceLastCooldown(120, state, "2026-12-15"))
        assertEquals(0, ReelPolicy.reelsSinceLastCooldown(50, state, "2026-12-14"))
    }

    @Test fun `cooldown starts at the limit and not while one is active`() {
        assertFalse(ReelPolicy.shouldStartCooldown(99, 100, cooldownActive = false))
        assertTrue(ReelPolicy.shouldStartCooldown(100, 100, cooldownActive = false))
        assertTrue(ReelPolicy.shouldStartCooldown(130, 100, cooldownActive = false))
        assertFalse(ReelPolicy.shouldStartCooldown(130, 100, cooldownActive = true))
        assertFalse(ReelPolicy.shouldStartCooldown(5, 0, cooldownActive = false))
    }

    @Test fun `warning fires once when crossing 80 percent`() {
        assertEquals(80, ReelPolicy.warnAt(100))
        assertFalse(ReelPolicy.shouldWarn(78, 79, 100))
        assertTrue(ReelPolicy.shouldWarn(79, 80, 100))
        assertTrue(ReelPolicy.shouldWarn(78, 81, 100)) // index jump
        assertFalse(ReelPolicy.shouldWarn(80, 81, 100))
        assertFalse(ReelPolicy.shouldWarn(99, 100, 100)) // limit itself is the cooldown, not a warning
        assertFalse(ReelPolicy.shouldWarn(0, 3, 4))
    }
}

class ReelDebouncerTest {

    @Test fun `collapses a burst of scroll events into one count per package`() {
        val d = ReelDebouncer(600)
        assertTrue(d.shouldCount("tiktok", 1_000))
        assertFalse(d.shouldCount("tiktok", 1_200))
        assertFalse(d.shouldCount("tiktok", 1_599))
        assertTrue(d.shouldCount("tiktok", 1_600))
    }

    @Test fun `packages are independent`() {
        val d = ReelDebouncer(600)
        assertTrue(d.shouldCount("a", 1_000))
        assertTrue(d.shouldCount("b", 1_001))
    }

    @Test fun `clock going backwards does not block counting forever`() {
        val d = ReelDebouncer(600)
        assertTrue(d.shouldCount("a", 10_000))
        assertTrue(d.shouldCount("a", 5_000))
    }
}
