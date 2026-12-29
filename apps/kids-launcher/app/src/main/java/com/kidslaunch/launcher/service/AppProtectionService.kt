package com.kidslaunch.launcher.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.kidslaunch.launcher.BuildConfig
import com.kidslaunch.launcher.data.local.datastore.ChildSettingsDataStore
import com.kidslaunch.launcher.data.repository.KidsRepository
import com.kidslaunch.launcher.domain.EnforcementDecision
import com.kidslaunch.launcher.domain.EnforcementPolicy
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.domain.looksLikeActivityOfHiddenPackage
import com.kidslaunch.launcher.ui.HomeActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Opt-in, deterministic parental rules. Never requests window content, text, screenshots,
 * gestures, notification events or UI nodes. Android alone controls enabling this service. */
@AndroidEntryPoint
class AppProtectionService : AccessibilityService() {
    @Inject lateinit var repository: KidsRepository
    @Inject lateinit var settings: ChildSettingsDataStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var policy: Policy? = null
    private var foreground: ComponentName? = null
    private var lastHomeAttempt = -RETRY_MILLIS
    private var lastReport: Pair<String, Long>? = null
    private val reporter by lazy { BlockedAttemptReporter(scope) { repository.reportBlockedAttempt(it) } }

    private data class Policy(val enabled: Boolean, val allowed: Set<String>, val limited: Set<String>, val locked: Boolean)

    override fun onServiceConnected() {
        super.onServiceConnected()
        _connected.value = true
        val authorized = combine(settings.isPaired, settings.pinHash, settings.protectionConsent) { paired, pin, consent ->
            paired && pin != null && consent
        }
        scope.launch {
            combine(authorized, repository.observeAllowedPackages(), settings.isRemoteLocked,
                repository.screenTimeState(), repository.observeLimitReachedPackages()) { enabled, apps, remote, time, limited ->
                Policy(enabled, apps, limited, remote || time is ScreenTimeState.Over || time is ScreenTimeState.Bedtime)
            }.collect {
                policy = it
                enforce()
            }
        }
        // Re-evaluate lock, parent-session expiry and failed HOME without relying on another window event.
        scope.launch {
            while (true) {
                enforce()
                delay(RETRY_MILLIS)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        // Keyboard, toast and dialog class names aren't foreground activities. Don't treat them as apps.
        val component = ComponentName(pkg, cls)
        try {
            @Suppress("DEPRECATION")
            packageManager.getActivityInfo(component, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            // Known package without such an activity: a dialog or popup. Hidden package: decide by class name.
            if (isPackageVisible(pkg) || !looksLikeActivityOfHiddenPackage(cls)) return
        }
        foreground = component
        enforce()
    }

    private fun isPackageVisible(pkg: String): Boolean = try {
        packageManager.getApplicationInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) { false }

    private fun enforce() {
        val state = policy ?: return // Wait for local cached rules; never use an uninitialized empty whitelist.
        if (!state.enabled || !getSystemService(PowerManager::class.java).isInteractive ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
        val component = foreground ?: return
        val pkg = component.packageName
        // Preserve the system emergency-dial activity, including OEM implementations.
        if (EmergencyActivity.matches(this, component)) {
            foreground = null
            return
        }
        val decision = EnforcementPolicy.decide(pkg, packageName, state.allowed, state.locked,
            ParentSession.isActive, state.limited, component.className)
        if (decision !is EnforcementDecision.BringHome) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastHomeAttempt < RETRY_MILLIS) return
        lastHomeAttempt = now
        val home = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY,
        )
        val accepted = if (home?.activityInfo?.packageName == packageName) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        } else {
            // Don't send the child to an unrelated launcher if the default was changed.
            try {
                startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) { false }
        }
        if (BuildConfig.DEBUG) Log.d(TAG, "Kembali ke Home diminta; diterima=$accepted")
        if (decision.reportAttempt && (lastReport?.first != pkg || now - lastReport!!.second >= 60_000)) {
            lastReport = pkg to now
            reporter.offer(pkg)
        }
    }

    override fun onInterrupt() { foreground = null }

    override fun onDestroy() {
        _connected.value = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppProtectionService"
        private const val RETRY_MILLIS = 1_000L
        private val _connected = MutableStateFlow(false)
        val connected = _connected.asStateFlow()
    }
}
