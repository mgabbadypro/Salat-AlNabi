package com.salat.nabi

import android.view.View
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.progressindicator.CircularProgressIndicator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeTab(main: MainActivity) : Tab(main) {

    override val layout = R.layout.tab_home

    private lateinit var tvFriday: TextView
    private lateinit var tvPhrase: TextView
    private lateinit var tvCount: TextView
    private lateinit var tvGoalText: TextView
    private lateinit var tvStats: TextView
    private lateinit var tvNext: TextView
    private lateinit var ring: CircularProgressIndicator
    private lateinit var switchEnable: MaterialSwitch

    override fun bind() {
        tvFriday = find(R.id.tvFriday)
        tvPhrase = find(R.id.tvPhrase)
        tvCount = find(R.id.tvCount)
        tvGoalText = find(R.id.tvGoalText)
        tvStats = find(R.id.tvStats)
        tvNext = find(R.id.tvNext)
        ring = find(R.id.ringProgress)
        switchEnable = find(R.id.switchEnable)

        tvPhrase.text = NotificationHelper.randomPhrase(main)
        tvPhrase.setOnClickListener { tvPhrase.text = NotificationHelper.randomPhrase(main) }

        find<View>(R.id.tapArea).setOnClickListener { v ->
            v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(60).withEndAction {
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
            }.start()
            tvPhrase.text = NotificationHelper.randomPhrase(main)
            main.record(1)
        }
        find<MaterialButton>(R.id.btnAdd10).setOnClickListener { main.record(10) }
        find<MaterialButton>(R.id.btnAdd33).setOnClickListener { main.record(33) }
        find<MaterialButton>(R.id.btnAdd100).setOnClickListener { main.record(100) }
        find<MaterialButton>(R.id.btnUndo).setOnClickListener { main.record(-1) }

        switchEnable.setOnCheckedChangeListener { _, checked ->
            if (syncing) return@setOnCheckedChangeListener
            Prefs.setEnabled(main, checked)
            if (checked) {
                main.requestNotificationPermission()
                ReminderScheduler.scheduleNext(main)
            } else {
                ReminderScheduler.cancel(main)
            }
            main.refreshAll()
        }
    }

    override fun refresh() {
        syncing = true
        try {
            tvFriday.visibility =
                if (LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY) View.VISIBLE else View.GONE

            val today = Prefs.todayCount(main)
            val goal = Prefs.goal(main)
            tvCount.text = Fmt.num(main, today)
            if (goal > 0) {
                ring.visibility = View.VISIBLE
                ring.setProgressCompat((today * 100L / goal).toInt().coerceAtMost(100), true)
                tvGoalText.text = main.getString(R.string.goal_progress, Fmt.num(main, today), Fmt.num(main, goal))
            } else {
                ring.visibility = View.INVISIBLE
                tvGoalText.text = main.getString(R.string.no_goal)
            }
            tvStats.text = main.getString(
                R.string.stats,
                Fmt.num(main, Prefs.streak(main)),
                Fmt.num(main, Prefs.total(main))
            )

            switchEnable.isChecked = Prefs.isEnabled(main)
            tvNext.text = nextText()
        } finally {
            syncing = false
        }
    }

    private fun nextText(): String {
        val trigger = Prefs.nextTrigger(main)
        if (!Prefs.isEnabled(main) || trigger <= 0L) return main.getString(R.string.next_off)
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(trigger), ZoneId.systemDefault())
        val time = Fmt.time(main, dt.hour * 60 + dt.minute)
        return if (dt.toLocalDate() == LocalDate.now()) main.getString(R.string.next_at, time)
        else main.getString(R.string.next_tomorrow, time)
    }
}
