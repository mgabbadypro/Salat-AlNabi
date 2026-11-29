package com.salat.nabi

import android.content.Context

/** Number / time formatting that honours the "Arabic-Indic digits" setting. */
object Fmt {

    private const val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"

    fun digits(c: Context, s: String): String {
        if (!Prefs.arabicDigits(c)) return s
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(if (ch in '0'..'9') ARABIC_DIGITS[ch - '0'] else ch)
        return sb.toString()
    }

    fun num(c: Context, n: Int) = digits(c, n.toString())

    fun time(c: Context, totalMinutes: Int): String {
        val h24 = totalMinutes / 60
        val m = totalMinutes % 60
        val suffix = if (h24 < 12) c.getString(R.string.am) else c.getString(R.string.pm)
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        return digits(c, String.format(java.util.Locale.US, "%d:%02d %s", h12, m, suffix))
    }
}
