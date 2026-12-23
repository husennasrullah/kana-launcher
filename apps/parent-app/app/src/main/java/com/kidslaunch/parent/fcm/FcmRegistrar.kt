package com.kidslaunch.parent.fcm

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.FcmTokenRequest
import com.kidslaunch.parent.data.repository.apiCall
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Mendaftarkan FCM token orang tua ke backend (`PATCH /users/me/fcm-token`).
 * Tanpa `google-services.json` Firebase tidak aktif → tidak melakukan apa-apa (bukan error).
 */
@Singleton
class FcmRegistrar @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
) {
    val isFirebaseReady: Boolean get() = FirebaseApp.getApps(context).isNotEmpty()

    /** Ambil token saat ini lalu kirim. Dipanggil setelah login dan saat app dibuka dalam keadaan login. */
    suspend fun registerCurrentToken(): Result<Unit> {
        if (!isFirebaseReady) return Result.success(Unit)
        val token = fetchToken() ?: return Result.success(Unit)
        return send(token)
    }

    /** Dipakai `ParentFcmService.onNewToken`. */
    suspend fun send(token: String): Result<Unit> = apiCall {
        api.registerFcmToken(FcmTokenRequest(token))
        Unit
    }

    private suspend fun fetchToken(): String? = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            cont.resume(task.takeIf { it.isSuccessful }?.result?.takeIf { it.isNotBlank() })
        }
    }
}
