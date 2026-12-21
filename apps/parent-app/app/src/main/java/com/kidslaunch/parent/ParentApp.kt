package com.kidslaunch.parent

import android.app.Application
import com.kidslaunch.parent.fcm.ParentNotifications
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ParentApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ParentNotifications.createChannel(this)
    }
}
