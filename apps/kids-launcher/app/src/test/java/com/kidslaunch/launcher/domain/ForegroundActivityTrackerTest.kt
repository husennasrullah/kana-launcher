package com.kidslaunch.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundActivityTrackerTest {
    @Test fun `late pause from old activity cannot hide resumed activity in same app`() {
        val tracker = ForegroundActivityTracker()
        tracker.resumed("app", "Splash")
        tracker.resumed("app", "Main")
        tracker.paused("app", "Splash")
        assertEquals("app", tracker.packageName)
    }

    @Test fun `pause of current activity clears foreground`() {
        val tracker = ForegroundActivityTracker()
        tracker.resumed("app", "Main")
        tracker.paused("app", "Main")
        assertNull(tracker.packageName)
    }

    @Test fun `late pause from other package does not hide notification target`() {
        val tracker = ForegroundActivityTracker()
        tracker.resumed("launcher", "Home")
        tracker.resumed("blocked", "Conversation")
        tracker.paused("launcher", "Home")
        assertEquals("blocked", tracker.packageName)
    }

    @Test fun `shutdown clears stale foreground`() {
        val tracker = ForegroundActivityTracker()
        tracker.resumed("blocked", "Main")
        tracker.clear()
        assertNull(tracker.packageName)
    }
}
