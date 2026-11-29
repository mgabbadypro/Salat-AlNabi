package com.salat.nabi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {

    private const val REQUEST_CODE = 1001

    /** Intervals below this many minutes prefer an exact alarm (when the user allowed it). */
    const val SHORT_INTERVAL = 15

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /** The interval actually used right now (shortened on Fridays when the Friday option is on). */
    fun effectiveInterval(context: Context, now: LocalDateTime = LocalDateTime.now()): Int {
        val base = Prefs.interval(context)
        return if (Prefs.fridayBoost(context) && now.dayOfWeek == DayOfWeek.FRIDAY && base > 30) 30 else base
    }

    /** Schedules the next reminder (see [Schedule.next]) and remembers when it will fire. */
    fun scheduleNext(context: Context) {
        val now = LocalDateTime.now()
        val interval = effectiveInterval(context, now)
        val next = Schedule.next(
            now = now,
            intervalMin = interval,
            align = Prefs.align(context),
            quiet = Prefs.quietWindow(context)
        )
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        Prefs.setNextTrigger(context, triggerAt)

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, create = true)!!
        val wantExact = Prefs.exact(context) || interval < SHORT_INTERVAL
        val useExact = wantExact && canScheduleExact(context)
        try {
            if (useExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        pendingIntent(context, create = false)?.let {
            am.cancel(it)
            it.cancel()
        }
        Prefs.setNextTrigger(context, 0L)
    }

    /** Re-arms the alarm if it was lost (force-stop, restore, ...). Safe to call often. */
    fun ensureScheduled(context: Context) {
        if (!Prefs.isEnabled(context)) return
        val lost = pendingIntent(context, create = false) == null
        val grace = maxOf(30, effectiveInterval(context) * 2) * 60_000L
        val stale = Prefs.nextTrigger(context) < System.currentTimeMillis() - grace
        if (lost || stale) scheduleNext(context)
    }

    private fun pendingIntent(context: Context, create: Boolean): PendingIntent? {
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, Intent(context, ReminderReceiver::class.java), flags
        )
    }
}
