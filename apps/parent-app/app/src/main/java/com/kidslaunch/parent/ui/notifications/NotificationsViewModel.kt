package com.kidslaunch.parent.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.remote.dto.ParentNotificationDto
import com.kidslaunch.parent.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NotificationsState(
    val items: List<ParentNotificationDto>? = null,
    val error: String? = null,
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repository: ProfileRepository) : ViewModel() {
    private val current = MutableStateFlow(NotificationsState())
    val state = current.asStateFlow()
    private var request: Job? = null

    fun load() {
        if (request?.isActive == true) return
        request = viewModelScope.launch {
            current.value = repository.notifications().fold(
                onSuccess = { NotificationsState(items = it) },
                onFailure = { current.value.copy(error = it.message ?: "Gagal memuat notifikasi") },
            )
        }
    }
}
