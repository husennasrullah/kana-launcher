package com.kidslaunch.launcher.domain

/** Salah 3x berturut-turut → terkunci 1 menit. */
object PinAttemptPolicy {
    const val MAX_ATTEMPTS = 3
    const val LOCKOUT_MILLIS = 60_000L

    data class Outcome(val failedCount: Int, val lockedUntilMillis: Long) {
        val isLocked: Boolean get() = lockedUntilMillis > 0L
    }

    fun isLocked(lockedUntilMillis: Long, nowMillis: Long): Boolean = nowMillis < lockedUntilMillis

    fun remainingSeconds(lockedUntilMillis: Long, nowMillis: Long): Int =
        ((lockedUntilMillis - nowMillis + 999) / 1000).toInt().coerceAtLeast(0)

    /** Setelah mengunci, hitungan salah di-reset supaya setelah 1 menit anak punya 3 percobaan baru. */
    fun onFailure(previousFailedCount: Int, nowMillis: Long): Outcome {
        val count = previousFailedCount + 1
        return if (count >= MAX_ATTEMPTS) Outcome(0, nowMillis + LOCKOUT_MILLIS) else Outcome(count, 0L)
    }
}
