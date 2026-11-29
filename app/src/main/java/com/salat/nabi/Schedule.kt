package com.salat.nabi

import java.time.LocalDateTime

/** "Do not disturb" window expressed in minutes since midnight. May wrap past midnight. */
class QuietWindow(val startMin: Int, val endMin: Int) {

    fun contains(minuteOfDay: Int): Boolean {
        if (startMin == endMin) return false
        return if (startMin < endMin) minuteOfDay in startMin until endMin
        else (minuteOfDay >= startMin || minuteOfDay < endMin)
    }

    fun contains(t: LocalDateTime) = contains(t.hour * 60 + t.minute)

    /** First moment strictly after [t] at which the window ends. */
    fun endAfter(t: LocalDateTime): LocalDateTime {
        val end = t.toLocalDate().atStartOfDay().plusMinutes(endMin.toLong())
        return if (end.isAfter(t)) end else end.plusDays(1)
    }
}

/** Pure scheduling logic (no Android classes) so it can be unit-tested on the JVM. */
object Schedule {

    /**
     * Next reminder time.
     * - [align]: snap to clock boundaries (e.g. hourly -> 11:00, 12:00 ...), otherwise now + interval.
     * - [quiet]: if the candidate falls inside the quiet window, move it to the moment the window ends,
     *   so the first reminder after the rest period is never delayed by a whole interval.
     */
    fun next(now: LocalDateTime, intervalMin: Int, align: Boolean, quiet: QuietWindow?): LocalDateTime {
        val interval = intervalMin.coerceAtLeast(1)
        val base = now.withSecond(0).withNano(0)
        val candidate = if (align) {
            val minutes = base.hour * 60 + base.minute
            val nextMark = (minutes / interval + 1) * interval
            base.toLocalDate().atStartOfDay().plusMinutes(nextMark.toLong())
        } else {
            now.plusMinutes(interval.toLong())
        }
        return if (quiet != null && quiet.contains(candidate)) quiet.endAfter(candidate) else candidate
    }
}
