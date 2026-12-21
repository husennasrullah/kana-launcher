package com.kidslaunch.parent.ui.whitelist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.parent.data.repository.SubscriptionRepository
import com.kidslaunch.parent.data.repository.WhitelistRepository
import com.kidslaunch.parent.domain.isAtAppLimit
import com.kidslaunch.parent.ui.navigation.Screen
import com.kidslaunch.shared.SubscriptionTier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WhitelistUiState(
    val loading: Boolean = true,
    val apps: List<WhitelistedAppDto> = emptyList(),
    /** Null bila tier gagal dimuat; server tetap yang menegakkan batas. */
    val tier: SubscriptionTier? = null,
    val error: String? = null,
    /** Pesan galat aksi (toggle/hapus) untuk snackbar. */
    val actionError: String? = null,
    val busy: Boolean = false,
) {
    val atLimit: Boolean get() = isAtAppLimit(tier, apps.size)
}

@HiltViewModel
class WhitelistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WhitelistRepository,
    private val subscriptions: SubscriptionRepository,
) : ViewModel() {

    val deviceId: String = checkNotNull(savedStateHandle[Screen.DeviceDetail.ARG])

    private val _state = MutableStateFlow(WhitelistUiState())
    val state: StateFlow<WhitelistUiState> = _state.asStateFlow()

    /** Dipanggil saat layar terlihat (juga setelah kembali dari AddApp). */
    suspend fun refresh() {
        val (apps, tier) = coroutineScope {
            val a = async { repository.getApps(deviceId) }
            val t = async { subscriptions.getStatus() }
            a.await() to t.await()
        }
        apps.fold(
            onSuccess = { list ->
                _state.update {
                    it.copy(loading = false, apps = list, tier = tier.getOrNull()?.tier ?: it.tier, error = null)
                }
            },
            onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
        )
    }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { refresh() }
    }

    fun toggle(app: WhitelistedAppDto, enabled: Boolean) = act {
        repository.setEnabled(deviceId, app.id, enabled).map { updated ->
            _state.update { s -> s.copy(apps = s.apps.map { if (it.id == updated.id) updated else it }) }
        }
    }

    fun delete(app: WhitelistedAppDto) = act {
        repository.delete(deviceId, app.id).map {
            _state.update { s -> s.copy(apps = s.apps.filterNot { it.id == app.id }) }
        }
    }

    fun actionErrorShown() = _state.update { it.copy(actionError = null) }

    private fun act(call: suspend () -> Result<Unit>) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = call()
            _state.update { it.copy(busy = false, actionError = r.exceptionOrNull()?.message) }
        }
    }
}
