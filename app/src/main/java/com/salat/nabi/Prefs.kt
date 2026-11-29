package com.salat.nabi

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate
import java.time.LocalDateTime

object Prefs {

    private const val FILE = "salat_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_INTERVAL = "interval_min"
    private const val KEY_ALIGN = "align_clock"
    private const val KEY_EXACT = "exact_alarm"
    private const val KEY_FRIDAY_BOOST = "friday_boost"
    private const val KEY_QUIET_ENABLED = "quiet_enabled"
    private const val KEY_QUIET_START = "quiet_start_min"
    private const val KEY_QUIET_END = "quiet_end_min"
    private const val KEY_TOTAL = "total"
    private const val KEY_GOAL = "goal"
    private const val KEY_ARABIC_DIGITS = "arabic_digits"
    private const val KEY_NEXT_TRIGGER = "next_trigger"
    private const val KEY_VOICE = "voice_enabled"
    private const val KEY_VOICE_MODE = "voice_mode"
    private const val KEY_VOICE_URI = "voice_uri"
    private const val KEY_VOICE_REPEAT = "voice_repeat"
    private const val KEY_CUSTOM_PHRASES = "custom_phrases"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_ACH_DONE = "ach_done"
    private const val DAY_PREFIX = "d_"

    const val DEFAULT_INTERVAL = 60
    const val DEFAULT_GOAL = 100
    const val DEFAULT_QUIET_START = 23 * 60 // 11:00 PM
    const val DEFAULT_QUIET_END = 5 * 60    // 5:00 AM
    const val MIN_INTERVAL = 1
    const val MAX_INTERVAL = 1440

    const val VOICE_TTS = 0
    const val VOICE_FILE = 1

    private fun sp(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // ---- Reminder ----

    fun isEnabled(c: Context) = sp(c).getBoolean(KEY_ENABLED, false)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_ENABLED, v).apply()

    /** Reminder interval in minutes; any value from 1 to 1440. */
    fun interval(c: Context) = sp(c).getInt(KEY_INTERVAL, DEFAULT_INTERVAL)
    fun setInterval(c: Context, minutes: Int) =
        sp(c).edit().putInt(KEY_INTERVAL, minutes.coerceIn(MIN_INTERVAL, MAX_INTERVAL)).apply()

    /** Snap reminders to clock marks (11:00, 12:00 ...). */
    fun align(c: Context) = sp(c).getBoolean(KEY_ALIGN, true)
    fun setAlign(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_ALIGN, v).apply()

    /** Use an exact alarm when the system allows it. */
    fun exact(c: Context) = sp(c).getBoolean(KEY_EXACT, false)
    fun setExact(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_EXACT, v).apply()

    /** More frequent reminders (at most every 30 min) on Fridays. */
    fun fridayBoost(c: Context) = sp(c).getBoolean(KEY_FRIDAY_BOOST, true)
    fun setFridayBoost(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_FRIDAY_BOOST, v).apply()

    fun nextTrigger(c: Context) = sp(c).getLong(KEY_NEXT_TRIGGER, 0L)
    fun setNextTrigger(c: Context, millis: Long) = sp(c).edit().putLong(KEY_NEXT_TRIGGER, millis).apply()

    // ---- Quiet hours ----

