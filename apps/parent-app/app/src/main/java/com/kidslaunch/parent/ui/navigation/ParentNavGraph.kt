package com.kidslaunch.parent.ui.navigation

import kotlinx.coroutines.launch
import com.kidslaunch.parent.ui.notifications.NotificationsScreen
import com.kidslaunch.parent.ui.notifications.NotificationsViewModel

import com.kidslaunch.parent.ui.common.ParentNavigationBar
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.theme.ParentColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.collectAsState
import com.kidslaunch.parent.ui.auth.AuthViewModel
import com.kidslaunch.parent.ui.auth.LoginScreen
import com.kidslaunch.parent.ui.auth.RegisterScreen
import com.kidslaunch.parent.ui.dashboard.DASHBOARD_POLL_MS
import com.kidslaunch.parent.ui.dashboard.DashboardScreen
import com.kidslaunch.parent.ui.dashboard.DashboardViewModel
import com.kidslaunch.parent.ui.common.PollWhileStarted
import com.kidslaunch.parent.ui.devicedetail.DETAIL_POLL_MS
import com.kidslaunch.parent.ui.devicedetail.DeviceDetailScreen
import com.kidslaunch.parent.ui.devicedetail.DeviceDetailViewModel
import com.kidslaunch.parent.ui.devices.DevicesScreen
import com.kidslaunch.parent.ui.devices.DevicesViewModel
import com.kidslaunch.parent.ui.pairing.PairingScreen
import com.kidslaunch.parent.ui.pairing.PairingViewModel
import com.kidslaunch.parent.ui.remotecontrol.COMMAND_POLL_MS
import com.kidslaunch.parent.ui.remotecontrol.RemoteControlScreen
import com.kidslaunch.parent.ui.remotecontrol.RemoteControlViewModel
import com.kidslaunch.parent.ui.reports.ReportScreen
import com.kidslaunch.parent.ui.reports.ReportViewModel
import com.kidslaunch.parent.ui.settings.SettingsScreen
import com.kidslaunch.parent.ui.settings.SettingsViewModel
import com.kidslaunch.parent.ui.screentime.ScreenTimeScreen
import com.kidslaunch.parent.ui.subscription.SubscriptionScreen
import com.kidslaunch.parent.ui.subscription.SubscriptionViewModel
import com.kidslaunch.parent.ui.screentime.ScreenTimeViewModel
import com.kidslaunch.parent.ui.whitelist.AddAppScreen
import com.kidslaunch.parent.ui.whitelist.AddAppViewModel
import com.kidslaunch.parent.ui.whitelist.WhitelistScreen
import com.kidslaunch.parent.ui.whitelist.WhitelistViewModel

private const val WHITELIST_POLL_MS = 60_000L

private val TAB_ROUTES = setOf(Screen.Dashboard.route, Screen.Devices.route, Screen.Report.route, Screen.Settings.route)

private val AUTH_ROUTES = setOf(Screen.Login.route, Screen.Register.route)

private fun deviceArg() = listOf(navArgument(Screen.DeviceDetail.ARG) { type = NavType.StringType })

/**
 * Struktur navigasi utama. Belum login → Login; sudah login → Dashboard.
 * Saat sesi berubah (logout, atau refresh token ditolak server) backstack dikosongkan dan
 * pengguna dibawa ke layar yang sesuai.
 */
