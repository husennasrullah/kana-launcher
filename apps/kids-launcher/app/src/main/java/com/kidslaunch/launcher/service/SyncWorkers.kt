package com.kidslaunch.launcher.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy
import com.kidslaunch.launcher.data.repository.InstalledAppsRepository
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Sinkronisasi periodik. WorkManager membatasi interval minimum 15 menit, jadi dua worker:
 * - [UsageSyncWorker]: tiap 15 menit (batas minimum WorkManager), usage ke `POST /usage`.
 *   Interval 5 menit di plan tidak bisa dicapai WorkManager; selisihnya ditutup oleh
 *   [UsageTrackingService] yang sync saat jatah habis dan oleh sync saat layar mati/service berhenti.
 * - [ConfigSyncWorker]: tiap 15 menit, whitelist + aturan screen time + FCM token.
 */
@HiltWorker
class UsageSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: KidsRepository,
    private val settings: ChildSettingsDataStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!settings.isPaired.first()) return Result.success()
        return if (repository.syncUsage().isSuccess) Result.success() else Result.retry()
    }
}

@HiltWorker
class ConfigSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: KidsRepository,
    private val settings: ChildSettingsDataStore,
    private val installedApps: InstalledAppsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!settings.isPaired.first()) return Result.success()
        repository.pushFcmToken()
        val config = repository.refresh()
        val inventory = installedApps.sync()
        return if (config.isSuccess && inventory.isSuccess) Result.success() else Result.retry()
    }
}

@HiltWorker
class InstalledAppsSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val installedApps: InstalledAppsRepository,
    private val settings: ChildSettingsDataStore,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!settings.isPaired.first()) return Result.success()
        return if (installedApps.sync().isSuccess) Result.success() else Result.retry()
    }
}

object SyncScheduler {
    private const val USAGE_WORK = "usage-sync"
    private const val CONFIG_WORK = "config-sync"
    private const val INTERVAL_MINUTES = 15L

    /** Aman dipanggil berulang: `KEEP` membiarkan jadwal yang sudah ada. */
    fun schedule(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val manager = WorkManager.getInstance(context)
        manager.enqueueUniquePeriodicWork(
            USAGE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UsageSyncWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES).setConstraints(constraints).build(),
        )
        manager.enqueueUniquePeriodicWork(
            CONFIG_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ConfigSyncWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES).setConstraints(constraints).build(),
        )
    }

    /** Trigger after pairing, on resume, and on package changes; unique to coalesce bursts. */
    fun syncInstalledApps(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "installed-apps-sync", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<InstalledAppsSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build(),
        )
    }

    fun cancel(context: Context) {
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(USAGE_WORK)
        manager.cancelUniqueWork(CONFIG_WORK)
        manager.cancelUniqueWork("installed-apps-sync")
    }
}
