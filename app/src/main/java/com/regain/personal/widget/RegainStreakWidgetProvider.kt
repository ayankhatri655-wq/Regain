package com.regain.personal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.regain.personal.MainActivity
import com.regain.personal.R
import com.regain.personal.data.RegainRepository
import com.regain.personal.data.UsageStatsHelper

class RegainStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, RegainStreakWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val repo = RegainRepository(context)
            val prefs = repo.getPrefs()
            val focusToday = repo.getTodayStudyMinutes()
            val screenMin = UsageStatsHelper.getTodayUsageByPackage(context).values.sum()

            val views = RemoteViews(context.packageName, R.layout.widget_regain_streak).apply {
                setTextViewText(R.id.widget_streak, "${prefs.currentStreakDays} day streak")
                setTextViewText(R.id.widget_focus, "Focus today: ${focusToday}m")
                setTextViewText(R.id.widget_screen_time, "Screen time: ${screenMin}m")
                val pi = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
