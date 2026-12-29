package com.kidslaunch.launcher.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.launcher.domain.EnforcementDecision
import com.kidslaunch.launcher.domain.EnforcementPolicy
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.domain.UsageSessionTracker
import com.kidslaunch.launcher.ui.HomeActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/**
 * Foreground service utama (jalan terus selama device dipasangkan):
 * 1. tiap 3 detik cek app di depan → catat APP_OPEN/APP_CLOSE ke Room ([UsageSessionTracker])
 * 2. tarik anak kembali ke launcher bila membuka app di luar whitelist, atau saat terkunci
 *    (remote lock, jatah habis, di luar jam) — ini menggantikan `ScreenTimeLockService` di plan
 * 3. saat jatah habis, langsung sync usage; server yang mengirim notifikasi "waktu layar habis"
 *    ke orang tua ketika `POST /usage` membuat total hari ini mencapai batas (docs/teknis/api.md)
 * 4. polling command terpisah dari pembaruan aturan tiap 30 detik sebagai cadangan FCM/WorkManager
 */
@AndroidEntryPoint
class UsageTrackingService : Service() {

    @Inject lateinit var repository: KidsRepository
    @Inject lateinit var settings: ChildSettingsDataStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val tracker by lazy { UsageSessionTracker(ignoredPackages = setOf(packageName)) }
    private var screenReceiver: ScreenOffReceiver? = null
    private val screenOn = AtomicBoolean(true)
    private val wakePoll = Channel<Unit>(Channel.CONFLATED)
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { wakePoll.trySend(Unit) }
    }
    private val started = AtomicBoolean(false)
    private val blockedReporter by lazy {
        BlockedAttemptReporter(scope) { repository.reportBlockedAttempt(it) }
    }

    @Volatile private var screenTime: ScreenTimeState = ScreenTimeState.NoLimit
    @Volatile private var remoteLocked = false
    @Volatile private var allowedPackages: Set<String> = emptySet()
    @Volatile private var limitReachedPackages: Set<String> = emptySet()
    @Volatile private var lastBlockedReport: Pair<String, Long>? = null
    @Volatile private var overSyncDone = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Wajib dipanggil cepat setelah startForegroundService, sebelum pekerjaan lain
        startAsForeground(needsUsageAccess = !ForegroundAppDetector.hasUsageAccess(this))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (started.compareAndSet(false, true)) begin()
        return START_STICKY
    }

    private fun begin() {
        screenReceiver = ScreenOffReceiver(
            onScreenOff = {
                screenOn.set(false)
                scope.launch { repository.recordUsage(tracker.flush(System.currentTimeMillis())) }
            },
            onScreenOn = { screenOn.set(true); wakePoll.trySend(Unit) },
        ).also { it.register(this) }

        // Tutup service sendiri bila device sudah tidak dipasangkan (mis. dihapus orang tua)
        settings.isPaired.onEach { paired -> if (!paired) stopSelf() }.launchIn(scope)
        settings.isRemoteLocked.onEach { remoteLocked = it }.launchIn(scope)
        repository.observeAllowedPackages().onEach { allowedPackages = it }.launchIn(scope)
        repository.observeLimitReachedPackages().onEach { limitReachedPackages = it }.launchIn(scope)
        repository.screenTimeState().onEach(::onScreenTimeChanged).launchIn(scope)

        scope.launch { trackLoop() }
        runCatching { connectivity.registerDefaultNetworkCallback(networkCallback) }
        scope.launch { commandPollLoop() }
        scope.launch { configLoop() }
    }

    private suspend fun trackLoop() {
        while (true) {
            val powerManager = getSystemService(PowerManager::class.java)
            val interactive = screenOn.get() && powerManager.isInteractive
            if (interactive && ForegroundAppDetector.hasUsageAccess(this)) {
                try {
                    tick()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Pemeriksaan aplikasi gagal; akan dicoba lagi", e)
                }
            }
            delay(TICK_MILLIS)
        }
    }

    private suspend fun tick() {
        val now = System.currentTimeMillis()
        val foreground = ForegroundAppDetector.currentForegroundPackage(this, now)
        val parentActive = ParentSession.isActive

        // Pemakaian orang tua tidak dihitung ke jatah anak
        val events = if (parentActive) tracker.flush(now) else tracker.onForegroundObserved(foreground, now)

        val locked = remoteLocked ||
            screenTime is ScreenTimeState.Over ||
            screenTime is ScreenTimeState.Bedtime
        val decision = if (ForegroundAppDetector.isEmergencyForeground(this)) EnforcementDecision.Allow else EnforcementPolicy.decide(
            foregroundPackage = foreground,
            ownPackage = packageName,
            allowedPackages = allowedPackages,
            locked = locked,
            parentSessionActive = parentActive,
            limitReachedPackages = limitReachedPackages,
            foregroundClass = ForegroundAppDetector.currentClassName,
        )
        if (decision is EnforcementDecision.BringHome) {
            bringHome()
            if (decision.reportAttempt && foreground != null) reportBlocked(foreground, now)
        }
        if (events.isNotEmpty()) repository.recordUsage(events)
    }

    private fun bringHome() {
        val intent = Intent(this, HomeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            // startActivity can also be silently denied by Android/OEM policy.
            Log.w(TAG, "Tidak bisa kembali ke launcher: ${e.message}")
        }
    }

    /** Throttle lokal 60 detik per app agar tidak membanjiri server (server juga membatasi 10 menit). */
    private fun reportBlocked(pkg: String, nowMillis: Long) {
        val last = lastBlockedReport
        if (last != null && last.first == pkg && nowMillis - last.second < REPORT_THROTTLE_MILLIS) return
        lastBlockedReport = pkg to nowMillis
        blockedReporter.offer(pkg)
    }

    private suspend fun onScreenTimeChanged(state: ScreenTimeState) {
        screenTime = state
        if (state is ScreenTimeState.Over) {
            // Segera kirim event supaya server menghitung jatah habis dan memberi tahu orang tua
            if (!overSyncDone) {
                overSyncDone = true
                repository.recordUsage(tracker.flush(System.currentTimeMillis()))
                repository.syncUsage()
            }
        } else {
            overSyncDone = false
        }
    }

    private suspend fun commandPollLoop() {
        val power = getSystemService(PowerManager::class.java)
        var failures = 0
        while (true) {
            if (settings.isPaired.first()) {
                val result = repository.pollPendingCommands()
                failures = if (result.isSuccess) 0 else (failures + 1).coerceAtMost(3)
            }
            val interval = if (screenOn.get() && power.isInteractive) {
                (5_000L shl failures).coerceAtMost(30_000L)
            } else 30_000L
            withTimeoutOrNull(interval) { wakePoll.receive() }
        }
    }

    private suspend fun configLoop() {
        var missions: kotlinx.coroutines.Job? = null
        var upload: kotlinx.coroutines.Job? = null
        while (true) {
            if (settings.isPaired.first()) {
                if (missions?.isActive != true) missions = scope.launch { repository.syncMissions() }
                // Keep config current even while HomeViewModel stays alive or a child app is open.
                if (settings.isPaired.first() && repository.refresh().isSuccess && upload?.isActive != true) {
                    // Drain offline usage on recovery without delaying commands or enforcement.
                    upload = scope.launch { repository.syncUsage() }
                }
            }
            delay(CONFIG_POLL_MILLIS)
        }
    }

    private fun startAsForeground(needsUsageAccess: Boolean) {
        val notification = Notifications.trackingNotification(this, needsUsageAccess)
        ServiceCompat.startForeground(
            this,
            Notifications.ID_TRACKING,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
    }

    override fun onDestroy() {
        runCatching { connectivity.unregisterNetworkCallback(networkCallback) }
        screenReceiver?.unregister(this)
        // Tutup sesi yang masih berjalan agar durasinya tidak hilang
        runBlockingFlush()
        scope.cancel()
        NotificationManagerCompat.from(this).cancel(Notifications.ID_TRACKING)
        super.onDestroy()
    }

    private fun runBlockingFlush() {
        val events = tracker.flush(System.currentTimeMillis())
        if (events.isEmpty()) return
        // Scope service dibatalkan setelah ini, jadi tulis di scope terpisah yang hidup sampai selesai
        CoroutineScope(Dispatchers.IO).launch { repository.recordUsage(events) }
    }

    companion object {
        private const val TAG = "UsageTrackingService"
        private const val TICK_MILLIS = 3_000L
        private const val CONFIG_POLL_MILLIS = 30_000L
        private const val REPORT_THROTTLE_MILLIS = 60_000L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, UsageTrackingService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, UsageTrackingService::class.java))
        }
    }
}
