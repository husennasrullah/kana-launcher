package com.kidslaunch.launcher.data.remote.dto

import com.google.gson.JsonObject
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.UsageEventType

/** Semua response API dibungkus `{ success, data, message }` oleh ResponseInterceptor. */
data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String?,
)

// ---- Pairing ----

data class PairRequest(
    val code: String,
    val fcmToken: String,
    val deviceName: String,
)

data class PairResponse(
    val deviceId: String,
    val deviceName: String,
    val deviceToken: String,
)

data class UpdateFcmTokenRequest(val fcmToken: String)

// ---- Whitelist & screen time ----

data class WhitelistedAppDto(
    val id: String,
    val packageName: String,
    val appName: String,
    val appIconUrl: String?,
    val dailyLimitMinutes: Int?,
    val isEnabled: Boolean,
    /** null = `AUTO` atau nilai yang belum dikenal versi ini */
    val category: AppCategory? = null,
)

data class ScreenTimeRuleDto(
    val id: String,
    /** 0 = Minggu ... 6 = Sabtu */
    val dayOfWeek: Int,
    /** "HH:mm" */
    val allowedFrom: String,
    val allowedUntil: String,
    val totalDailyLimitMinutes: Int,
)

// ---- Usage ----

data class UsageEventRequest(
    val eventId: String,
    val packageName: String,
    val durationSeconds: Int,
    val eventType: UsageEventType,
    /** ISO 8601, mis. 2026-11-03T08:00:00.000Z */
    val timestamp: String,
)

data class SyncUsageRequest(val events: List<UsageEventRequest>)

data class SyncUsageResponse(val accepted: Int)

// ---- Commands ----

data class CommandAck(val status: CommandStatus, val executedAt: String? = null)

data class RemoteCommandDto(
    val sequence: Int = 0,
    val id: String,
    val commandType: CommandType,
    /** SEND_MESSAGE {message}, EXTEND_TIME {minutes}, BLOCK_APP {packageName}; null untuk LOCK_NOW/UNLOCK */
    @field:com.google.gson.annotations.JsonAdapter(com.kidslaunch.shared.json.CommandPayloadAdapter::class)
    val payload: JsonObject?,
    val status: CommandStatus,
    val createdAt: String,
    val deliveredAt: String?,
    val executedAt: String?,
)

// ---- Notifikasi ----

data class BlockedAttemptRequest(val packageName: String)

data class LocalUnlockRequest(val lockSequence: Int)

// Full snapshot of launchable applications installed on this child device.
data class InstalledAppDto(val packageName: String, val appName: String)
data class SyncInstalledAppsRequest(val apps: List<InstalledAppDto>)
/** [missingIcons] null bila server belum mendukung ikon. */
data class InstalledAppsSyncResult(val syncedAt: String, val count: Int, val missingIcons: List<String>? = null)
/** [data]: WebP dalam base64. */
data class AppIconDto(val packageName: String, val data: String)
data class SyncAppIconsRequest(val icons: List<AppIconDto>)
