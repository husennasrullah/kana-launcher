package com.kidslaunch.parent.data.remote.dto

import com.google.gson.JsonObject
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.SubscriptionTier

/** Semua response sukses API dibungkus `{ success, data, message }`. */
data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String?,
)

// ---- Auth ----

data class LoginRequest(val email: String, val password: String)
data class RegisterRequest(val email: String, val name: String, val password: String)
data class RefreshRequest(val refreshToken: String)

data class UserDto(
    val id: String,
    val email: String,
    val name: String,
    val subscriptionTier: SubscriptionTier,
)

data class AuthResponse(
    val user: UserDto,
    val accessToken: String,
    val refreshToken: String,
)

data class TokensResponse(val accessToken: String, val refreshToken: String)

data class ProfileDto(
    val id: String,
    val email: String,
    val name: String,
    val subscriptionTier: SubscriptionTier,
    val subscriptionExpiresAt: String?,
)

/** Field null tidak dikirim (Gson), sehingga hanya yang diisi yang diubah. */
data class UpdateProfileRequest(
    val name: String? = null,
    val currentPassword: String? = null,
    val newPassword: String? = null,
)

data class FcmTokenRequest(val fcmToken: String)

// ---- Devices ----

data class PairingCodeDto(
    val code: String,
    /** ISO 8601 */
    val expiresAt: String,
)

data class ChildDeviceDto(
    val id: String,
    val deviceName: String,
    val isActive: Boolean,
    /** ISO 8601; null bila device belum pernah kontak server */
    val lastSeenAt: String?,
    val createdAt: String,
)

data class UpdateDeviceRequest(val deviceName: String)

// ---- Whitelist ----

data class WhitelistedAppDto(
    val id: String,
    val packageName: String,
    val appName: String,
    val appIconUrl: String?,
    val dailyLimitMinutes: Int?,
    val isEnabled: Boolean,
)

data class AddAppRequest(
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int? = null,
)

/** Hanya field yang dikirim yang diubah (Gson tidak menulis null kecuali serializeNulls). */
data class UpdateAppRequest(val isEnabled: Boolean)

// ---- Screen time ----

data class ScreenTimeRuleDto(
    val id: String,
    /** 0 = Minggu ... 6 = Sabtu */
    val dayOfWeek: Int,
    /** "HH:mm" */
    val allowedFrom: String,
    val allowedUntil: String,
    val totalDailyLimitMinutes: Int,
)

data class UpsertRuleRequest(
    val allowedFrom: String,
    val allowedUntil: String,
    val totalDailyLimitMinutes: Int,
)

// ---- Usage ----

data class UsageAppDto(
    val packageName: String,
    val appName: String?,
    val seconds: Long,
)

data class UsageDayDto(
    /** YYYY-MM-DD (WIB) */
    val date: String,
    val totalSeconds: Long,
    val apps: List<UsageAppDto>,
)

data class UsageSummaryDto(
    val deviceId: String,
    val from: String,
    val to: String,
    val totalSeconds: Long,
    val days: List<UsageDayDto>,
)

// ---- Commands ----

data class CreateCommandRequest(
    val commandType: CommandType,
    val payload: JsonObject? = null,
)

data class RemoteCommandDto(
    val id: String,
    val commandType: CommandType,
    @field:com.google.gson.annotations.JsonAdapter(com.kidslaunch.shared.json.CommandPayloadAdapter::class)
    val payload: JsonObject?,
    val status: CommandStatus,
    val createdAt: String,
    val deliveredAt: String?,
    val executedAt: String?,
)

// ---- Subscription ----

data class SubscriptionInfoDto(
    val id: String,
    val plan: SubscriptionTier,
    val status: String,
    val currentPeriodEnd: String?,
)

data class SubscriptionStatusDto(
    val tier: SubscriptionTier,
    /** ISO 8601; null untuk FREE */
    val expiresAt: String?,
    val subscription: SubscriptionInfoDto?,
)

data class CreateSubscriptionRequest(val plan: String)

data class CreateSubscriptionResponse(
    val orderId: String,
    val plan: String,
    val amount: Long,
    val snapToken: String,
    val redirectUrl: String,
)

// Latest installed application snapshot sent by the child launcher.
data class InstalledAppDto(val packageName: String, val appName: String)
data class InstalledAppsSnapshotDto(val apps: List<InstalledAppDto>, val syncedAt: String?)
