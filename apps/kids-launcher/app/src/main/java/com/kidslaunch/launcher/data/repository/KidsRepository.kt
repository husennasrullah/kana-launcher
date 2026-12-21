package com.kidslaunch.launcher.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.kidslaunch.launcher.BuildConfig
import com.kidslaunch.launcher.data.local.dao.UsageEventDao
import com.kidslaunch.launcher.data.local.dao.WhitelistedAppDao
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.local.datastore.PairingInfo
import com.kidslaunch.launcher.data.local.entity.WhitelistedAppEntity
import com.kidslaunch.launcher.data.remote.ApiService
import com.kidslaunch.launcher.data.remote.dto.BlockedAttemptRequest
import com.kidslaunch.launcher.data.remote.dto.PairRequest
import com.kidslaunch.launcher.data.remote.dto.RemoteCommandDto
import com.kidslaunch.launcher.data.remote.dto.SyncUsageRequest
import com.kidslaunch.launcher.data.remote.dto.UpdateFcmTokenRequest
import com.kidslaunch.launcher.data.remote.dto.UsageEventRequest
import com.kidslaunch.launcher.data.local.entity.UsageEventEntity
import com.kidslaunch.launcher.domain.CommandEffect
import com.kidslaunch.launcher.domain.CommandInterpreter
import com.kidslaunch.launcher.domain.TrackedEvent
import com.kidslaunch.shared.CommandType
import com.kidslaunch.launcher.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.launcher.domain.ScreenTimeCalculator
import com.kidslaunch.launcher.domain.ScreenTimeRule
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.domain.WIB
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class ConfigSyncStatus(val syncing: Boolean = false, val error: String? = null)

/** Error yang pesannya aman ditampilkan langsung ke pengguna. */
class UserFacingException(message: String, val unauthorized: Boolean = false) : Exception(message)

