package com.kidslaunch.parent.data.remote

import com.kidslaunch.parent.data.local.TokenStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Endpoint tanpa token: login/register/refresh. */
internal fun okhttp3.Request.isPublicAuthCall(): Boolean {
    val path = url.encodedPath
    return path.endsWith("/auth/login") || path.endsWith("/auth/register") || path.endsWith("/auth/refresh")
}

/**
 * Menambahkan `Authorization: Bearer {accessToken}` ke setiap request kecuali login/register/refresh.
 * OkHttp memanggil interceptor di thread background, jadi `runBlocking` tidak memblokir UI.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val auth: TokenStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (original.isPublicAuthCall()) return chain.proceed(original)

        val token = runBlocking { auth.accessToken.first() }
        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(request)
    }
}
