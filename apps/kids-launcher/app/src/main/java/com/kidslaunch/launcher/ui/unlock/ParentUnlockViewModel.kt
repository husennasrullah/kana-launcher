package com.kidslaunch.launcher.ui.unlock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.launcher.data.repository.PinRepository
import com.kidslaunch.launcher.data.repository.PinResult
import com.kidslaunch.launcher.domain.PinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentUnlockUiState(
    val input: String = "",
    val message: String? = null,
    /** Naik 1 setiap PIN salah → memicu animasi shake. */
    val shakeTrigger: Int = 0,
    /** > 0 saat terkunci (3x salah). */
    val lockoutSecondsLeft: Int = 0,
    val unlocked: Boolean = false,
) {
    val isLockedOut: Boolean get() = lockoutSecondsLeft > 0
}

@HiltViewModel
class ParentUnlockViewModel @Inject constructor(
    private val pins: PinRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ParentUnlockUiState())
    val state: StateFlow<ParentUnlockUiState> = _state.asStateFlow()

    private var countdown: Job? = null

    init {
        // Lockout bertahan walau app ditutup, jadi cek saat dialog dibuka
        viewModelScope.launch {
            val left = pins.lockoutSecondsLeft()
            if (left > 0) startCountdown(left)
        }
    }

    fun onDigit(d: Char) {
        val s = _state.value
        if (s.isLockedOut || s.input.length >= PinHasher.PIN_LENGTH) return
        val next = s.input + d
        _state.update { it.copy(input = next, message = null) }
        if (next.length == PinHasher.PIN_LENGTH) verify(next)
    }

    fun onDelete() {
        if (_state.value.isLockedOut) return
        _state.update { it.copy(input = it.input.dropLast(1), message = null) }
    }

    private fun verify(pin: String) {
        viewModelScope.launch {
            when (val result = pins.verify(pin)) {
                PinResult.Success -> _state.update { it.copy(unlocked = true, input = "") }
                is PinResult.Wrong -> _state.update {
                    it.copy(
                        input = "",
                        shakeTrigger = it.shakeTrigger + 1,
                        message = "PIN salah. Sisa percobaan: ${result.attemptsLeft}",
                    )
                }
                is PinResult.LockedOut -> {
                    _state.update { it.copy(input = "", shakeTrigger = it.shakeTrigger + 1) }
                    startCountdown(result.secondsLeft)
                }
                PinResult.NotSet -> _state.update { it.copy(input = "", message = "PIN belum dibuat") }
            }
        }
    }

    private fun startCountdown(seconds: Int) {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                _state.update { it.copy(lockoutSecondsLeft = left, message = "Terlalu banyak salah. Coba lagi dalam $left detik") }
                delay(1_000)
                left--
            }
            _state.update { it.copy(lockoutSecondsLeft = 0, message = null) }
        }
    }
}
