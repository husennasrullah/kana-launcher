package com.kidslaunch.launcher.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** "Hari" mengikuti server: WIB (UTC+7), lihat docs/teknis/arsitektur.md. */
val WIB: ZoneId = ZoneId.of("Asia/Jakarta")

/** Aturan screen time satu hari. `dayOfWeek` mengikuti server: 0 = Minggu ... 6 = Sabtu. */
data class ScreenTimeRule(
    val dayOfWeek: Int,
    val allowedFrom: LocalTime,
    val allowedUntil: LocalTime,
    val totalDailyLimitMinutes: Int,
)

/** Kapan anak boleh main lagi: `daysAhead` hari dari sekarang (0 = hari ini) pada jam `time`. */
data class NextWindow(val daysAhead: Int, val time: LocalTime)

enum class ScreenTimeLevel { GREEN, YELLOW, RED }

sealed interface ScreenTimeState {
    /** Tidak ada aturan untuk hari ini → tidak dibatasi. */
    data object NoLimit : ScreenTimeState

    data class Active(val limitMinutes: Int, val usedMinutes: Int) : ScreenTimeState {
        val remainingMinutes: Int get() = (limitMinutes - usedMinutes).coerceAtLeast(0)

        /** 1.0 = penuh, 0.0 = habis. */
        val remainingFraction: Float
            get() = if (limitMinutes <= 0) 0f else remainingMinutes.toFloat() / limitMinutes

        /** Sisa >50% hijau, 25–50% kuning, <25% merah. */
        val level: ScreenTimeLevel
            get() = when {
                remainingFraction > 0.5f -> ScreenTimeLevel.GREEN
                remainingFraction >= 0.25f -> ScreenTimeLevel.YELLOW
                else -> ScreenTimeLevel.RED
            }
    }

    /** Jatah harian habis. */
    data class Over(val next: NextWindow?) : ScreenTimeState

    /** Di luar jam yang diizinkan (terlalu pagi atau sudah lewat jam tidur). */
    data class Bedtime(val next: NextWindow?) : ScreenTimeState
}

object ScreenTimeCalculator {

    /** Hari dalam format server (0 = Minggu). `java.time`: Senin = 1 ... Minggu = 7. */
    fun serverDay(date: LocalDate): Int = date.dayOfWeek.value % 7

    /**
     * @param usedSeconds total pemakaian hari ini (hanya event APP_CLOSE yang dihitung, sama seperti server)
     * @param extraMinutes tambahan jatah hari ini dari EXTEND_TIME (hanya menambah jatah, tidak mengubah jam)
     */
    fun calculate(
        rules: List<ScreenTimeRule>,
        usedSeconds: Long,
        now: ZonedDateTime,
        extraMinutes: Int = 0,
    ): ScreenTimeState {
        val today = rules.firstOrNull { it.dayOfWeek == serverDay(now.toLocalDate()) }
            ?: return ScreenTimeState.NoLimit

        val time = now.toLocalTime()
        if (time < today.allowedFrom || time >= today.allowedUntil) {
            return ScreenTimeState.Bedtime(nextWindow(rules, now, allowToday = true))
        }

        val usedMinutes = (usedSeconds / 60).toInt()
        val limit = today.totalDailyLimitMinutes + extraMinutes.coerceAtLeast(0)
        if (usedMinutes >= limit) {
            return ScreenTimeState.Over(nextWindow(rules, now, allowToday = false))
        }
        return ScreenTimeState.Active(limit, usedMinutes)
    }

    /**
     * Jam mulai berikutnya. Hari tanpa aturan dianggap bebas sejak 00:00.
     * `allowToday` hanya berlaku bila sekarang masih sebelum `allowedFrom` hari ini.
     */
    fun nextWindow(rules: List<ScreenTimeRule>, now: ZonedDateTime, allowToday: Boolean): NextWindow? {
        if (rules.isEmpty()) return null
        val date = now.toLocalDate()
        if (allowToday) {
            val today = rules.firstOrNull { it.dayOfWeek == serverDay(date) }
            if (today != null && now.toLocalTime() < today.allowedFrom) {
                return NextWindow(0, today.allowedFrom)
            }
        }
        // Besok: jam mulai aturan besok; tanpa aturan berarti bebas sejak tengah malam
        val tomorrow = rules.firstOrNull { it.dayOfWeek == serverDay(date.plusDays(1)) }
        return NextWindow(1, tomorrow?.allowedFrom ?: LocalTime.MIDNIGHT)
    }
}
