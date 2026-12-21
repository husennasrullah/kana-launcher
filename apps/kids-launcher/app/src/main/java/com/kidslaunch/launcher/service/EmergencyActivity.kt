package com.kidslaunch.launcher.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/** Only the system emergency-dial Activity, never a blanket exemption for a dialer package.
 * Resolves the UI without launching it or placing any call. */
internal object EmergencyActivity {
    fun matches(context: Context, component: ComponentName): Boolean {
        val intents = listOf(Intent("com.android.phone.EmergencyDialer.DIAL"), Intent("android.intent.action.DIAL_EMERGENCY"))
        return intents.any { intent ->
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_SYSTEM_ONLY).any { resolved ->
                val info = resolved.activityInfo
                info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                    component == ComponentName(info.packageName, info.name)
            }
        }
    }
}
