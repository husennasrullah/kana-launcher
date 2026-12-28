package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.AddAppRequest
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.data.remote.dto.SubscriptionStatusDto
import com.kidslaunch.parent.data.remote.dto.UpdateAppRequest
import com.kidslaunch.parent.data.remote.dto.UpsertRuleRequest
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.shared.AppCategory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhitelistRepository @Inject constructor(private val api: ApiService) {
    suspend fun getInstalledApps(deviceId: String) = apiCall { api.getInstalledApps(deviceId).requireData() }

    /** Ikon per package. Hanya pemanis tampilan: gagal dimuat berarti kosong, layar memakai huruf awal. */
    suspend fun getIcons(deviceId: String): Map<String, String> = getInstalledApps(deviceId).getOrNull()?.apps.orEmpty()
        .mapNotNull { app -> app.icon?.let { app.packageName to it } }.toMap()

    suspend fun getApps(deviceId: String): Result<List<WhitelistedAppDto>> =
        apiCall { api.getApps(deviceId).requireData() }

    suspend fun addApp(deviceId: String, packageName: String, appName: String): Result<WhitelistedAppDto> =
        apiCall { api.addApp(deviceId, AddAppRequest(packageName.trim(), appName.trim())).requireData() }

    suspend fun setEnabled(deviceId: String, appId: String, enabled: Boolean): Result<WhitelistedAppDto> =
        apiCall { api.updateApp(deviceId, appId, UpdateAppRequest(isEnabled = enabled)).requireData() }

    /** [category] null = otomatis. */
    suspend fun setCategory(deviceId: String, appId: String, category: AppCategory?): Result<WhitelistedAppDto> =
        apiCall { api.updateApp(deviceId, appId, UpdateAppRequest(category = category?.name ?: "AUTO")).requireData() }

    suspend fun setLimit(deviceId: String, appId: String, minutes: Int?) = apiCall {
        // Gson mengabaikan null pada PATCH biasa. Di sini null harus dikirim untuk menghapus batas.
        val body = """{"dailyLimitMinutes":$minutes}""".toRequestBody("application/json".toMediaType())
        api.updateAppLimit(deviceId, appId, body).requireData()
    }

    suspend fun delete(deviceId: String, appId: String): Result<Unit> = apiCall {
        api.deleteApp(deviceId, appId)
        Unit
    }
}

@Singleton
class ScreenTimeRepository @Inject constructor(private val api: ApiService) {
    suspend fun getRules(deviceId: String): Result<List<ScreenTimeRuleDto>> =
        apiCall { api.getRules(deviceId).requireData() }

    suspend fun upsert(deviceId: String, day: Int, from: String, until: String, limit: Int): Result<ScreenTimeRuleDto> =
        apiCall { api.upsertRule(deviceId, day, UpsertRuleRequest(from, until, limit)).requireData() }

    suspend fun delete(deviceId: String, day: Int): Result<Unit> = apiCall {
        api.deleteRule(deviceId, day)
        Unit
    }
}

@Singleton
class SubscriptionRepository @Inject constructor(private val api: ApiService) {
    suspend fun getStatus(): Result<SubscriptionStatusDto> = apiCall { api.getSubscription().requireData() }

    suspend fun redeem(code: String): Result<Unit> = apiCall {
        api.redeemPromo(com.kidslaunch.parent.data.remote.dto.RedeemPromoRequest(code.trim()))
        Unit
    }
}

@Singleton
class ReportRepository @Inject constructor(private val api: ApiService) {
    suspend fun getUsage(deviceId: String, from: String, to: String) =
        apiCall { api.getUsage(deviceId, from, to).requireData() }
}

@Singleton
class CommandRepository @Inject constructor(private val api: ApiService) {
    suspend fun send(deviceId: String, type: com.kidslaunch.shared.CommandType, payload: com.google.gson.JsonObject? = null) =
        apiCall { api.sendCommand(deviceId, com.kidslaunch.parent.data.remote.dto.CreateCommandRequest(type, payload)).requireData() }

    suspend fun history(deviceId: String) = apiCall { api.getCommands(deviceId).requireData() }
}

@Singleton
class ProfileRepository @Inject constructor(
    private val api: ApiService,
    private val store: com.kidslaunch.parent.data.local.AuthDataStore,
) {
    suspend fun notifications() = apiCall { api.notifications().requireData() }

    suspend fun getMe() = apiCall { api.getMe().requireData() }

    suspend fun rename(name: String) = apiCall {
        val p = api.updateMe(com.kidslaunch.parent.data.remote.dto.UpdateProfileRequest(name = name.trim())).requireData()
        store.updateProfileName(p.name)
        p
    }

    suspend fun changePassword(current: String, new: String) = apiCall {
        api.updateMe(com.kidslaunch.parent.data.remote.dto.UpdateProfileRequest(currentPassword = current, newPassword = new)).requireData()
        Unit
    }

    /** Sesi lokal baru dihapus setelah server memastikan akunnya terhapus. */
    suspend fun deleteAccount(password: String) = apiCall {
        api.deleteAccount(com.kidslaunch.parent.data.remote.dto.DeleteAccountRequest(password))
        store.clear()
    }
}

@Singleton
class PaymentRepository @Inject constructor(private val api: ApiService) {
    suspend fun create(plan: String, expectedPrice: Long) = apiCall {
        api.createSubscription(com.kidslaunch.parent.data.remote.dto.CreateSubscriptionRequest(plan, expectedPrice)).requireData()
    }
}
