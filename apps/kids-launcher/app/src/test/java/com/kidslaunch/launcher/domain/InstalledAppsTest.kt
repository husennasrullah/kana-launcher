package com.kidslaunch.launcher.domain

import org.junit.Assert.*
import org.junit.Test

class InstalledAppsTest {
    @Test fun `exclude home launchers and deduplicate activity aliases`() {
        val result = installedAppInventory(listOf(
            LaunchableApp("com.miui.home", "Home"), LaunchableApp("com.kidslaunch.launcher", "Kids Launcher"),
            LaunchableApp("com.example.app", "Reader"), LaunchableApp("com.example.app", "Reader shortcut"),
        ), setOf("com.miui.home", "com.kidslaunch.launcher"))
        assertEquals(listOf(LaunchableApp("com.example.app", "Reader")), result)
    }
    @Test fun `normalize label bounds and preserve real package names`() {
        val result = installedAppInventory(listOf(LaunchableApp("com.b.app", " "), LaunchableApp("com.a.app", "  Alpha "),
            LaunchableApp("com.c.app", "Z".repeat(200))), emptySet())
        assertEquals("Alpha", result.first().appName)
        assertEquals("com.b.app", result[1].appName)
        assertEquals(100, result.last().appName.length)
    }
    @Test fun `empty launcher inventory stays empty`() {
        assertTrue(installedAppInventory(emptyList(), emptySet()).isEmpty())
    }
}
