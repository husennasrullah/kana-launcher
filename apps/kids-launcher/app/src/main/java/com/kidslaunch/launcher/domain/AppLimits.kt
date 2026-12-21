package com.kidslaunch.launcher.domain

/**
 * App yang jatah hariannya habis. [limitsMinutes] null = tanpa batas.
 * Terpisah dari jatah total perangkat: EXTEND_TIME tidak menambah batas per app.
 */
fun appsOverDailyLimit(limitsMinutes: Map<String, Int?>, usedSeconds: Map<String, Long>): Set<String> =
    limitsMinutes.filter { (pkg, limit) -> limit != null && (usedSeconds[pkg] ?: 0L) >= limit * 60L }.keys
