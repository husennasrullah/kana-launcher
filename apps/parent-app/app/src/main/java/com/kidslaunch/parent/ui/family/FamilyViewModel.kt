package com.kidslaunch.parent.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.parent.data.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FamilyState(
    val page: FamilyPage = FamilyPage(), val busy: Boolean = false, val message: String? = null,
    val invite: String? = null, val preview: Pair<String,String>? = null,
)

@HiltViewModel
class FamilyViewModel @Inject constructor(private val repo: FamilyRepository): ViewModel() {
    private val data = MutableStateFlow(FamilyState())
    val state = data.asStateFlow()
    private var epoch = 0
    private var selected: String? = null

    fun hideSharedData() {
        val current = data.value
        if (current.page.device?.role == "OWNER") return
        epoch++
        data.value = FamilyState(message = "Hubungkan ke internet untuk memeriksa akses.")
    }

    fun select(id: String?) {
        selected = id
        epoch++
        data.value = FamilyState()
        viewModelScope.launch { refresh() }
    }

    suspend fun refresh() {
        if (data.value.busy) return
        val request = ++epoch
        val result = repo.load(selected)
        if (request != epoch) return
        val page = result.getOrNull()
        if (page == null || (selected != null && page.device == null)) {
            selected = null
            data.value = FamilyState(page ?: FamilyPage(), message = result.exceptionOrNull()?.message ?: "Akses sudah berakhir.")
        } else data.value = data.value.copy(page = page)
    }

    fun send(action: FamilyAction) {
        if (data.value.busy) return
        val request = ++epoch
        val id = selected
        data.value = data.value.copy(busy = true, message = null, preview = null, invite = null)
        viewModelScope.launch {
            val result = repo.send(id, action)
            if (request != epoch) return@launch
            val reply = result.getOrNull()
            val error = result.exceptionOrNull() as? UserFacingException
            if (error != null && error.statusCode in listOf(null,403,404)) {
                selected = null
                data.value = FamilyState(message = error.message)
            } else {
                val message = when {
                    result.isFailure -> result.exceptionOrNull()?.message
                    action is FamilyAction.Claim -> "Permintaan terkirim. Tunggu persetujuan pemilik."
                    action is FamilyAction.Preview || action is FamilyAction.Invite -> null
                    action is FamilyAction.Command -> "Perintah dikirim. Cek status di bawah."
                    else -> "Perubahan disimpan."
                }
                val preview = if (action is FamilyAction.Preview && reply?.role != null) action.code to reply.role else null
                data.value = data.value.copy(busy = false, message = message, invite = reply?.code, preview = preview)
            }
            refresh()
        }
    }
}
