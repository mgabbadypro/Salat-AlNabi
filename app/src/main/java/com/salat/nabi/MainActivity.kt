package com.salat.nabi

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

/** One screen of the bottom navigation. */
abstract class Tab(protected val main: MainActivity) {
    abstract val layout: Int
    lateinit var root: View
        private set

    /** True while code (not the user) changes a widget, so listeners ignore it. */
    protected var syncing = false

    fun attach(view: View) {
        root = view
        bind()
        refresh()
    }

    protected abstract fun bind()
    abstract fun refresh()

    protected fun <T : View> find(id: Int): T = root.findViewById(id)
}

class MainActivity : AppCompatActivity() {

    private lateinit var tabs: List<Tab>
    private lateinit var nav: BottomNavigationView
    private var selected = 0

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
        }

    private val audioPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {
                }
                Prefs.setVoiceUri(this, uri.toString())
                Prefs.setVoiceMode(this, Prefs.VOICE_FILE)
                refreshAll()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        NotificationHelper.createChannel(this)

        tabs = listOf(HomeTab(this), StatsTab(this), LibraryTab(this), SettingsTab(this))
        val host = findViewById<FrameLayout>(R.id.tabHost)
        val inflater = LayoutInflater.from(this)
        for (tab in tabs) {
            val view = inflater.inflate(tab.layout, host, false)
            host.addView(view)
            tab.attach(view)
        }

        nav = findViewById(R.id.bottomNav)
        nav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.nav_stats -> 1
                    R.id.nav_library -> 2
                    R.id.nav_settings -> 3
                    else -> 0
                }
            )
            true
        }
        selected = savedInstanceState?.getInt(KEY_TAB, 0) ?: 0
        nav.selectedItemId = listOf(R.id.nav_home, R.id.nav_stats, R.id.nav_library, R.id.nav_settings)[selected]
        show(selected)
        AppUpdater.check(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, selected)
    }

    override fun onResume() {
        super.onResume()
        // The user may have come back from a system settings screen.
        if (Prefs.exact(this) && !ReminderScheduler.canScheduleExact(this)) Prefs.setExact(this, false)
        ReminderScheduler.ensureScheduled(this)
        AppUpdater.onResume(this)
        refreshAll()
    }

    private fun show(index: Int) {
        selected = index
        tabs.forEachIndexed { i, t -> t.root.visibility = if (i == index) View.VISIBLE else View.GONE }
    }

    fun refreshAll() = tabs.forEach { it.refresh() }

    fun requestNotificationPermission() {
        if (!NotificationHelper.hasPermission(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun pickAudio() = audioPicker.launch(arrayOf("audio/*"))

    /** Adds [n] salawat (negative = undo), then updates goal/achievement messages, widget and all tabs. */
    fun record(n: Int) {
        val before = Prefs.todayCount(this)
        val after = Prefs.addCount(this, n)
        if (n > 0) {
            window.decorView.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.VIRTUAL_KEY
            )
        }
        val goal = Prefs.goal(this)
        val messages = ArrayList<String>()
        if (goal in (before + 1)..after) messages += getString(R.string.goal_reached)
        for (a in Content.newlyUnlocked(this)) messages += getString(R.string.achievement_unlocked, a.title)
        if (messages.isNotEmpty()) Toast.makeText(this, messages.joinToString("\n"), Toast.LENGTH_LONG).show()
        refreshAll()
        SalatWidget.updateAll(this)
    }

    private companion object {
        const val KEY_TAB = "tab"
    }
}
