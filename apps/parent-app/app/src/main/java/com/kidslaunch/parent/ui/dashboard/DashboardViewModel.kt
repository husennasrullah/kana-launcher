package com.kidslaunch.parent.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.local.AuthDataStore
import com.kidslaunch.parent.data.repository.DeviceOverview
import com.kidslaunch.parent.data.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class DashboardUiState(
    /** True hanya untuk pemuatan pertama (belum ada data); polling berikutnya senyap. */
    val loading: Boolean = true,
    val devices: List<DeviceOverview> = emptyList(),
    val error: String? = null,
    val updatedAt: Instant = Instant.now(),
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: DeviceRepository,
    auth: AuthDataStore,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()
    val parentName = auth.profile.map { it?.name }

    /**
     * Dipanggil UI tiap 30 detik saat layar terlihat. Bila refresh gagal tetapi data lama ada, data lama
     * dipertahankan dan error hanya jadi pesan ringan (bukan layar error penuh).
     */
    suspend fun refresh() {
        val now = Instant.now()
        repository.loadOverview(now).fold(
            onSuccess = { list -> _state.update { DashboardUiState(loading = false, devices = list, updatedAt = now) } },
            onFailure = { e -> _state.update { it.copy(loading = false, error = e.message, updatedAt = now) } },
        )
    }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { refresh() }
    }
}
