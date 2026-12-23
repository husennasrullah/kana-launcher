package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.parent.data.remote.dto.PairingCodeDto
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.data.remote.dto.UpdateDeviceRequest
import com.kidslaunch.parent.data.remote.dto.UsageAppDto
import com.kidslaunch.parent.data.remote.dto.UsageDayDto
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.parent.domain.ScreenTimeStatus
import com.kidslaunch.parent.domain.dayOfWeekIndex
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Ringkasan satu device untuk kartu dashboard. [status] null bila data pemakaian gagal diambil. */
data class DeviceOverview(
    val device: ChildDeviceDto,
    val status: ScreenTimeStatus?,
    /** App dengan durasi terbanyak hari ini. Backend tidak menyediakan "app yang sedang aktif". */
    val topApp: UsageAppDto?,
    val topIcon: String? = null,
)

/** Rincian satu device. Tiap bagian bisa gagal sendiri-sendiri; kegagalan dicatat di [warnings]. */
data class DeviceDetail(
    val device: ChildDeviceDto,
    val apps: List<WhitelistedAppDto>,
    val rules: List<ScreenTimeRuleDto>,
    val today: UsageDayDto?,
    val status: ScreenTimeStatus?,
    val warnings: List<String>,
    val icons: Map<String, String> = emptyMap(),
    val rulesAvailable: Boolean = true,
)

@Singleton
class DeviceRepository @Inject constructor(
    private val api: ApiService,
) {
    suspend fun getDevices(): Result<List<ChildDeviceDto>> = apiCall { api.getDevices().requireData() }

    suspend fun generatePairingCode(): Result<PairingCodeDto> = apiCall { api.generatePairingCode().requireData() }

    suspend fun rename(id: String, name: String): Result<ChildDeviceDto> =
        apiCall { api.updateDevice(id, UpdateDeviceRequest(name.trim())).requireData() }

    suspend fun delete(id: String): Result<Unit> = apiCall {
        api.deleteDevice(id)
        Unit
    }

    /** Daftar device + pemakaian hari ini. Kegagalan satu device tidak menggagalkan yang lain. */
    suspend fun loadOverview(now: Instant = Instant.now()): Result<List<DeviceOverview>> = apiCall {
        val devices = api.getDevices().requireData()
        coroutineScope {
            devices.map { device ->
                async {
                    val usage = runCatching { api.getUsage(device.id, null, null).requireData() }.getOrNull()
                    val rules = runCatching { api.getRules(device.id).requireData() }.getOrNull()
                    val today = usage?.days?.lastOrNull()
                    val topApp = today?.apps?.maxByOrNull { it.seconds }
                    DeviceOverview(
                        device = device,
                        status = if (usage == null || rules == null) null else statusFor(today, rules, now, usage.extraMinutesToday),
                        topApp = topApp,
                        topIcon = usage?.icons?.get(topApp?.packageName),
                    )
                }
            }.map { it.await() }
        }
    }

    suspend fun loadDetail(deviceId: String, now: Instant = Instant.now()): Result<DeviceDetail> = apiCall {
        coroutineScope {
            val devices = async { api.getDevices().requireData() }
            val apps = async { runCatching { api.getApps(deviceId).requireData() } }
            val rules = async { runCatching { api.getRules(deviceId).requireData() } }
            val usage = async { runCatching { api.getUsage(deviceId, null, null).requireData() } }

            val device = devices.await().firstOrNull { it.id == deviceId }
                ?: throw UserFacingException("HP anak tidak ditemukan", statusCode = 404)
            val appsR = apps.await()
            val rulesR = rules.await()
            val usageR = usage.await()
            val usageSummary = usageR.getOrNull()
            val today = usageSummary?.days?.lastOrNull()

            DeviceDetail(
                device = device,
                apps = appsR.getOrDefault(emptyList()),
                rules = rulesR.getOrDefault(emptyList()),
                rulesAvailable = rulesR.isSuccess,
                today = today,
                icons = usageSummary?.icons.orEmpty(),
                status = rulesR.getOrNull()?.let { rules ->
                    usageSummary?.let { statusFor(today, rules, now, it.extraMinutesToday) }
                },
                warnings = listOfNotNull(
                    appsR.exceptionOrNull()?.let { "Daftar app: ${it.toUserFacing().message}" },
                    rulesR.exceptionOrNull()?.let { "Aturan: ${it.toUserFacing().message}" },
                    usageR.exceptionOrNull()?.let { "Pemakaian: ${it.toUserFacing().message}" },
                ),
            )
        }
    }

    private fun statusFor(today: UsageDayDto?, rules: List<ScreenTimeRuleDto>, now: Instant, extraMinutes: Int): ScreenTimeStatus {
        val dow = dayOfWeekIndex(now)
        val limit = rules.firstOrNull { it.dayOfWeek == dow }?.totalDailyLimitMinutes
        return ScreenTimeStatus(usedSeconds = today?.totalSeconds ?: 0, limitMinutes = limit?.plus(extraMinutes))
    }
}
