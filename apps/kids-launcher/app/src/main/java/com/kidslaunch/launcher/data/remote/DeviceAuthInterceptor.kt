package com.kidslaunch.launcher.data.remote

import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Menambahkan `Authorization: Bearer {deviceToken}` bila device sudah dipasangkan.
 * Sebelum pairing (`POST /devices/pair`) token belum ada sehingga header tidak ditambahkan.
 * OkHttp memanggil interceptor di thread background, jadi `runBlocking` di sini tidak memblokir UI.
 */
@Singleton
class DeviceAuthInterceptor @Inject constructor(
    private val settings: ChildSettingsDataStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { settings.deviceToken.first() }
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
