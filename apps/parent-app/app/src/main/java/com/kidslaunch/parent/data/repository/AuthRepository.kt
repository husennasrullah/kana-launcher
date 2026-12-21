package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.local.AuthDataStore
import com.kidslaunch.parent.data.local.UserProfile
import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.AuthResponse
import com.kidslaunch.parent.data.remote.dto.LoginRequest
import com.kidslaunch.parent.data.remote.dto.RegisterRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: ApiService,
    private val store: AuthDataStore,
) {
    suspend fun login(email: String, password: String): Result<Unit> = apiCall {
        persist(api.login(LoginRequest(email.trim().lowercase(), password)).requireData())
    }

    suspend fun register(name: String, email: String, password: String): Result<Unit> = apiCall {
        persist(api.register(RegisterRequest(email.trim().lowercase(), name.trim(), password)).requireData())
    }

    /**
     * Logout selalu menghapus sesi lokal, walau panggilan ke server gagal (mis. offline);
     * refresh token di server akan kedaluwarsa sendiri.
     */
    suspend fun logout() {
        runCatching { apiCall { api.logout() } }
        store.clear()
    }

    private suspend fun persist(res: AuthResponse) {
        store.saveSession(
            accessToken = res.accessToken,
            refreshToken = res.refreshToken,
            user = UserProfile(id = res.user.id, name = res.user.name, email = res.user.email),
        )
    }
}
