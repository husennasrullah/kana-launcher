package com.kidslaunch.parent.ui.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.parent.data.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DevicesUiState(
    val loading: Boolean = true,
    val devices: List<ChildDeviceDto> = emptyList(),
    val error: String? = null,
    val busy: Boolean = false,
)

/** Tab "Device": daftar semua device, ganti nama, hapus. */
@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val repository: DeviceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DevicesUiState())
    val state: StateFlow<DevicesUiState> = _state.asStateFlow()

    suspend fun refresh() {
        repository.getDevices().fold(
            onSuccess = { list -> _state.update { it.copy(loading = false, devices = list, error = null) } },
            onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
        )
    }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { refresh() }
    }

    fun rename(id: String, name: String) = mutate { repository.rename(id, name).map { } }

    fun delete(id: String) = mutate { repository.delete(id) }

    fun errorShown() = _state.update { it.copy(error = null) }

    private fun mutate(call: suspend () -> Result<Unit>) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = call()
            _state.update { it.copy(busy = false, error = result.exceptionOrNull()?.message) }
            if (result.isSuccess) refresh()
        }
    }
}
