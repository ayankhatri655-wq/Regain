package com.personal.studyhelper.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.personal.studyhelper.MainActivity
import com.personal.studyhelper.R
import com.personal.studyhelper.data.StudyPreferences
import kotlin.math.abs

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: StudyPreferences
    private var bubbleView: TextView? = null

    override fun onCreate() {
        super.onCreate()
        prefs = StudyPreferences(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            prefs.floatingBubbleEnabled = false
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        if (bubbleView == null) {
            showBubble()
        } else {
            updateBubbleAppearance()
        }
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showBubble() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 300
        }

        val view = TextView(this).apply {
            setPadding(32, 18, 32, 18)
            setTextColor(Color.WHITE)
            textSize = 13f
            elevation = 10f
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var isDrag = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    isDrag = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        isDrag = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(view, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDrag) {
                        prefs.isProductiveMode = !prefs.isProductiveMode
                        updateBubbleAppearance()
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = view
        updateBubbleAppearance()
        windowManager.addView(view, params)
    }

    private fun updateBubbleAppearance() {
        val active = prefs.isProductiveMode
        bubbleView?.let { view ->
            view.text = if (active) "Study: ON" else "Study: OFF"
            view.background = GradientDrawable().apply {
                cornerRadius = 50f
                setColor(if (active) Color.parseColor("#00695C") else Color.parseColor("#37474F"))
                setStroke(3, Color.parseColor("#80CBC4"))
            }
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Productive Mode Floating Bubble",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FloatingBubbleService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Study Helper Bubble Active")
            .setContentText("Tap floating bubble to toggle Productive Mode")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Hide", stopIntent)
            .build()
    }

    override fun onDestroy() {
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.personal.studyhelper.BUBBLE_START"
        const val ACTION_STOP = "com.personal.studyhelper.BUBBLE_STOP"
        private const val CHANNEL_ID = "study_helper_bubble_channel"
        private const val NOTIFICATION_ID = 1002
    }
}
