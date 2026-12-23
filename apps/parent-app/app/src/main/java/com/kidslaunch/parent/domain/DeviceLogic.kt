package com.kidslaunch.parent.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** "Hari" di backend = WIB (UTC+7). */
val WIB: ZoneId = ZoneId.of("Asia/Jakarta")

fun parseInstant(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

/** 0 = Minggu ... 6 = Sabtu, sama dengan `ScreenTimeRule.dayOfWeek` di backend. */
fun dayOfWeekIndex(now: Instant): Int = ZonedDateTime.ofInstant(now, WIB).dayOfWeek.value % 7

fun timeAgo(lastSeen: Instant?, now: Instant): String {
    if (lastSeen == null) return "Belum pernah terhubung"
    val seconds = Duration.between(lastSeen, now).seconds.coerceAtLeast(0)
    return when {
        seconds < 60 -> "Baru saja"
        seconds < 3600 -> "${seconds / 60} menit lalu"
        seconds < 86_400 -> "${seconds / 3600} jam lalu"
        else -> "${seconds / 86_400} hari lalu"
    }
}

/** 4800 → "1 j 20 m", 2700 → "45 m", 20 → "<1 m", 0 → "0 m". */
fun formatDuration(totalSeconds: Long, longUnits: Boolean = false): String {
    val minuteUnit = if (longUnits) "menit" else "m"
    val hourUnit = if (longUnits) "jam" else "j"
    if (totalSeconds <= 0) return "0 $minuteUnit"
    if (totalSeconds < 60) return "<1 $minuteUnit"
    val minutes = totalSeconds / 60
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> "$m $minuteUnit"
        m == 0L -> "$h $hourUnit"
        else -> "$h $hourUnit $m $minuteUnit"
    }
}

/** Pemakaian hari ini dibanding batas harian (null = tidak ada aturan untuk hari ini). */
data class ScreenTimeStatus(val usedSeconds: Long, val limitMinutes: Int?) {
    val limitSeconds: Long? get() = limitMinutes?.let { it * 60L }

    val remainingSeconds: Long? get() = limitSeconds?.let { (it - usedSeconds).coerceAtLeast(0) }

    /** Launcher menampilkan batas dikurangi menit penuh yang sudah dipakai. */
    val remainingLabel: String? get() = remainingSeconds?.let { seconds ->
        formatDuration(((seconds + 59) / 60) * 60, longUnits = true)
    }

    /** 0f..1f untuk progress bar; 0 bila tanpa batas. */
    val fraction: Float
        get() {
            val limit = limitSeconds ?: return 0f
            if (limit <= 0) return 1f
            return (usedSeconds.toFloat() / limit).coerceIn(0f, 1f)
        }

    val exhausted: Boolean get() = limitSeconds?.let { usedSeconds >= it } ?: false
}

/** Sisa waktu pairing code. */
fun remainingSeconds(expiresAt: Instant, now: Instant): Long =
    Duration.between(now, expiresAt).seconds.coerceAtLeast(0)

fun formatCountdown(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)

/** Device yang muncul setelah pairing code dibuat = anak berhasil memasukkan kode. */
fun newlyPaired(before: Set<String>, after: List<String>): String? = after.firstOrNull { it !in before }
