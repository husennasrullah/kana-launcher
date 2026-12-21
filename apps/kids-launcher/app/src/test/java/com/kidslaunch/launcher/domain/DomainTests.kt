package com.kidslaunch.launcher.domain

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun verify_acceptsCorrectPin_rejectsWrongPin() {
        val stored = PinHasher.hash("123456")
        assertTrue(PinHasher.verify("123456", stored))
        assertFalse(PinHasher.verify("123457", stored))
    }

    @Test
    fun hash_usesRandomSalt() {
        assertNotEquals(PinHasher.hash("123456"), PinHasher.hash("123456"))
    }

    @Test
    fun hash_doesNotContainPlainPin_andHasExpectedFormat() {
        val stored = PinHasher.hash("987654")
        assertFalse(stored.contains("987654"))
        assertTrue(stored.startsWith("pbkdf2$"))
        assertEquals(4, stored.split('$').size)
    }

    @Test
    fun verify_rejectsMalformedStoredValues() {
        assertFalse(PinHasher.verify("123456", ""))
        assertFalse(PinHasher.verify("123456", "plain"))
        assertFalse(PinHasher.verify("123456", "pbkdf2\$abc\$x\$y"))
        assertFalse(PinHasher.verify("123456", "pbkdf2\$1000\$!!!\$???"))
    }

    @Test
    fun isValidFormat_requiresExactlySixDigits() {
        assertTrue(PinHasher.isValidFormat("012345"))
        assertFalse(PinHasher.isValidFormat("12345"))
        assertFalse(PinHasher.isValidFormat("1234567"))
        assertFalse(PinHasher.isValidFormat("12345a"))
        assertFalse(PinHasher.isValidFormat(""))
    }
}

class PinAttemptPolicyTest {

    @Test
    fun firstTwoFailures_doNotLock() {
        val one = PinAttemptPolicy.onFailure(0, 1_000)
        assertEquals(1, one.failedCount)
        assertFalse(one.isLocked)
        val two = PinAttemptPolicy.onFailure(1, 1_000)
        assertEquals(2, two.failedCount)
        assertFalse(two.isLocked)
    }

    @Test
    fun thirdFailure_locksForOneMinute_andResetsCounter() {
        val outcome = PinAttemptPolicy.onFailure(2, 10_000)
        assertTrue(outcome.isLocked)
        assertEquals(10_000 + 60_000L, outcome.lockedUntilMillis)
        assertEquals(0, outcome.failedCount)
    }

    @Test
    fun isLocked_isFalseOnceDeadlinePassed() {
        assertTrue(PinAttemptPolicy.isLocked(70_000, 69_999))
        assertFalse(PinAttemptPolicy.isLocked(70_000, 70_000))
        assertFalse(PinAttemptPolicy.isLocked(0, 5))
    }

    @Test
    fun remainingSeconds_roundsUp_andNeverNegative() {
        assertEquals(60, PinAttemptPolicy.remainingSeconds(70_000, 10_000))
        assertEquals(1, PinAttemptPolicy.remainingSeconds(70_000, 69_001))
        assertEquals(0, PinAttemptPolicy.remainingSeconds(70_000, 80_000))
    }
}

class FormattersTest {

    @Test
    fun greetingPeriod_coversTheWholeDay() {
        assertEquals(GreetingPeriod.MORNING, Formatters.greetingPeriod(LocalTime.of(4, 0)))
        assertEquals(GreetingPeriod.MORNING, Formatters.greetingPeriod(LocalTime.of(10, 59)))
        assertEquals(GreetingPeriod.NOON, Formatters.greetingPeriod(LocalTime.of(11, 0)))
        assertEquals(GreetingPeriod.NOON, Formatters.greetingPeriod(LocalTime.of(14, 59)))
        assertEquals(GreetingPeriod.AFTERNOON, Formatters.greetingPeriod(LocalTime.of(15, 0)))
        assertEquals(GreetingPeriod.AFTERNOON, Formatters.greetingPeriod(LocalTime.of(17, 59)))
        assertEquals(GreetingPeriod.NIGHT, Formatters.greetingPeriod(LocalTime.of(18, 0)))
        assertEquals(GreetingPeriod.NIGHT, Formatters.greetingPeriod(LocalTime.of(0, 0)))
        assertEquals(GreetingPeriod.NIGHT, Formatters.greetingPeriod(LocalTime.of(3, 59)))
    }

    @Test
    fun minutes_formatsHoursAndMinutes() {
        assertEquals("0 menit", Formatters.minutes(0))
        assertEquals("45 menit", Formatters.minutes(45))
        assertEquals("1 jam", Formatters.minutes(60))
        assertEquals("1 jam 20 menit", Formatters.minutes(80))
        assertEquals("0 menit", Formatters.minutes(-5))
    }

    @Test
    fun nextWindow_formatsTodayTomorrowAndUnknown() {
        assertEquals("jam 08:00", Formatters.nextWindow(NextWindow(0, LocalTime.of(8, 0))))
        assertEquals("besok jam 07:30", Formatters.nextWindow(NextWindow(1, LocalTime.of(7, 30))))
        assertEquals("nanti", Formatters.nextWindow(null))
    }
}
