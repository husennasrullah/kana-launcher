package com.kidslaunch.parent.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.ProfileDto
import com.kidslaunch.parent.data.repository.AuthRepository
import com.kidslaunch.parent.data.repository.ProfileRepository
import com.kidslaunch.parent.domain.AuthValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val loading: Boolean = true,
    val profile: ProfileDto? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

/** Hasil validasi form ganti password; null = valid. */
data class PasswordErrors(val current: String?, val new: String?, val confirm: String?) {
    val valid: Boolean get() = current == null && new == null && confirm == null
}

fun validatePasswordChange(current: String, new: String, confirm: String) = PasswordErrors(
    current = AuthValidation.loginPasswordError(current),
    new = AuthValidation.newPasswordError(new)
        ?: if (new == current) "Password baru harus berbeda dari password lama" else null,
    confirm = AuthValidation.confirmPasswordError(new, confirm),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val auth: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            profiles.getMe().fold(
                onSuccess = { p -> _state.update { it.copy(loading = false, profile = p) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message) } },
            )
        }
    }

    /** [onDone] dipanggil bila sukses (dialog ditutup); bila gagal dialog tetap terbuka. */
    fun rename(name: String, onDone: () -> Unit) = run(onDone, "Nama diperbarui") {
        profiles.rename(name).map { p -> _state.update { it.copy(profile = p) } }
    }

    fun changePassword(current: String, new: String, onDone: () -> Unit) = run(onDone, "Password diganti") {
        profiles.changePassword(current, new)
    }

    /** Sesi dihapus → `MainViewModel.authState` berubah → NavGraph kembali ke Login. */
    fun logout() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch { auth.logout() }
    }

    fun messageShown() = _state.update { it.copy(message = null, error = null) }

    private fun run(onDone: () -> Unit, success: String, call: suspend () -> Result<Unit>) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null, error = null) }
        viewModelScope.launch {
            val r = call()
            _state.update { it.copy(busy = false, message = if (r.isSuccess) success else null, error = r.exceptionOrNull()?.message) }
            if (r.isSuccess) onDone()
        }
    }
}
