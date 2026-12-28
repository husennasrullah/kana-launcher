package com.kidslaunch.parent.data.remote

import com.kidslaunch.shared.*
import com.kidslaunch.parent.data.remote.dto.FamilyDevice
import com.kidslaunch.parent.data.remote.dto.FamilyDetail
import com.kidslaunch.parent.data.remote.dto.FamilyReply
import com.kidslaunch.parent.data.remote.dto.ParentNotificationDto
import com.kidslaunch.parent.data.remote.dto.AddAppRequest
import com.kidslaunch.parent.data.remote.dto.ApiResponse
import com.kidslaunch.parent.data.remote.dto.AuthResponse
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.parent.data.remote.dto.CreateCommandRequest
import com.kidslaunch.parent.data.remote.dto.CreateSubscriptionRequest
import com.kidslaunch.parent.data.remote.dto.CreateSubscriptionResponse
import com.kidslaunch.parent.data.remote.dto.DeleteAccountRequest
import com.kidslaunch.parent.data.remote.dto.FcmTokenRequest
import com.kidslaunch.parent.data.remote.dto.LoginRequest
import com.kidslaunch.parent.data.remote.dto.PairingCodeDto
import com.kidslaunch.parent.data.remote.dto.ProfileDto
import com.kidslaunch.parent.data.remote.dto.RedeemPromoRequest
import com.kidslaunch.parent.data.remote.dto.RefreshRequest
import com.kidslaunch.parent.data.remote.dto.RegisterRequest
import com.kidslaunch.parent.data.remote.dto.RemoteCommandDto
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.data.remote.dto.SubscriptionStatusDto
import com.kidslaunch.parent.data.remote.dto.TokensResponse
import com.kidslaunch.parent.data.remote.dto.UpdateAppRequest
import com.kidslaunch.parent.data.remote.dto.UpdateDeviceRequest
import com.kidslaunch.parent.data.remote.dto.UpdateProfileRequest
import com.kidslaunch.parent.data.remote.dto.UpsertRuleRequest
import com.kidslaunch.parent.data.remote.dto.UsageSummaryDto
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.parent.data.remote.dto.InstalledAppsSnapshotDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoint yang dipakai Parent App. `Authorization` ditambahkan oleh `AuthInterceptor`
 * (kecuali `/auth/login|register|refresh`).
 */
interface ApiService {
    @GET("family/devices")
    suspend fun familyDevices(): ApiResponse<List<FamilyDevice>>

    @GET("devices/{id}/family")
    suspend fun family(@Path("id") id: String): ApiResponse<FamilyDetail>

    @POST("devices/{id}/invites")
    suspend fun invite(@Path("id") id: String, @Body role: Map<String,String>): ApiResponse<FamilyReply>

    @POST("family/invites/preview")
    suspend fun previewInvite(@Body code: Map<String,String>): ApiResponse<FamilyReply>

    @POST("family/invites/claim")
    suspend fun claimInvite(@Body code: Map<String,String>): ApiResponse<FamilyReply>

    @POST("devices/{id}/invites/{ref}/confirm")
    suspend fun confirmInvite(@Path("id") id: String, @Path("ref") ref: String): ApiResponse<FamilyReply>

    @DELETE("devices/{id}/invites/{ref}")
    suspend fun cancelInvite(@Path("id") id: String, @Path("ref") ref: String): ApiResponse<FamilyReply>

    @PATCH("devices/{id}/members/{ref}")
    suspend fun changeRole(@Path("id") id: String, @Path("ref") ref: String, @Body role: Map<String,String>): ApiResponse<FamilyReply>

    @DELETE("devices/{id}/members/{ref}")
    suspend fun revoke(@Path("id") id: String, @Path("ref") ref: String): ApiResponse<FamilyReply>

    @GET("devices/{id}/missions")
    suspend fun missions(@Path("id") id: String): ApiResponse<MissionBoard>

    @POST("devices/{id}/missions")
    suspend fun createMission(@Path("id") id: String, @Body input: NewMission): ApiResponse<MissionBoard>

    @DELETE("devices/{id}/missions/{template}")
    suspend fun archiveMission(@Path("id") id: String, @Path("template") template: String): ApiResponse<MissionBoard>

    @POST("devices/{id}/missions/{entry}/decision")
    suspend fun decideMission(@Path("id") id: String, @Path("entry") entry: String, @Body input: MissionDecision): ApiResponse<MissionBoard>


