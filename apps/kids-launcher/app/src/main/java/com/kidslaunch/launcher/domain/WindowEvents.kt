package com.kidslaunch.launcher.domain

/**
 * App tanpa ikon launcher tidak terlihat oleh PackageManager (package visibility Android 11+), jadi
 * Activity-nya tidak bisa dipastikan lewat `getActivityInfo`. Dialog, toast, dan keyboard bawaan
 * dikenali dari nama kelas framework; selain itu dianggap Activity agar tidak menjadi celah.
 */
fun looksLikeActivityOfHiddenPackage(className: String): Boolean =
    FRAMEWORK_PREFIXES.none(className::startsWith)

private val FRAMEWORK_PREFIXES = listOf("android.", "androidx.", "com.android.internal.", "com.google.android.material.")
