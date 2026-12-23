package com.kidslaunch.launcher.ui

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.service.ForegroundAppDetector
import com.kidslaunch.launcher.service.ParentSession
import com.kidslaunch.launcher.service.SyncScheduler
import com.kidslaunch.launcher.service.UsageTrackingService
import com.kidslaunch.launcher.ui.home.HomeApp
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.launcher.ui.theme.SavedKidsTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Entry point launcher (intent filter HOME + DEFAULT di manifest).
 * Pembatasan: fullscreen immersive, tombol back dimatikan, dan [UsageTrackingService] menarik
 * pulang app non-whitelist/terkunci. Tidak memakai `startLockTask()` (screen pinning): tanpa
 * Device Owner, melepas pin membuat sistem meminta PIN/pola HP asli.
 */
@AndroidEntryPoint
class HomeActivity : ComponentActivity() {

    @Inject lateinit var settings: ChildSettingsDataStore
    @Inject lateinit var repository: KidsRepository
    private val rootViewModel: KidsRootViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* service tetap jalan tanpa izin ini */ }

    private val defaultHomeRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            // Check the actual system choice; RESULT_OK alone is not proof on OEM devices.
            updateDefaultHomeState()
        }

    private fun updateDefaultHomeState() {
        val home = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        rootViewModel.setDefaultHomeSelected(home?.activityInfo?.packageName == packageName)
    }

    private fun requestDefaultHome() {
        val role = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            getSystemService(RoleManager::class.java) else null
        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            role != null && role.isRoleAvailable(RoleManager.ROLE_HOME)) {
            role.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else Intent(Settings.ACTION_HOME_SETTINGS)
        // Let the system picker/settings remain visible instead of enforcement pulling it back.
        ParentSession.start()
        try {
            defaultHomeRequest.launch(request)
        } catch (_: ActivityNotFoundException) {
            try {
                defaultHomeRequest.launch(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                ParentSession.end()
                Toast.makeText(this, "Buka Setelan → Aplikasi default → Launcher, lalu pilih Kana Launcher.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )

        setContent {
            SavedKidsTheme { onToggleTheme ->
                val colors = KidsColors
                SideEffect {
                    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(colors.Background.toArgb()))
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !colors.Dark
                        isAppearanceLightNavigationBars = !colors.Dark
                    }
                }
                KidsNavHost(
                    onOpenApp = ::openApp,
                    onToggleTheme = onToggleTheme,
                    onParentUnlocked = ::enterParentMode,
                    onOpenUsageAccessSettings = ::openUsageAccessSettings,
                    onRequestDefaultHome = ::requestDefaultHome,
                    onOpenProtectionSettings = ::openProtectionSettings,
                    rootViewModel = rootViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        updateDefaultHomeState()
        // Single-task HOME intents can arrive while the activity is already resumed.
        lifecycleScope.launch {
            if (settings.isPaired.first()) repository.refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        // Kembali ke launcher = sesi orang tua selesai; penegakan limit aktif lagi seketika
        ParentSession.end()
        // Izin Usage Access diberikan di Settings, jadi cek ulang setiap kembali ke launcher
        val hasAccess = ForegroundAppDetector.hasUsageAccess(this)
        rootViewModel.setUsageAccessGranted(hasAccess)
        updateDefaultHomeState()
        startBackgroundWorkIfPaired()
    }

    /** Service dan sync hanya dinyalakan setelah device dipasangkan. Aman dipanggil berulang. */
    private fun startBackgroundWorkIfPaired() {
        lifecycleScope.launch {
            if (!settings.isPaired.first()) return@launch
            SyncScheduler.schedule(applicationContext)
            SyncScheduler.syncInstalledApps(applicationContext)
            requestNotificationPermissionIfNeeded()
            try {
                UsageTrackingService.start(applicationContext)
            } catch (e: Exception) {
                Log.w(TAG, "Gagal menyalakan service: ${e.message}")
            }
            // Re-entering the launcher must fetch changes without waiting for WorkManager's 15-minute interval.
            repository.refresh()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openUsageAccessSettings() {
        ParentSession.start()
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openProtectionSettings() {
        ParentSession.start()
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            ParentSession.end()
            Toast.makeText(this, "Buka Setelan → Aksesibilitas → Perlindungan Aplikasi Anak.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun openApp(app: HomeApp) {
        if (app.limitReached) {
            Toast.makeText(this, "Waktu ${app.appName} hari ini sudah habis", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent == null) {
            Toast.makeText(this, "${app.appName} belum terpasang", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** PIN benar: langsung buka pilihan Home agar orang tua dapat mengganti launcher. */
    private fun enterParentMode() {
        // Selama sesi orang tua, service tidak menarik kembali ke launcher dan pemakaian tidak dihitung
        ParentSession.start()
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // Older/OEM devices may only expose the general settings entry point.
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private companion object {
        const val TAG = "HomeActivity"
    }
}
