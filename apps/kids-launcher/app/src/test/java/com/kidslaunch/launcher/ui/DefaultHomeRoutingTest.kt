package com.kidslaunch.launcher.ui

import com.kidslaunch.launcher.domain.ScreenTimeState
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultHomeRoutingTest {
    private fun route(paired: Boolean = true, pin: String? = "hash", usage: Boolean = true,
                      home: Boolean = true, locked: Boolean = false,
                      time: ScreenTimeState = ScreenTimeState.NoLimit) =
        resolveKidsRoute(paired, pin, usage, home, locked, time)

    @Test fun `existing paired device needs home selection`() {
        assertEquals(KidsRoute.DEFAULT_HOME, route(home = false))
    }
    @Test fun `cancel cannot advance and revoked default requests setup again`() {
        assertEquals(KidsRoute.DEFAULT_HOME, route(home = false))
        assertEquals(KidsRoute.HOME, route(home = true))
        assertEquals(KidsRoute.DEFAULT_HOME, route(home = false))
    }
    @Test fun `pairing pin and usage retain priority`() {
        assertEquals(KidsRoute.PAIRING, route(paired = false, pin = null, usage = false, home = false))
        assertEquals(KidsRoute.PIN_SETUP, route(pin = null, usage = false, home = false))
        assertEquals(KidsRoute.USAGE_ACCESS, route(usage = false, home = false))
    }
    @Test fun `selecting home never clears remote lock or screen time`() {
        assertEquals(KidsRoute.DEFAULT_HOME, route(home = false, locked = true))
        assertEquals(KidsRoute.BEDTIME, route(home = true, locked = true))
        assertEquals(KidsRoute.BEDTIME, route(time = ScreenTimeState.Bedtime(null)))
        assertEquals(KidsRoute.SCREEN_TIME_OVER, route(time = ScreenTimeState.Over(null)))
    }

    @Test fun `new protection requires explicit choice and basic mode can be chosen`() {
        assertEquals(KidsRoute.APP_PROTECTION, resolveKidsRoute(true, "hash", true, true, false,
            ScreenTimeState.NoLimit, protectionActive = false))
        assertEquals(KidsRoute.HOME, resolveKidsRoute(true, "hash", true, true, false,
            ScreenTimeState.NoLimit, protectionActive = false, basicProtectionChosen = true))
    }

    @Test fun `protection permission never bypasses remote lock`() {
        assertEquals(KidsRoute.BEDTIME, resolveKidsRoute(true, "hash", true, true, true,
            ScreenTimeState.NoLimit, protectionActive = false))
    }

    @Test fun `disabled protection requests setup without changing cached rules`() {
        assertEquals(KidsRoute.HOME, resolveKidsRoute(true, "hash", true, true, false,
            ScreenTimeState.NoLimit, protectionActive = true))
        assertEquals(KidsRoute.APP_PROTECTION, resolveKidsRoute(true, "hash", true, true, false,
            ScreenTimeState.NoLimit, protectionActive = false))
    }
}