@Singleton
class KidsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
    private val settings: ChildSettingsDataStore,
    private val whitelistDao: WhitelistedAppDao,
    private val usageDao: UsageEventDao,
    private val gson: Gson,
) {

    private val refreshMutex = Mutex()
    private val _configSyncStatus = MutableStateFlow(ConfigSyncStatus())
    val configSyncStatus = _configSyncStatus.asStateFlow()

    // ---- Pairing ----

    suspend fun pair(code: String, childName: String): Result<Unit> = safeCall {
        val response = api.pair(PairRequest(code = code, fcmToken = fetchFcmToken(), deviceName = childName))
        val data = response.data ?: throw UserFacingException("Respons server tidak lengkap")
        settings.savePairing(PairingInfo(data.deviceId, data.deviceName, data.deviceToken))
        com.kidslaunch.launcher.service.SyncScheduler.syncInstalledApps(context)
    }

    /**
     * Server mewajibkan fcmToken tidak kosong. Bila Firebase belum dikonfigurasi (tanpa google-services.json)
     * dipakai placeholder; token asli dikirim ulang lewat `KidsFcmService.onNewToken` setelah Firebase aktif.
     */
    private suspend fun fetchFcmToken(): String {
        if (FirebaseApp.getApps(context).isEmpty()) return FCM_PLACEHOLDER
        return suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                cont.resume(task.result?.takeIf { task.isSuccessful && it.isNotBlank() } ?: FCM_PLACEHOLDER)
            }
        }
    }

    /** Dipanggil saat server membalas 401 (device dihapus orang tua): kembali ke layar pairing. */
    suspend fun unpair() {
        settings.clearAll()
        whitelistDao.clear()
    }

    // ---- Sinkronisasi data baca (whitelist + aturan screen time) ----

    /** Serialize foreground, service and worker refreshes; failed requests preserve the cache. */
    suspend fun refresh(): Result<Unit> = refreshMutex.withLock {
        _configSyncStatus.value = _configSyncStatus.value.copy(syncing = true)
        try {
            val result = safeCall {
                val apps = api.getWhitelist().data
                    ?: throw UserFacingException("Daftar aplikasi dari server tidak lengkap")
                val rules = api.getScreenTimeRules().data
                    ?: throw UserFacingException("Aturan waktu dari server tidak lengkap")
                whitelistDao.replaceAll(apps.map {
                    WhitelistedAppEntity(
                        packageName = it.packageName, serverId = it.id, appName = it.appName,
                        appIconUrl = it.appIconUrl, dailyLimitMinutes = it.dailyLimitMinutes, isEnabled = it.isEnabled,
                    )
                })
                settings.pruneBlockedPackages(apps.map { it.packageName }.toSet())
                settings.saveScreenTimeRulesJson(gson.toJson(rules))
                settings.saveLastSyncAt(System.currentTimeMillis())
            }
            _configSyncStatus.value = ConfigSyncStatus(error = result.exceptionOrNull()?.message)
            if ((result.exceptionOrNull() as? UserFacingException)?.unauthorized == true) unpair()
            result
        } finally {
            _configSyncStatus.value = _configSyncStatus.value.copy(syncing = false)
        }
    }

    fun observeEnabledApps(): Flow<List<WhitelistedAppEntity>> = whitelistDao.observeEnabled()

    fun observeRules(): Flow<List<ScreenTimeRule>> = settings.screenTimeRulesJson.map { json ->
        if (json.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val type = object : TypeToken<List<ScreenTimeRuleDto>>() {}.type
                gson.fromJson<List<ScreenTimeRuleDto>>(json, type).map {
                    ScreenTimeRule(
                        dayOfWeek = it.dayOfWeek,
                        allowedFrom = LocalTime.parse(it.allowedFrom),
                        allowedUntil = LocalTime.parse(it.allowedUntil),
                        totalDailyLimitMinutes = it.totalDailyLimitMinutes,
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    /** Status screen time, dihitung ulang tiap 30 detik dan saat aturan berubah. */
    fun screenTimeState(): Flow<ScreenTimeState> =
        combine(observeRules(), settings.extraMinutes, settings.extraMinutesDate, ticker(TICK_MILLIS)) { rules, extra, extraDate, _ ->
            val now = ZonedDateTime.now(WIB)
            val dayStart = now.toLocalDate().atStartOfDay(WIB)
            val usedSeconds = usageDao.sumDurationSeconds(
                fromMillis = dayStart.toInstant().toEpochMilli(),
                toMillis = dayStart.plusDays(1).toInstant().toEpochMilli(),
            )
            // Tambahan EXTEND_TIME hanya berlaku di hari (WIB) saat command dieksekusi
            val extraToday = if (extraDate == now.toLocalDate().toString()) extra else 0
            ScreenTimeCalculator.calculate(rules, usedSeconds, now, extraToday)
        }

    // ---- Usage ----

    suspend fun recordUsage(events: List<TrackedEvent>) {
        events.forEach {
            usageDao.insert(
                UsageEventEntity(
                    packageName = it.packageName,
                    durationSeconds = it.durationSeconds,
                    eventType = it.eventType,
                    occurredAtMillis = it.occurredAtMillis,
                ),
            )
        }
    }

    /**
     * Kirim event yang belum ter-sync ke `POST /usage` (maks 500 per request), ulangi sampai habis.
     * Event ditandai synced hanya bila server menerima, jadi gagal di tengah jalan tidak menghilangkan data
     * (paling buruk terkirim dobel bila respons hilang di jaringan; server tidak punya idempotency key).
     */
    suspend fun syncUsage(): Result<Int> = safeCall {
        var total = 0
        while (true) {
            val batch = usageDao.getUnsynced(SYNC_BATCH)
            if (batch.isEmpty()) break
            api.syncUsage(
                SyncUsageRequest(
                    batch.map {
                        UsageEventRequest(
                            packageName = it.packageName,
                            durationSeconds = it.durationSeconds,
                            eventType = it.eventType,
                            timestamp = Instant.ofEpochMilli(it.occurredAtMillis).toString(),
                        )
                    },
                ),
            )
            usageDao.markSynced(batch.map { it.id })
            total += batch.size
            if (batch.size < SYNC_BATCH) break
        }
        usageDao.deleteSyncedBefore(System.currentTimeMillis() - RETENTION_MILLIS)
        total
    }.also { handleUnauthorized(it) }

    /** Kirim ulang FCM token terbaru (mis. setelah Firebase aktif atau token berganti). */
    suspend fun pushFcmToken(): Result<Unit> = safeCall {
        if (FirebaseApp.getApps(context).isEmpty()) return@safeCall
        val token = fetchFcmToken()
        if (token != FCM_PLACEHOLDER) api.updateFcmToken(UpdateFcmTokenRequest(token))
        Unit
    }

    // ---- Remote command ----

    /**
     * Eksekusi satu command lalu ack. Idempotent di sisi server (ack ulang tetap sukses), jadi aman
     * dipanggil dari FCM maupun polling untuk command yang sama. Command berlebih dengan payload rusak
     * tetap di-ack supaya tidak diambil ulang selamanya.
     */
    suspend fun executeCommand(id: String, type: CommandType, payload: JsonObject?): Result<Unit> = safeCall {
        // Efek hanya dijalankan sekali per id (FCM dan polling bisa membawa command yang sama)
        if (settings.claimCommand(id)) {
            when (val effect = CommandInterpreter.interpret(type, payload)) {
                CommandEffect.Lock -> settings.setRemoteLocked(true)
                CommandEffect.Unlock -> settings.setRemoteLocked(false)
                is CommandEffect.ShowMessage -> settings.savePendingMessage(effect.message)
                is CommandEffect.ExtendTime ->
                    settings.addExtraMinutes(effect.minutes, ZonedDateTime.now(WIB).toLocalDate().toString())
                is CommandEffect.BlockApp -> settings.addBlockedPackage(effect.packageName)
                is CommandEffect.Invalid -> Unit
            }
        }
        // Ack selalu dicoba, juga untuk command yang sudah ditangani (idempotent di server)
        api.ackCommand(id)
        Unit
    }.also { handleUnauthorized(it) }

    /** Fallback bila FCM tidak sampai: ambil command PENDING/DELIVERED lalu eksekusi berurutan. */
    suspend fun pollPendingCommands(): Result<Int> = safeCall {
        val pending: List<RemoteCommandDto> = api.getPendingCommands().data.orEmpty()
        var executed = 0
        for (cmd in pending) {
            if (executeCommand(cmd.id, cmd.commandType, cmd.payload).isSuccess) executed++
        }
        executed
    }.also { handleUnauthorized(it) }

    // ---- Pemblokiran app ----

    /** Package yang boleh dibuka: whitelist aktif dikurangi yang diblokir lewat BLOCK_APP. */
    fun observeAllowedPackages(): Flow<Set<String>> =
        combine(whitelistDao.observeEnabled(), settings.blockedPackages) { apps, blocked ->
            apps.map { it.packageName }.toSet() - blocked
        }

    /** Lapor ke orang tua bahwa anak mencoba membuka [packageName] yang tidak diizinkan. */
    suspend fun reportBlockedAttempt(packageName: String): Result<Unit> = safeCall {
        api.reportBlockedAttempt(BlockedAttemptRequest(packageName))
        Unit
    }

    private suspend fun handleUnauthorized(result: Result<*>) {
        if ((result.exceptionOrNull() as? UserFacingException)?.unauthorized == true) unpair()
    }

    // ---- Lapor ke orang tua ----

    /**
     * Tombol "Minta Izin ke Ayah/Bunda". Backend belum punya endpoint khusus, jadi memakai
     * `POST /device/blocked-attempt` dengan package launcher sendiri (throttle server 10 menit).
     */
    suspend fun requestMoreTime(): Result<Unit> = safeCall {
        api.reportBlockedAttempt(BlockedAttemptRequest(BuildConfig.APPLICATION_ID))
        Unit
    }

    // ---- Util ----

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(toUserFacing(e))
        }
    }

    private fun toUserFacing(e: Throwable): UserFacingException = when (e) {
        is UserFacingException -> e
        is HttpException -> UserFacingException(
            serverMessage(e) ?: "Terjadi kesalahan (${e.code()})",
            unauthorized = e.code() == 401,
        )
        is IOException -> UserFacingException("Tidak bisa terhubung ke server. Cek koneksi internet.")
        else -> UserFacingException(e.message ?: "Terjadi kesalahan")
    }

    /** Error server berbentuk `{ success:false, message, statusCode, ... }`. */
    private fun serverMessage(e: HttpException): String? = runCatching {
        val body = e.response()?.errorBody()?.string().orEmpty()
        (JsonParser.parseString(body) as? JsonObject)?.get("message")?.asString
    }.getOrNull()

    private fun ticker(periodMillis: Long): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(periodMillis)
        }
    }

    private companion object {
        const val TICK_MILLIS = 30_000L
        const val SYNC_BATCH = 500
        const val RETENTION_MILLIS = 7L * 24 * 60 * 60 * 1000
        const val FCM_PLACEHOLDER = "no-fcm-token"
    }
}
