package com.kidslaunch.launcher.data.remote

import com.kidslaunch.shared.*
import com.kidslaunch.launcher.data.remote.dto.ApiResponse
import com.kidslaunch.launcher.data.remote.dto.BlockedAttemptRequest
import com.kidslaunch.launcher.data.remote.dto.LocalUnlockRequest
import com.kidslaunch.launcher.data.remote.dto.PairRequest
import com.kidslaunch.launcher.data.remote.dto.PairResponse
import com.kidslaunch.launcher.data.remote.dto.CommandAck
import com.kidslaunch.launcher.data.remote.dto.RemoteCommandDto
import com.kidslaunch.launcher.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.launcher.data.remote.dto.SyncUsageRequest
import com.kidslaunch.launcher.data.remote.dto.SyncUsageResponse
import com.kidslaunch.launcher.data.remote.dto.UpdateFcmTokenRequest
import com.kidslaunch.launcher.data.remote.dto.WhitelistedAppDto
import retrofit2.http.PUT
import com.kidslaunch.launcher.data.remote.dto.SyncAppIconsRequest
import com.kidslaunch.launcher.data.remote.dto.SyncInstalledAppsRequest
import com.kidslaunch.launcher.data.remote.dto.InstalledAppsSyncResult
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Endpoint yang dipakai Kana Launcher. Semuanya memakai device token (Bearer) kecuali [pair];
 * header Authorization ditambahkan oleh `DeviceAuthInterceptor`.
 */
interface ApiService {
    @GET("device/missions/today")
    suspend fun missions(): ApiResponse<MissionBoard>

    @POST("device/missions/{entry}/submit")
    suspend fun submitMission(@Path("entry") entry: String, @Body body: MissionSubmission): ApiResponse<MissionBoard>


    @PUT("device/installed-apps")
    suspend fun syncInstalledApps(@Body body: SyncInstalledAppsRequest): ApiResponse<InstalledAppsSyncResult>

    @PUT("device/installed-apps/icons")
    suspend fun syncAppIcons(@Body body: SyncAppIconsRequest): ApiResponse<Unit>

    /** Tanpa auth. */
    @POST("devices/pair")
    suspend fun pair(@Body body: PairRequest): ApiResponse<PairResponse>

    @PATCH("devices/me/fcm-token")
    suspend fun updateFcmToken(@Body body: UpdateFcmTokenRequest): ApiResponse<Unit>

    @GET("device/apps")
    suspend fun getWhitelist(): ApiResponse<List<WhitelistedAppDto>>

    @GET("device/screen-time")
    suspend fun getScreenTimeRules(): ApiResponse<List<ScreenTimeRuleDto>>

    /** Maks 500 event per request. */
    @POST("usage")
    suspend fun syncUsage(@Body body: SyncUsageRequest): ApiResponse<SyncUsageResponse>

    @GET("device/commands/pending")
    @retrofit2.http.Headers("X-Kana-Commands: fetch-v1")
    suspend fun getPendingCommands(): ApiResponse<List<RemoteCommandDto>>

    @PATCH("device/commands/{commandId}/ack")
    suspend fun ackCommand(@Path("commandId") commandId: String, @Body result: CommandAck): ApiResponse<Unit>

    /** Orang tua membuka kunci jarak jauh dengan PIN di HP anak. */
    @POST("device/commands/local-unlock")
    suspend fun reportLocalUnlock(@Body body: LocalUnlockRequest): ApiResponse<Unit>

    @POST("device/blocked-attempt")
    suspend fun reportBlockedAttempt(@Body body: BlockedAttemptRequest): ApiResponse<Unit>

    /** Anak minta tambahan waktu; notifikasi ke orang tua dibatasi server sekali per 10 menit. */
    @POST("device/request-time")
    suspend fun requestTime(): ApiResponse<Unit>
}
