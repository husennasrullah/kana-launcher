package com.kidslaunch.launcher.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.launcher.data.repository.PinRepository
import com.kidslaunch.launcher.domain.PinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PinSetupStep { ENTER, CONFIRM }

data class PinSetupUiState(
    val step: PinSetupStep = PinSetupStep.ENTER,
    val input: String = "",
    val error: String? = null,
    val shakeTrigger: Int = 0,
)

/** Orang tua membuat PIN 6 digit (dua kali) setelah pairing. PIN dipakai untuk keluar dari mode anak. */
@HiltViewModel
class PinSetupViewModel @Inject constructor(
    private val pins: PinRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PinSetupUiState())
    val state: StateFlow<PinSetupUiState> = _state.asStateFlow()

    private var firstEntry: String = ""

    fun onDigit(d: Char) {
        val s = _state.value
        if (s.input.length >= PinHasher.PIN_LENGTH) return
        val next = s.input + d
        _state.update { it.copy(input = next, error = null) }
        if (next.length == PinHasher.PIN_LENGTH) onComplete(next)
    }

    fun onDelete() {
        _state.update { it.copy(input = it.input.dropLast(1), error = null) }
    }

    private fun onComplete(pin: String) {
        when (_state.value.step) {
            PinSetupStep.ENTER -> {
                firstEntry = pin
                _state.update { it.copy(step = PinSetupStep.CONFIRM, input = "") }
            }
            PinSetupStep.CONFIRM -> {
                if (pin == firstEntry) {
                    // Setelah PIN tersimpan, navigasi pindah sendiri karena pinHash di DataStore terisi
                    viewModelScope.launch { pins.savePin(pin) }
                } else {
                    firstEntry = ""
                    _state.update {
                        PinSetupUiState(error = "PIN tidak sama, ulangi dari awal", shakeTrigger = it.shakeTrigger + 1)
                    }
                }
            }
        }
    }
}
