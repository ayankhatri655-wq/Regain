package com.regain.personal.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.regain.personal.MainActivity
import com.regain.personal.data.FocusTimerState
import com.regain.personal.data.RegainRepository
import com.regain.personal.widget.RegainStreakWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private var timerJob: Job? = null
    private lateinit var repo: RegainRepository

    override fun onCreate() {
        super.onCreate()
        repo = RegainRepository(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 25)
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Deep Focus"
                val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK, false)
                val isStrict = intent.getBooleanExtra(EXTRA_IS_STRICT, false)
                val total = minutes * 60
                _state.value = FocusTimerState(
                    isRunning = true,
                    isPaused = false,
                    isBreak = isBreak,
                    isStrict = isStrict,
                    label = label,
                    totalSeconds = total,
                    remainingSeconds = total
                )
                startForeground(NOTIF_ID, buildNotification(_state.value))
                runCountdown()
            }
            ACTION_PAUSE -> {
                _state.value = _state.value.copy(isPaused = !_state.value.isPaused)
                updateNotification()
            }
            ACTION_STOP -> {
                stopTimer()
            }
        }
        return START_NOT_STICKY
    }

    private fun runCountdown() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && _state.value.isRunning) {
                delay(1000L)
                val cur = _state.value
                if (!cur.isPaused) {
                    val nextRem = cur.remainingSeconds - 1
                    if (nextRem <= 0) {
                        if (!cur.isBreak) {
                            repo.logStudyMinutes((cur.totalSeconds / 60).coerceAtLeast(1), countSession = true)
                            RegainStreakWidgetProvider.updateAll(applicationContext)
                        }
                        _state.value = cur.copy(isRunning = false, isPaused = false, remainingSeconds = 0)
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    } else {
                        _state.value = cur.copy(remainingSeconds = nextRem)
                        updateNotification()
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        val cur = _state.value
        val elapsedMin = (cur.totalSeconds - cur.remainingSeconds) / 60
        if (!cur.isBreak && elapsedMin >= 1) {
            repo.logStudyMinutes(elapsedMin, countSession = false)
            RegainStreakWidgetProvider.updateAll(applicationContext)
        }
        _state.value = FocusTimerState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Focus Timer", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(_state.value))
    }

    private fun buildNotification(st: FocusTimerState): Notification {
        val mins = st.remainingSeconds / 60
        val secs = st.remainingSeconds % 60
        val timeText = String.format("%02d:%02d", mins, secs)
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("${st.label}${if (st.isPaused) " (Paused)" else ""}")
            .setContentText("$timeText remaining")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pi)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "regain_focus_timer"
        private const val NOTIF_ID = 1002
        const val ACTION_START = "com.regain.personal.TIMER_START"
        const val ACTION_PAUSE = "com.regain.personal.TIMER_PAUSE"
        const val ACTION_STOP = "com.regain.personal.TIMER_STOP"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_LABEL = "label"
        const val EXTRA_IS_BREAK = "is_break"
        const val EXTRA_IS_STRICT = "is_strict"

        private val _state = MutableStateFlow(FocusTimerState())
        val state = _state.asStateFlow()

        fun start(context: Context, minutes: Int, label: String, isBreak: Boolean, isStrict: Boolean) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_IS_BREAK, isBreak)
                putExtra(EXTRA_IS_STRICT, isStrict)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun togglePause(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).apply { action = ACTION_PAUSE })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).apply { action = ACTION_STOP })
        }
    }
}
