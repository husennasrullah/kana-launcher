package com.kidslaunch.launcher.domain

import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class GreetingPeriod(val label: String) {
    MORNING("Selamat pagi"),
    NOON("Selamat siang"),
    AFTERNOON("Selamat sore"),
    NIGHT("Selamat malam"),
}

object Formatters {
    private val HHMM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun greetingPeriod(time: LocalTime): GreetingPeriod = when (time.hour) {
        in 4..10 -> GreetingPeriod.MORNING
        in 11..14 -> GreetingPeriod.NOON
        in 15..17 -> GreetingPeriod.AFTERNOON
        else -> GreetingPeriod.NIGHT
    }

    /** 45 → "45 menit", 60 → "1 jam", 80 → "1 jam 20 menit". */
    fun minutes(total: Int): String {
        val m = total.coerceAtLeast(0)
        val hours = m / 60
        val rest = m % 60
        return when {
            hours == 0 -> "$rest menit"
            rest == 0 -> "$hours jam"
            else -> "$hours jam $rest menit"
        }
    }

    /** "jam 08:00" / "besok jam 08:00"; null → "nanti". */
    fun nextWindow(next: NextWindow?): String = when {
        next == null -> "nanti"
        next.daysAhead == 0 -> "jam ${next.time.format(HHMM)}"
        next.daysAhead == 1 -> "besok jam ${next.time.format(HHMM)}"
        else -> "${next.daysAhead} hari lagi jam ${next.time.format(HHMM)}"
    }
}
