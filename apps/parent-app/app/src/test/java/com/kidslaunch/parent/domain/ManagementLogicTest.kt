package com.kidslaunch.parent.domain

import com.kidslaunch.shared.SubscriptionTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagementLogicTest {

    @Test
    fun `package name valid dan tidak valid`() {
        assertNull(packageNameError("com.google.android.youtube"))
        assertNull(packageNameError("  com.roblox.client "))
        assertNotNull(packageNameError(""))
        assertNotNull(packageNameError("youtube"))
        assertNotNull(packageNameError("1com.app"))
        assertNotNull(packageNameError("com..app"))
        assertNotNull(packageNameError("com.app name"))
    }

    @Test
    fun `batas free 5 app hanya untuk tier FREE`() {
        assertFalse(isAtAppLimit(SubscriptionTier.FREE, 4))
        assertTrue(isAtAppLimit(SubscriptionTier.FREE, 5))
        assertFalse(isAtAppLimit(SubscriptionTier.PREMIUM, 50))
        assertFalse(isAtAppLimit(SubscriptionTier.FAMILY, 50))
        assertFalse(isAtAppLimit(null, 99))
    }

    @Test
    fun `saran menyembunyikan yang sudah ada dan memfilter`() {
        val all = listOf(InstalledApp("com.a.one", "Satu"), InstalledApp("com.b.two", "Dua"))
        assertEquals(listOf("com.b.two"), availableInstalledApps(all, setOf("com.a.one"), "").map { it.packageName })
        assertEquals(listOf("com.a.one"), availableInstalledApps(all, emptySet(), "SAT").map { it.packageName })
        assertEquals(listOf("com.b.two"), availableInstalledApps(all, emptySet(), "b.two").map { it.packageName })
        assertTrue(availableInstalledApps(all, emptySet(), "zzz").isEmpty())
    }

    @Test
    fun `inventory menyortir dan membuang paket duplikat tanpa daftar statis`() {
        val inventory = listOf(InstalledApp("com.b.app", "Zebra"), InstalledApp("com.a.app", "Alpha"), InstalledApp("com.a.app", "Alias"))
        assertEquals(listOf("com.a.app", "com.b.app"), availableInstalledApps(inventory, emptySet(), "").map { it.packageName })
        assertTrue(availableInstalledApps(emptyList(), emptySet(), "").isEmpty())
    }

    @Test
    fun `parse dan format HHmm`() {
        assertEquals(8 to 30, parseHHmm("08:30"))
        assertNull(parseHHmm("8:30"))
        assertNull(parseHHmm("24:00"))
        assertNull(parseHHmm("12:60"))
        assertEquals("07:05", formatHHmm(7, 5))
    }

    @Test
    fun `validasi aturan`() {
        assertTrue(validateRule("08:00", "20:00", "120").valid)
        assertEquals(120, validateRule("08:00", "20:00", "120").limitMinutes)
        assertNotNull(validateRule("20:00", "08:00", "120").timeError)
        assertNotNull(validateRule("08:00", "08:00", "120").timeError)
        assertNotNull(validateRule("08:00", "20:00", "").limitError)
        assertNotNull(validateRule("08:00", "20:00", "0").limitError)
        assertNotNull(validateRule("08:00", "20:00", "1441").limitError)
        assertTrue(validateRule("00:00", "23:59", "1440").valid)
    }

    @Test
    fun `lebar rentang jam`() {
        assertEquals(720, rangeMinutes("08:00", "20:00"))
        assertNull(rangeMinutes("20:00", "08:00"))
    }

    @Test
    fun `urutan hari Senin sampai Minggu`() {
        assertEquals("Senin", DAY_NAMES[DAY_ORDER.first()])
        assertEquals("Minggu", DAY_NAMES[DAY_ORDER.last()])
        assertEquals(7, DAY_ORDER.toSet().size)
    }
}
