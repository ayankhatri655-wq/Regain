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
import com.regain.personal.data.RegainRepository
import com.regain.personal.data.UsageStatsHelper
import com.regain.personal.ui.BlockOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MyMonitorService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private var monitorJob: Job? = null
    private lateinit var repo: RegainRepository

    private var lastBlockedPkg: String? = null
    private var lastBlockedTime: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repo = RegainRepository(this)
        createChannel()
        startForeground(NOTIF_ID, buildNotification())
        startMonitoring()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun startMonitoring() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                try {
                    checkForegroundApp()
                } catch (_: Exception) {
                }
                delay(1500L)
            }
        }
    }

    private fun checkForegroundApp() {
        if (!UsageStatsHelper.hasUsageStatsPermission(this)) return
        val pkg = UsageStatsHelper.getForegroundPackage(this) ?: return
        if (pkg == packageName || isSystemLauncher(pkg)) return

        val now = System.currentTimeMillis()
        // Allow 20-second grace if user just tapped "Mindful Pause"
        if (pkg == pausedGracePkg && now < pausedGraceUntil) return

        val usageMap = UsageStatsHelper.getTodayUsageByPackage(this)
        val todayMin = usageMap[pkg] ?: 0
        val timerActive = FocusTimerService.state.value.isRunning && !FocusTimerService.state.value.isBreak
        val reason = repo.shouldBlockPackage(pkg, todayMin, timerActive) ?: return

        if (pkg == lastBlockedPkg && now - lastBlockedTime < 4000L) return
        lastBlockedPkg = pkg
        lastBlockedTime = now

        val appLabel = try {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            pkg
        }

        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockOverlayActivity.EXTRA_PACKAGE, pkg)
            putExtra(BlockOverlayActivity.EXTRA_APP_NAME, appLabel)
            putExtra(BlockOverlayActivity.EXTRA_REASON, reason)
            putExtra(BlockOverlayActivity.EXTRA_MINUTES_TODAY, todayMin)
        }
        startActivity(intent)
    }

    private fun isSystemLauncher(pkg: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolve = packageManager.resolveActivity(intent, 0)
        return resolve?.activityInfo?.packageName == pkg || pkg == "com.android.systemui"
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Regain App Guard",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors app limits, schedules, and Productive Mode"
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Regain Guard Active")
            .setContentText("Protecting your focus & screen time")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "regain_monitor_channel"
        private const val NOTIF_ID = 1001

        @Volatile
        var pausedGracePkg: String? = null
        @Volatile
        var pausedGraceUntil: Long = 0L

        fun grantShortGrace(pkg: String, seconds: Int = 60) {
            pausedGracePkg = pkg
            pausedGraceUntil = System.currentTimeMillis() + seconds * 1000L
        }

        fun start(context: Context) {
            val intent = Intent(context, MyMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
