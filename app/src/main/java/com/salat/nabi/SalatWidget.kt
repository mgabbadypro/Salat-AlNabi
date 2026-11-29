package com.salat.nabi

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Home-screen widget: today's counter + one-tap "I prayed" button. */
class SalatWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) manager.updateAppWidget(id, build(context))
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SalatWidget::class.java))
            if (ids.isEmpty()) return
            val views = build(context)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_salat)

            views.setTextViewText(R.id.widgetCount, Fmt.num(context, Prefs.todayCount(context)))
            val goal = Prefs.goal(context)
            views.setTextViewText(
                R.id.widgetGoal,
                if (goal > 0) context.getString(R.string.widget_goal, Fmt.num(context, goal))
                else context.getString(R.string.widget_today)
            )

            val open = PendingIntent.getActivity(
                context, 10, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, open)

            val count = PendingIntent.getBroadcast(
                context, 11,
                Intent(context, CountReceiver::class.java).apply { action = CountReceiver.ACTION_COUNT },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetButton, count)
            return views
        }
    }
}
