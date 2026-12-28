package com.kidslaunch.parent.ui.missions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.MissionRepository
import com.kidslaunch.parent.ui.navigation.Screen
import com.kidslaunch.shared.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MissionState(
    val board: MissionBoard? = null, val busy: Boolean = false,
    val error: String? = null, val created: Int = 0,
)

@HiltViewModel
class MissionViewModel @Inject constructor(
    saved: SavedStateHandle, private val repo: MissionRepository,
) : ViewModel() {
    private val device: String = checkNotNull(saved[Screen.DeviceDetail.ARG])
    private val current = MutableStateFlow(MissionState())
    val state = current.asStateFlow()
    private var epoch = 0

    suspend fun refresh() {
        if (current.value.busy) return
        val request = ++epoch
        val result = repo.load(device)
        if (epoch == request) current.value = current.value.copy(
            board = result.getOrNull() ?: current.value.board, error = result.exceptionOrNull()?.message,
        )
    }

    fun create(input: NewMission) = change(true) { repo.create(device, input) }
    fun decide(item: MissionItem, approve: Boolean) = change { repo.decide(device, item, approve) }
    fun stop(id: String) = change { repo.stop(device, id) }

    private fun change(creating: Boolean = false, send: suspend () -> Result<MissionBoard>) {
        if (current.value.busy) return
        epoch++
        current.value = current.value.copy(busy = true, error = null)
        viewModelScope.launch {
            val result = send()
            current.value = current.value.copy(
                board = result.getOrNull() ?: current.value.board, busy = false,
                error = result.exceptionOrNull()?.message,
                created = current.value.created + if (creating && result.isSuccess) 1 else 0,
            )
        }
    }
}
