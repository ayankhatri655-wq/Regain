package com.personal.studyhelper.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.personal.studyhelper.MainActivity
import com.personal.studyhelper.R
import com.personal.studyhelper.data.StudyPreferences

class StudyStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, StudyStreakWidgetProvider::class.java)
            )
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = StudyPreferences(context)
            val streak = prefs.currentStreakDays
            val todayStudy = prefs.getTodayStudyMinutes()
            val goal = prefs.dailyStudyGoalMinutes

            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val views = RemoteViews(context.packageName, R.layout.widget_study_streak).apply {
                setTextViewText(R.id.widget_streak, "${streak}d Study Streak")
                setTextViewText(R.id.widget_today, "Today: ${todayStudy}m / ${goal}m goal")
                setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
