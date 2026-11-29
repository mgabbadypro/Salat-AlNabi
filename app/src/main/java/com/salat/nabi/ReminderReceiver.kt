package com.salat.nabi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!Prefs.isEnabled(context)) return

        // Chain the next reminder first so a failure while notifying never breaks the loop.
        ReminderScheduler.scheduleNext(context)
        if (Prefs.isQuietNow(context)) return

        NotificationHelper.show(context)

        if (Prefs.voiceEnabled(context)) {
            // Keep the process alive while the phrase is spoken; give up after 9 s (receiver time limit).
            val pending = goAsync()
            val done = AtomicBoolean(false)
            val finish: () -> Unit = { if (done.compareAndSet(false, true)) pending.finish() }
            Handler(Looper.getMainLooper()).postDelayed({ finish() }, 9_000L)
            VoicePlayer.play(context, NotificationHelper.voicePhrase(context), finish)
        }
    }
}
