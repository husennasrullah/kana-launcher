package com.kidslaunch.parent.ui.reports

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.parent.data.remote.dto.UsageSummaryDto
import com.kidslaunch.parent.data.repository.DeviceRepository
import com.kidslaunch.parent.data.repository.ReportRepository
import com.kidslaunch.parent.data.repository.SubscriptionRepository
import com.kidslaunch.parent.data.repository.WhitelistRepository
import com.kidslaunch.parent.data.repository.UserFacingException
import com.kidslaunch.parent.domain.ReportRange
import com.kidslaunch.parent.domain.WIB
import com.kidslaunch.parent.domain.dateParams
import com.kidslaunch.parent.domain.isRangeAllowed
import com.kidslaunch.parent.domain.selectReportDevice
import com.kidslaunch.shared.SubscriptionTier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ReportUiState(
    val loading: Boolean = true,
    val devices: List<ChildDeviceDto> = emptyList(),
    val deviceId: String? = null,
    val deviceName: String? = null,
    val range: ReportRange = ReportRange.Day,
    val tier: SubscriptionTier? = null,
    val summary: UsageSummaryDto? = null,
    val error: String? = null,
    val paywall: Boolean = false,
    val icons: Map<String, String> = emptyMap(),
)

/** Tab Laporan memilih satu anak; route dari detail tetap terkunci ke anak tersebut. */
@HiltViewModel
class ReportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reports: ReportRepository,
    private val devices: DeviceRepository,
    private val subscriptions: SubscriptionRepository,
    private val apps: WhitelistRepository,
) : ViewModel() {

    private val argDeviceId: String? = savedStateHandle["deviceId"]
    private val _state = MutableStateFlow(ReportUiState(deviceId = argDeviceId))
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    private val _noDevice = MutableStateFlow(false)
    val noDevice: StateFlow<Boolean> = _noDevice.asStateFlow()

    private var loadJob: Job? = null

    fun selectDevice(id: String) {
        if (argDeviceId != null || id == _state.value.deviceId || _state.value.devices.none { it.id == id }) return
        _state.update { it.copy(deviceId = id, deviceName = it.devices.first { d -> d.id == id }.deviceName, summary = null) }
        load()
    }

    fun select(range: ReportRange) {
        val current = _state.value
        if (range == current.range) return
        loadJob?.cancel()
        if (!isRangeAllowed(range, current.tier)) {
            _state.update { it.copy(range = range, paywall = true, summary = null, loading = false, error = null) }
            return
        }
        _state.update { it.copy(range = range, summary = null) }
        load()
    }

    /** Dipanggil saat layar terlihat; pembaruan lama tidak boleh menimpa pilihan terbaru. */
    fun load() {
        loadJob?.cancel()
        _state.update { it.copy(loading = true, error = null, paywall = false) }
        loadJob = viewModelScope.launch {
            val tier = subscriptions.getStatus().getOrNull()?.tier ?: _state.value.tier
            val list = devices.getDevices().getOrElse { e ->
                _noDevice.value = false
                _state.update { it.copy(loading = false, error = e.message) }
                return@launch
            }
            val device = selectReportDevice(list, argDeviceId, _state.value.deviceId)
            val id = device?.id
            _noDevice.value = list.isEmpty()
            _state.update {
                it.copy(devices = list, deviceId = id, deviceName = device?.deviceName, tier = tier,
                    summary = if (id == it.deviceId) it.summary else null)
            }
            if (id == null) {
                _state.update { it.copy(loading = false, summary = null, error = if (list.isEmpty()) null else "Perangkat tidak ditemukan") }
                return@launch
            }
            val range = _state.value.range
            if (!isRangeAllowed(range, tier)) {
                _state.update { it.copy(loading = false, paywall = true, summary = null) }
                return@launch
            }
            val (from, to) = dateParams(range, LocalDate.now(WIB))
            reports.getUsage(id, from, to).fold(
                onSuccess = { summary ->
                    val icons = summary.icons ?: apps.getIcons(id)
                    _state.update { it.copy(loading = false, summary = summary, icons = icons) }
                },
                onFailure = { e ->
                    val limit = (e as? UserFacingException)?.isTierLimit == true
                    _state.update { it.copy(loading = false, error = e.message, paywall = limit, summary = null) }
                },
            )
        }
    }
}
