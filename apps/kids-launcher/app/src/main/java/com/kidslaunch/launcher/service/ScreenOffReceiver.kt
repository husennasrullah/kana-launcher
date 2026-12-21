package com.kidslaunch.launcher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/**
 * Memberi tahu service saat layar mati/nyala. `ACTION_SCREEN_OFF` tidak bisa didaftarkan di manifest,
 * jadi receiver ini didaftarkan dinamis oleh [UsageTrackingService].
 */
class ScreenOffReceiver(
    private val onScreenOff: () -> Unit,
    private val onScreenOn: () -> Unit,
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> onScreenOff()
            Intent.ACTION_SCREEN_ON -> onScreenOn()
        }
    }

    fun register(context: Context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        context.registerReceiver(this, filter)
    }

    fun unregister(context: Context) {
        runCatching { context.unregisterReceiver(this) }
    }
}
