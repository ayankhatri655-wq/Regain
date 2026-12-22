package com.regain.personal.services

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import com.regain.personal.data.RegainRepository
import kotlin.math.abs

class PMFloatingBubbleService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: TextView? = null
    private lateinit var repo: RegainRepository

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        repo = RegainRepository(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val bubble = TextView(this).apply {
            textSize = 11f
            setPadding(28, 18, 28, 18)
            elevation = 12f
        }
        bubbleView = bubble
        refreshBubbleAppearance()

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 320
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    windowManager?.updateViewLayout(bubble, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - touchX) < 12 && abs(event.rawY - touchY) < 12) {
                        var nowActive = false
                        repo.updatePrefs {
                            nowActive = !it.productiveModeActive
                            it.copy(productiveModeActive = nowActive)
                        }
                        refreshBubbleAppearance()
                        Toast.makeText(
                            this,
                            if (nowActive) "Productive Mode ON" else "Productive Mode OFF",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager?.addView(bubble, params)
    }

    private fun refreshBubbleAppearance() {
        val active = repo.getPrefs().productiveModeActive
        bubbleView?.apply {
            text = if (active) "PM: ON" else "PM: OFF"
            setTextColor(if (active) Color.parseColor("#0D1110") else Color.parseColor("#CAEDC2"))
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(if (active) Color.parseColor("#CAEDC2") else Color.parseColor("#161D1B"))
                setStroke(3, Color.parseColor("#CAEDC2"))
            }
        }
    }

    override fun onDestroy() {
        bubbleView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, PMFloatingBubbleService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PMFloatingBubbleService::class.java))
        }
    }
}
