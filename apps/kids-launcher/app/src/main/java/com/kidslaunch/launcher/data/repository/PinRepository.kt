package com.kidslaunch.launcher.data.repository

import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.domain.PinAttemptPolicy
import com.kidslaunch.launcher.domain.PinHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PinResult {
    data object Success : PinResult
    data class Wrong(val attemptsLeft: Int) : PinResult
    data class LockedOut(val secondsLeft: Int) : PinResult
    /** PIN belum pernah dibuat di device ini. */
    data object NotSet : PinResult
}

@Singleton
class PinRepository @Inject constructor(
    private val settings: ChildSettingsDataStore,
) {
    suspend fun savePin(pin: String) {
        require(PinHasher.isValidFormat(pin)) { "PIN harus ${PinHasher.PIN_LENGTH} digit angka" }
        val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        settings.savePinHash(hash)
        settings.savePinAttemptState(0, 0L)
    }

    /** Sisa detik lockout; 0 bila tidak terkunci. */
    suspend fun lockoutSecondsLeft(nowMillis: Long = System.currentTimeMillis()): Int {
        val until = settings.pinLockedUntil.first()
        return if (PinAttemptPolicy.isLocked(until, nowMillis)) {
            PinAttemptPolicy.remainingSeconds(until, nowMillis)
        } else {
            0
        }
    }

    suspend fun verify(pin: String, nowMillis: Long = System.currentTimeMillis()): PinResult {
        val lockedUntil = settings.pinLockedUntil.first()
        if (PinAttemptPolicy.isLocked(lockedUntil, nowMillis)) {
            return PinResult.LockedOut(PinAttemptPolicy.remainingSeconds(lockedUntil, nowMillis))
        }

        val stored = settings.pinHash.first() ?: return PinResult.NotSet
        val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, stored) }
        if (ok) {
            settings.savePinAttemptState(0, 0L)
            return PinResult.Success
        }

        val outcome = PinAttemptPolicy.onFailure(settings.pinFailedCount.first(), nowMillis)
        settings.savePinAttemptState(outcome.failedCount, outcome.lockedUntilMillis)
        return if (outcome.isLocked) {
            PinResult.LockedOut(PinAttemptPolicy.remainingSeconds(outcome.lockedUntilMillis, nowMillis))
        } else {
            PinResult.Wrong(PinAttemptPolicy.MAX_ATTEMPTS - outcome.failedCount)
        }
    }
}
