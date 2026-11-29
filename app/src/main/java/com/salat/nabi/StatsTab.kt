package com.salat.nabi

import android.content.Intent
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import java.time.LocalDate

class StatsTab(main: MainActivity) : Tab(main) {

    override val layout = R.layout.tab_stats

    private var range = 7
    private lateinit var chart: BarChartView
    private lateinit var achContainer: LinearLayout
    private lateinit var tvAchSummary: TextView

    private val weekdayShort = arrayOf("اثن", "ثلا", "أرب", "خمس", "جمع", "سبت", "أحد") // Monday = index 0

    override fun bind() {
        chart = find(R.id.chart)
        achContainer = find(R.id.achContainer)
        tvAchSummary = find(R.id.tvAchSummary)

        val toggle = find<MaterialButtonToggleGroup>(R.id.toggleRange)
        toggle.check(R.id.btnRange7)
        toggle.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            range = if (id == R.id.btnRange30) 30 else 7
            refresh()
        }

        find<MaterialButton>(R.id.btnShare).setOnClickListener {
            val s = Stats.snapshot(main)
            val text = main.getString(
                R.string.share_stats,
                Fmt.num(main, s.total),
                Fmt.num(main, s.today),
                Fmt.num(main, s.streak)
            )
            main.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                    main.getString(R.string.share)
                )
            )
        }
    }

    override fun refresh() {
        val s = Stats.snapshot(main)
        fun set(id: Int, value: Int) = find<TextView>(id).apply { text = Fmt.num(main, value) }
        set(R.id.tvStatToday, s.today)
        set(R.id.tvStatWeek, s.week)
        set(R.id.tvStatMonth, s.month)
        set(R.id.tvStatTotal, s.total)
        set(R.id.tvStatStreak, s.streak)
        set(R.id.tvStatBestStreak, s.bestStreak)
        set(R.id.tvStatBestDay, s.bestDay)
        set(R.id.tvStatDays, s.daysUsed)

        val series = Stats.series(main, range)
        chart.setData(
            series.map { it.second },
            series.map { label(it.first) },
            series.map { Fmt.num(main, it.second) }
        )

        // Achievements
        achContainer.removeAllViews()
        val inflater = LayoutInflater.from(main)
        var unlocked = 0
        for (a in Content.achievements) {
            val ok = a.unlocked(s)
            if (ok) unlocked++
            val row = inflater.inflate(R.layout.item_achievement, achContainer, false)
            row.findViewById<TextView>(R.id.achIcon).text = if (ok) "✓" else "○"
            row.findViewById<TextView>(R.id.achTitle).text = a.title
            row.findViewById<TextView>(R.id.achDesc).text = a.desc
            row.alpha = if (ok) 1f else 0.5f
            achContainer.addView(row)
        }
        tvAchSummary.text = main.getString(
            R.string.ach_summary,
            Fmt.num(main, unlocked),
            Fmt.num(main, Content.achievements.size)
        )
    }

    private fun label(date: LocalDate): String =
        if (range <= 7) weekdayShort[date.dayOfWeek.value - 1] else Fmt.num(main, date.dayOfMonth)
}
