package com.personal.regain.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.personal.regain.MainActivity
import com.personal.regain.R
import com.personal.regain.data.RegainPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FocusTimerState(
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60
)

class FocusTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private lateinit var prefs: RegainPreferences

    override fun onCreate() {
        super.onCreate()
        prefs = RegainPreferences(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25)
                val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK, false)
                startTimer(minutes, isBreak)
            }
            ACTION_STOP -> {
                stopTimer()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer(minutes: Int, isBreak: Boolean) {
        timerJob?.cancel()
        val totalSec = minutes * 60
        prefs.isFocusActive = !isBreak
        _state.value = FocusTimerState(
            isRunning = true,
            isBreak = isBreak,
            remainingSeconds = totalSec,
            totalSeconds = totalSec
        )

        startForeground(NOTIFICATION_ID, buildNotification(totalSec, isBreak))

        timerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.value = _state.value.copy(remainingSeconds = remaining)
                updateNotification(remaining, isBreak)
            }

            if (!isBreak) {
                prefs.completedFocusSessions += 1
                prefs.totalFocusMinutes += minutes
            }
            prefs.isFocusActive = false
            _state.value = FocusTimerState(
                isRunning = false,
                isBreak = false,
                remainingSeconds = totalSec,
                totalSeconds = totalSec
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        prefs.isFocusActive = false
        val currentTotal = _state.value.totalSeconds
        _state.value = FocusTimerState(
            isRunning = false,
            isBreak = false,
            remainingSeconds = currentTotal,
            totalSeconds = currentTotal
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Regain Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows active focus session countdown"
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(remainingSeconds: Int, isBreak: Boolean): Notification {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val formatted = String.format("%02d:%02d", mins, secs)
        val title = if (isBreak) "Regain Break" else "Regain Focus Session"
        val text = if (isBreak) "Break ends in $formatted" else "Stay focused • $formatted left"

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusTimerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun updateNotification(remainingSeconds: Int, isBreak: Boolean) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(remainingSeconds, isBreak))
    }

    override fun onDestroy() {
        prefs.isFocusActive = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.personal.regain.FOCUS_START"
        const val ACTION_STOP = "com.personal.regain.FOCUS_STOP"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
        const val EXTRA_IS_BREAK = "is_break"

        private const val CHANNEL_ID = "regain_focus_channel"
        private const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow(FocusTimerState())
        val state: StateFlow<FocusTimerState> = _state.asStateFlow()
    }
}
