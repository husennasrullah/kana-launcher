package com.kidslaunch.launcher.domain

data class LaunchableApp(val packageName: String, val appName: String)

/** Keep one launchable app per package. Do not offer launcher/home apps as child apps. */
fun installedAppInventory(apps: List<LaunchableApp>, excludedPackages: Set<String>): List<LaunchableApp> =
    apps.filter { it.packageName !in excludedPackages }
        .distinctBy { it.packageName }
        .map { it.copy(appName = it.appName.trim().ifEmpty { it.packageName }.take(100)) }
        .sortedWith(compareBy<LaunchableApp> { it.appName.lowercase() }.thenBy { it.packageName })
