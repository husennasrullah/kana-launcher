package com.kidslaunch.parent.ui.devicedetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.DeviceDetail
import com.kidslaunch.parent.data.repository.DeviceRepository
import com.kidslaunch.parent.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceDetailUiState(
    val loading: Boolean = true,
    val detail: DeviceDetail? = null,
    val error: String? = null,
)

@HiltViewModel
class DeviceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: DeviceRepository,
) : ViewModel() {

    val deviceId: String = checkNotNull(savedStateHandle[Screen.DeviceDetail.ARG])

    private val _state = MutableStateFlow(DeviceDetailUiState())
    val state: StateFlow<DeviceDetailUiState> = _state.asStateFlow()

    /** Dipanggil UI saat layar terlihat; data lama dipertahankan bila pembaruan gagal. */
    suspend fun refresh() {
        repository.loadDetail(deviceId).fold(
            onSuccess = { d -> _state.update { DeviceDetailUiState(loading = false, detail = d) } },
            onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
        )
    }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { refresh() }
    }
}
