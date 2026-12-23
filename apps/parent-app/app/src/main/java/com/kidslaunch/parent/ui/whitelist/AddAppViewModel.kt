package com.kidslaunch.parent.ui.whitelist

import com.kidslaunch.parent.domain.InstalledApp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.WhitelistRepository
import com.kidslaunch.parent.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddAppUiState(
    val loading: Boolean = true,
    /** Package name yang sudah ada di whitelist (untuk menyembunyikan saran). */
    val existing: Set<String> = emptySet(),
    val apps: List<InstalledApp> = emptyList(),
    val syncedAt: String? = null,
    val refreshing: Boolean = false,
    val adding: Boolean = false,
    val error: String? = null,
    /** True bila server menolak karena batas tier. */
    val tierLimit: Boolean = false,
    val added: Boolean = false,
)

@HiltViewModel
class AddAppViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WhitelistRepository,
) : ViewModel() {

    private val deviceId: String = checkNotNull(savedStateHandle[Screen.DeviceDetail.ARG])

    private val _state = MutableStateFlow(AddAppUiState())
    val state: StateFlow<AddAppUiState> = _state.asStateFlow()

    private val refreshMutex = Mutex()

    init { reload() }

    fun reload() { viewModelScope.launch { refresh() } }

    suspend fun refresh() {
        if (!refreshMutex.tryLock()) return
        try {
            _state.update { it.copy(refreshing = true) }
            val (selected, inventory) = coroutineScope {
                val selected = async { repository.getApps(deviceId) }
                val inventory = async { repository.getInstalledApps(deviceId) }
                selected.await() to inventory.await()
            }
            val error = selected.exceptionOrNull() ?: inventory.exceptionOrNull()
            if (error != null) {
                _state.update { it.copy(loading = false, refreshing = false, error = error.message) }
            } else {
                val snapshot = inventory.getOrThrow()
                _state.update { it.copy(loading = false, refreshing = false, error = null,
                    existing = selected.getOrThrow().map { app -> app.packageName }.toSet(),
                    apps = snapshot.apps.map { app -> InstalledApp(app.packageName, app.appName, app.icon) }, syncedAt = snapshot.syncedAt) }
            }
        } finally {
            refreshMutex.unlock()
        }
    }

    fun add(packageName: String, appName: String) {
        if (_state.value.adding) return
        _state.update { it.copy(adding = true, error = null, tierLimit = false) }
        viewModelScope.launch {
            repository.addApp(deviceId, packageName, appName).fold(
                onSuccess = { _state.update { s -> s.copy(adding = false, added = true) } },
                onFailure = { e ->
                    val limit = (e as? com.kidslaunch.parent.data.repository.UserFacingException)?.isTierLimit == true
                    _state.update { it.copy(adding = false, error = e.message, tierLimit = limit) }
                },
            )
        }
    }

    fun errorShown() = _state.update { it.copy(error = null, tierLimit = false) }
}