@Composable
fun ParentNavGraph(loggedIn: Boolean) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(loggedIn) {
        val route = navController.currentDestination?.route ?: return@LaunchedEffect
        val onAuthScreen = route in AUTH_ROUTES
        when {
            !loggedIn && !onAuthScreen -> navController.navigateClearing(Screen.Login.route)
            loggedIn && onAuthScreen -> navController.navigateClearing(Screen.Dashboard.route)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in TAB_ROUTES) {
                ParentNavigationBar(
                    selected = currentRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAddChild = { navController.navigate(Screen.Pairing.route) },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (loggedIn) Screen.Dashboard.route else Screen.Login.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Screen.Login.route) {
                val vm: AuthViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                LoginScreen(
                    state = state,
                    onLogin = vm::login,
                    onGoRegister = {
                        vm.reset()
                        navController.navigate(Screen.Register.route)
                    },
                    onErrorShown = vm::errorShown,
                )
            }
            composable(Screen.Register.route) {
                val vm: AuthViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                RegisterScreen(
                    state = state,
                    onRegister = vm::register,
                    onGoLogin = {
                        vm.reset()
                        navController.popBackStack()
                    },
                    onErrorShown = vm::errorShown,
                )
            }

            composable(Screen.Dashboard.route) {
                val vm: DashboardViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                val parentName by vm.parentName.collectAsState(initial = null)
                PollWhileStarted(DASHBOARD_POLL_MS) { vm.refresh() }
                DashboardScreen(
                    state = state,
                    onDeviceClick = { navController.navigate(Screen.DeviceDetail.route(it)) },
                    onAddDevice = { navController.navigate(Screen.Pairing.route) },
                    onRetry = vm::retry,
                    onOpenSchedule = { navController.navigate(Screen.ScreenTime.route(it)) },
                    onOpenApps = { navController.navigate(Screen.Whitelist.route(it)) },
                    onOpenRemote = { navController.navigate(Screen.RemoteControl.route(it)) },
                    onOpenMissions = { navController.navigate(Screen.Missions.route(it)) },
                    onOpenReport = { navController.navigate(Screen.DeviceReport.route(it)) },
                    parentName = parentName,
                    onNotifications = { navController.navigate(Screen.Notifications.route) },
                )
            }
            composable(Screen.Notifications.route) {
                val vm: NotificationsViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PollWhileStarted(DASHBOARD_POLL_MS) { vm.load() }
                NotificationsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onRetry = vm::load,
                    onOpen = { item ->
                        val route = if (item.type == "TIME_REQUEST") Screen.RemoteControl.route(item.childDeviceId)
                            else if (item.type == "MISSION_SUBMITTED") Screen.Missions.route(item.childDeviceId)
                            else Screen.DeviceDetail.route(item.childDeviceId)
                        navController.navigate(route)
                    },
                )
            }
            composable(Screen.Family.route) {
                val vm: com.kidslaunch.parent.ui.family.FamilyViewModel = hiltViewModel()
                val context = androidx.compose.ui.platform.LocalContext.current
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                androidx.lifecycle.compose.LifecycleStartEffect(vm) {
                    val manager = context.getSystemService(android.net.ConnectivityManager::class.java)
                    val callback = object : android.net.ConnectivityManager.NetworkCallback() {
                        override fun onLost(network: android.net.Network) { scope.launch { vm.hideSharedData() } }
                    }
                    manager.registerDefaultNetworkCallback(callback)
                    onStopOrDispose {
                        manager.unregisterNetworkCallback(callback)
                        vm.hideSharedData()
                    }
                }
                val state by vm.state.collectAsState()
                PollWhileStarted(15_000L) { vm.refresh() }
                com.kidslaunch.parent.ui.family.FamilyScreen(state, vm::select, vm::send) { navController.popBackStack() }
            }
            composable(Screen.Devices.route) {
                val vm: DevicesViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PollWhileStarted(DASHBOARD_POLL_MS) { vm.refresh() }
                DevicesScreen(
                    onFamily = { navController.navigate(Screen.Family.route) },
                    state = state,
                    onOpen = { navController.navigate(Screen.DeviceDetail.route(it)) },
                    onAdd = { navController.navigate(Screen.Pairing.route) },
                    onRename = vm::rename,
                    onDelete = vm::delete,
                    onRetry = vm::retry,
                    onErrorShown = vm::errorShown,
                )
            }
            composable(Screen.Report.route) {
                val vm: ReportViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                val noDevice by vm.noDevice.collectAsState()
                PollWhileStarted(60_000L) { vm.load() }
                ReportScreen(
                    state = state,
                    noDevice = noDevice,
                    onBack = null,
                    onSelectRange = vm::select,
                    onSelectDevice = vm::selectDevice,
                    onUpgrade = { navController.navigate(Screen.Subscription.route) },
                    onRetry = vm::load,
                )
            }
            composable(Screen.Settings.route) {
                val vm: SettingsViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PollWhileStarted(DASHBOARD_POLL_MS) { vm.refresh() }
                SettingsScreen(
                    state = state,
                    onRename = vm::rename,
                    onChangePassword = vm::changePassword,
                    onDeleteAccount = vm::deleteAccount,
                    onOpenSubscription = { navController.navigate(Screen.Subscription.route) },
                    onLogout = vm::logout,
                    onRetry = vm::load,
                    onMessageShown = vm::messageShown,
                )
            }

            composable(Screen.Pairing.route) {
                val vm: PairingViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PairingScreen(
                    state = state,
                    onGenerate = vm::generate,
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Screen.Subscription.route) {
                val vm: SubscriptionViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                SubscriptionScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onUpgrade = vm::upgrade,
                    onPaymentClosed = vm::paymentClosed,
                    onRetry = vm::load,
                    onRedeem = vm::redeem,
                    onMessageShown = vm::messageShown,
                )
            }

            composable(Screen.DeviceDetail.route, deviceArg()) {
                val vm: DeviceDetailViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                val id = vm.deviceId
                PollWhileStarted(DETAIL_POLL_MS) { vm.refresh() }
                DeviceDetailScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onRetry = vm::retry,
                    onOpenWhitelist = { navController.navigate(Screen.Whitelist.route(id)) },
                    onOpenScreenTime = { navController.navigate(Screen.ScreenTime.route(id)) },
                    onOpenReport = { navController.navigate(Screen.DeviceReport.route(id)) },
                    onOpenRemote = { navController.navigate(Screen.RemoteControl.route(id)) },
                    onOpenMissions = { navController.navigate(Screen.Missions.route(id)) },
                )
            }
            composable(Screen.Whitelist.route, deviceArg()) {
                val vm: WhitelistViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                // Muat ulang tiap kembali ke layar ini (mis. setelah menambah app)
                PollWhileStarted(WHITELIST_POLL_MS) { vm.refresh() }
                WhitelistScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onAdd = { navController.navigate(Screen.AddApp.route(vm.deviceId)) },
                    onToggle = vm::toggle,
                    onCategory = vm::setCategory,
                    onLimit = vm::setLimit,
                    onDelete = vm::delete,
                    onUpgrade = { navController.navigate(Screen.Subscription.route) },
                    onRetry = vm::retry,
                    onActionErrorShown = vm::actionErrorShown,
                )
            }
            composable(Screen.AddApp.route, deviceArg()) {
                val vm: AddAppViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PollWhileStarted(15_000L) { vm.refresh() }
                AddAppScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onAdd = vm::add,
                    onRefresh = vm::reload,
                    onUpgrade = { navController.navigate(Screen.Subscription.route) },
                    onErrorShown = vm::errorShown,
                )
            }
            composable(Screen.ScreenTime.route, deviceArg()) {
                val vm: ScreenTimeViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                ScreenTimeScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSave = vm::save,
                    onDelete = vm::delete,
                    onRetry = vm::load,
                    onActionErrorShown = vm::actionErrorShown,
                )
            }
            composable(Screen.DeviceReport.route, deviceArg()) {
                val vm: ReportViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                val noDevice by vm.noDevice.collectAsState()
                PollWhileStarted(60_000L) { vm.load() }
                ReportScreen(
                    state = state,
                    noDevice = noDevice,
                    onBack = { navController.popBackStack() },
                    onSelectRange = vm::select,
                    onSelectDevice = vm::selectDevice,
                    onUpgrade = { navController.navigate(Screen.Subscription.route) },
                    onRetry = vm::load,
                )
            }
            composable(Screen.Missions.route, deviceArg()) {
                val vm: com.kidslaunch.parent.ui.missions.MissionViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                PollWhileStarted(15_000L) { vm.refresh() }
                com.kidslaunch.parent.ui.missions.MissionScreen(
                    state, { navController.popBackStack() }, vm::create, vm::decide, vm::stop,
                    { scope.launch { vm.refresh() } },
                )
            }
            composable(Screen.RemoteControl.route, deviceArg()) {
                val vm: RemoteControlViewModel = hiltViewModel()
                val state by vm.state.collectAsState()
                PollWhileStarted(COMMAND_POLL_MS) { vm.refresh() }
                RemoteControlScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onLock = vm::lock,
                    onUnlock = vm::unlock,
                    onSendMessage = vm::sendMessage,
                    onExtend = vm::extendTime,
                    onUpgrade = { navController.navigate(Screen.Subscription.route) },
                    onMessageShown = vm::messageShown,
                )
            }
        }
    }
}

private fun NavHostController.navigateClearing(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
