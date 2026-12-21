package com.kidslaunch.parent.domain

import com.kidslaunch.parent.data.remote.dto.UsageAppDto
import com.kidslaunch.parent.data.remote.dto.UsageDayDto
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.shared.SubscriptionTier
import java.time.LocalDate

enum class ReportRange(val label: String, val days: Int) {
    Day("Hari ini", 1),
    Week("7 hari", 7),
    Month("30 hari", 30),
}

/** Cermin `USAGE_HISTORY_DAYS_BY_TIER` di backend: FREE 1, PREMIUM 30, FAMILY 90. */
fun historyDays(tier: SubscriptionTier): Int = when (tier) {
    SubscriptionTier.FREE -> 1
    SubscriptionTier.PREMIUM -> 30
    SubscriptionTier.FAMILY -> 90
}

/** Rentang yang boleh dipilih untuk [tier]; sisanya dikunci (paywall). Server tetap menolak dengan 403. */
fun isRangeAllowed(range: ReportRange, tier: SubscriptionTier?): Boolean =
    tier == null || range.days <= historyDays(tier)

/** Pilihan tab dipertahankan bila masih ada; route detail tidak berpindah ke anak lain. */
fun selectReportDevice(devices: List<ChildDeviceDto>, fixedId: String?, currentId: String?): ChildDeviceDto? =
    if (fixedId != null) devices.firstOrNull { it.id == fixedId }
    else devices.firstOrNull { it.id == currentId } ?: devices.firstOrNull()

/** Parameter `from`/`to` (YYYY-MM-DD, WIB) untuk [range] yang berakhir di [today]. */
fun dateParams(range: ReportRange, today: LocalDate): Pair<String, String> =
    today.minusDays(range.days - 1L).toString() to today.toString()

/** Total per app dijumlahkan lintas hari, urut terbanyak. */
fun aggregateApps(days: List<UsageDayDto>): List<UsageAppDto> =
    days.flatMap { it.apps }
        .groupBy { it.packageName }
        .map { (pkg, list) ->
            UsageAppDto(
                packageName = pkg,
                appName = list.firstNotNullOfOrNull { it.appName },
                seconds = list.sumOf { it.seconds },
            )
        }
        .sortedByDescending { it.seconds }

/** Label sumbu X: "04/11". Input YYYY-MM-DD. */
fun shortDate(date: String): String =
    runCatching { LocalDate.parse(date) }.getOrNull()?.let { "%02d/%02d".format(it.dayOfMonth, it.monthValue) } ?: date

/** Menit (bulat ke bawah) untuk nilai grafik. */
fun minutesOf(seconds: Long): Float = (seconds / 60L).toFloat()
