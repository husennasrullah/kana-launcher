package com.kidslaunch.launcher.data.local.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kidslaunch.launcher.domain.CommandEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.kidslaunch.shared.CommandStatus

class CommandReceiptTest {
    private val prefs = mutablePreferencesOf()
    private fun apply(id: String, effect: CommandEffect, day: String = "2026-12-23") =
        ChildSettingsDataStore.applyCommandOnce(prefs, id, effect, day, id.first().code, 1L, 2L)

    @Test fun oldUnlockAndInvalidPayloadFailEvenOnRetry() {
        apply("b", CommandEffect.Lock)
        repeat(2) {
            assertEquals(CommandStatus.FAILED, apply("a", CommandEffect.Unlock).status)
            assertEquals(CommandStatus.FAILED, apply("c", CommandEffect.Invalid("invalid")).status)
        }
        assertEquals(true, prefs[booleanPreferencesKey("remote_locked")])
    }

    @Test fun expiredLockDoesNotChangeState() {
        val result = ChildSettingsDataStore.applyCommandOnce(prefs, "a", CommandEffect.Lock, "2026-12-23", 1, 1, 86_400_001)
        assertEquals(CommandStatus.FAILED, result.status)
        assertNull(prefs[booleanPreferencesKey("remote_locked")])
    }

    @Test fun retryAfterMidnightUsesOriginalTime() {
        val before = java.time.Instant.parse("2026-12-23T16:59:59Z").toEpochMilli()
        val effect = CommandEffect.ExtendTime(15)
        ChildSettingsDataStore.applyCommandOnce(prefs, "a", effect, "2026-12-23", 1, before, before)
        val retry = ChildSettingsDataStore.applyCommandOnce(prefs, "a", effect, "2026-12-24", 1, before, before + 2000)
        assertEquals("2026-12-23T16:59:59Z", retry.executedAt)
    }

    @Test fun retryDoesNotAddTimeTwice() {
        val extra = intPreferencesKey("extra_minutes")
        repeat(2) { apply("a", CommandEffect.ExtendTime(15)) }
        assertEquals(15, prefs[extra])
        apply("b", CommandEffect.ExtendTime(30))
        assertEquals(45, prefs[extra])
        apply("c", CommandEffect.ExtendTime(15), "2026-12-24")
        assertEquals(15, prefs[extra])
    }

    @Test fun pollingDoesNotRestoreDismissedMessage() {
        val key = stringPreferencesKey("pending_message")
        val message = CommandEffect.ShowMessage("Halo")
        apply("msg", message)
        assertEquals("Halo", prefs[key])
        prefs.remove(key)
        apply("msg", message)
        assertNull(prefs[key])
    }

    @Test fun lateDuplicateLockDoesNotUndoUnlock() {
        apply("a", CommandEffect.Lock)
        apply("b", CommandEffect.Unlock)
        apply("a", CommandEffect.Lock)
        assertEquals(false, prefs[booleanPreferencesKey("remote_locked")])
    }
}
