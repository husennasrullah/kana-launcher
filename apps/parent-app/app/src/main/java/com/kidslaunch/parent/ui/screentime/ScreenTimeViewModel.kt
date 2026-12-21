package com.kidslaunch.parent.ui.screentime

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.ScreenTimeRuleDto
import com.kidslaunch.parent.data.repository.ScreenTimeRepository
import com.kidslaunch.parent.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScreenTimeUiState(
    val loading: Boolean = true,
    /** Kunci = dayOfWeek (0 = Minggu). */
    val rules: Map<Int, ScreenTimeRuleDto> = emptyMap(),
    val error: String? = null,
    val actionError: String? = null,
    val saving: Boolean = false,
)

@HiltViewModel
class ScreenTimeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ScreenTimeRepository,
) : ViewModel() {

    private val deviceId: String = checkNotNull(savedStateHandle[Screen.DeviceDetail.ARG])

    private val _state = MutableStateFlow(ScreenTimeUiState())
    val state: StateFlow<ScreenTimeUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repository.getRules(deviceId).fold(
                onSuccess = { list -> _state.update { it.copy(loading = false, rules = list.associateBy { r -> r.dayOfWeek }) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
            )
        }
    }

    /** [onDone] dipanggil bila sukses supaya dialog bisa ditutup; bila gagal dialog tetap terbuka. */
    fun save(day: Int, from: String, until: String, limit: Int, onDone: () -> Unit) = act(onDone) {
        repository.upsert(deviceId, day, from, until, limit).map { rule ->
            _state.update { it.copy(rules = it.rules + (day to rule)) }
        }
    }

    fun delete(day: Int, onDone: () -> Unit) = act(onDone) {
        repository.delete(deviceId, day).map { _state.update { it.copy(rules = it.rules - day) } }
    }

    fun actionErrorShown() = _state.update { it.copy(actionError = null) }

    private fun act(onDone: () -> Unit, call: suspend () -> Result<Unit>) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val r = call()
            _state.update { it.copy(saving = false, actionError = r.exceptionOrNull()?.message) }
            if (r.isSuccess) onDone()
        }
    }
}
