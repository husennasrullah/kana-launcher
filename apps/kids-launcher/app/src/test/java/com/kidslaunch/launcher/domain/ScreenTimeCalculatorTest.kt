package com.kidslaunch.launcher.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeCalculatorTest {

    // 2026-11-03 adalah Selasa → hari server 2; 2026-11-01 Minggu → 0; 2026-11-07 Sabtu → 6
    private fun at(date: String, time: String): ZonedDateTime =
        ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), WIB)

    private fun rule(day: Int, from: String = "08:00", until: String = "20:00", limit: Int = 120) =
        ScreenTimeRule(day, LocalTime.parse(from), LocalTime.parse(until), limit)

    private val allWeek = (0..6).map { rule(it) }

    @Test
    fun serverDay_mapsSundayToZeroAndSaturdayToSix() {
        assertEquals(0, ScreenTimeCalculator.serverDay(LocalDate.parse("2026-11-01")))
        assertEquals(2, ScreenTimeCalculator.serverDay(LocalDate.parse("2026-11-03")))
        assertEquals(6, ScreenTimeCalculator.serverDay(LocalDate.parse("2026-11-07")))
    }

    @Test
    fun noRuleForToday_isNoLimit() {
        val state = ScreenTimeCalculator.calculate(listOf(rule(0)), 99_999, at("2026-11-03", "12:00"))
        assertEquals(ScreenTimeState.NoLimit, state)
    }

    @Test
    fun emptyRules_isNoLimit() {
        assertEquals(ScreenTimeState.NoLimit, ScreenTimeCalculator.calculate(emptyList(), 0, at("2026-11-03", "12:00")))
    }

    @Test
    fun withinWindowAndQuota_isActiveWithRemaining() {
        val state = ScreenTimeCalculator.calculate(allWeek, 30 * 60L, at("2026-11-03", "12:00"))
        state as ScreenTimeState.Active
        assertEquals(30, state.usedMinutes)
        assertEquals(90, state.remainingMinutes)
    }

    @Test
    fun usedExactlyLimit_isOver_andNextIsTomorrowFrom() {
        val state = ScreenTimeCalculator.calculate(allWeek, 120 * 60L, at("2026-11-03", "12:00"))
        state as ScreenTimeState.Over
        assertEquals(NextWindow(1, LocalTime.parse("08:00")), state.next)
    }

    @Test
    fun partialMinuteIsNotCounted() {
        val state = ScreenTimeCalculator.calculate(allWeek, 119 * 60L + 59, at("2026-11-03", "12:00"))
        assertTrue(state is ScreenTimeState.Active)
    }

    @Test
    fun beforeAllowedFrom_isBedtime_withNextToday() {
        val state = ScreenTimeCalculator.calculate(allWeek, 0, at("2026-11-03", "06:30"))
        state as ScreenTimeState.Bedtime
        assertEquals(NextWindow(0, LocalTime.parse("08:00")), state.next)
    }

    @Test
    fun allowedUntilIsExclusive_andAfterItIsBedtimeWithNextTomorrow() {
        val state = ScreenTimeCalculator.calculate(allWeek, 0, at("2026-11-03", "20:00"))
        state as ScreenTimeState.Bedtime
        assertEquals(NextWindow(1, LocalTime.parse("08:00")), state.next)
    }

    @Test
    fun allowedFromIsInclusive() {
        val state = ScreenTimeCalculator.calculate(allWeek, 0, at("2026-11-03", "08:00"))
        assertTrue(state is ScreenTimeState.Active)
    }

    @Test
    fun nextWindow_usesTomorrowsOwnStartTime() {
        val rules = listOf(rule(2, from = "08:00"), rule(3, from = "09:30"))
        val next = ScreenTimeCalculator.nextWindow(rules, at("2026-11-03", "21:00"), allowToday = true)
        assertEquals(NextWindow(1, LocalTime.parse("09:30")), next)
    }

    @Test
    fun nextWindow_tomorrowWithoutRule_isFreeFromMidnight() {
        val rules = listOf(rule(2))
        val next = ScreenTimeCalculator.nextWindow(rules, at("2026-11-03", "21:00"), allowToday = true)
        assertEquals(NextWindow(1, LocalTime.MIDNIGHT), next)
    }

    @Test
    fun nextWindow_emptyRules_isNull() {
        assertNull(ScreenTimeCalculator.nextWindow(emptyList(), at("2026-11-03", "21:00"), allowToday = true))
    }

    @Test
    fun levelThresholds_followSpec() {
        // sisa >50% hijau, 25–50% kuning, <25% merah
        assertEquals(ScreenTimeLevel.GREEN, ScreenTimeState.Active(100, 40).level) // sisa 60%
        assertEquals(ScreenTimeLevel.YELLOW, ScreenTimeState.Active(100, 50).level) // sisa tepat 50%
        assertEquals(ScreenTimeLevel.YELLOW, ScreenTimeState.Active(100, 75).level) // sisa tepat 25%
        assertEquals(ScreenTimeLevel.RED, ScreenTimeState.Active(100, 76).level) // sisa 24%
        assertEquals(ScreenTimeLevel.RED, ScreenTimeState.Active(100, 100).level)
    }
}
