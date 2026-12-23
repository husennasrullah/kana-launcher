package com.kidslaunch.parent.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object ParentNotifications {
    const val CHANNEL_ID = "parent_alerts"

    /** Channel harus ada sebelum notifikasi tampil (Android 8+), termasuk notifikasi FCM saat app di background. */
    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Peringatan anak",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Waktu layar habis dan percobaan membuka aplikasi yang tidak diizinkan" }
        manager.createNotificationChannel(channel)
    }
}
