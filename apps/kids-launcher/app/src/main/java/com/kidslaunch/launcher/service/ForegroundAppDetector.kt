package com.kidslaunch.launcher.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.ComponentName
import android.os.Process
import com.kidslaunch.launcher.domain.ForegroundActivityTracker

/**
 * Membaca app yang sedang di depan lewat [UsageStatsManager]. Butuh izin PACKAGE_USAGE_STATS
 * yang harus diberikan manual di Settings > Special app access > Usage access.
 */
object ForegroundAppDetector {
    private val tracker = ForegroundActivityTracker()
    private var lastQueryEnd = 0L

    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    val currentClassName: String?
        @Synchronized get() = tracker.className

    @Synchronized
    fun isEmergencyForeground(context: Context): Boolean {
        val pkg = tracker.packageName ?: return false
        val cls = tracker.className ?: return false
        return EmergencyActivity.matches(context, ComponentName(pkg, cls))
    }

    /**
     * Bootstrap dari [windowMillis] terakhir, lalu baca event incremental sambil mempertahankan
     * Activity aktif pada sesi panjang. Paket launcher juga dikembalikan; pemanggil memutuskan
     * apakah diabaikan. Ini bukan representasi lengkap window/split-screen Android.
     */
    @Synchronized
    fun currentForegroundPackage(context: Context, nowMillis: Long, windowMillis: Long = 24 * 60 * 60 * 1000L): String? {
        val usm = context.getSystemService(UsageStatsManager::class.java)
        if (nowMillis < lastQueryEnd) {
            tracker.clear()
            lastQueryEnd = 0L
        }
        // Retain the current activity across quiet/long sessions. Replaying a one-second
        // overlap tolerates events published late without scanning a whole day on every tick.
        val from = if (lastQueryEnd == 0L) nowMillis - windowMillis else lastQueryEnd - 1_000L
        val events = usm.queryEvents(from, nowMillis) ?: return null
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    tracker.resumed(event.packageName, event.className)
                }
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    tracker.paused(event.packageName, event.className)
                }
                UsageEvents.Event.DEVICE_SHUTDOWN -> tracker.clear()
            }
        }
        lastQueryEnd = nowMillis
        return tracker.packageName
    }
}
