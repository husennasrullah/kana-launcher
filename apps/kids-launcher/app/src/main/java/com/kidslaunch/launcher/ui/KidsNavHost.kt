package com.kidslaunch.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kidslaunch.launcher.ui.theme.KidsColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.home.HomeApp
import com.kidslaunch.launcher.ui.home.HomeScreen
import com.kidslaunch.launcher.ui.home.HomeViewModel
import com.kidslaunch.launcher.ui.lock.BedtimeScreen
import com.kidslaunch.launcher.ui.lock.ScreenTimeOverScreen
import com.kidslaunch.launcher.ui.pairing.PairingScreen
import com.kidslaunch.launcher.ui.pairing.PairingViewModel
import com.kidslaunch.launcher.ui.pairing.PinSetupScreen
import com.kidslaunch.launcher.ui.pairing.PinSetupViewModel
import com.kidslaunch.launcher.ui.setup.UsageAccessScreen
import com.kidslaunch.launcher.ui.unlock.ParentLockChoiceDialog
import com.kidslaunch.launcher.ui.unlock.ParentMessageDialog
import com.kidslaunch.launcher.ui.unlock.ParentUnlockDialog
import com.kidslaunch.launcher.ui.unlock.ParentUnlockViewModel

/**
 * Routing antar layar berdasarkan [RootUiState.destination].
 * Satu-satunya tempat ViewModel di-wire ke layar; layar itu sendiri stateless.
 */
@Composable
fun KidsNavHost(
    onOpenApp: (HomeApp) -> Unit,
    onToggleTheme: () -> Unit,
    onParentUnlocked: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenProtectionSettings: () -> Unit,
    rootViewModel: KidsRootViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val root by rootViewModel.state.collectAsStateWithLifecycle()
    val pendingMessage by rootViewModel.pendingMessage.collectAsStateWithLifecycle()
    val requestState by rootViewModel.requestState.collectAsStateWithLifecycle()

    var showUnlock by rememberSaveable { mutableStateOf(false) }
    var showLockChoice by rememberSaveable { mutableStateOf(false) }
    // Tiap dialog dibuka memakai ViewModel baru supaya state "unlocked" sebelumnya tidak terbawa
    var unlockSession by rememberSaveable { mutableIntStateOf(0) }

    // Anak tidak boleh keluar dengan tombol back
    BackHandler(enabled = true) {}

    LaunchedEffect(root.destination) {
        if (root.destination != KidsRoute.LOADING) {
            navController.navigate(root.destination.route) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = KidsRoute.LOADING.route) {
            composable(KidsRoute.LOADING.route) {
                Box(Modifier.fillMaxSize().background(KidsColors.Background))
            }
            composable(KidsRoute.PAIRING.route) {
                val vm: PairingViewModel = hiltViewModel()
                val state by vm.state.collectAsStateWithLifecycle()
                PairingScreen(
                    state, vm::onCodeChange, vm::onNameChange, vm::submit,
                    // Hanya ada saat menghubungkan ulang (PIN sudah benar), bukan pada pairing pertama
                    onOpenSettings = if (root.needsRelink) {
                        {
                            rootViewModel.endRelink()
                            onParentUnlocked()
                        }
                    } else null,
                )
            }
            composable(KidsRoute.PIN_SETUP.route) {
                val vm: PinSetupViewModel = hiltViewModel()
                val state by vm.state.collectAsStateWithLifecycle()
                PinSetupScreen(state, vm::onDigit, vm::onDelete)
            }
            composable(KidsRoute.USAGE_ACCESS.route) {
                UsageAccessScreen(onOpenSettings = onOpenUsageAccessSettings)
            }
            composable(KidsRoute.DEFAULT_HOME.route) {
                com.kidslaunch.launcher.ui.setup.DefaultHomeScreen(onRequestDefaultHome)
            }
            composable(KidsRoute.APP_PROTECTION.route) {
                com.kidslaunch.launcher.ui.setup.AppProtectionScreen(
                    onAccept = { rootViewModel.acceptProtection(onOpenProtectionSettings) },
                    onDecline = rootViewModel::chooseBasicProtection,
                )
            }
            composable(KidsRoute.HOME.route) {
                val vm: HomeViewModel = hiltViewModel()
                val state by vm.state.collectAsStateWithLifecycle()
                Column(Modifier.fillMaxSize().background(KidsColors.Background)) {
                    if (!root.protectionActive) {
                        Text(
                            "Mode dasar: pemblokiran terbatas. Ketuk untuk memperkuat perlindungan.",
                            color = KidsColors.TextPrimary,
                            modifier = Modifier.fillMaxWidth().statusBarsPadding()
                                .clickable(onClick = rootViewModel::requestProtectionSetup).padding(16.dp),
                        )
                    }
                    val komiAccessory = if (KOMI_ENABLED) vm.komiAccessory.collectAsStateWithLifecycle().value else ""
                    val missions by vm.missions.collectAsStateWithLifecycle()
                    val pending by vm.pending.collectAsStateWithLifecycle()
                    HomeScreen(
                        consumeKomiStars = vm::consumeKomiStars,
                        komiAccessory = komiAccessory, onWearKomi = vm::wearKomi,
                        missions = missions, pending = pending, onSubmit = vm::submit,
                        state = state,
                        onAppClick = onOpenApp,
                        onRefresh = vm::refresh,
                        onToggleTheme = onToggleTheme,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            composable(KidsRoute.SCREEN_TIME_OVER.route) {
                val next = (root.screenTime as? ScreenTimeState.Over)?.next
                val stars = if (KOMI_ENABLED) rootViewModel.restingKomi.collectAsStateWithLifecycle().value else null
                ScreenTimeOverScreen(next, requestState, rootViewModel::requestMoreTime, stars = stars)
            }
            composable(KidsRoute.BEDTIME.route) {
                val next = (root.screenTime as? ScreenTimeState.Bedtime)?.next
                val stars = if (KOMI_ENABLED) rootViewModel.restingKomi.collectAsStateWithLifecycle().value else null
                BedtimeScreen(next, stars = stars)
            }
        }

        if (root.showParentLock) {
            ParentLockButton(
                onClick = {
                    unlockSession++
                    showUnlock = true
                },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }

        if (showUnlock) {
            val vm: ParentUnlockViewModel = hiltViewModel(key = "unlock-$unlockSession")
            val state by vm.state.collectAsStateWithLifecycle()
            ParentUnlockDialog(
                state = state,
                onDigit = vm::onDigit,
                onDelete = vm::onDelete,
                onCancel = { showUnlock = false },
                onUnlocked = {
                    showUnlock = false
                    when {
                        root.needsRelink -> rootViewModel.startRelink()
                        root.remoteLocked -> showLockChoice = true
                        else -> onParentUnlocked()
                    }
                },
            )
        }

        if (showLockChoice) {
            ParentLockChoiceDialog(
                onUnlock = {
                    showLockChoice = false
                    rootViewModel.unlockRemotely()
                },
                onSettings = {
                    showLockChoice = false
                    onParentUnlocked()
                },
                onCancel = { showLockChoice = false },
            )
        }

        pendingMessage?.let { message ->
            ParentMessageDialog(message = message, onDismiss = rootViewModel::dismissMessage)
        }
    }
}

@Composable
internal fun ParentLockButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .navigationBarsPadding()
            .padding(16.dp)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = "Buka pengaturan orang tua dengan PIN" },
        shape = RoundedCornerShape(18.dp),
        color = KidsColors.TileBg,
        border = BorderStroke(1.dp, KidsColors.FieldBorder.copy(alpha = .65f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("Orang tua", color = KidsColors.TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
