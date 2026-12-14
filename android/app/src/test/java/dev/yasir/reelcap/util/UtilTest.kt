package dev.yasir.reelcap.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class DateUtilTest {
    private fun clock(iso: String, zone: String) = Clock.fixed(Instant.parse(iso), ZoneId.of(zone))

    @Test fun `today key uses the device time zone`() {
        // 20:30 UTC on 14 Dec is already 15 Dec in Karachi (UTC+5).
        assertEquals("2026-12-14", DateUtil.todayKey(clock("2026-12-14T20:30:00Z", "UTC")))
        assertEquals("2026-12-15", DateUtil.todayKey(clock("2026-12-14T20:30:00Z", "Asia/Karachi")))
    }

    @Test fun `days ago crosses month and year boundaries`() {
        val c = clock("2027-01-02T10:00:00Z", "UTC")
        assertEquals("2026-12-31", DateUtil.daysAgoKey(2, c))
        assertEquals("2026-12-03", DateUtil.daysAgoKey(30, c))
    }

    @Test fun `keys sort chronologically as strings`() {
        assertTrue("2026-12-09" < "2026-12-10")
    }

    @Test fun `formatting`() {
        assertEquals("1h 5m", DateUtil.formatMillisShort(65 * 60_000L))
        assertEquals("0m", DateUtil.formatMillisShort(-5))
        assertEquals("12:05", DateUtil.formatCountdown(12 * 60_000L + 5_000L))
        assertEquals("0:01", DateUtil.formatCountdown(1))
        assertEquals("1:00:00", DateUtil.formatCountdown(3_600_000L))
    }
}

class PinHasherTest {
    @Test fun `hash verifies and is salted`() {
        val a = PinHasher.hash("1234")
        val b = PinHasher.hash("1234")
        assertNotEquals(a, b)
        assertTrue(PinHasher.verify("1234", a))
        assertFalse(PinHasher.verify("1235", a))
    }

    @Test fun `malformed stored values never verify`() {
        assertFalse(PinHasher.verify("1234", ""))
        assertFalse(PinHasher.verify("1234", "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4"))
        assertFalse(PinHasher.verify("1234", "pbkdf2:!!:??"))
    }
}