    fun quietEnabled(c: Context) = sp(c).getBoolean(KEY_QUIET_ENABLED, true)
    fun setQuietEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_QUIET_ENABLED, v).apply()
    fun quietStart(c: Context) = sp(c).getInt(KEY_QUIET_START, DEFAULT_QUIET_START)
    fun quietEnd(c: Context) = sp(c).getInt(KEY_QUIET_END, DEFAULT_QUIET_END)
    fun setQuietStart(c: Context, m: Int) = sp(c).edit().putInt(KEY_QUIET_START, m).apply()
    fun setQuietEnd(c: Context, m: Int) = sp(c).edit().putInt(KEY_QUIET_END, m).apply()

    fun quietWindow(c: Context): QuietWindow? =
        if (quietEnabled(c) && quietStart(c) != quietEnd(c)) QuietWindow(quietStart(c), quietEnd(c)) else null

    fun isQuietNow(c: Context) = quietWindow(c)?.contains(LocalDateTime.now()) ?: false

    // ---- Voice reminder ----

    fun voiceEnabled(c: Context) = sp(c).getBoolean(KEY_VOICE, false)
    fun setVoiceEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_VOICE, v).apply()

    fun voiceMode(c: Context) = sp(c).getInt(KEY_VOICE_MODE, VOICE_TTS)
    fun setVoiceMode(c: Context, v: Int) = sp(c).edit().putInt(KEY_VOICE_MODE, v).apply()

    fun voiceUri(c: Context): String? = sp(c).getString(KEY_VOICE_URI, null)
    fun setVoiceUri(c: Context, v: String?) = sp(c).edit().putString(KEY_VOICE_URI, v).apply()

    /** How many times the spoken phrase is repeated (1-2). */
    fun voiceRepeat(c: Context) = sp(c).getInt(KEY_VOICE_REPEAT, 1)
    fun setVoiceRepeat(c: Context, v: Int) = sp(c).edit().putInt(KEY_VOICE_REPEAT, v.coerceIn(1, 2)).apply()

    // ---- Appearance / content ----

    fun arabicDigits(c: Context) = sp(c).getBoolean(KEY_ARABIC_DIGITS, true)
    fun setArabicDigits(c: Context, v: Boolean) = sp(c).edit().putBoolean(KEY_ARABIC_DIGITS, v).apply()

    /** Matches AppCompatDelegate: -1 follow system, 1 light, 2 dark. */
    fun theme(c: Context) = sp(c).getInt(KEY_THEME, -1)
    fun setTheme(c: Context, v: Int) = sp(c).edit().putInt(KEY_THEME, v).apply()

    /** User phrases, one per line, mixed into the notification texts. */
    fun customPhrases(c: Context): String = sp(c).getString(KEY_CUSTOM_PHRASES, "") ?: ""
    fun setCustomPhrases(c: Context, v: String) = sp(c).edit().putString(KEY_CUSTOM_PHRASES, v).apply()

    /** Daily goal in salawat; 0 means no goal. */
    fun goal(c: Context) = sp(c).getInt(KEY_GOAL, DEFAULT_GOAL)
    fun setGoal(c: Context, v: Int) = sp(c).edit().putInt(KEY_GOAL, v).apply()

    fun achievementsDone(c: Context): Set<String> =
        (sp(c).getString(KEY_ACH_DONE, "") ?: "").split("|").filter { it.isNotEmpty() }.toSet()

    fun setAchievementsDone(c: Context, v: Set<String>) =
        sp(c).edit().putString(KEY_ACH_DONE, v.joinToString("|")).apply()

    // ---- Counters ----

    fun dayCount(c: Context, date: LocalDate): Int = sp(c).getInt(DAY_PREFIX + date, 0)

    fun todayCount(c: Context): Int = dayCount(c, LocalDate.now())

    fun total(c: Context): Int = sp(c).getInt(KEY_TOTAL, 0)

    /** Adds [n] (may be negative, to undo) to today's counter and the total. Returns today's new count. */
    fun addCount(c: Context, n: Int): Int {
        val key = DAY_PREFIX + LocalDate.now()
        val p = sp(c)
        val current = p.getInt(key, 0)
        val next = (current + n).coerceAtLeast(0)
        val total = (p.getInt(KEY_TOTAL, 0) + (next - current)).coerceAtLeast(0)
        p.edit().putInt(key, next).putInt(KEY_TOTAL, total).apply()
        return next
    }

    fun incrementCount(c: Context): Int = addCount(c, 1)

    /** Every recorded day with its count. */
    fun allDays(c: Context): Map<LocalDate, Int> {
        val out = HashMap<LocalDate, Int>()
        for ((k, v) in sp(c).all) {
            if (!k.startsWith(DAY_PREFIX) || v !is Int) continue
            try {
                out[LocalDate.parse(k.removePrefix(DAY_PREFIX))] = v
            } catch (_: Exception) {
            }
        }
        return out
    }

    /** Consecutive days (ending today, or yesterday if nothing yet today) with at least one salat. */
    fun streak(c: Context): Int {
        var day = LocalDate.now()
        if (dayCount(c, day) == 0) day = day.minusDays(1)
        var n = 0
        while (dayCount(c, day) > 0) {
            n++
            day = day.minusDays(1)
        }
        return n
    }

    fun resetStats(c: Context) {
        val p = sp(c)
        val e = p.edit()
        for (k in p.all.keys) if (k.startsWith(DAY_PREFIX)) e.remove(k)
        e.remove(KEY_TOTAL).remove(KEY_ACH_DONE).apply()
    }
}
