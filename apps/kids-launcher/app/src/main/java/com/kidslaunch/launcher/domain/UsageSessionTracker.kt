package com.kidslaunch.launcher.domain

import com.kidslaunch.shared.UsageEventType

/** Event pemakaian yang belum berupa entity Room. */
data class TrackedEvent(
    val packageName: String,
    val eventType: UsageEventType,
    val durationSeconds: Int,
    val occurredAtMillis: Long,
)

/**
 * Mengubah pengamatan "app apa yang di depan saat ini" (tiap ~3 detik) menjadi event
 * APP_OPEN / APP_CLOSE dengan durasi sesi. Murni, tanpa Android, supaya bisa diuji.
 *
 * Thread-safe (dipanggil dari receiver layar dan loop pelacak).
 *
 * Aturan:
 * - app berganti → APP_CLOSE untuk app lama (durasi = selisih waktu), APP_OPEN untuk app baru
 * - null (layar mati / tidak ada app yang bisa diamati) menutup sesi berjalan
 * - sesi yang berlangsung lama ditutup-dan-dibuka ulang tiap [checkpointMillis] (checkpoint), karena server
 *   dan kalkulator hanya menghitung APP_CLOSE; tanpa ini anak yang main satu app lama tidak pernah terhitung
 * - durasi dibatasi [MAX_SESSION_SECONDS] sesuai batas server (`Max(86400)`)
 * - selisih waktu negatif (jam sistem mundur) dianggap 0
 */
class UsageSessionTracker(
    private val ignoredPackages: Set<String> = emptySet(),
    private val checkpointMillis: Long = CHECKPOINT_MILLIS,
) {

    private var currentPackage: String? = null
    private var sessionStartMillis: Long = 0L

    val activePackage: String? get() = currentPackage

    @Synchronized
    fun onForegroundObserved(packageName: String?, nowMillis: Long): List<TrackedEvent> {
        val observed = packageName?.takeUnless { it in ignoredPackages }
        if (observed == currentPackage) {
            if (observed != null && nowMillis - sessionStartMillis >= checkpointMillis) {
                val checkpoint = listOf(
                    closeEvent(observed, nowMillis),
                    TrackedEvent(observed, UsageEventType.APP_OPEN, 0, nowMillis),
                )
                sessionStartMillis = nowMillis
                return checkpoint
            }
            return emptyList()
        }

        val events = mutableListOf<TrackedEvent>()
        currentPackage?.let { events += closeEvent(it, nowMillis) }
        if (observed != null) {
            events += TrackedEvent(observed, UsageEventType.APP_OPEN, 0, nowMillis)
            currentPackage = observed
            sessionStartMillis = nowMillis
        } else {
            currentPackage = null
        }
        return events
    }

    /** Dipanggil saat layar mati atau service berhenti: tutup sesi yang masih berjalan. */
    @Synchronized
    fun flush(nowMillis: Long): List<TrackedEvent> = onForegroundObserved(null, nowMillis)

    private fun closeEvent(packageName: String, nowMillis: Long): TrackedEvent {
        val seconds = ((nowMillis - sessionStartMillis) / 1000).coerceIn(0, MAX_SESSION_SECONDS.toLong()).toInt()
        return TrackedEvent(packageName, UsageEventType.APP_CLOSE, seconds, nowMillis)
    }

    companion object {
        const val MAX_SESSION_SECONDS = 86_400
        const val CHECKPOINT_MILLIS = 60_000L
    }
}
