package com.kidslaunch.parent.ui.navigation

/** Semua route Parent App. Route dengan argumen dibangun lewat fungsi `route(...)`. */
sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")

    // Tab bottom navigation
    data object Dashboard : Screen("dashboard")
    data object Devices : Screen("devices")
    data object Family : Screen("family")
    data object Report : Screen("report")
    data object Settings : Screen("settings")

    data object Notifications : Screen("notifications")
    data object Pairing : Screen("pairing")
    data object Subscription : Screen("subscription")

    data object DeviceDetail : Screen("device/{deviceId}") {
        const val ARG = "deviceId"
        fun route(deviceId: String) = "device/$deviceId"
    }

    data object Whitelist : Screen("device/{deviceId}/whitelist") {
        fun route(deviceId: String) = "device/$deviceId/whitelist"
    }

    data object AddApp : Screen("device/{deviceId}/whitelist/add") {
        fun route(deviceId: String) = "device/$deviceId/whitelist/add"
    }

    data object ScreenTime : Screen("device/{deviceId}/screen-time") {
        fun route(deviceId: String) = "device/$deviceId/screen-time"
    }

    data object DeviceReport : Screen("device/{deviceId}/report") {
        fun route(deviceId: String) = "device/$deviceId/report"
    }

    data object Missions : Screen("device/{deviceId}/missions") {
        fun route(deviceId: String) = "device/$deviceId/missions"
    }

    data object RemoteControl : Screen("device/{deviceId}/remote") {
        fun route(deviceId: String) = "device/$deviceId/remote"
    }
}
