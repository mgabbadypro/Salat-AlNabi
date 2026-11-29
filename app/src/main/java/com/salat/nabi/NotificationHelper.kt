package com.salat.nabi

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.DayOfWeek
import java.time.LocalDate

object NotificationHelper {

    const val CHANNEL_ID = "salat_reminders"
    const val NOTIFICATION_ID = 2001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_description)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun customLines(context: Context): List<String> =
        Prefs.customPhrases(context).lines().map { it.trim() }.filter { it.isNotEmpty() }

    /** Texts used in notifications: built-in + the user's own (+ Friday texts on Fridays). */
    fun phrasePool(context: Context): List<String> {
        val pool = context.resources.getStringArray(R.array.salawat).toMutableList()
        pool += customLines(context)
        if (LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY) {
            pool += context.resources.getStringArray(R.array.friday_phrases)
        }
        return pool
    }

    fun randomPhrase(context: Context): String = phrasePool(context).random()

    /** Short text for speech (long ones would exceed the time a receiver has). */
    fun voicePhrase(context: Context): String {
        val pool = context.resources.getStringArray(R.array.voice_phrases).toMutableList()
        pool += customLines(context).filter { it.length <= 60 }
        return pool.random().replace("ﷺ", "صلى الله عليه وسلم")
    }

    fun show(context: Context) {
        if (!hasPermission(context)) return
        createChannel(context)

        val text = randomPhrase(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "I prayed" action: counts a salat without opening the app.
        val countIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, CountReceiver::class.java).apply {
                action = CountReceiver.ACTION_COUNT
                putExtra(CountReceiver.EXTRA_DISMISS, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(Color.parseColor("#1B6B4A"))
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSubText(context.getString(R.string.notification_today, Fmt.num(context, Prefs.todayCount(context))))
            .setContentIntent(openApp)
            .addAction(0, context.getString(R.string.action_salli), countIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun dismiss(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