    // ---- Auth ----

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<AuthResponse>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): ApiResponse<TokensResponse>

    @POST("auth/logout")
    suspend fun logout(): ApiResponse<Unit>

    @GET("users/me")
    suspend fun getMe(): ApiResponse<ProfileDto>

    @PATCH("users/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): ApiResponse<ProfileDto>

    /** Permanen: akun, semua device anak, riwayat, dan langganan. Password salah → 403. */
    @POST("users/me/delete")
    suspend fun deleteAccount(@Body body: DeleteAccountRequest): ApiResponse<Unit>

    @PATCH("users/me/fcm-token")
    suspend fun registerFcmToken(@Body body: FcmTokenRequest): ApiResponse<Unit>

    // ---- Devices ----

    @POST("devices/generate-pairing-code")
    suspend fun generatePairingCode(): ApiResponse<PairingCodeDto>

    @GET("devices")
    suspend fun getDevices(): ApiResponse<List<ChildDeviceDto>>

    @PATCH("devices/{id}")
    suspend fun updateDevice(@Path("id") id: String, @Body body: UpdateDeviceRequest): ApiResponse<ChildDeviceDto>

    @DELETE("devices/{id}")
    suspend fun deleteDevice(@Path("id") id: String): ApiResponse<Unit>

    @GET("devices/{id}/installed-apps")
    suspend fun getInstalledApps(@Path("id") deviceId: String): ApiResponse<InstalledAppsSnapshotDto>

    // ---- Whitelist ----

    @GET("devices/{id}/apps")
    suspend fun getApps(@Path("id") deviceId: String): ApiResponse<List<WhitelistedAppDto>>

    @POST("devices/{id}/apps")
    suspend fun addApp(@Path("id") deviceId: String, @Body body: AddAppRequest): ApiResponse<WhitelistedAppDto>

    @PATCH("devices/{id}/apps/{appId}")
    suspend fun updateApp(
        @Path("id") deviceId: String,
        @Path("appId") appId: String,
        @Body body: UpdateAppRequest,
    ): ApiResponse<WhitelistedAppDto>

    @PATCH("devices/{id}/apps/{appId}")
    suspend fun updateAppLimit(
        @Path("id") deviceId: String,
        @Path("appId") appId: String,
        @Body body: okhttp3.RequestBody,
    ): ApiResponse<WhitelistedAppDto>

    @GET("users/me/notifications")
    suspend fun notifications(): ApiResponse<List<ParentNotificationDto>>

    @DELETE("devices/{id}/apps/{appId}")
    suspend fun deleteApp(@Path("id") deviceId: String, @Path("appId") appId: String): ApiResponse<Unit>

    // ---- Screen time ----

    @GET("devices/{id}/screen-time")
    suspend fun getRules(@Path("id") deviceId: String): ApiResponse<List<ScreenTimeRuleDto>>

    @PUT("devices/{id}/screen-time/{day}")
    suspend fun upsertRule(
        @Path("id") deviceId: String,
        @Path("day") day: Int,
        @Body body: UpsertRuleRequest,
    ): ApiResponse<ScreenTimeRuleDto>

    @DELETE("devices/{id}/screen-time/{day}")
    suspend fun deleteRule(@Path("id") deviceId: String, @Path("day") day: Int): ApiResponse<Unit>

    // ---- Usage ----

    /** [from]/[to] format YYYY-MM-DD (WIB). Di luar batas riwayat tier → 403. */
    @GET("usage/{deviceId}")
    suspend fun getUsage(
        @Path("deviceId") deviceId: String,
        @Query("from") from: String?,
        @Query("to") to: String?,
    ): ApiResponse<UsageSummaryDto>

    // ---- Commands ----

    @POST("devices/{id}/commands")
    suspend fun sendCommand(@Path("id") deviceId: String, @Body body: CreateCommandRequest): ApiResponse<RemoteCommandDto>

    @GET("devices/{id}/commands")
    suspend fun getCommands(@Path("id") deviceId: String): ApiResponse<List<RemoteCommandDto>>

    // ---- Subscription ----

    @GET("subscription")
    suspend fun getSubscription(): ApiResponse<SubscriptionStatusDto>

    @POST("subscription/create")
    suspend fun createSubscription(@Body body: CreateSubscriptionRequest): ApiResponse<CreateSubscriptionResponse>

    @POST("subscription/redeem")
    suspend fun redeemPromo(@Body body: RedeemPromoRequest): ApiResponse<Any?>
}
