package com.cadence.focus.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cadence.focus.CadenceApp
import com.cadence.focus.MainActivity
import com.cadence.focus.R
import com.cadence.focus.data.CadenceRepository
import com.cadence.focus.util.UsageStatsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        CadenceRepository.init(applicationContext)
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 25)
                val preset = intent.getStringExtra(EXTRA_PRESET) ?: "Pomodoro"
                val subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID) ?: "cs"
                val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: "Computer Science"
                val strict = intent.getBooleanExtra(EXTRA_STRICT, true)
                val intention = intent.getStringExtra(EXTRA_INTENTION) ?: ""
                val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK, false)

                val totalSec = minutes * 60
                CadenceRepository.updateTimerState {
                    it.copy(
                        isRunning = true,
                        isPaused = false,
                        isBreak = isBreak,
                        remainingSeconds = totalSec,
                        totalSeconds = totalSec,
                        presetName = preset,
                        subjectId = subjectId,
                        subjectName = subjectName,
                        strictMode = strict,
                        intention = intention
                    )
                }
                promoteToForeground()
                startTicker()
            }

            ACTION_PAUSE -> {
                CadenceRepository.updateTimerState { it.copy(isPaused = true) }
                tickerJob?.cancel()
                updateNotification()
            }

            ACTION_RESUME -> {
                CadenceRepository.updateTimerState { it.copy(isPaused = false) }
                startTicker()
                updateNotification()
            }

            ACTION_STOP -> {
                stopSession()
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteToForeground() {
        val notification = buildTimerNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val state = CadenceRepository.timerState.value
                if (!state.isRunning || state.isPaused) break
                val next = state.remainingSeconds - 1
                if (next <= 0) {
                    onTimerFinished()
                    break
                } else {
                    CadenceRepository.updateTimerState { it.copy(remainingSeconds = next) }
                    updateNotification()
                }
            }
        }
    }

    private fun onTimerFinished() {
        val state = CadenceRepository.timerState.value
        if (!state.isBreak) {
            val completedMins = (state.totalSeconds / 60).coerceAtLeast(1)
            CadenceRepository.recordCompletedFocusMinutes(completedMins, state.subjectId)
        }
        showCompletionNotification(state.isBreak, state.subjectName, state.totalSeconds / 60)
        CadenceRepository.updateTimerState {
            it.copy(
                isRunning = false,
                isPaused = false,
                remainingSeconds = it.totalSeconds
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopSession() {
        tickerJob?.cancel()
        CadenceRepository.updateTimerState {
            it.copy(
                isRunning = false,
                isPaused = false,
                remainingSeconds = it.totalSeconds
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildTimerNotification(): Notification {
        val state = CadenceRepository.timerState.value
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (state.isPaused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (state.isPaused) "Resume" else "Pause"
        val togglePending = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusTimerService::class.java).setAction(toggleAction),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            this,
            2,
            Intent(this, FocusTimerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeTitle = if (state.isBreak) "Break Time" else "${state.subjectName} • ${state.presetName}"
        val timeText = UsageStatsHelper.formatSeconds(state.remainingSeconds)

        return NotificationCompat.Builder(this, CadenceApp.CHANNEL_FOCUS_TIMER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$modeTitle ($timeText)")
            .setContentText(
                if (state.intention.isNotBlank()) "Goal: ${state.intention}"
                else if (state.strictMode) "Strict Focus Guard active"
                else "Stay in your rhythm"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, toggleLabel, togglePending)
            .addAction(0, "End", stopPending)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildTimerNotification())
    }

    private fun showCompletionNotification(wasBreak: Boolean, subjectName: String, minutes: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (wasBreak) "Break complete — ready for next block?" else "Focus block complete! (+${minutes}m)"
        val body = if (wasBreak) "Jump back into $subjectName when ready." else "Great work on $subjectName. Take a short 5m breather."
        val notif = NotificationCompat.Builder(this, CadenceApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(COMPLETION_NOTIFICATION_ID, notif)
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.cadence.focus.ACTION_START"
        const val ACTION_PAUSE = "com.cadence.focus.ACTION_PAUSE"
        const val ACTION_RESUME = "com.cadence.focus.ACTION_RESUME"
        const val ACTION_STOP = "com.cadence.focus.ACTION_STOP"

        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_PRESET = "extra_preset"
        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_SUBJECT_NAME = "extra_subject_name"
        const val EXTRA_STRICT = "extra_strict"
        const val EXTRA_INTENTION = "extra_intention"
        const val EXTRA_IS_BREAK = "extra_is_break"

        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_NOTIFICATION_ID = 4102

        fun start(
            context: Context,
            minutes: Int,
            presetName: String,
            subjectId: String,
            subjectName: String,
            strictMode: Boolean,
            intention: String,
            isBreak: Boolean = false
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_PRESET, presetName)
                putExtra(EXTRA_SUBJECT_ID, subjectId)
                putExtra(EXTRA_SUBJECT_NAME, subjectName)
                putExtra(EXTRA_STRICT, strictMode)
                putExtra(EXTRA_INTENTION, intention)
                putExtra(EXTRA_IS_BREAK, isBreak)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, FocusTimerService::class.java).setAction(action)
            context.startService(intent)
        }
    }
}
