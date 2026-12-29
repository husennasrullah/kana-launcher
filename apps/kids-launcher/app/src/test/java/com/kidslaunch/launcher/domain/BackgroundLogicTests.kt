package com.kidslaunch.launcher.domain

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.UsageEventType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun json(text: String): JsonObject = JsonParser.parseString(text).asJsonObject

class UsageSessionTrackerTest {

    private val t0 = 1_000_000L

    @Test
    fun firstObservation_opensSession() {
        val tracker = UsageSessionTracker()
        val events = tracker.onForegroundObserved("com.game", t0)
        assertEquals(listOf(TrackedEvent("com.game", UsageEventType.APP_OPEN, 0, t0)), events)
    }

    @Test
    fun sameApp_producesNoEventsWithinCheckpoint() {
        val tracker = UsageSessionTracker()
        tracker.onForegroundObserved("com.game", t0)
        assertTrue(tracker.onForegroundObserved("com.game", t0 + 3_000).isEmpty())
    }

    @Test
    fun switchingApp_closesOldWithDuration_andOpensNew() {
        val tracker = UsageSessionTracker()
        tracker.onForegroundObserved("com.a", t0)
        val events = tracker.onForegroundObserved("com.b", t0 + 45_000)
        assertEquals(
            listOf(
                TrackedEvent("com.a", UsageEventType.APP_CLOSE, 45, t0 + 45_000),
                TrackedEvent("com.b", UsageEventType.APP_OPEN, 0, t0 + 45_000),
            ),
            events,
        )
    }

    @Test
    fun longSession_isCheckpointedEveryMinute_soUsageIsCounted() {
        val tracker = UsageSessionTracker(checkpointMillis = 60_000)
        tracker.onForegroundObserved("com.game", t0)
        val events = tracker.onForegroundObserved("com.game", t0 + 60_000)
        assertEquals(UsageEventType.APP_CLOSE, events[0].eventType)
        assertEquals(60, events[0].durationSeconds)
        assertEquals(UsageEventType.APP_OPEN, events[1].eventType)
        // Checkpoint berikutnya dihitung dari titik checkpoint, bukan dari awal sesi
        assertTrue(tracker.onForegroundObserved("com.game", t0 + 90_000).isEmpty())
        assertEquals(60, tracker.onForegroundObserved("com.game", t0 + 120_000)[0].durationSeconds)
    }

    @Test
    fun nullObservation_closesRunningSession() {
        val tracker = UsageSessionTracker()
        tracker.onForegroundObserved("com.a", t0)
        val events = tracker.onForegroundObserved(null, t0 + 10_000)
        assertEquals(listOf(TrackedEvent("com.a", UsageEventType.APP_CLOSE, 10, t0 + 10_000)), events)
        assertNull(tracker.activePackage)
    }

    @Test
    fun ignoredPackage_isTreatedAsNoApp() {
        val tracker = UsageSessionTracker(ignoredPackages = setOf("com.kidslaunch.launcher"))
        tracker.onForegroundObserved("com.a", t0)
        val events = tracker.onForegroundObserved("com.kidslaunch.launcher", t0 + 20_000)
        assertEquals(listOf(TrackedEvent("com.a", UsageEventType.APP_CLOSE, 20, t0 + 20_000)), events)
        assertTrue(tracker.onForegroundObserved("com.kidslaunch.launcher", t0 + 30_000).isEmpty())
    }

    @Test
    fun flush_withoutSession_isEmpty() {
        assertTrue(UsageSessionTracker().flush(t0).isEmpty())
    }

    @Test
    fun clockGoingBackwards_givesZeroDuration() {
        val tracker = UsageSessionTracker()
        tracker.onForegroundObserved("com.a", t0)
        assertEquals(0, tracker.onForegroundObserved("com.b", t0 - 5_000)[0].durationSeconds)
    }

