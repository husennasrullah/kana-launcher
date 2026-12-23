package com.kidslaunch.parent.ui.remotecontrol

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.kidslaunch.parent.data.remote.dto.RemoteCommandDto
import com.kidslaunch.parent.data.repository.CommandRepository
import com.kidslaunch.parent.data.repository.SubscriptionRepository
import com.kidslaunch.parent.data.repository.UserFacingException
import com.kidslaunch.parent.domain.canRemoteControl
import com.kidslaunch.parent.ui.navigation.Screen
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.SubscriptionTier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteControlUiState(
    val loading: Boolean = true,
    val tier: SubscriptionTier? = null,
    val history: List<RemoteCommandDto> = emptyList(),
    /** Command yang sedang dikirim (untuk loading di tombol). */
    val sending: CommandType? = null,
    /** Umpan balik sukses singkat untuk snackbar. */
    val info: String? = null,
    val error: String? = null,
    /** Server menolak karena paket (403) → tampilkan paywall. */
    val paywall: Boolean = false,
) {
    val locked: Boolean get() = !canRemoteControl(tier) || paywall
}

@HiltViewModel
class RemoteControlViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val commands: CommandRepository,
    private val subscriptions: SubscriptionRepository,
) : ViewModel() {

    private val deviceId: String = checkNotNull(savedStateHandle[Screen.DeviceDetail.ARG])

    private val _state = MutableStateFlow(RemoteControlUiState())
    val state: StateFlow<RemoteControlUiState> = _state.asStateFlow()

    /** Dipanggil UI berkala agar status PENDING → DELIVERED → EXECUTED ikut bergerak. */
    suspend fun refresh() {
        val tier = subscriptions.getStatus().getOrNull()?.tier ?: _state.value.tier
        _state.update { it.copy(tier = tier) }
        if (!canRemoteControl(tier)) {
            _state.update { it.copy(loading = false) }
            return
        }
        val previous = _state.value.history
        commands.history(deviceId).fold(
            onSuccess = { h ->
                // A slow response must not replace a newer send or acknowledgement.
                _state.update { if (it.history === previous) it.copy(loading = false, history = h) else it }
            },
            onFailure = { e ->
                val limit = (e as? UserFacingException)?.isTierLimit == true
                _state.update { it.copy(loading = false, error = e.message, paywall = limit) }
            },
        )
    }

    fun lock() = send(CommandType.LOCK_NOW, null, "Perintah kunci dikirim")
    fun unlock() = send(CommandType.UNLOCK, null, "Perintah buka kunci dikirim")

    fun sendMessage(text: String) =
        send(CommandType.SEND_MESSAGE, JsonObject().apply { addProperty("message", text.trim()) }, "Pesan dikirim")

    fun extendTime(minutes: Int) =
        send(CommandType.EXTEND_TIME, JsonObject().apply { addProperty("minutes", minutes) }, "Waktu +$minutes menit dikirim")

    fun messageShown() = _state.update { it.copy(info = null, error = null) }

    /** Check only the newly sent command, then leave slower devices to regular polling. */
    private suspend fun checkAcknowledgement(id: String) {
        for (wait in listOf(600L, 1_200L)) {
            delay(wait)
            if (_state.value.history.none { it.id == id && it.status != CommandStatus.EXECUTED }) return
            val executed = commands.history(deviceId).getOrNull()
                ?.find { it.id == id && it.status == CommandStatus.EXECUTED } ?: continue
            _state.update { state ->
                state.copy(history = state.history.map { if (it.id == id) executed else it })
            }
            return
        }
    }

    private fun send(type: CommandType, payload: JsonObject?, successInfo: String) {
        if (_state.value.sending != null) return
        _state.update { it.copy(sending = type, error = null, info = null) }
        viewModelScope.launch {
            commands.send(deviceId, type, payload).fold(
                onSuccess = { cmd ->
                    // "Terkirim" ≠ "dijalankan": status akhir hanya dari ack HP anak
                    _state.update { state ->
                        val known = state.history.find { it.id == cmd.id && it.status == CommandStatus.EXECUTED }
                        state.copy(sending = null, info = successInfo,
                            history = listOf(known ?: cmd) + state.history.filterNot { it.id == cmd.id })
                    }
                    if (cmd.status != CommandStatus.EXECUTED) checkAcknowledgement(cmd.id)
                },
                onFailure = { e ->
                    val limit = (e as? UserFacingException)?.isTierLimit == true
                    _state.update { it.copy(sending = null, error = e.message, paywall = it.paywall || limit) }
                },
            )
        }
    }
}
