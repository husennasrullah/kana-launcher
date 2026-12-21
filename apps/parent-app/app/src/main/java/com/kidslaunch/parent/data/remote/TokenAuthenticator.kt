package com.kidslaunch.parent.data.remote

import com.google.gson.Gson
import com.kidslaunch.parent.data.local.TokenStore
import com.kidslaunch.parent.data.remote.dto.ApiResponse
import com.kidslaunch.parent.data.remote.dto.RefreshRequest
import com.kidslaunch.parent.data.remote.dto.TokensResponse
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dipanggil OkHttp saat server membalas 401: tukar refresh token dengan pasangan token baru lalu ulangi
 * request. Refresh token dirotasi server (satu kali pakai), jadi proses ini diserialkan; request lain yang
 * gagal bersamaan memakai token yang baru saja didapat tanpa refresh kedua.
 *
 * Bila refresh ditolak server (401/403/400), sesi dihapus → UI otomatis kembali ke Login.
 * Bila gagal karena jaringan, sesi dipertahankan dan request asli dibiarkan gagal.
 *
 * Refresh memakai OkHttpClient polos (tanpa authenticator) supaya tidak berulang tak hingga.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val auth: TokenStore,
    private val gson: Gson,
    private val refreshClient: RefreshHttpClient,
    private val baseUrl: ApiBaseUrl,
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        // Login salah → 401 yang sah, jangan coba refresh. Tanpa token → tidak ada yang bisa di-refresh.
        if (request.isPublicAuthCall()) return null
        val sentToken = request.header("Authorization")?.removePrefix("Bearer ")?.trim() ?: return null
        if (responseCount(response) >= 2) return null

        synchronized(lock) {
            val current = runBlocking { auth.accessToken.first() }
            // Thread lain sudah memperbarui token sementara kita menunggu lock
            if (!current.isNullOrBlank() && current != sentToken) {
                return request.withToken(current)
            }
            val refreshToken = runBlocking { auth.refreshToken.first() } ?: return null

            return when (val result = refresh(refreshToken)) {
                is RefreshResult.Success -> {
                    runBlocking { auth.saveTokens(result.tokens.accessToken, result.tokens.refreshToken) }
                    request.withToken(result.tokens.accessToken)
                }
                RefreshResult.Rejected -> {
                    runBlocking { auth.clear() }
                    null
                }
                RefreshResult.NetworkError -> null
            }
        }
    }

    private sealed interface RefreshResult {
        data class Success(val tokens: TokensResponse) : RefreshResult
        data object Rejected : RefreshResult
        data object NetworkError : RefreshResult
    }

    private fun refresh(refreshToken: String): RefreshResult {
        val body = gson.toJson(RefreshRequest(refreshToken)).toRequestBody("application/json".toMediaType())
        val call = Request.Builder().url(baseUrl.value + "auth/refresh").post(body).build()
        return try {
            refreshClient.client.newCall(call).execute().use { res ->
                when {
                    res.isSuccessful -> {
                        val parsed: ApiResponse<TokensResponse>? =
                            gson.fromJson(res.body?.string().orEmpty(), TOKENS_TYPE)
                        val tokens = parsed?.data
                        if (tokens == null) RefreshResult.NetworkError else RefreshResult.Success(tokens)
                    }
                    res.code in 400..499 -> RefreshResult.Rejected
                    else -> RefreshResult.NetworkError
                }
            }
        } catch (_: IOException) {
            RefreshResult.NetworkError
        }
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header("Authorization", "Bearer $token").build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private companion object {
        val TOKENS_TYPE = com.google.gson.reflect.TypeToken.getParameterized(
            ApiResponse::class.java,
            TokensResponse::class.java,
        ).type
    }
}

/** Pembungkus supaya Hilt dapat membedakan klien tanpa interceptor dari klien utama. */
class RefreshHttpClient(val client: OkHttpClient)

/** Base URL berakhiran "/". */
class ApiBaseUrl(val value: String)
