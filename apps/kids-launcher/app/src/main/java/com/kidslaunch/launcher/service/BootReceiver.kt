package com.kidslaunch.launcher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Menyalakan kembali pelacakan setelah HP restart, bila sudah dipasangkan. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var settings: ChildSettingsDataStore

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (settings.isPaired.first()) {
                    SyncScheduler.schedule(context)
                    UsageTrackingService.start(context)
                }
            } catch (e: Exception) {
                // Android 12+ melarang start foreground service dari background pada kondisi tertentu
                Log.w("BootReceiver", "Gagal menyalakan service setelah boot: ${e.message}")
            } finally {
                pending.finish()
            }
        }
    }
}
