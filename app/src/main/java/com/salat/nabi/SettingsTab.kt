package com.salat.nabi

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsTab(main: MainActivity) : Tab(main) {

    override val layout = R.layout.tab_settings

    private val presets = intArrayOf(1, 2, 3, 5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 360)
    private val goalValues = intArrayOf(0, 33, 100, 300, 500, 1000)
    private val themeValues = intArrayOf(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES)

    private lateinit var spinnerInterval: Spinner
    private lateinit var tvIntervalNote: TextView
    private lateinit var switchAlign: MaterialSwitch
    private lateinit var switchExact: MaterialSwitch
    private lateinit var switchFriday: MaterialSwitch
    private lateinit var switchVoice: MaterialSwitch
    private lateinit var spinnerVoiceMode: Spinner
    private lateinit var spinnerRepeat: Spinner
    private lateinit var btnPickAudio: MaterialButton
    private lateinit var tvVoiceFile: TextView
    private lateinit var switchQuiet: MaterialSwitch
    private lateinit var btnQuietStart: MaterialButton
    private lateinit var btnQuietEnd: MaterialButton
    private lateinit var switchDigits: MaterialSwitch
    private lateinit var btnBattery: MaterialButton

    override fun bind() {
        spinnerInterval = find(R.id.spinnerInterval)
        tvIntervalNote = find(R.id.tvIntervalNote)
        switchAlign = find(R.id.switchAlign)
        switchExact = find(R.id.switchExact)
        switchFriday = find(R.id.switchFriday)
        switchVoice = find(R.id.switchVoice)
        spinnerVoiceMode = find(R.id.spinnerVoiceMode)
        spinnerRepeat = find(R.id.spinnerRepeat)
        btnPickAudio = find(R.id.btnPickAudio)
        tvVoiceFile = find(R.id.tvVoiceFile)
        switchQuiet = find(R.id.switchQuiet)
        btnQuietStart = find(R.id.btnQuietStart)
        btnQuietEnd = find(R.id.btnQuietEnd)
        switchDigits = find(R.id.switchDigits)
        btnBattery = find(R.id.btnBattery)

        setupSpinners()

        switchAlign.setOnCheckedChangeListener { _, v -> if (!syncing) { Prefs.setAlign(main, v); reschedule() } }
        switchFriday.setOnCheckedChangeListener { _, v -> if (!syncing) { Prefs.setFridayBoost(main, v); reschedule() } }

        switchExact.setOnCheckedChangeListener { _, checked ->
            if (syncing) return@setOnCheckedChangeListener
            if (checked && !ReminderScheduler.canScheduleExact(main)) {
                // Ask for the special "Alarms & reminders" access; MainActivity.onResume verifies the result.
                Prefs.setExact(main, true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    main.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${main.packageName}"))
                    )
                }
                return@setOnCheckedChangeListener
            }
            Prefs.setExact(main, checked)
            reschedule()
        }

        find<MaterialButton>(R.id.btnTest).setOnClickListener {
            if (!NotificationHelper.hasPermission(main)) {
                main.requestNotificationPermission()
            } else {
                NotificationHelper.show(main)
                Toast.makeText(main, R.string.test_sent, Toast.LENGTH_SHORT).show()
            }
        }
        find<MaterialButton>(R.id.btnSound).setOnClickListener {
            NotificationHelper.createChannel(main)
            main.startActivity(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, main.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, NotificationHelper.CHANNEL_ID)
            )
        }

        // Voice
        switchVoice.setOnCheckedChangeListener { _, v -> if (!syncing) { Prefs.setVoiceEnabled(main, v); refresh() } }
        btnPickAudio.setOnClickListener { main.pickAudio() }
        find<MaterialButton>(R.id.btnTestVoice).setOnClickListener { testVoice() }

        // Quiet hours
        switchQuiet.setOnCheckedChangeListener { _, v -> if (!syncing) { Prefs.setQuietEnabled(main, v); reschedule() } }
        btnQuietStart.setOnClickListener {
            pickTime(Prefs.quietStart(main)) { Prefs.setQuietStart(main, it); reschedule() }
        }
        btnQuietEnd.setOnClickListener {
            pickTime(Prefs.quietEnd(main)) { Prefs.setQuietEnd(main, it); reschedule() }
        }

        switchDigits.setOnCheckedChangeListener { _, v ->
            if (syncing) return@setOnCheckedChangeListener
            Prefs.setArabicDigits(main, v)
            setupSpinners()
            main.refreshAll()
            SalatWidget.updateAll(main)
        }

        find<MaterialButton>(R.id.btnPhrases).setOnClickListener { editPhrases() }

        btnBattery.setOnClickListener {
            try {
                main.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                main.startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        find<MaterialButton>(R.id.btnReset).setOnClickListener {
            AlertDialog.Builder(main)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setPositiveButton(R.string.reset_confirm) { _, _ ->
                    Prefs.resetStats(main)
                    main.refreshAll()
                    SalatWidget.updateAll(main)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    // ------------------------------------------------------------------ spinners

    /** Fills [spinner] and calls [onPick] only when the user picks a different item than the one shown. */
    private fun setupSpinner(spinner: Spinner, labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
        spinner.onItemSelectedListener = null
        spinner.adapter = ArrayAdapter(main, android.R.layout.simple_spinner_dropdown_item, labels)
        spinner.setSelection(selected, false)
        var shown = selected
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (syncing || position == shown) return
                shown = position
                onPick(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupSpinners() {
        setupIntervalSpinner()

        val goalLabels = main.resources.getStringArray(R.array.goal_labels).map { Fmt.digits(main, it) }
        setupSpinner(
            find(R.id.spinnerGoal), goalLabels,
            goalValues.indexOf(Prefs.goal(main)).let { if (it >= 0) it else 2 }
        ) { pos ->
            Prefs.setGoal(main, goalValues[pos])
            main.refreshAll()
            SalatWidget.updateAll(main)
        }

        setupSpinner(
            spinnerVoiceMode, main.resources.getStringArray(R.array.voice_modes).toList(), Prefs.voiceMode(main)
        ) { pos ->
            Prefs.setVoiceMode(main, pos)
            refresh()
        }

        setupSpinner(
            spinnerRepeat, main.resources.getStringArray(R.array.voice_repeats).toList(), Prefs.voiceRepeat(main) - 1
        ) { pos -> Prefs.setVoiceRepeat(main, pos + 1) }

        setupSpinner(
            find(R.id.spinnerTheme), main.resources.getStringArray(R.array.theme_labels).toList(),
            themeValues.indexOf(Prefs.theme(main)).let { if (it >= 0) it else 0 }
        ) { pos ->
            Prefs.setTheme(main, themeValues[pos])
            AppCompatDelegate.setDefaultNightMode(themeValues[pos]) // recreates the activity
        }
    }

    private fun intervalLabel(minutes: Int): String {
        val n = Fmt.num(main, minutes)
        return when {
            minutes == 1 -> "كل دقيقة"
            minutes == 2 -> "كل دقيقتين"
            minutes < 60 -> if (minutes <= 10) "كل $n دقائق" else "كل $n دقيقة"
            minutes == 60 -> "كل ساعة"
            minutes == 90 -> "كل ساعة ونصف"
            minutes == 120 -> "كل ساعتين"
            minutes % 60 == 0 -> {
                val h = minutes / 60
                if (h <= 10) "كل ${Fmt.num(main, h)} ساعات" else "كل ${Fmt.num(main, h)} ساعة"
            }
            else -> "كل $n دقيقة"
        }
    }

    private fun setupIntervalSpinner() {
        val current = Prefs.interval(main)
        val labels = presets.map { intervalLabel(it) }.toMutableList()
        val presetIndex = presets.indexOf(current)
        val customIndex = presets.size
        labels += if (presetIndex >= 0) main.getString(R.string.custom_interval)
        else main.getString(R.string.custom_interval_value, intervalLabel(current))
        setupSpinner(spinnerInterval, labels, if (presetIndex >= 0) presetIndex else customIndex) { pos ->
            if (pos < presets.size) {
                Prefs.setInterval(main, presets[pos])
                reschedule()
            } else {
                askCustomInterval()
            }
        }
    }

    private fun askCustomInterval() {
        val input = EditText(main).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = main.getString(R.string.custom_interval_hint)
            setText(Prefs.interval(main).toString())
            selectAll()
        }
        val pad = (24 * main.resources.displayMetrics.density).toInt()
        val box = FrameLayout(main).apply {
            setPadding(pad, pad / 3, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(main)
            .setTitle(R.string.custom_interval_title)
            .setView(box)
            .setPositiveButton(R.string.ok) { _, _ ->
                val v = input.text.toString().toIntOrNull()
                if (v == null || v < Prefs.MIN_INTERVAL || v > Prefs.MAX_INTERVAL) {
                    Toast.makeText(main, R.string.custom_interval_invalid, Toast.LENGTH_LONG).show()
                } else {
                    Prefs.setInterval(main, v)
                    reschedule()
                }
                setupIntervalSpinner()
            }
            .setNegativeButton(R.string.cancel) { _, _ -> setupIntervalSpinner() }
            .setOnCancelListener { setupIntervalSpinner() }
            .show()
    }

    // ------------------------------------------------------------------ actions

    private fun reschedule() {
        if (Prefs.isEnabled(main)) ReminderScheduler.scheduleNext(main)
        main.refreshAll()
    }

    private fun pickTime(currentMinutes: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            main,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            currentMinutes / 60,
            currentMinutes % 60,
            false
        ).show()
    }

    private fun testVoice() {
        val text = NotificationHelper.voicePhrase(main)
        val usingFile = Prefs.voiceMode(main) == Prefs.VOICE_FILE && Prefs.voiceUri(main) != null
        if (usingFile) {
            VoicePlayer.play(main, text) {}
        } else {
            VoicePlayer.speak(main, text, Prefs.voiceRepeat(main), {}) {
                main.runOnUiThread {
                    Toast.makeText(main, R.string.tts_unavailable, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun editPhrases() {
        val input = EditText(main).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            hint = main.getString(R.string.phrases_hint)
            setText(Prefs.customPhrases(main))
        }
        val pad = (24 * main.resources.displayMetrics.density).toInt()
        val box = FrameLayout(main).apply {
            setPadding(pad, pad / 3, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(main)
            .setTitle(R.string.phrases_title)
            .setMessage(R.string.phrases_message)
            .setView(box)
            .setPositiveButton(R.string.ok) { _, _ -> Prefs.setCustomPhrases(main, input.text.toString()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun audioFileName(): String? {
        val uri = Prefs.voiceUri(main) ?: return null
        return try {
            main.contentResolver.query(Uri.parse(uri), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (_: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------ display

    override fun refresh() {
        syncing = true
        try {
            switchAlign.isChecked = Prefs.align(main)
            switchExact.isChecked = Prefs.exact(main) && ReminderScheduler.canScheduleExact(main)
            switchFriday.isChecked = Prefs.fridayBoost(main)

            tvIntervalNote.visibility =
                if (Prefs.interval(main) < ReminderScheduler.SHORT_INTERVAL) View.VISIBLE else View.GONE

            // Voice
            switchVoice.isChecked = Prefs.voiceEnabled(main)
            val fileMode = Prefs.voiceMode(main) == Prefs.VOICE_FILE
            btnPickAudio.visibility = if (fileMode) View.VISIBLE else View.GONE
            tvVoiceFile.visibility = if (fileMode) View.VISIBLE else View.GONE
            tvVoiceFile.text = audioFileName()?.let { main.getString(R.string.voice_file, it) }
                ?: main.getString(R.string.voice_file_none)
            spinnerRepeat.visibility = if (fileMode) View.GONE else View.VISIBLE
            find<View>(R.id.tvRepeatLabel).visibility = if (fileMode) View.GONE else View.VISIBLE

            // Quiet hours
            val quiet = Prefs.quietEnabled(main)
            switchQuiet.isChecked = quiet
            btnQuietStart.isEnabled = quiet
            btnQuietEnd.isEnabled = quiet
            btnQuietStart.text = main.getString(R.string.quiet_from, Fmt.time(main, Prefs.quietStart(main)))
            btnQuietEnd.text = main.getString(R.string.quiet_to, Fmt.time(main, Prefs.quietEnd(main)))

            switchDigits.isChecked = Prefs.arabicDigits(main)

            val ignoring = (main.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager)
                .isIgnoringBatteryOptimizations(main.packageName)
            btnBattery.text = main.getString(if (ignoring) R.string.battery_ok else R.string.battery_fix)
        } finally {
            syncing = false
        }
    }
}
