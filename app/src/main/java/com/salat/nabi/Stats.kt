package com.salat.nabi

import android.content.Context
import java.time.LocalDate

object Stats {

    class Snapshot(
        val today: Int,
        val week: Int,
        val month: Int,
        val total: Int,
        val streak: Int,
        val bestStreak: Int,
        val bestDay: Int,
        val bestDayDate: LocalDate?,
        val daysUsed: Int
    )

    fun snapshot(c: Context): Snapshot {
        val days = Prefs.allDays(c).filterValues { it > 0 }
        val today = LocalDate.now()
        fun sum(n: Int) = (0 until n).sumOf { days[today.minusDays(it.toLong())] ?: 0 }

        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in days.keys.sorted()) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > best) best = run
            prev = d
        }
        val top = days.maxByOrNull { it.value }

        return Snapshot(
            today = days[today] ?: 0,
            week = sum(7),
            month = sum(30),
            total = Prefs.total(c),
            streak = Prefs.streak(c),
            bestStreak = best,
            bestDay = top?.value ?: 0,
            bestDayDate = top?.key,
            daysUsed = days.size
        )
    }

    /** Last [n] days, oldest first, today last. */
    fun series(c: Context, n: Int): List<Pair<LocalDate, Int>> {
        val today = LocalDate.now()
        return (n - 1 downTo 0).map {
            val d = today.minusDays(it.toLong())
            d to Prefs.dayCount(c, d)
        }
    }
}
