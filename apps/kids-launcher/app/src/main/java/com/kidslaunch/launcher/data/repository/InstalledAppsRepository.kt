package com.kidslaunch.launcher.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import com.kidslaunch.launcher.data.remote.ApiService
import com.kidslaunch.launcher.data.remote.dto.AppIconDto
import com.kidslaunch.launcher.data.remote.dto.InstalledAppDto
import com.kidslaunch.launcher.data.remote.dto.SyncAppIconsRequest
import com.kidslaunch.launcher.data.remote.dto.SyncInstalledAppsRequest
import com.kidslaunch.launcher.domain.LaunchableApp
import com.kidslaunch.launcher.domain.installedAppInventory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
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
                val synced = api.syncInstalledApps(SyncInstalledAppsRequest(inventory.map { InstalledAppDto(it.packageName, it.appName) }))
                sendIcons(synced.data?.missingIcons.orEmpty())
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /** Ikon hanya hiasan di Parent App: yang gagal dicoba lagi pada sinkron berikutnya. */
    private suspend fun sendIcons(packages: List<String>) = try {
        packages.chunked(ICONS_PER_REQUEST).forEach { chunk ->
            val icons = chunk.mapNotNull { pkg -> encodeIcon(pkg)?.let { AppIconDto(pkg, it) } }
            if (icons.isNotEmpty()) api.syncAppIcons(SyncAppIconsRequest(icons))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("InstalledApps", "Ikon belum terkirim: ${e.javaClass.simpleName}")
    }

    private fun encodeIcon(packageName: String): String? = runCatching {
        val bitmap = context.packageManager.getApplicationIcon(packageName).toBitmap(ICON_PX, ICON_PX)
        val out = ByteArrayOutputStream()
        @Suppress("DEPRECATION") // WEBP_LOSSY baru ada di API 30
        bitmap.compress(Bitmap.CompressFormat.WEBP, 80, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP).takeIf { it.length <= MAX_ICON_CHARS }
    }.getOrNull()

    private companion object {
        const val ICON_PX = 96
        /** Batas server: 25 ikon per request, 16.000 karakter per ikon. */
        const val ICONS_PER_REQUEST = 20
        const val MAX_ICON_CHARS = 16_000
    }
}
