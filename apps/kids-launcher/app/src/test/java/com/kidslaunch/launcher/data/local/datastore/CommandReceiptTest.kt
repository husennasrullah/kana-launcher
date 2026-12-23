package com.kidslaunch.launcher.data.local.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.kidslaunch.launcher.domain.CommandEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandReceiptTest {
    private val prefs = mutablePreferencesOf()
    private fun apply(id: String, effect: CommandEffect, day: String = "2026-12-23") =
        ChildSettingsDataStore.applyCommandOnce(prefs, id, effect, day)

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
