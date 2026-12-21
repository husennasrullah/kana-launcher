package com.kidslaunch.launcher.service

import android.os.SystemClock

/**
 * Jendela waktu setelah orang tua memasukkan PIN benar. Selama aktif, service tidak menarik
 * orang tua kembali ke launcher (mis. saat membuka Pengaturan sistem) dan pemakaian tidak dihitung.
 *
 * Disimpan di memori (satu proses dengan service) dengan jam monotonik, jadi mengubah jam sistem
 * tidak bisa memperpanjangnya, dan restart proses otomatis mengakhirinya.
 */
object ParentSession {
    const val DURATION_MILLIS = 5 * 60_000L

    @Volatile
    private var activeUntilElapsed: Long = 0L

    fun start() {
        activeUntilElapsed = SystemClock.elapsedRealtime() + DURATION_MILLIS
    }

    fun end() {
        activeUntilElapsed = 0L
    }

    val isActive: Boolean get() = SystemClock.elapsedRealtime() < activeUntilElapsed
}
