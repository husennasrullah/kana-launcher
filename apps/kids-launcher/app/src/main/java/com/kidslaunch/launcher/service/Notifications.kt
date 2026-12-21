package com.kidslaunch.launcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.kidslaunch.launcher.R

object Notifications {
    const val CHANNEL_TRACKING = "tracking"
    const val ID_TRACKING = 1001

    /** Dipanggil dari Application.onCreate: channel harus ada sebelum foreground service dimulai. */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_TRACKING,
            "Pemantauan waktu layar",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Notifikasi tetap agar Kids Launcher tidak dimatikan sistem"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun trackingNotification(context: Context, needsUsageAccess: Boolean): Notification {
        val text = if (needsUsageAccess) {
            "Izin Usage Access belum diberikan. Minta orang tua mengaktifkannya."
        } else {
            "Kids Launcher sedang menjaga waktu layar"
        }
        return NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_tracking)
            .setContentTitle("Kids Launcher aktif")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }
}
