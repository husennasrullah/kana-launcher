package com.kidslaunch.launcher.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.service.AppProtectionService
import com.kidslaunch.launcher.ui.lock.RequestState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class KidsRoute(val route: String) {
    LOADING("loading"),
    PAIRING("pairing"),
    PIN_SETUP("pin_setup"),
    USAGE_ACCESS("usage_access"),
    DEFAULT_HOME("default_home"),
    APP_PROTECTION("app_protection"),
    HOME("home"),
    SCREEN_TIME_OVER("screen_time_over"),
    BEDTIME("bedtime"),
}

data class RootUiState(
    val destination: KidsRoute = KidsRoute.LOADING,
    val screenTime: ScreenTimeState = ScreenTimeState.NoLimit,
    val protectionActive: Boolean = false,
    /** Server menolak token device; orang tua perlu menghubungkan ulang (setelah PIN). */
    val needsRelink: Boolean = false,
    val remoteLocked: Boolean = false,
) {
    /** Tombol kunci orang tua hanya tampil setelah setup selesai. */
    val showParentLock: Boolean
        get() = destination == KidsRoute.HOME ||
            destination == KidsRoute.SCREEN_TIME_OVER ||
            destination == KidsRoute.BEDTIME || destination == KidsRoute.APP_PROTECTION
}

/**
 * Menentukan layar yang tampil. Urutan prioritas:
 * belum pairing → belum ada PIN → belum ada izin Usage Access → belum Home default → terkunci jarak jauh → di luar jam → jatah habis → home.
 */
@HiltViewModel
class KidsRootViewModel @Inject constructor(
    private val repository: KidsRepository,
    private val settings: ChildSettingsDataStore,
) : ViewModel() {

    val restingKomi = repository.missionBoard.map { board ->
        board?.takeIf { it.enabled }?.stars
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Diisi HomeActivity di onResume (izin diberikan di luar app, lewat Settings). */
    private val usageAccessGranted = MutableStateFlow(true)

    fun setUsageAccessGranted(granted: Boolean) {
        usageAccessGranted.value = granted
    }

    private val defaultHomeSelected = MutableStateFlow(false)

    fun setDefaultHomeSelected(selected: Boolean) {
        defaultHomeSelected.value = selected
    }

    private data class Access(val usage: Boolean, val home: Boolean, val protection: Boolean, val basic: Boolean,
        val needsRelink: Boolean, val relinking: Boolean)

    private val protection = combine(AppProtectionService.connected, settings.protectionConsent) { connected, consent ->
        connected && consent
    }
    /** true hanya setelah PIN orang tua benar; tidak disimpan supaya anak tidak bisa sampai ke pairing sendiri. */
    private val relinkRequested = MutableStateFlow(false)
    private var relinkTimeout: Job? = null

    private val relink = combine(settings.needsRelink, relinkRequested) { needed, requested -> needed to (needed && requested) }

    private val setupAccess = combine(usageAccessGranted, defaultHomeSelected, protection, settings.basicProtectionChosen, relink) { usage, home, active, basic, link ->
        Access(usage, home, active, basic, needsRelink = link.first, relinking = link.second)
    }

    init {
        // Berhasil dihubungkan ulang → penolakan berikutnya harus lewat PIN lagi
        viewModelScope.launch { settings.needsRelink.collect { needed -> if (!needed) endRelink() } }
    }

    /** Panggil hanya setelah PIN benar. Tertutup sendiri selama durasi sesi orang tua. */
    fun startRelink() {
        relinkRequested.value = true
        relinkTimeout?.cancel()
        relinkTimeout = viewModelScope.launch {
            delay(RELINK_TIMEOUT_MILLIS)
            relinkRequested.value = false
        }
    }

    fun endRelink() {
        relinkTimeout?.cancel()
        relinkRequested.value = false
    }

    fun acceptProtection(onOpenSettings: () -> Unit) {
        viewModelScope.launch {
            settings.chooseProtection(consent = true, basic = false)
            onOpenSettings()
        }
    }

    fun chooseBasicProtection() {
        viewModelScope.launch { settings.chooseProtection(consent = false, basic = true) }
    }

    fun requestProtectionSetup() {
        viewModelScope.launch { settings.chooseProtection(consent = false, basic = false) }
    }

    val state: StateFlow<RootUiState> = combine(
        settings.isPaired,
        settings.pinHash,
        settings.isRemoteLocked,
        repository.screenTimeState(),
        setupAccess,
    ) { paired, pinHash, remoteLocked, screenTime, access ->
        val destination = resolveKidsRoute(paired, pinHash, access.usage, access.home, remoteLocked, screenTime,
            access.protection, access.basic, access.relinking)
        RootUiState(destination, screenTime, access.protection, access.needsRelink, remoteLocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootUiState())

    /** Pesan dari orang tua yang belum dibaca; null = tidak ada. */
    val pendingMessage: StateFlow<String?> = settings.pendingMessage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _requestState = MutableStateFlow(RequestState.IDLE)
    val requestState: StateFlow<RequestState> = _requestState.asStateFlow()

    /** Panggil hanya setelah PIN benar. */
    fun unlockRemotely() {
        viewModelScope.launch { repository.unlockLocally() }
    }

    fun dismissMessage() {
        viewModelScope.launch { settings.clearPendingMessage() }
    }

    fun requestMoreTime() {
        if (_requestState.value == RequestState.SENDING) return
        _requestState.value = RequestState.SENDING
        viewModelScope.launch {
            _requestState.value = if (repository.requestMoreTime().isSuccess) RequestState.SENT else RequestState.FAILED
        }
    }
}

private const val RELINK_TIMEOUT_MILLIS = 5 * 60 * 1000L

/** Required setup is derived from current system state, never a persisted "completed" flag. */
internal fun resolveKidsRoute(
    paired: Boolean,
    pinHash: String?,
    usageAccess: Boolean,
    defaultHome: Boolean,
    remoteLocked: Boolean,
    screenTime: ScreenTimeState,
    protectionActive: Boolean = true,
    basicProtectionChosen: Boolean = false,
    relinking: Boolean = false,
): KidsRoute = when {
    !paired -> KidsRoute.PAIRING
    pinHash == null -> KidsRoute.PIN_SETUP
    relinking -> KidsRoute.PAIRING
    !usageAccess -> KidsRoute.USAGE_ACCESS
    !defaultHome -> KidsRoute.DEFAULT_HOME
    remoteLocked -> KidsRoute.BEDTIME
    screenTime is ScreenTimeState.Bedtime -> KidsRoute.BEDTIME
    screenTime is ScreenTimeState.Over -> KidsRoute.SCREEN_TIME_OVER
    !protectionActive && !basicProtectionChosen -> KidsRoute.APP_PROTECTION
    else -> KidsRoute.HOME
}
