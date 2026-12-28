package com.kidslaunch.launcher.ui.home

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.launcher.domain.ScreenTimeState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeApp(
    val packageName: String,
    val appName: String,
    val iconUrl: String?,
    val dailyLimitMinutes: Int?,
    val category: AppCategory = AppCategory.LAINNYA,
    /** Batas harian app ini habis; bisa dimainkan lagi besok. */
    val limitReached: Boolean = false,
)

data class HomeUiState(
    val childName: String = "",
    val apps: List<HomeApp> = emptyList(),
    val screenTime: ScreenTimeState = ScreenTimeState.NoLimit,
    /** Sudah ada data pertama dari DB/DataStore. */
    val loaded: Boolean = false,
    val syncing: Boolean = false,
    val syncError: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: KidsRepository,
    settings: ChildSettingsDataStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    suspend fun consumeKomiStars(total: Int) = repository.consumeKomiStars(total)
    val komiAccessory = repository.komiAccessory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    fun wearKomi(id: String) { viewModelScope.launch { repository.wearKomi(id) } }

    val missions = repository.missionBoard.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val pending = repository.pendingMissions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    fun submit(item: com.kidslaunch.shared.MissionItem) {
        viewModelScope.launch { repository.syncMissions(item) }
    }

    val state: StateFlow<HomeUiState> = combine(
        settings.deviceName,
        repository.observeEnabledApps(),
        repository.screenTimeState(),
        repository.configSyncStatus,
        repository.observeLimitReachedPackages(),
    ) { name, apps, screenTime, sync, limited ->
        HomeUiState(
            childName = name.orEmpty(),
            apps = apps.map {
                HomeApp(
                    packageName = it.packageName,
                    appName = it.appName,
                    iconUrl = it.appIconUrl,
                    dailyLimitMinutes = it.dailyLimitMinutes,
                    category = it.category ?: AppCategory.classify(it.packageName, it.appName, androidCategoryOf(it.packageName)),
                    limitReached = it.packageName in limited,
                )
            },
            screenTime = screenTime,
            loaded = true,
            syncing = sync.syncing,
            syncError = sync.error,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Kategori bawaan Android (API 26+); [ApplicationInfo.CATEGORY_UNDEFINED] bila app belum terpasang. */
    private fun androidCategoryOf(packageName: String): Int = try {
        context.packageManager.getApplicationInfo(packageName, 0).category
    } catch (_: PackageManager.NameNotFoundException) {
        ApplicationInfo.CATEGORY_UNDEFINED
    }

    init {
        // Ambil whitelist + aturan terbaru; gagal (offline) tidak apa-apa karena cache Room/DataStore tetap dipakai
        viewModelScope.launch { repository.refresh() }
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }
}
