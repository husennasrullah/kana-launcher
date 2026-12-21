package com.kidslaunch.parent.data

import com.google.gson.Gson
import com.kidslaunch.parent.data.local.TokenStore
import com.kidslaunch.parent.data.remote.ApiBaseUrl
import com.kidslaunch.parent.data.remote.AuthInterceptor
import com.kidslaunch.parent.data.remote.RefreshHttpClient
import com.kidslaunch.parent.data.remote.TokenAuthenticator
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private class FakeTokenStore(access: String?, refresh: String?) : TokenStore {
    val access = MutableStateFlow(access)
    val refresh = MutableStateFlow(refresh)
    override val accessToken = this.access
    override val refreshToken = this.refresh
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access.value = accessToken
        refresh.value = refreshToken
    }
    override suspend fun clear() {
        access.value = null
        refresh.value = null
    }
}

class TokenAuthenticatorTest {

    private lateinit var server: MockWebServer
    private lateinit var store: FakeTokenStore
    private lateinit var client: OkHttpClient
    private val refreshCalls = AtomicInteger()

    /** Perilaku endpoint /auth/refresh, bisa diubah per tes. */
    private var refreshResponse: () -> MockResponse = {
        MockResponse().setBody("""{"success":true,"data":{"accessToken":"new-access","refreshToken":"new-refresh"},"message":"OK"}""")
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.path!!.endsWith("/auth/refresh") -> {
                    refreshCalls.incrementAndGet()
                    refreshResponse()
                }
                // Hanya token baru yang diterima
                request.getHeader("Authorization") == "Bearer new-access" ->
                    MockResponse().setBody("""{"success":true,"data":"ok","message":"OK"}""")
                request.path!!.endsWith("/auth/login") -> MockResponse().setResponseCode(401)
                else -> MockResponse().setResponseCode(401)
            }
        }
        server.start()
        store = FakeTokenStore(access = "old-access", refresh = "old-refresh")
        val base = ApiBaseUrl(server.url("/").toString())
        val auth = TokenAuthenticator(store, Gson(), RefreshHttpClient(OkHttpClient()), base)
        client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(store))
            .authenticator(auth)
            .build()
    }

    @After
    fun tearDown() = server.shutdown()

    private fun get(path: String) = client.newCall(Request.Builder().url(server.url(path)).build()).execute()

    @Test
    fun `401 memicu refresh lalu request diulang dengan token baru`() {
        get("/devices").use { assertEquals(200, it.code) }
        assertEquals("new-access", store.access.value)
        assertEquals("new-refresh", store.refresh.value)
        assertEquals(1, refreshCalls.get())
    }

    @Test
    fun `refresh ditolak server menghapus sesi`() {
        refreshResponse = { MockResponse().setResponseCode(401) }
        get("/devices").use { assertEquals(401, it.code) }
        assertNull(store.access.value)
        assertNull(store.refresh.value)
    }

    @Test
    fun `refresh gagal karena server error mempertahankan sesi`() {
        refreshResponse = { MockResponse().setResponseCode(503) }
        get("/devices").use { assertEquals(401, it.code) }
        assertEquals("old-refresh", store.refresh.value)
    }

    @Test
    fun `login salah tidak memicu refresh`() {
        get("/auth/login").use { assertEquals(401, it.code) }
        assertEquals(0, refreshCalls.get())
        assertEquals("old-refresh", store.refresh.value)
    }

    @Test
    fun `tanpa refresh token tidak mencoba refresh`() {
        store.refresh.value = null
        get("/devices").use { assertEquals(401, it.code) }
        assertEquals(0, refreshCalls.get())
    }

    @Test
    fun `request bersamaan hanya menghasilkan satu refresh`() {
        refreshResponse = {
            MockResponse().setBody("""{"success":true,"data":{"accessToken":"new-access","refreshToken":"new-refresh"},"message":"OK"}""")
                .setBodyDelay(200, TimeUnit.MILLISECONDS)
        }
        val pool = Executors.newFixedThreadPool(5)
        val done = CountDownLatch(5)
        val codes = java.util.Collections.synchronizedList(mutableListOf<Int>())
        repeat(5) {
            pool.execute {
                get("/devices").use { codes += it.code }
                done.countDown()
            }
        }
        done.await(20, TimeUnit.SECONDS)
        pool.shutdown()
        assertEquals(List(5) { 200 }, codes)
        assertEquals(1, refreshCalls.get())
    }
}
