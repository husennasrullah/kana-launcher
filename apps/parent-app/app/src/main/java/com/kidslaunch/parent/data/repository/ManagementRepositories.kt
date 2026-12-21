package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.AddAppRequest
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.data.remote.dto.SubscriptionStatusDto
import com.kidslaunch.parent.data.remote.dto.UpdateAppRequest
import com.kidslaunch.parent.data.remote.dto.UpsertRuleRequest
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhitelistRepository @Inject constructor(private val api: ApiService) {
    suspend fun getInstalledApps(deviceId: String) = apiCall { api.getInstalledApps(deviceId).requireData() }

    suspend fun getApps(deviceId: String): Result<List<WhitelistedAppDto>> =
        apiCall { api.getApps(deviceId).requireData() }

    suspend fun addApp(deviceId: String, packageName: String, appName: String): Result<WhitelistedAppDto> =
        apiCall { api.addApp(deviceId, AddAppRequest(packageName.trim(), appName.trim())).requireData() }

    suspend fun setEnabled(deviceId: String, appId: String, enabled: Boolean): Result<WhitelistedAppDto> =
        apiCall { api.updateApp(deviceId, appId, UpdateAppRequest(enabled)).requireData() }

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
}

@Singleton
class PaymentRepository @Inject constructor(private val api: ApiService) {
    suspend fun create(plan: String) = apiCall {
        api.createSubscription(com.kidslaunch.parent.data.remote.dto.CreateSubscriptionRequest(plan)).requireData()
    }
}
