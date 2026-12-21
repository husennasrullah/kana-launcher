package com.kidslaunch.parent.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.AuthRepository
import com.kidslaunch.parent.domain.AuthValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Error per kolom (null = valid / belum divalidasi). */
data class AuthFieldErrors(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
    val confirm: String? = null,
)

data class AuthUiState(
    val loading: Boolean = false,
    val fieldErrors: AuthFieldErrors = AuthFieldErrors(),
    /** Pesan error dari server/jaringan; ditampilkan sebagai snackbar lalu di-consume. */
    val error: String? = null,
)

/**
 * Dipakai bersama Login dan Register. Sukses tidak perlu dilaporkan ke UI: token tersimpan di DataStore
 * sehingga `MainViewModel.authState` berubah dan NavGraph berpindah ke Dashboard sendiri.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        if (_state.value.loading) return
        val errors = AuthFieldErrors(
            email = AuthValidation.emailError(email),
            password = AuthValidation.loginPasswordError(password),
        )
        if (errors.hasAny()) {
            _state.update { it.copy(fieldErrors = errors, error = null) }
            return
        }
        submit { repository.login(email, password) }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        if (_state.value.loading) return
        val errors = AuthFieldErrors(
            name = AuthValidation.nameError(name),
            email = AuthValidation.emailError(email),
            password = AuthValidation.newPasswordError(password),
            confirm = AuthValidation.confirmPasswordError(password, confirm),
        )
        if (errors.hasAny()) {
            _state.update { it.copy(fieldErrors = errors, error = null) }
            return
        }
        submit { repository.register(name, email, password) }
    }

    fun errorShown() = _state.update { it.copy(error = null) }

    /** Dipanggil saat pindah antara Login ↔ Register agar error layar sebelumnya tidak terbawa. */
    fun reset() = _state.update { AuthUiState() }

    private fun submit(call: suspend () -> Result<Unit>) {
        _state.update { it.copy(loading = true, fieldErrors = AuthFieldErrors(), error = null) }
        viewModelScope.launch {
            val result = call()
            _state.update { it.copy(loading = false, error = result.exceptionOrNull()?.message) }
        }
    }

    private fun AuthFieldErrors.hasAny() = name != null || email != null || password != null || confirm != null
}
