package com.kidslaunch.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.kidslaunch.parent.data.local.AuthDataStore
import com.kidslaunch.parent.fcm.FcmRegistrar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Status sesi saat app dibuka. [Checking] hanya sesaat sampai DataStore selesai dibaca. */
enum class AuthState { Checking, LoggedOut, LoggedIn }

@HiltViewModel
class MainViewModel @Inject constructor(
    private val auth: AuthDataStore,
    private val fcm: FcmRegistrar,
) : ViewModel() {

    val authState: StateFlow<AuthState> = auth.isLoggedIn
        .map { if (it) AuthState.LoggedIn else AuthState.LoggedOut }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Checking)

    init {
        viewModelScope.launch {
            runCatching { auth.migrateLegacyTokens() }
                .onFailure { Log.w("ParentAuth", "Migrasi token lama gagal", it) }
        }
        // Setiap kali sesi login aktif (login baru atau app dibuka lagi) pastikan token FCM terdaftar
        authState
            .onEach { if (it == AuthState.LoggedIn) fcm.registerCurrentToken() }
            .launchIn(viewModelScope)
    }
}
