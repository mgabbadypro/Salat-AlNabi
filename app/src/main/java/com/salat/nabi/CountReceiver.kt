package com.salat.nabi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the "I prayed" taps coming from the notification action and the home-screen widget. */
class CountReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COUNT) return
        Prefs.incrementCount(context)
        if (intent.getBooleanExtra(EXTRA_DISMISS, false)) NotificationHelper.dismiss(context)
        SalatWidget.updateAll(context)
    }

    companion object {
        const val ACTION_COUNT = "com.salat.nabi.ACTION_COUNT"
        const val EXTRA_DISMISS = "dismiss"
    }
}
