package com.kidslaunch.launcher.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kidslaunch.shared.AppCategory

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
    /** Pilihan orang tua; null = ditebak otomatis */
    val category: AppCategory? = null,
)
