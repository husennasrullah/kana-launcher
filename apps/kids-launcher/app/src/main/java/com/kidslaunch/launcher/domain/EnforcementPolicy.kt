package com.kidslaunch.launcher.domain

sealed interface EnforcementDecision {
    data object Allow : EnforcementDecision

    /** Tarik kembali ke launcher. [reportAttempt] = anak membuka app yang tidak diizinkan. */
    data class BringHome(val reportAttempt: Boolean) : EnforcementDecision
}

/**
 * Memutuskan apa yang dilakukan ketika app tertentu berada di depan. Murni, tanpa Android.
 *
 * Urutan: tak ada app / sesi orang tua aktif → boleh; launcher sendiri atau komponen sistem → boleh;
 * terkunci (remote lock, jatah habis, di luar jam) atau jatah app itu habis → tarik pulang; tidak ada di whitelist → tarik pulang + lapor.
 */
object EnforcementPolicy {

    /** Komponen sistem yang boleh muncul di atas app (dialog izin, shade notifikasi, dst.). */
    val SYSTEM_ALLOWED: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.emergency",
    )

    fun decide(
        foregroundPackage: String?,
        ownPackage: String,
        allowedPackages: Set<String>,
        locked: Boolean,
        parentSessionActive: Boolean,
        limitReachedPackages: Set<String> = emptySet(),
        foregroundClass: String? = null,
    ): EnforcementDecision {
        if (foregroundPackage == null || parentSessionActive) return EnforcementDecision.Allow
        if (foregroundPackage == ownPackage || foregroundPackage in SYSTEM_ALLOWED) return EnforcementDecision.Allow
        if (locked) return EnforcementDecision.BringHome(reportAttempt = false)
        // App ini diizinkan orang tua, hanya jatahnya habis: bukan percobaan membuka app terlarang
        if (foregroundPackage in allowedPackages && foregroundPackage in limitReachedPackages) {
            return EnforcementDecision.BringHome(reportAttempt = false)
        }
        if (foregroundPackage !in allowedPackages) {
            // Quickstep menampilkan daftar aplikasi. Tetap pulangkan tanpa melaporkan navigasi sistem.
            val recents = foregroundClass == "com.android.quickstep.RecentsActivity" &&
                (foregroundPackage == "com.google.android.apps.nexuslauncher" || foregroundPackage == "com.android.launcher3")
            return EnforcementDecision.BringHome(reportAttempt = !recents)
        }
        return EnforcementDecision.Allow
    }
}
