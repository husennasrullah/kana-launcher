package com.kidslaunch.parent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DeviceLogicTest {

    private val now = Instant.parse("2026-11-04T06:00:00Z")

    @Test
    fun remainingLabelMatchesLauncherWithoutChangingSeconds() {
        val status = ScreenTimeStatus(1203, 60)
        assertEquals(2397L, status.remainingSeconds)
        assertEquals("40 menit", status.remainingLabel)
        assertEquals("40 menit", ScreenTimeStatus(1200, 60).remainingLabel)
        assertEquals("1 menit", ScreenTimeStatus(3599, 60).remainingLabel)
        assertEquals("0 menit", ScreenTimeStatus(3600, 60).remainingLabel)
        assertNull(ScreenTimeStatus(1203, null).remainingLabel)
    }

    @Test
    fun `timeAgo`() {
        assertEquals("Belum pernah terhubung", timeAgo(null, now))
        assertEquals("Baru saja", timeAgo(now.minusSeconds(30), now))
        assertEquals("Baru saja", timeAgo(now.plusSeconds(10), now)) // jam server sedikit lebih maju
        assertEquals("5 menit lalu", timeAgo(now.minusSeconds(5 * 60), now))
        assertEquals("3 jam lalu", timeAgo(now.minusSeconds(3 * 3600), now))
        assertEquals("2 hari lalu", timeAgo(now.minusSeconds(2 * 86_400L), now))
    }

    @Test
    fun `formatDuration`() {
        assertEquals("0 m", formatDuration(0))
        assertEquals("<1 m", formatDuration(20))
        assertEquals("45 m", formatDuration(2700))
        assertEquals("1 j", formatDuration(3600))
        assertEquals("1 j 20 m", formatDuration(4800))
        assertEquals("0 menit", formatDuration(0, longUnits = true))
        assertEquals("<1 menit", formatDuration(20, longUnits = true))
        assertEquals("1 jam 20 menit", formatDuration(4800, longUnits = true))
    }

    @Test
    fun `dayOfWeekIndex memakai WIB dan Minggu = 0`() {
        // 2026-11-04 adalah Rabu → 3
        assertEquals(3, dayOfWeekIndex(Instant.parse("2026-11-04T06:00:00Z")))
        // 2026-11-04 18:00 UTC = 2026-11-05 01:00 WIB → sudah Kamis (4)
        assertEquals(4, dayOfWeekIndex(Instant.parse("2026-11-04T18:00:00Z")))
        // Minggu 2026-11-08
        assertEquals(0, dayOfWeekIndex(Instant.parse("2026-11-08T03:00:00Z")))
        // Sabtu 2026-11-07
        assertEquals(6, dayOfWeekIndex(Instant.parse("2026-11-07T03:00:00Z")))
    }

    @Test
    fun `ScreenTimeStatus dengan batas`() {
        val s = ScreenTimeStatus(usedSeconds = 30 * 60, limitMinutes = 60)
        assertEquals(0.5f, s.fraction, 0.001f)
        assertEquals(30 * 60L, s.remainingSeconds)
        assertFalse(s.exhausted)
    }

    @Test
    fun `ScreenTimeStatus habis dan melebihi batas`() {
        val s = ScreenTimeStatus(usedSeconds = 90 * 60, limitMinutes = 60)
        assertEquals(1f, s.fraction, 0.001f)
        assertEquals(0L, s.remainingSeconds)
        assertTrue(s.exhausted)
    }

    @Test
    fun `ScreenTimeStatus tanpa batas`() {
        val s = ScreenTimeStatus(usedSeconds = 600, limitMinutes = null)
        assertEquals(0f, s.fraction, 0f)
        assertNull(s.remainingSeconds)
        assertFalse(s.exhausted)
    }

    @Test
    fun `countdown pairing`() {
        val exp = now.plusSeconds(125)
        assertEquals(125, remainingSeconds(exp, now))
        assertEquals(0, remainingSeconds(exp, now.plusSeconds(500)))
        assertEquals("02:05", formatCountdown(125))
        assertEquals("00:00", formatCountdown(0))
    }

    @Test
    fun `newlyPaired mendeteksi device baru`() {
        assertNull(newlyPaired(setOf("a"), listOf("a")))
        assertEquals("b", newlyPaired(setOf("a"), listOf("a", "b")))
        assertEquals("a", newlyPaired(emptySet(), listOf("a")))
    }
}
