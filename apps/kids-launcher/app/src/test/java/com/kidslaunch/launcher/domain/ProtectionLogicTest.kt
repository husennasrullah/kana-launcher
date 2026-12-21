package com.kidslaunch.launcher.domain

import com.kidslaunch.launcher.ui.KidsRoute
import com.kidslaunch.launcher.ui.resolveKidsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionLogicTest {

    @Test
    fun onlyExplicitRemoval_releasesTheDevice() {
        assertEquals(AuthFailure.DEVICE_REMOVED, classifyAuthFailure(401, """{"message":"x","code":"DEVICE_REMOVED"}"""))
        listOf(null, "", "<html>login wifi</html>", "[]", """{"message":"Unauthorized"}""", """{"code":null}""", """{"code":{"a":1}}""", """{"code":"OTHER"}""").forEach {
            assertEquals("$it", AuthFailure.TOKEN_REJECTED, classifyAuthFailure(401, it))
        }
        assertEquals(AuthFailure.NONE, classifyAuthFailure(403, """{"code":"DEVICE_REMOVED"}"""))
        assertEquals(AuthFailure.NONE, classifyAuthFailure(500, null))
    }

    @Test
    fun appLimit_isReachedExactlyAtLimit_andNullMeansUnlimited() {
        val limits = mapOf("a" to 10, "b" to 10, "c" to null, "d" to 5)
        val used = mapOf("a" to 600L, "b" to 599L, "c" to 99_999L, "lain" to 99_999L)
        assertEquals(setOf("a"), appsOverDailyLimit(limits, used))
    }

    @Test
    fun hiddenPackageWindows_dialogsAndKeyboardsAreNotActivities() {
        listOf("android.app.AlertDialog", "android.widget.Toast\$TN", "android.inputmethodservice.SoftInputWindow", "androidx.appcompat.app.AlertDialog")
            .forEach { assertFalse(it, looksLikeActivityOfHiddenPackage(it)) }
        assertTrue(looksLikeActivityOfHiddenPackage("com.google.android.gms.app.settings.GoogleSettingsActivity"))
    }

    @Test
    fun relink_showsPairingEvenWhenLocked_butRejectedTokenAloneDoesNot() {
        fun route(relinking: Boolean) = resolveKidsRoute(
            paired = true, pinHash = "h", usageAccess = true, defaultHome = true, remoteLocked = true,
            screenTime = ScreenTimeState.NoLimit, relinking = relinking,
        )
        assertEquals(KidsRoute.PAIRING, route(relinking = true))
        assertEquals(KidsRoute.BEDTIME, route(relinking = false))
    }
}
