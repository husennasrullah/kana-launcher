package com.kidslaunch.launcher.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Salinan lokal whitelist dari server (`GET /device/apps`), supaya launcher tetap jalan offline. */
@Entity(tableName = "whitelisted_apps")
data class WhitelistedAppEntity(
    @PrimaryKey val packageName: String,
    val serverId: String,
    val appName: String,
    val appIconUrl: String?,
    /** null = tanpa batas per-app */
    val dailyLimitMinutes: Int?,
    val isEnabled: Boolean,
)