    @Test
    fun duration_isCappedAtServerLimit() {
        val tracker = UsageSessionTracker(checkpointMillis = Long.MAX_VALUE)
        tracker.onForegroundObserved("com.a", 0)
        val close = tracker.onForegroundObserved("com.b", 200_000L * 1000)[0]
        assertEquals(UsageSessionTracker.MAX_SESSION_SECONDS, close.durationSeconds)
    }
}

class CommandInterpreterTest {

    @Test
    fun lockAndUnlock_needNoPayload() {
        assertEquals(CommandEffect.Lock, CommandInterpreter.interpret(CommandType.LOCK_NOW, null))
        assertEquals(CommandEffect.Unlock, CommandInterpreter.interpret(CommandType.UNLOCK, json("{}")))
    }

    @Test
    fun sendMessage_trimsAndRequiresText() {
        assertEquals(
            CommandEffect.ShowMessage("Makan dulu!"),
            CommandInterpreter.interpret(CommandType.SEND_MESSAGE, json("""{"message":"  Makan dulu!  "}""")),
        )
        assertTrue(CommandInterpreter.interpret(CommandType.SEND_MESSAGE, json("""{"message":"  "}""")) is CommandEffect.Invalid)
        assertTrue(CommandInterpreter.interpret(CommandType.SEND_MESSAGE, null) is CommandEffect.Invalid)
    }

    @Test
    fun sendMessage_rejectsOversizedPayload() {
        val long = "x".repeat(500)
        val effect = CommandInterpreter.interpret(CommandType.SEND_MESSAGE, json("""{"message":"$long"}"""))
        assertTrue(effect is CommandEffect.Invalid)
    }

    @Test
    fun extendTime_acceptsOneTo240Integers() {
        assertEquals(CommandEffect.ExtendTime(15), CommandInterpreter.interpret(CommandType.EXTEND_TIME, json("""{"minutes":15}""")))
        assertEquals(CommandEffect.ExtendTime(240), CommandInterpreter.interpret(CommandType.EXTEND_TIME, json("""{"minutes":240}""")))
    }

    @Test
    fun extendTime_rejectsBadValues() {
        listOf("""{"minutes":0}""", """{"minutes":241}""", """{"minutes":1.5}""", """{"minutes":"15"}""", "{}").forEach {
            assertTrue(it, CommandInterpreter.interpret(CommandType.EXTEND_TIME, json(it)) is CommandEffect.Invalid)
        }
        assertTrue(CommandInterpreter.interpret(CommandType.EXTEND_TIME, null) is CommandEffect.Invalid)
    }

    @Test
    fun blockApp_requiresPackageName() {
        assertEquals(
            CommandEffect.BlockApp("com.game"),
            CommandInterpreter.interpret(CommandType.BLOCK_APP, json("""{"packageName":"com.game"}""")),
        )
        assertTrue(CommandInterpreter.interpret(CommandType.BLOCK_APP, json("""{"packageName":""}""")) is CommandEffect.Invalid)
        assertTrue(CommandInterpreter.interpret(CommandType.BLOCK_APP, json("""{"packageName":5}""")) is CommandEffect.Invalid)
    }
}

class EnforcementPolicyTest {

    private val own = "com.kidslaunch.launcher"
    private val allowed = setOf("com.game", "com.edu")

    private fun decide(fg: String?, locked: Boolean = false, parent: Boolean = false) =
        EnforcementPolicy.decide(fg, own, allowed, locked, parent)

    @Test
    fun quickstepRecents_returnsHomeWithoutReportingOnlyForKnownComponents() {
        val recents = "com.android.quickstep.RecentsActivity"
        fun checkActivity(pkg: String, cls: String?) =
            EnforcementPolicy.decide(pkg, own, allowed, false, false, foregroundClass = cls)
        for (pkg in listOf("com.google.android.apps.nexuslauncher", "com.android.launcher3")) {
            assertEquals(EnforcementDecision.BringHome(false), checkActivity(pkg, recents))
            assertEquals(EnforcementDecision.BringHome(true), checkActivity(pkg, "com.android.launcher3.Launcher"))
            assertEquals(EnforcementDecision.BringHome(true), checkActivity(pkg, null))
        }
        assertEquals(EnforcementDecision.BringHome(true), checkActivity("com.other", recents))
    }

