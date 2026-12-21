package com.kidslaunch.launcher.data.repository

import android.content.Context
import android.content.Intent
import com.kidslaunch.launcher.data.remote.ApiService
import com.kidslaunch.launcher.data.remote.dto.InstalledAppDto
import com.kidslaunch.launcher.data.remote.dto.SyncInstalledAppsRequest
import com.kidslaunch.launcher.domain.LaunchableApp
import com.kidslaunch.launcher.domain.installedAppInventory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiService,
) {
    private val mutex = Mutex()

    suspend fun sync(): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val pm = context.packageManager
                val homes = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                    .map { it.activityInfo.packageName }.toSet() + context.packageName
                val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .map { info ->
                        val pkg = info.activityInfo.packageName
                        LaunchableApp(pkg, runCatching { info.activityInfo.applicationInfo.loadLabel(pm).toString() }.getOrDefault(pkg))
                    }
                val inventory = installedAppInventory(apps, homes)
                api.syncInstalledApps(SyncInstalledAppsRequest(inventory.map { InstalledAppDto(it.packageName, it.appName) }))
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
