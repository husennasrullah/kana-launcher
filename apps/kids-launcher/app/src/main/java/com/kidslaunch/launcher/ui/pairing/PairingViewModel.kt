package com.kidslaunch.launcher.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.launcher.data.repository.KidsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PairingUiState(
    val code: String = "",
    val childName: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val canSubmit: Boolean get() = code.length == CODE_LENGTH && childName.isNotBlank() && !isLoading

    companion object {
        const val CODE_LENGTH = 6
        const val NAME_MAX = 100
    }
}

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val repository: KidsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    fun onCodeChange(input: String) {
        val cleaned = input.uppercase().filter { it.isLetterOrDigit() }.take(PairingUiState.CODE_LENGTH)
        _state.update { it.copy(code = cleaned, error = null) }
    }

    fun onNameChange(input: String) {
        _state.update { it.copy(childName = input.take(PairingUiState.NAME_MAX), error = null) }
    }

    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.pair(current.code, current.childName.trim())
                .onSuccess {
                    // Status "sudah dipasangkan" di DataStore membuat navigasi pindah sendiri
                    _state.update { it.copy(isLoading = false) }
                }
                .onFailure { e ->
                    _state.update { it.copy(isLoading = false, error = e.message ?: "Gagal terhubung") }
                }
        }
    }
}