    @Test
    fun noForegroundApp_isAllowed() {
        assertEquals(EnforcementDecision.Allow, decide(null))
    }

    @Test
    fun whitelistedApp_isAllowed() {
        assertEquals(EnforcementDecision.Allow, decide("com.game"))
    }

    @Test
    fun nonWhitelistedApp_isBroughtHomeAndReported() {
        assertEquals(EnforcementDecision.BringHome(reportAttempt = true), decide("com.youtube"))
    }

    @Test
    fun ownAppAndSystemUi_areAlwaysAllowed_evenWhenLocked() {
        assertEquals(EnforcementDecision.Allow, decide(own, locked = true))
        assertEquals(EnforcementDecision.Allow, decide("com.android.systemui", locked = true))
    }

    @Test
    fun whenLocked_everyOtherAppIsBroughtHome_withoutReport() {
        assertEquals(EnforcementDecision.BringHome(reportAttempt = false), decide("com.game", locked = true))
        assertEquals(EnforcementDecision.BringHome(reportAttempt = false), decide("com.youtube", locked = true))
    }

    @Test
    fun parentSession_disablesEnforcement() {
        assertEquals(EnforcementDecision.Allow, decide("com.android.settings", parent = true))
        assertEquals(EnforcementDecision.Allow, decide("com.youtube", locked = true, parent = true))
    }

    @Test
    fun exhaustedApp_isBroughtHome_withoutReport_andOthersStayAllowed() {
        fun decide(fg: String, parent: Boolean = false) =
            EnforcementPolicy.decide(fg, own, allowed, locked = false, parentSessionActive = parent, limitReachedPackages = setOf("com.game", "com.youtube"))
        assertEquals(EnforcementDecision.BringHome(reportAttempt = false), decide("com.game"))
        assertEquals(EnforcementDecision.Allow, decide("com.edu"))
        assertEquals(EnforcementDecision.Allow, decide("com.game", parent = true))
        // Tidak diizinkan tetap dilaporkan walau jatahnya juga habis
        assertEquals(EnforcementDecision.BringHome(reportAttempt = true), decide("com.youtube"))
    }

    @Test
    fun googlePlayServicesActivities_areNotBlanketExempted() {
        assertEquals(EnforcementDecision.BringHome(reportAttempt = true), decide("com.google.android.gms"))
    }
}

class ScreenTimeExtendTest {

    private fun at(time: String) = ZonedDateTime.of(LocalDate.parse("2026-11-03"), LocalTime.parse(time), WIB)
    private val rules = (0..6).map { ScreenTimeRule(it, LocalTime.of(8, 0), LocalTime.of(20, 0), 60) }

    @Test
    fun extraMinutes_turnOverBackToActive() {
        val over = ScreenTimeCalculator.calculate(rules, 60 * 60L, at("12:00"))
        assertTrue(over is ScreenTimeState.Over)
        val extended = ScreenTimeCalculator.calculate(rules, 60 * 60L, at("12:00"), extraMinutes = 15)
        extended as ScreenTimeState.Active
        assertEquals(75, extended.limitMinutes)
        assertEquals(15, extended.remainingMinutes)
    }

    @Test
    fun extraMinutes_doNotOverrideBedtimeWindow() {
        val state = ScreenTimeCalculator.calculate(rules, 0, at("21:00"), extraMinutes = 120)
        assertTrue(state is ScreenTimeState.Bedtime)
    }

    @Test
    fun negativeExtra_isIgnored() {
        val state = ScreenTimeCalculator.calculate(rules, 0, at("12:00"), extraMinutes = -30)
        assertEquals(60, (state as ScreenTimeState.Active).limitMinutes)
    }
}
