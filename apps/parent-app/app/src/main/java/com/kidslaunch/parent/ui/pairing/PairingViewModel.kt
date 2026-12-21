package com.kidslaunch.parent.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.DeviceRepository
import com.kidslaunch.parent.domain.newlyPaired
import com.kidslaunch.parent.domain.parseInstant
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class PairingUiState(
    val loading: Boolean = true,
    val code: String? = null,
    val expiresAt: Instant? = null,
    val error: String? = null,
    /** Nama device yang baru terhubung (anak sudah memasukkan kode). */
    val pairedDeviceName: String? = null,
)

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val repository: DeviceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    private var knownDeviceIds: Set<String> = emptySet()
    private var watchJob: Job? = null

    init {
        generate()
    }

    /** Buat kode baru (kode lama otomatis hangus di server). */
    fun generate() {
        watchJob?.cancel()
        _state.update { PairingUiState(loading = true) }
        viewModelScope.launch {
            // Catat device yang sudah ada supaya device baru bisa dikenali
            repository.getDevices().onSuccess { list -> knownDeviceIds = list.map { it.id }.toSet() }

            repository.generatePairingCode().fold(
                onSuccess = { dto ->
                    val expires = parseInstant(dto.expiresAt)
                    _state.update { PairingUiState(loading = false, code = dto.code, expiresAt = expires) }
                    watchForPairing(expires)
                },
                onFailure = { e -> _state.update { PairingUiState(loading = false, error = e.message) } },
            )
        }
    }

    /**
     * Backend tidak punya event "pairing berhasil", jadi daftar device dipoll tiap 3 detik selama kode
     * berlaku. Device baru muncul = anak berhasil memasukkan kode.
     */
    private fun watchForPairing(expires: Instant?) {
        watchJob = viewModelScope.launch {
            while (expires == null || Instant.now().isBefore(expires)) {
                delay(POLL_MS)
                val devices = repository.getDevices().getOrNull() ?: continue
                val added = newlyPaired(knownDeviceIds, devices.map { it.id })
                if (added != null) {
                    val name = devices.first { it.id == added }.deviceName
                    _state.update { it.copy(pairedDeviceName = name) }
                    return@launch
                }
            }
        }
    }

    private companion object {
        const val POLL_MS = 3_000L
    }
}
