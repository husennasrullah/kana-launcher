package com.kidslaunch.parent.domain

import com.kidslaunch.shared.SubscriptionTier

/** Batas whitelist FREE; cermin `MAX_WHITELIST_APPS_BY_TIER` di backend (server tetap yang menegakkan). */
const val FREE_MAX_APPS = 5

/** Cermin `ANDROID_PACKAGE_REGEX` di backend. */
private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

fun packageNameError(value: String): String? = when {
    value.isBlank() -> "Package name wajib diisi"
    value.length > 255 -> "Package name terlalu panjang"
    !PACKAGE_REGEX.matches(value.trim()) -> "Format tidak valid, contoh: com.google.android.youtube"
    else -> null
}

fun appNameError(value: String): String? = when {
    value.isBlank() -> "Nama aplikasi wajib diisi"
    value.trim().length > 100 -> "Nama aplikasi maksimal 100 karakter"
    else -> null
}

/** True bila paket ini sudah pasti ditolak server karena batas 5 app. Tier tidak diketahui → false (server yang memutuskan). */
fun isAtAppLimit(tier: SubscriptionTier?, currentCount: Int): Boolean =
    tier == SubscriptionTier.FREE && currentCount >= FREE_MAX_APPS

data class InstalledApp(val packageName: String, val appName: String, val icon: String? = null)

/** Only show apps reported by this child and not already selected; search labels or exact package fragments. */
fun availableInstalledApps(all: List<InstalledApp>, alreadyAdded: Set<String>, query: String): List<InstalledApp> {
    val q = query.trim()
    return all.filter { it.packageName !in alreadyAdded }
        .distinctBy { it.packageName }
        .filter { q.isEmpty() || it.appName.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
        .sortedWith(compareBy<InstalledApp> { it.appName.lowercase() }.thenBy { it.packageName })
}
