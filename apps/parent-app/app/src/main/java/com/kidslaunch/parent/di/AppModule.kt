package com.kidslaunch.parent.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.kidslaunch.parent.BuildConfig
import com.kidslaunch.parent.data.local.AuthDataStore
import com.kidslaunch.parent.data.local.TokenStore
import com.kidslaunch.parent.data.remote.ApiBaseUrl
import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.AuthInterceptor
import com.kidslaunch.parent.data.remote.RefreshHttpClient
import com.kidslaunch.parent.data.remote.TokenAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().create()

    @Provides
    @Singleton
    fun provideTokenStore(store: AuthDataStore): TokenStore = store

    @Provides
    @Singleton
    fun provideBaseUrl(): ApiBaseUrl =
        ApiBaseUrl(BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" })

    private fun baseBuilder(): OkHttpClient.Builder {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            // Header Authorization diredam supaya token tidak masuk logcat
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                },
            )
        }
        return builder
    }

    /** Klien polos (tanpa interceptor/authenticator auth) khusus untuk `POST /auth/refresh`. */
    @Provides
    @Singleton
    fun provideRefreshClient(): RefreshHttpClient = RefreshHttpClient(baseBuilder().build())

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        authenticator: TokenAuthenticator,
    ): OkHttpClient = baseBuilder()
        .addInterceptor(authInterceptor)
        .authenticator(authenticator)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, gson: Gson, baseUrl: ApiBaseUrl): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl.value)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)
}
