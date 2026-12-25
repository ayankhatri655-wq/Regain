package com.cadence.focus

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.cadence.focus.data.CadenceRepository

class CadenceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CadenceRepository.init(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return

            val timerChannel = NotificationChannel(
                CHANNEL_FOCUS_TIMER,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your active study or deep focus countdown"
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Study Milestones & Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when a focus session finishes or a daily limit is reached"
            }

            nm.createNotificationChannel(timerChannel)
            nm.createNotificationChannel(alertsChannel)
        }
    }

    companion object {
        const val CHANNEL_FOCUS_TIMER = "cadence_focus_timer"
        const val CHANNEL_ALERTS = "cadence_alerts"
    }
}
