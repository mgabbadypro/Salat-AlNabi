package com.salat.nabi

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {

    private val night = QuietWindow(23 * 60, 5 * 60) // 11 PM - 5 AM

    private fun t(h: Int, m: Int, day: Int = 1) = LocalDateTime.of(2026, 1, day, h, m, 30)
    private fun at(h: Int, m: Int, day: Int = 1) = LocalDateTime.of(2026, 1, day, h, m)

    @Test fun alignedHourly() {
        assertEquals(at(11, 0), Schedule.next(t(10, 7), 60, true, null))
        assertEquals(at(11, 0), Schedule.next(t(10, 0), 60, true, null)) // strictly after
    }

    @Test fun alignedQuarterHour() {
        assertEquals(at(10, 15), Schedule.next(t(10, 7), 15, true, null))
        assertEquals(at(10, 30), Schedule.next(t(10, 15), 15, true, null))
    }

    @Test fun alignedThreeHoursRollsToNextDay() {
        assertEquals(at(0, 0, 2), Schedule.next(t(22, 10), 180, true, null))
    }

    @Test fun unalignedAddsInterval() {
        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 7, 30), Schedule.next(t(10, 7), 60, false, null))
    }

    @Test fun quietEveningJumpsToMorning() {
        assertEquals(at(5, 0, 2), Schedule.next(t(22, 10), 60, true, night))
    }

    @Test fun quietAfterMidnightSameDay() {
        assertEquals(at(5, 0), Schedule.next(t(1, 20), 180, true, night))
    }

    @Test fun firstReminderAfterQuietIsNotDelayed() {
        // 4:10 AM with hourly interval -> candidate 5:00 is the end of quiet -> fires at 5:00 exactly.
        assertEquals(at(5, 0), Schedule.next(t(4, 10), 60, true, night))
    }

    @Test fun quietCustomEndTime() {
        val q = QuietWindow(23 * 60, 5 * 60 + 30)
        assertEquals(at(5, 30, 2), Schedule.next(t(23, 40), 60, true, q))
    }

    @Test fun sameDayWindow() {
        val q = QuietWindow(13 * 60, 15 * 60)
        assertTrue(q.contains(14 * 60))
        assertFalse(q.contains(15 * 60))
        assertEquals(at(15, 0), Schedule.next(t(12, 10), 60, true, q))
    }

    @Test fun emptyWindowNeverQuiet() {
        assertFalse(QuietWindow(300, 300).contains(300))
    }

    @Test fun everyMinute() {
        assertEquals(at(10, 8), Schedule.next(t(10, 7), 1, true, null))
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 8, 30), Schedule.next(t(10, 7), 1, false, null))
    }

    @Test fun everyTwoAndFiveMinutes() {
        assertEquals(at(10, 8), Schedule.next(t(10, 7), 2, true, null))
        assertEquals(at(10, 10), Schedule.next(t(10, 7), 5, true, null))
        assertEquals(at(10, 10), Schedule.next(t(10, 5), 5, true, null))
    }

    @Test fun customIntervalNotDividingTheDay() {
        // 7 minutes: marks are 0, 7, 14 ... from midnight; always strictly in the future.
        val next = Schedule.next(t(10, 7), 7, true, null)
        assertTrue(next.isAfter(t(10, 7)))
        assertEquals(0, (next.hour * 60 + next.minute) % 7)
    }

    @Test fun shortIntervalInsideQuietJumpsToEnd() {
        assertEquals(at(5, 0, 2), Schedule.next(t(23, 30), 1, true, night))
    }
}
